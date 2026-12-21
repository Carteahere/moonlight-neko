package com.limelight.binding.audio;

import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.audiofx.AudioEffect;
import android.os.Build;

import com.limelight.LimeLog;
import com.limelight.binding.video.StreamRecorder;
import com.limelight.nvstream.av.audio.AudioRenderer;
import com.limelight.nvstream.jni.MoonBridge;
import com.limelight.preferences.PreferenceConfiguration;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AndroidAudioRenderer implements AudioRenderer {

    private static final float SHORT_TO_FLOAT = 1.0f / 32767.0f;

    private static final class AudioSlice {
        final short[] data;
        final int offset;
        final int length;

        AudioSlice(short[] data, int offset, int length) {
            this.data = data;
            this.offset = offset;
            this.length = length;
        }
    }

    private final Context context;
    private final boolean enableAudioFx;
    private final boolean floatAudio;
    private final StreamRecorder streamRecorder;

    private AudioTrack track;
    private int channelCount;
    private int sampleRate;
    private float[] floatBuffer;

    private final Object audioBufferLock = new Object();
    private final ArrayDeque<short[]> pendingAudioChunks = new ArrayDeque<short[]>();
    private int pendingAudioOffset;
    private long pendingAudioSamples;
    private long targetBufferedSamples;
    private volatile int audioDelayMs = PreferenceConfiguration.DEFAULT_AUDIO_DELAY;

    public AndroidAudioRenderer(Context context, boolean enableAudioFx) {
        this(context, enableAudioFx, null);
    }

    public AndroidAudioRenderer(Context context, boolean enableAudioFx, StreamRecorder streamRecorder) {
        this(context, enableAudioFx, false, streamRecorder);
    }

    public AndroidAudioRenderer(Context context, boolean enableAudioFx, boolean floatAudio, StreamRecorder streamRecorder) {
        this.context = context;
        this.enableAudioFx = enableAudioFx;
        this.floatAudio = floatAudio;
        this.streamRecorder = streamRecorder;
    }

    public void setAudioDelayMs(int delayMs) {
        delayMs = PreferenceConfiguration.clampAudioDelay(delayMs);
        synchronized (audioBufferLock) {
            audioDelayMs = delayMs;
            long newTargetSamples = computeTargetBufferedSamplesLocked(delayMs);
            if (newTargetSamples < targetBufferedSamples && pendingAudioSamples > newTargetSamples) {
                discardAudioSamplesLocked(pendingAudioSamples - newTargetSamples);
            }
            targetBufferedSamples = newTargetSamples;
        }
    }

    public int getAudioDelayMs() {
        return audioDelayMs;
    }

    private long computeTargetBufferedSamplesLocked(int delayMs) {
        if (delayMs <= 0 || sampleRate <= 0 || channelCount <= 0) {
            return 0;
        }
        return (long) sampleRate * channelCount * delayMs / 1000L;
    }

    private void clearAudioBufferLocked() {
        pendingAudioChunks.clear();
        pendingAudioOffset = 0;
        pendingAudioSamples = 0;
    }

    private List<AudioSlice> takeAudioSamplesLocked(long sampleCount) {
        List<AudioSlice> slices = new ArrayList<AudioSlice>();
        while (sampleCount > 0 && !pendingAudioChunks.isEmpty()) {
            short[] head = pendingAudioChunks.peekFirst();
            int available = head.length - pendingAudioOffset;
            int count = (int) Math.min(sampleCount, available);
            slices.add(new AudioSlice(head, pendingAudioOffset, count));
            pendingAudioOffset += count;
            pendingAudioSamples -= count;
            sampleCount -= count;
            if (pendingAudioOffset >= head.length) {
                pendingAudioChunks.removeFirst();
                pendingAudioOffset = 0;
            }
        }
        return slices;
    }

    private void discardAudioSamplesLocked(long sampleCount) {
        while (sampleCount > 0 && !pendingAudioChunks.isEmpty()) {
            short[] head = pendingAudioChunks.peekFirst();
            int available = head.length - pendingAudioOffset;
            int count = (int) Math.min(sampleCount, available);
            pendingAudioOffset += count;
            pendingAudioSamples -= count;
            sampleCount -= count;
            if (pendingAudioOffset >= head.length) {
                pendingAudioChunks.removeFirst();
                pendingAudioOffset = 0;
            }
        }
    }

    private void writeAudioSamples(short[] audioData, int offset, int sampleCount) {
        if (floatAudio && deviceSupportsFloatEncoding() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (floatBuffer == null || floatBuffer.length != sampleCount) {
                floatBuffer = new float[sampleCount];
            }
            for (int i = 0; i < sampleCount; i++) {
                floatBuffer[i] = audioData[offset + i] * SHORT_TO_FLOAT;
            }
            track.write(floatBuffer, 0, sampleCount, AudioTrack.WRITE_BLOCKING);
        }
        else {
            track.write(audioData, offset, sampleCount);
        }
    }

    private static boolean deviceSupportsFloatEncoding() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP;
    }

    private AudioTrack createAudioTrack(int channelConfig, int sampleRate, int bufferSize, boolean lowLatency) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            return new AudioTrack(AudioManager.STREAM_MUSIC,
                    sampleRate,
                    channelConfig,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                    AudioTrack.MODE_STREAM);
        }
        else {
            int encoding = floatAudio && deviceSupportsFloatEncoding() ?
                    AudioFormat.ENCODING_PCM_FLOAT : AudioFormat.ENCODING_PCM_16BIT;
            AudioAttributes.Builder attributesBuilder = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME);
            AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(encoding)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelConfig)
                    .build();

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                if (lowLatency) {
                    attributesBuilder.setFlags(AudioAttributes.FLAG_LOW_LATENCY);
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AudioTrack.Builder trackBuilder = new AudioTrack.Builder()
                        .setAudioFormat(format)
                        .setAudioAttributes(attributesBuilder.build())
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .setBufferSizeInBytes(bufferSize);

                if (lowLatency) {
                    trackBuilder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY);
                }

                return trackBuilder.build();
            }
            else {
                return new AudioTrack(attributesBuilder.build(),
                        format,
                        bufferSize,
                        AudioTrack.MODE_STREAM,
                        AudioManager.AUDIO_SESSION_ID_GENERATE);
            }
        }
    }

    @Override
    public int setup(MoonBridge.AudioConfiguration audioConfiguration, int sampleRate, int samplesPerFrame) {
        int channelConfig;
        int bytesPerFrame;

        this.channelCount = audioConfiguration.channelCount;
        this.sampleRate = sampleRate;
        synchronized (audioBufferLock) {
            clearAudioBufferLocked();
            targetBufferedSamples = computeTargetBufferedSamplesLocked(audioDelayMs);
        }
        if (streamRecorder != null) {
            streamRecorder.onAudioSetup(audioConfiguration.channelCount, sampleRate);
        }

        switch (audioConfiguration.channelCount)
        {
            case 2:
                channelConfig = AudioFormat.CHANNEL_OUT_STEREO;
                break;
            case 4:
                channelConfig = AudioFormat.CHANNEL_OUT_QUAD;
                break;
            case 6:
                channelConfig = AudioFormat.CHANNEL_OUT_5POINT1;
                break;
            case 8:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    channelConfig = 0x000018fc;
                }
                else {
                    channelConfig = AudioFormat.CHANNEL_OUT_7POINT1;
                }
                break;
            default:
                LimeLog.severe("Decoder returned unhandled channel count");
                return -1;
        }

        LimeLog.info("Audio channel config: "+String.format("0x%X", channelConfig));

        bytesPerFrame = audioConfiguration.channelCount * samplesPerFrame * 2;


        for (int i = 0; i < 4; i++) {
            boolean lowLatency;
            int bufferSize;


            switch (i) {
                case 0:
                case 1:
                    lowLatency = true;
                    break;
                case 2:
                case 3:
                    lowLatency = false;
                    break;
                default:
                    throw new IllegalStateException();
            }

            switch (i) {
                case 0:
                case 2:
                    bufferSize = bytesPerFrame * 2;
                    break;

                case 1:
                case 3:
                    bufferSize = Math.max(AudioTrack.getMinBufferSize(sampleRate,
                            channelConfig,
                            AudioFormat.ENCODING_PCM_16BIT),
                            bytesPerFrame * 2);

                    bufferSize = (((bufferSize + (bytesPerFrame - 1)) / bytesPerFrame) * bytesPerFrame);
                    break;
                default:
                    throw new IllegalStateException();
            }

            if (AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC) != sampleRate && lowLatency) {
                continue;
            }

            if (enableAudioFx && lowLatency) {
                continue;
            }

            try {
                track = createAudioTrack(channelConfig, sampleRate, bufferSize, lowLatency);
                track.play();

                LimeLog.info("Audio track configuration: "+bufferSize+" "+lowLatency
                        +" "+(floatAudio && deviceSupportsFloatEncoding() ? "float" : "16bit"));
                break;
            } catch (Exception e) {
                e.printStackTrace();
                try {
                    if (track != null) {
                        track.release();
                        track = null;
                    }
                } catch (Exception ignored) {}
            }
        }

        if (track == null) {
            return -2;
        }

        return 0;
    }

    @Override
    public void playDecodedAudio(short[] audioData) {
        if (streamRecorder != null) {
            streamRecorder.onAudioData(audioData);
        }
        if (MoonBridge.getPendingAudioDuration() < 40) {
            short[] directAudio = null;
            List<AudioSlice> slicesToWrite = null;
            synchronized (audioBufferLock) {
                if (audioDelayMs <= 0 && pendingAudioSamples == 0) {
                    directAudio = audioData;
                }
                else {
                    short[] buffered = Arrays.copyOf(audioData, audioData.length);
                    pendingAudioChunks.addLast(buffered);
                    pendingAudioSamples += buffered.length;
                    long excessSamples = pendingAudioSamples - targetBufferedSamples;
                    if (excessSamples > 0) {
                        slicesToWrite = takeAudioSamplesLocked(excessSamples);
                    }
                }
            }

            if (directAudio != null) {
                writeAudioSamples(directAudio, 0, directAudio.length);
            }
            else if (slicesToWrite != null) {
                for (AudioSlice slice : slicesToWrite) {
                    writeAudioSamples(slice.data, slice.offset, slice.length);
                }
            }
        }
        else {
            LimeLog.info("Too much pending audio data: " + MoonBridge.getPendingAudioDuration() +" ms");
        }
    }

    @Override
    public void start() {
        if (enableAudioFx) {
            Intent i = new Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION);
            i.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, track.getAudioSessionId());
            i.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.getPackageName());
            i.putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_GAME);
            context.sendBroadcast(i);
        }
    }

    @Override
    public void stop() {
        if (enableAudioFx) {
            Intent i = new Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION);
            i.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, track.getAudioSessionId());
            i.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.getPackageName());
            context.sendBroadcast(i);
        }
    }

    @Override
    public void cleanup() {
        synchronized (audioBufferLock) {
            clearAudioBufferLocked();
        }

        track.pause();
        track.flush();

        track.release();
    }
}
