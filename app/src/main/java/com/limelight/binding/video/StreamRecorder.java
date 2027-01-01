package com.limelight.binding.video;

import android.content.ContentValues;
import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.widget.Toast;

import com.limelight.LimeLog;
import com.limelight.R;
import com.limelight.nvstream.jni.MoonBridge;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class StreamRecorder {

    private static final int STREAM_FMT_H264 = 1;
    private static final int STREAM_FMT_HEVC = 2;
    private static final int STREAM_FMT_AV1 = 3;

    private static final long MUXER_AUDIO_TIMEOUT_MS = 2000;
    private static final int AUDIO_MAX_PENDING_CHUNKS = 128;
    private static final byte[] FOUR_BYTE_START_CODE = {0, 0, 0, 1};

    private final Context context;
    private final Object lock = new Object();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private int streamFormat;
    private int streamWidth, streamHeight, streamFps;

    private boolean startRequested;

    private boolean recording;
    private boolean waitingForKeyFrame;
    private boolean keyFrameRequested;

    private String baseName;
    private boolean muxedOutput;
    private OutputStream rawOutputStream;
    private File legacyOutputFile;
    private ParcelFileDescriptor pendingPfd;
    private Uri pendingUri;

    private MediaMuxer muxer;
    private int videoTrackIndex = -1;
    private int audioTrackIndex = -1;
    private boolean muxerStarted;
    private boolean videoSampleWritten;
    private long firstVideoFrameAtMs;

    private final ArrayList<byte[]> vpsBuffers = new ArrayList<>();
    private final ArrayList<byte[]> spsBuffers = new ArrayList<>();
    private final ArrayList<byte[]> ppsBuffers = new ArrayList<>();

    private ByteBuffer frameBuffer = ByteBuffer.allocateDirect(1 << 20);
    private int currentFrameNumber = -1;
    private boolean currentFrameIdr;
    private int frameIndex;

    private final ArrayList<byte[]> pendingVideoData = new ArrayList<>();
    private final ArrayList<MediaCodec.BufferInfo> pendingVideoInfos = new ArrayList<>();

    private int audioChannelCount;
    private int audioSampleRate;
    private MediaCodec audioEncoder;
    private MediaFormat audioOutputFormat;
    private boolean audioDiscarded;
    private boolean audioEosQueued;
    private long totalAudioSamples;
    private long audioPtsOffsetUs;
    private final ArrayList<byte[]> pendingAudioData = new ArrayList<>();
    private final ArrayList<MediaCodec.BufferInfo> pendingAudioInfos = new ArrayList<>();

    public StreamRecorder(Context context) {
        this.context = context.getApplicationContext();
    }

    public void setStreamInfo(int videoFormatMask, int width, int height, int fps) {
        synchronized (lock) {
            this.streamWidth = width;
            this.streamHeight = height;
            this.streamFps = fps > 0 ? fps : 60;
            if ((videoFormatMask & MoonBridge.VIDEO_FORMAT_MASK_H264) != 0) {
                this.streamFormat = STREAM_FMT_H264;
            } else if ((videoFormatMask & MoonBridge.VIDEO_FORMAT_MASK_H265) != 0) {
                this.streamFormat = STREAM_FMT_HEVC;
            } else if ((videoFormatMask & MoonBridge.VIDEO_FORMAT_MASK_AV1) != 0) {
                this.streamFormat = STREAM_FMT_AV1;
            } else {
                this.streamFormat = 0;
            }
            if (startRequested && !recording && streamFormat != 0) {
                openOutputLocked();
            }
        }
    }

    public boolean isRecording() {
        synchronized (lock) {
            return recording;
        }
    }

    public boolean start() {
        synchronized (lock) {
            if (recording) {
                return true;
            }
            if (streamFormat == 0) {
                startRequested = true;
                return true;
            }
            return openOutputLocked();
        }
    }

    public void stop() {
        synchronized (lock) {
            if (!recording) {
                return;
            }
            recording = false;
            if (finalizeOutputLocked() != null) {
                toast(context.getString(R.string.saved_to_pictures));
            }
        }
    }

    public void onVideoData(byte[] data, int length, int type, int frameNumber, int frameType) {
        synchronized (lock) {
            if (!recording) {
                return;
            }
            try {
                if (type == MoonBridge.BUFFER_TYPE_SPS || type == MoonBridge.BUFFER_TYPE_PPS
                        || type == MoonBridge.BUFFER_TYPE_VPS) {
                    if (!muxedOutput) {
                        rawOutputStream.write(data, 0, length);
                    } else if (!muxerStarted) {
                        if (type == MoonBridge.BUFFER_TYPE_SPS) {
                            spsBuffers.add(normalizeAnnexB(data, length));
                        } else if (type == MoonBridge.BUFFER_TYPE_PPS) {
                            ppsBuffers.add(normalizeAnnexB(data, length));
                        } else {
                            vpsBuffers.add(normalizeAnnexB(data, length));
                        }
                    }
                    return;
                }

                if (waitingForKeyFrame) {
                    if (frameType != MoonBridge.FRAME_TYPE_IDR) {
                        keyFrameRequested = true;
                        return;
                    }
                    waitingForKeyFrame = false;
                    if (muxedOutput) {
                        initVideoTrackLocked();
                    }
                }

                if (muxedOutput) {
                    if (frameNumber != currentFrameNumber) {
                        finishFrameLocked();
                        startFrameLocked(frameNumber, frameType == MoonBridge.FRAME_TYPE_IDR);
                    }
                    appendFrameLocked(data, length);
                    tryStartMuxerLocked(false);
                } else {
                    rawOutputStream.write(data, 0, length);
                }
            } catch (Exception e) {
                failLocked(e);
            }
        }
    }

    public boolean consumeIdrRequest() {
        synchronized (lock) {
            boolean request = keyFrameRequested;
            keyFrameRequested = false;
            return request;
        }
    }

    public void onAudioSetup(int channelCount, int sampleRate) {
        synchronized (lock) {
            this.audioChannelCount = channelCount;
            this.audioSampleRate = sampleRate;
        }
    }

    public void onAudioData(short[] audioData) {
        synchronized (lock) {
            if (!recording || !muxedOutput || audioDiscarded || audioEosQueued) {
                return;
            }
            if (muxerStarted && audioTrackIndex < 0) {
                audioDiscarded = true;
                return;
            }
            if (audioEncoder == null) {
                if (audioChannelCount != 2 || audioSampleRate <= 0) {
                    audioDiscarded = true;
                    return;
                }
                try {
                    createAudioEncoderLocked();
                } catch (Exception e) {
                    LimeLog.warning("StreamRecorder: audio encoder init failed: " + e);
                    audioDiscarded = true;
                    return;
                }
            }
            try {
                feedAudioLocked(audioData);
                drainAudioLocked(false);
                tryStartMuxerLocked(false);
            } catch (Exception e) {
                LimeLog.warning("StreamRecorder: audio encode failed: " + e);
                audioDiscarded = true;
            }
        }
    }

    private boolean openOutputLocked() {
        startRequested = false;
        baseName = "Moonlight_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        muxedOutput = streamFormat != STREAM_FMT_AV1;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME,
                        muxedOutput ? baseName + ".mp4" : baseName + ".av1");
                values.put(MediaStore.MediaColumns.MIME_TYPE,
                        muxedOutput ? "video/mp4" : "video/av01");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + File.separator + "MoonlightVideos");
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri collection = muxedOutput
                        ? MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        : MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
                pendingUri = context.getContentResolver().insert(collection, values);
                if (pendingUri == null) {
                    throw new IOException("MediaStore insert failed");
                }
                if (muxedOutput) {
                    pendingPfd = context.getContentResolver().openFileDescriptor(pendingUri, "rw");
                    muxer = new MediaMuxer(pendingPfd.getFileDescriptor(),
                            MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                } else {
                    rawOutputStream = context.getContentResolver().openOutputStream(pendingUri);
                    if (rawOutputStream == null) {
                        throw new IOException("cannot open output stream");
                    }
                }
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES), "MoonlightVideos");
                if (!dir.exists() && !dir.mkdirs()) {
                    throw new IOException("cannot create directory");
                }
                legacyOutputFile = new File(dir, muxedOutput ? baseName + ".mp4" : baseName + ".av1");
                if (muxedOutput) {
                    muxer = new MediaMuxer(legacyOutputFile.getAbsolutePath(),
                            MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                } else {
                    rawOutputStream = new FileOutputStream(legacyOutputFile);
                }
            }

            waitingForKeyFrame = true;
            keyFrameRequested = false;
            currentFrameNumber = -1;
            currentFrameIdr = false;
            frameIndex = 0;
            frameBuffer.clear();
            videoTrackIndex = -1;
            audioTrackIndex = -1;
            muxerStarted = false;
            videoSampleWritten = false;
            firstVideoFrameAtMs = 0;
            audioOutputFormat = null;
            audioDiscarded = false;
            audioEosQueued = false;
            totalAudioSamples = 0;
            audioPtsOffsetUs = 0;
            vpsBuffers.clear();
            spsBuffers.clear();
            ppsBuffers.clear();
            pendingVideoData.clear();
            pendingVideoInfos.clear();
            pendingAudioData.clear();
            pendingAudioInfos.clear();
            recording = true;
            return true;
        } catch (Exception e) {
            LimeLog.warning("StreamRecorder: start failed: " + e);
            resetOutputLocked();
            toast(context.getString(R.string.record_failed, e.getMessage()));
            return false;
        }
    }

    private void initVideoTrackLocked() {
        if (spsBuffers.isEmpty() || ppsBuffers.isEmpty()) {
            throw new IllegalStateException("missing codec config");
        }
        firstVideoFrameAtMs = SystemClock.uptimeMillis();
        try {
            MediaFormat format;
            if (streamFormat == STREAM_FMT_H264) {
                format = MediaFormat.createVideoFormat("video/avc", streamWidth, streamHeight);
                format.setByteBuffer("csd-0", wrapConcat(spsBuffers));
                format.setByteBuffer("csd-1", wrapConcat(ppsBuffers));
            } else {
                format = MediaFormat.createVideoFormat("video/hevc", streamWidth, streamHeight);
                ArrayList<byte[]> csd = new ArrayList<>();
                csd.addAll(vpsBuffers);
                csd.addAll(spsBuffers);
                csd.addAll(ppsBuffers);
                format.setByteBuffer("csd-0", wrapConcat(csd));
            }
            videoTrackIndex = muxer.addTrack(format);
            if (audioSampleRate > 0) {
                audioPtsOffsetUs = totalAudioSamples * 1_000_000L / audioSampleRate;
            }
        } catch (Exception e) {
            throw new IllegalStateException("add video track failed", e);
        }
    }

    private void startFrameLocked(int frameNumber, boolean idr) {
        currentFrameNumber = frameNumber;
        currentFrameIdr = idr;
        frameBuffer.clear();
    }

    private void appendFrameLocked(byte[] data, int length) {
        int extra = countThreeByteStartCodes(data, 0, length);
        int requiredSize = frameBuffer.position() + length + extra;
        if (frameBuffer.capacity() < requiredSize) {
            int newSize = Math.max(frameBuffer.capacity() * 2, requiredSize);
            ByteBuffer newBuffer = ByteBuffer.allocateDirect(newSize);
            frameBuffer.flip();
            newBuffer.put(frameBuffer);
            frameBuffer = newBuffer;
        }
        putNormalizedAnnexB(frameBuffer, data, 0, length);
    }

    private void finishFrameLocked() {
        if (currentFrameNumber < 0) {
            return;
        }
        if (frameBuffer.position() == 0) {
            currentFrameNumber = -1;
            return;
        }
        queueOrWriteVideoSampleLocked(frameBuffer, currentFrameIdr);
        if (!muxerStarted) {
            tryStartMuxerLocked(false);
        }
        frameBuffer.clear();
        currentFrameNumber = -1;
    }

    private void queueOrWriteVideoSampleLocked(ByteBuffer buffer, boolean idr) {
        if (buffer.position() == 0) {
            return;
        }
        long ptsUs = (long) frameIndex * 1_000_000L / streamFps;
        frameIndex++;
        buffer.flip();
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        info.set(0, buffer.remaining(), ptsUs, idr ? MediaCodec.BUFFER_FLAG_SYNC_FRAME : 0);
        if (muxerStarted && videoTrackIndex >= 0) {
            muxer.writeSampleData(videoTrackIndex, buffer, info);
            videoSampleWritten = true;
        } else {
            byte[] sample = new byte[buffer.remaining()];
            buffer.get(sample);
            pendingVideoData.add(sample);
            pendingVideoInfos.add(info);
        }
    }

    private void flushPendingVideoLocked() {
        if (!muxerStarted || videoTrackIndex < 0) {
            return;
        }
        for (int i = 0; i < pendingVideoData.size(); i++) {
            muxer.writeSampleData(videoTrackIndex,
                    ByteBuffer.wrap(pendingVideoData.get(i)), pendingVideoInfos.get(i));
            videoSampleWritten = true;
        }
        pendingVideoData.clear();
        pendingVideoInfos.clear();
    }

    private boolean isAudioExpectedLocked() {
        if (audioDiscarded) {
            return false;
        }
        if (audioEncoder != null) {
            return true;
        }
        return audioChannelCount == 2 && audioSampleRate > 0;
    }

    private void tryStartMuxerLocked(boolean force) {
        if (muxerStarted || muxer == null || videoTrackIndex < 0) {
            return;
        }
        boolean audioExpected = isAudioExpectedLocked();
        if (audioExpected && audioOutputFormat == null) {
            if (!force && SystemClock.uptimeMillis() - firstVideoFrameAtMs <= MUXER_AUDIO_TIMEOUT_MS) {
                return;
            }
            audioDiscarded = true;
            audioExpected = false;
        }
        if (audioExpected) {
            audioTrackIndex = muxer.addTrack(audioOutputFormat);
        }
        muxer.start();
        muxerStarted = true;
        flushPendingVideoLocked();
        flushPendingAudioLocked();
    }

    private void createAudioEncoderLocked() throws Exception {
        MediaFormat format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC,
                audioSampleRate, 2);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 128000);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65536);
        audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        audioEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        audioEncoder.start();
        totalAudioSamples = 0;
    }

    private void feedAudioLocked(short[] audioData) throws Exception {
        int sampleCount = audioData.length / Math.max(audioChannelCount, 1);
        long ptsUs = totalAudioSamples * 1_000_000L / audioSampleRate;
        totalAudioSamples += sampleCount;
        int byteLen = audioData.length * 2;
        int index = audioEncoder.dequeueInputBuffer(0);
        if (index < 0) {
            return;
        }
        ByteBuffer input = audioEncoder.getInputBuffer(index);
        input.clear();
        if (input.remaining() < byteLen) {
            audioEncoder.queueInputBuffer(index, 0, 0, ptsUs, 0);
            return;
        }
        input.order(ByteOrder.LITTLE_ENDIAN);
        for (short value : audioData) {
            input.putShort(value);
        }
        audioEncoder.queueInputBuffer(index, 0, byteLen, ptsUs, 0);
    }

    private void drainAudioLocked(boolean eos) {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        while (true) {
            int index = audioEncoder.dequeueOutputBuffer(info, 0);
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                audioOutputFormat = audioEncoder.getOutputFormat();
                if (muxerStarted) {
                    audioDiscarded = true;
                }
                continue;
            } else if (index >= 0) {
                ByteBuffer output = audioEncoder.getOutputBuffer(index);
                byte[] chunk = new byte[info.size];
                if (output != null) {
                    output.position(info.offset);
                    output.limit(info.offset + info.size);
                    output.get(chunk);
                }
                audioEncoder.releaseOutputBuffer(index, false);
                if (muxerStarted && audioTrackIndex >= 0 && !audioDiscarded) {
                    long ptsUs = info.presentationTimeUs - audioPtsOffsetUs;
                    if (ptsUs >= 0) {
                        MediaCodec.BufferInfo sampleInfo = new MediaCodec.BufferInfo();
                        sampleInfo.set(0, chunk.length, ptsUs, info.flags);
                        muxer.writeSampleData(audioTrackIndex, ByteBuffer.wrap(chunk), sampleInfo);
                    }
                } else if (!audioDiscarded
                        && pendingAudioData.size() < AUDIO_MAX_PENDING_CHUNKS) {
                    pendingAudioData.add(chunk);
                    MediaCodec.BufferInfo pendingInfo = new MediaCodec.BufferInfo();
                    pendingInfo.set(0, chunk.length, info.presentationTimeUs, info.flags);
                    pendingAudioInfos.add(pendingInfo);
                }
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            } else {
                break;
            }
        }
        if (eos) {
            audioEosQueued = true;
        }
    }

    private void flushPendingAudioLocked() {
        if (audioTrackIndex < 0) {
            pendingAudioData.clear();
            pendingAudioInfos.clear();
            return;
        }
        for (int i = 0; i < pendingAudioData.size(); i++) {
            MediaCodec.BufferInfo info = pendingAudioInfos.get(i);
            if (info.presentationTimeUs < audioPtsOffsetUs) {
                continue;
            }
            MediaCodec.BufferInfo sampleInfo = new MediaCodec.BufferInfo();
            sampleInfo.set(0, info.size, info.presentationTimeUs - audioPtsOffsetUs, info.flags);
            muxer.writeSampleData(audioTrackIndex,
                    ByteBuffer.wrap(pendingAudioData.get(i)), sampleInfo);
        }
        pendingAudioData.clear();
        pendingAudioInfos.clear();
    }

    private String finalizeOutputLocked() {
        boolean success = false;
        String fileName = muxedOutput ? baseName + ".mp4" : baseName + ".av1";
        try {
            if (muxedOutput) {
                tryStartMuxerLocked(true);
                finishFrameLocked();
                if (audioEncoder != null && !audioDiscarded && audioTrackIndex >= 0
                        && muxerStarted && !audioEosQueued) {
                    try {
                        int index = audioEncoder.dequeueInputBuffer(0);
                        if (index >= 0) {
                            long ptsUs = totalAudioSamples * 1_000_000L / audioSampleRate;
                            audioEncoder.queueInputBuffer(index, 0, 0, ptsUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            drainAudioLocked(true);
                        }
                    } catch (Exception e) {
                        LimeLog.warning("StreamRecorder: audio eos drain failed: " + e);
                    }
                }
                if (videoSampleWritten) {
                    muxer.stop();
                    success = true;
                }
            } else {
                rawOutputStream.flush();
                rawOutputStream.close();
                rawOutputStream = null;
                success = true;
            }
        } catch (Exception e) {
            LimeLog.warning("StreamRecorder: finalize failed: " + e);
            success = false;
        } finally {
            releaseResourcesLocked();
        }

        if (success) {
            markOutputReadyLocked();
            return fileName;
        }
        discardOutputLocked();
        toast(context.getString(R.string.record_failed, context.getString(R.string.record_no_video)));
        return null;
    }

    private void markOutputReadyLocked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pendingUri != null) {
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0);
                context.getContentResolver().update(pendingUri, values, null, null);
            } catch (Exception e) {
                LimeLog.warning("StreamRecorder: mark ready failed: " + e);
            }
        }
        pendingUri = null;
        legacyOutputFile = null;
    }

    private void discardOutputLocked() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pendingUri != null) {
                context.getContentResolver().delete(pendingUri, null, null);
            } else if (legacyOutputFile != null && legacyOutputFile.exists()) {
                legacyOutputFile.delete();
            }
        } catch (Exception e) {
            LimeLog.warning("StreamRecorder: discard failed: " + e);
        }
        pendingUri = null;
        legacyOutputFile = null;
    }

    private void resetOutputLocked() {
        releaseResourcesLocked();
        discardOutputLocked();
    }

    private void releaseResourcesLocked() {
        if (audioEncoder != null) {
            try {
                audioEncoder.stop();
            } catch (Exception ignored) {
            }
            try {
                audioEncoder.release();
            } catch (Exception ignored) {
            }
            audioEncoder = null;
        }
        if (muxer != null) {
            try {
                muxer.release();
            } catch (Exception ignored) {
            }
            muxer = null;
        }
        if (pendingPfd != null) {
            try {
                pendingPfd.close();
            } catch (Exception ignored) {
            }
            pendingPfd = null;
        }
        if (rawOutputStream != null) {
            try {
                rawOutputStream.close();
            } catch (Exception ignored) {
            }
            rawOutputStream = null;
        }
        muxerStarted = false;
        videoTrackIndex = -1;
        audioTrackIndex = -1;
        audioOutputFormat = null;
        audioDiscarded = false;
        audioEosQueued = false;
        totalAudioSamples = 0;
        audioPtsOffsetUs = 0;
        pendingVideoData.clear();
        pendingVideoInfos.clear();
        pendingAudioData.clear();
        pendingAudioInfos.clear();
    }

    private void failLocked(Exception e) {
        LimeLog.warning("StreamRecorder: recording failed: " + e);
        recording = false;
        resetOutputLocked();
        toast(context.getString(R.string.record_failed, e.getMessage()));
    }

    private void toast(final String message) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private static byte[] normalizeAnnexB(byte[] data, int length) {
        int extra = countThreeByteStartCodes(data, 0, length);
        byte[] result = new byte[length + extra];
        putNormalizedAnnexB(ByteBuffer.wrap(result), data, 0, length);
        return result;
    }

    private static int countThreeByteStartCodes(byte[] data, int offset, int length) {
        int end = offset + length;
        int extra = 0;
        int i = offset;
        while (i + 2 < end) {
            if (data[i] == 0 && data[i + 1] == 0) {
                if (i + 3 < end && data[i + 2] == 0 && data[i + 3] == 1) {
                    i += 4;
                    continue;
                }
                if (data[i + 2] == 1) {
                    extra++;
                    i += 3;
                    continue;
                }
            }
            i++;
        }
        return extra;
    }

    private static void putNormalizedAnnexB(ByteBuffer dest, byte[] data, int offset, int length) {
        int end = offset + length;
        int chunkStart = offset;
        int i = offset;
        while (i + 2 < end) {
            if (data[i] == 0 && data[i + 1] == 0) {
                if (i + 3 < end && data[i + 2] == 0 && data[i + 3] == 1) {
                    if (i > chunkStart) {
                        dest.put(data, chunkStart, i - chunkStart);
                    }
                    dest.put(FOUR_BYTE_START_CODE, 0, 4);
                    i += 4;
                    chunkStart = i;
                    continue;
                }
                if (data[i + 2] == 1) {
                    if (i > chunkStart) {
                        dest.put(data, chunkStart, i - chunkStart);
                    }
                    dest.put(FOUR_BYTE_START_CODE, 0, 4);
                    i += 3;
                    chunkStart = i;
                    continue;
                }
            }
            i++;
        }
        if (chunkStart < end) {
            dest.put(data, chunkStart, end - chunkStart);
        }
    }

    private static ByteBuffer wrapConcat(ArrayList<byte[]> buffers) {
        int total = 0;
        for (byte[] buffer : buffers) {
            total += buffer.length;
        }
        byte[] result = new byte[total];
        int offset = 0;
        for (byte[] buffer : buffers) {
            System.arraycopy(buffer, 0, result, offset, buffer.length);
            offset += buffer.length;
        }
        return ByteBuffer.wrap(result);
    }
}
