package com.limelight.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.View;

/**
 * A locally drawn "comet" mouse cursor rendered above the video surface.
 *
 * The cursor stores a virtual position in STREAMVIEW pixel coordinates — the
 * exact same space passed to MoonBridge's absolute mouse-position packets.
 * In trackpad mode we switch the host feed to absolute-position packets, so
 * the host cursor and this comet share ONE virtual position and stay aligned.
 * Drawing maps through the StreamView rectangle, which handles letterboxing.
 */
public class LocalCursorView extends View implements Runnable {

    private static final int CORE_COLOR = 0xFF7DD3FC;
    private static final int CORE_INNER = 0xFFE0F2FE;
    private static final int TAIL_COLOR = 0xFF38BDF8;

    private static final float CORE_RADIUS = 7f;
    private static final int TAIL_COUNT = 5;
    private static final long IDLE_STOP_MS = 700;

    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Handler handler = new Handler();
    private final float[] trailX = new float[TAIL_COUNT];
    private final float[] trailY = new float[TAIL_COUNT];

    private View streamView;

    // Virtual position in streamView-local pixels. -1 means "not set yet".
    private float virtualX = -1f;
    private float virtualY = -1f;

    private boolean cursorEnabled = false;
    private boolean animating = false;
    private boolean positioned = false;

    public LocalCursorView(Context context) {
        super(context);
        init();
    }

    public LocalCursorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LocalCursorView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        corePaint.setColor(CORE_COLOR);
        innerPaint.setColor(CORE_INNER);
        tailPaint.setColor(TAIL_COLOR);
    }

    public void setStreamView(View streamView) {
        this.streamView = streamView;
    }

    private void ensurePositioned() {
        if (positioned) {
            return;
        }
        int cx = streamView != null ? streamView.getWidth() / 2 : 0;
        int cy = streamView != null ? streamView.getHeight() / 2 : 0;
        virtualX = cx;
        virtualY = cy;
        for (int i = 0; i < TAIL_COUNT; i++) {
            trailX[i] = cx;
            trailY[i] = cy;
        }
        positioned = true;
    }

    /** Deliberately not overriding View.setEnabled() — see prior crash cause. */
    public void setCursorEnabled(boolean enabled) {
        this.cursorEnabled = enabled;
        if (enabled) {
            setVisibility(VISIBLE);
            invalidate();
        } else {
            stopAnimation();
            positioned = false;
            setVisibility(GONE);
        }
    }

    public boolean isCursorEnabled() {
        return cursorEnabled;
    }

    public float getVirtualX() {
        if (virtualX < 0) {
            ensurePositioned();
        }
        return virtualX;
    }

    public float getVirtualY() {
        if (virtualY < 0) {
            ensurePositioned();
        }
        return virtualY;
    }

    /** Mirror a relative move with the same clamping MoonBridge applies. */
    public void moveByRelative(float dx, float dy) {
        if (!cursorEnabled) {
            return;
        }
        ensurePositioned();
        int w = streamView != null ? streamView.getWidth() : 0;

        int h = streamView != null ? streamView.getHeight() : 0;
        virtualX = Math.max(0, Math.min(Math.max(w - 1, 0), virtualX + dx));
        virtualY = Math.max(0, Math.min(Math.max(h - 1, 0), virtualY + dy));
        kickAnimation();
    }

    /** Mirror an absolute position (single-touch mode). */
    public void moveToAbsolute(float x, float y) {
        if (!cursorEnabled) {
            return;
        }
        // First absolute sample after enabling: collapse the tail onto it so
        // the comet doesn't streak from the stale centre position.
        if (!positioned) {
            virtualX = x;
            virtualY = y;
            for (int i = 0; i < TAIL_COUNT; i++) {
                trailX[i] = x;
                trailY[i] = y;
            }
            positioned = true;
        } else {
            virtualX = x;
            virtualY = y;
        }
        kickAnimation();
    }

    private void kickAnimation() {
        if (!animating) {
            animating = true;
            handler.removeCallbacks(this);
            handler.post(this);
        }
        handler.removeCallbacks(idleStop);
        handler.postDelayed(idleStop, IDLE_STOP_MS);
    }

    private final Runnable idleStop = new Runnable() {
        @Override
        public void run() {
            stopAnimation();
        }
    };

    private void stopAnimation() {
        animating = false;
        handler.removeCallbacks(this);
        handler.removeCallbacks(idleStop);
        invalidate();
    }

    @Override
    public void run() {
        for (int i = TAIL_COUNT - 1; i > 0; i--) {
            trailX[i] = trailX[i - 1];
            trailY[i] = trailY[i - 1];
        }
        trailX[0] = virtualX;
        trailY[0] = virtualY;
        invalidate();
        if (animating) {
            handler.postDelayed(this, 32);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cursorEnabled || virtualX < 0 || virtualY < 0 || streamView == null) {
            return;
        }

        float ox = streamView.getLeft();
        float oy = streamView.getTop();

        // Fading comet tail: oldest and smallest first.
        for (int i = TAIL_COUNT - 1; i >= 0; i--) {
            float alpha = (TAIL_COUNT - i) / (float) (TAIL_COUNT + 1);
            float radius = CORE_RADIUS * (0.35f + 0.65f * alpha);
            tailPaint.setAlpha((int) (120 * alpha));
            canvas.drawCircle(ox + trailX[i], oy + trailY[i], radius, tailPaint);
        }

        // Bright core with a small white centre — always drawn.
        canvas.drawCircle(ox + virtualX, oy + virtualY, CORE_RADIUS, corePaint);
        canvas.drawCircle(ox + virtualX, oy + virtualY, CORE_RADIUS * 0.35f, innerPaint);
    }
}
