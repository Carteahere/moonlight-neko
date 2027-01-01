package com.limelight.binding.input.advance_setting.element;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import com.limelight.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OperationRecorder {

    private static final int MAX_RECORDED_EVENTS = 20000;
    private static final long TOUCH_VIEW_ID = -1L;

    private static class RecordedEvent {
        final long elementId;
        final int action;
        final float x;
        final float y;
        final long timeMs;

        RecordedEvent(long elementId, int action, float x, float y, long timeMs) {
            this.elementId = elementId;
            this.action = action;
            this.x = x;
            this.y = y;
            this.timeMs = timeMs;
        }
    }

    private final ElementController elementController;
    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Object scheduleToken = new Object();
    private final List<RecordedEvent> events = new ArrayList<>();
    private final Set<Element> activeElements = new HashSet<>();

    private boolean recording;
    private boolean playing;
    private long recordStartTime;
    private int playGeneration;
    private boolean dispatchingPlaybackEvent;
    private boolean touchViewDown;
    private float lastTouchX;
    private float lastTouchY;

    public OperationRecorder(ElementController elementController, Context context) {
        this.elementController = elementController;
        this.context = context;
    }

    public boolean isRecording() {
        return recording;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void recordTouchEvent(Element element, MotionEvent event) {
        if (!recording || dispatchingPlaybackEvent) {
            return;
        }
        if (element instanceof OperationRecordButton) {
            return;
        }
        if (elementController.getMode() != ElementController.Mode.Normal) {
            return;
        }
        if (events.size() >= MAX_RECORDED_EVENTS) {
            return;
        }
        int action = event.getActionMasked();
        if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_MOVE
                && action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL) {
            return;
        }
        long timeMs = event.getEventTime() - recordStartTime;
        if (timeMs < 0) {
            timeMs = 0;
        }
        events.add(new RecordedEvent(element.elementId, action,
                event.getX(), event.getY(), timeMs));
    }

    public void recordViewTouchEvent(MotionEvent event) {
        if (!recording || dispatchingPlaybackEvent) {
            return;
        }
        if (elementController.getMode() != ElementController.Mode.Normal) {
            return;
        }
        if (events.size() >= MAX_RECORDED_EVENTS) {
            return;
        }
        if (event.getPointerCount() != 1 || event.getActionIndex() != 0) {
            return;
        }
        int action = event.getActionMasked();
        if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_MOVE
                && action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL) {
            return;
        }
        long timeMs = event.getEventTime() - recordStartTime;
        if (timeMs < 0) {
            timeMs = 0;
        }
        events.add(new RecordedEvent(TOUCH_VIEW_ID, action,
                event.getX(), event.getY(), timeMs));
    }

    public void toggleRecording() {
        if (recording) {
            stopRecording();
        } else {
            startRecording();
        }
    }

    public void startRecording() {
        stopPlaybackInternal(false);
        events.clear();
        activeElements.clear();
        recording = true;
        recordStartTime = SystemClock.uptimeMillis();
        notifyButtons();
        elementController.showToast(context.getString(R.string.operation_record_started));
    }

    public void stopRecording() {
        if (!recording) {
            return;
        }
        recording = false;
        notifyButtons();
        elementController.showToast(context.getString(R.string.operation_record_stopped));
    }

    public void togglePlayback(long loopIntervalMs) {
        if (playing) {
            stopPlaybackInternal(true);
            return;
        }
        if (recording) {
            stopRecording();
        }
        if (events.isEmpty()) {
            elementController.showToast(context.getString(R.string.operation_none_recorded));
            return;
        }
        startPlayback(Math.max(0, loopIntervalMs));
    }

    private void startPlayback(long loopIntervalMs) {
        stopPlaybackInternal(false);
        playing = true;
        final int generation = ++playGeneration;
        notifyButtons();
        elementController.showToast(context.getString(R.string.operation_play_started));
        scheduleLoop(generation, loopIntervalMs);
    }

    private void scheduleLoop(final int generation, final long loopIntervalMs) {
        if (!playing || generation != playGeneration) {
            return;
        }
        releaseActiveElements();
        long loopStart = SystemClock.uptimeMillis();
        long lastEventTime = 0;
        for (final RecordedEvent event : events) {
            if (event.timeMs > lastEventTime) {
                lastEventTime = event.timeMs;
            }
            handler.postAtTime(new Runnable() {
                @Override
                public void run() {
                    if (!playing || generation != playGeneration) {
                        return;
                    }
                    dispatchRecordedEvent(event);
                }
            }, scheduleToken, loopStart + event.timeMs);
        }
        handler.postAtTime(new Runnable() {
            @Override
            public void run() {
                if (!playing || generation != playGeneration) {
                    return;
                }
                releaseActiveElements();
                scheduleLoop(generation, loopIntervalMs);
            }
        }, scheduleToken, loopStart + lastEventTime + loopIntervalMs + 1);
    }

    private void dispatchRecordedEvent(RecordedEvent event) {
        if (event.elementId == TOUCH_VIEW_ID) {
            View touchView = elementController.getControllerManager()
                    .getTouchController().getTouchView();
            if (touchView == null) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            MotionEvent synthetic = MotionEvent.obtain(now, now, event.action, event.x, event.y, 0);
            synthetic.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            dispatchingPlaybackEvent = true;
            try {
                touchView.dispatchTouchEvent(synthetic);
            } finally {
                dispatchingPlaybackEvent = false;
                synthetic.recycle();
            }
            lastTouchX = event.x;
            lastTouchY = event.y;
            if (event.action == MotionEvent.ACTION_DOWN) {
                touchViewDown = true;
            } else if (event.action == MotionEvent.ACTION_UP
                    || event.action == MotionEvent.ACTION_CANCEL) {
                touchViewDown = false;
            }
            return;
        }
        Element target = findElement(event.elementId);
        if (target == null || target.getParent() == null) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        MotionEvent synthetic = MotionEvent.obtain(now, now, event.action, event.x, event.y, 0);
        dispatchingPlaybackEvent = true;
        try {
            target.dispatchTouchEvent(synthetic);
        } finally {
            dispatchingPlaybackEvent = false;
            synthetic.recycle();
        }
        if (event.action == MotionEvent.ACTION_DOWN) {
            activeElements.add(target);
        } else if (event.action == MotionEvent.ACTION_UP
                || event.action == MotionEvent.ACTION_CANCEL) {
            activeElements.remove(target);
        }
    }

    private Element findElement(long elementId) {
        for (Element element : elementController.getElements()) {
            if (element.elementId != null && element.elementId.longValue() == elementId) {
                return element;
            }
        }
        return null;
    }

    private void releaseActiveElements() {
        if (touchViewDown) {
            touchViewDown = false;
            View touchView = elementController.getControllerManager()
                    .getTouchController().getTouchView();
            if (touchView != null) {
                long now = SystemClock.uptimeMillis();
                MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL,
                        lastTouchX, lastTouchY, 0);
                cancel.setSource(InputDevice.SOURCE_TOUCHSCREEN);
                dispatchingPlaybackEvent = true;
                try {
                    touchView.dispatchTouchEvent(cancel);
                } finally {
                    dispatchingPlaybackEvent = false;
                    cancel.recycle();
                }
            }
        }
        if (activeElements.isEmpty()) {
            return;
        }
        List<Element> elementsToCancel = new ArrayList<>(activeElements);
        activeElements.clear();
        long now = SystemClock.uptimeMillis();
        for (Element element : elementsToCancel) {
            if (element.getParent() == null) {
                continue;
            }
            MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0, 0, 0);
            dispatchingPlaybackEvent = true;
            try {
                element.dispatchTouchEvent(cancel);
            } finally {
                dispatchingPlaybackEvent = false;
                cancel.recycle();
            }
        }
    }

    private void stopPlaybackInternal(boolean showToast) {
        if (!playing) {
            return;
        }
        playing = false;
        playGeneration++;
        handler.removeCallbacksAndMessages(scheduleToken);
        releaseActiveElements();
        notifyButtons();
        if (showToast) {
            elementController.showToast(context.getString(R.string.operation_play_stopped));
        }
    }

    public void stopAll() {
        boolean wasRecording = recording;
        boolean wasPlaying = playing;
        recording = false;
        playing = false;
        playGeneration++;
        handler.removeCallbacksAndMessages(scheduleToken);
        releaseActiveElements();
        if (wasRecording || wasPlaying) {
            notifyButtons();
        }
    }

    private void notifyButtons() {
        for (Element element : elementController.getElements()) {
            if (element instanceof OperationRecordButton) {
                ((OperationRecordButton) element).onRecorderStateChanged();
            }
        }
        elementController.onOperationRecorderStateChanged();
    }
}
