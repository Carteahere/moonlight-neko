package com.limelight;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.util.AttributeSet;
import android.view.View;
public class JoystickIndicatorView extends View {
    private static final int COLOR_AXES = Color.argb(70, 148, 163, 184);
    private static final int COLOR_INDICATOR = Color.rgb(96, 165, 250);
    private static final int COLOR_RANGE = Color.argb(120, 96, 165, 250);
    private static final int COLOR_RANGE_FILL = Color.argb(72, 96, 165, 250);
    private static final float RANGE_MIN_STEP = 0.015f;
    private static final int MAX_RANGE_POINTS = 4096;
    private final Paint axesPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rangePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rangeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path rangePath = new Path();
    private float[] rangeX = new float[256];
    private float[] rangeY = new float[256];
    private int rangeCount;
    private float axisX;
    private float axisY;
    public JoystickIndicatorView(Context context) {
        super(context);
        init();
    }
    public JoystickIndicatorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    public JoystickIndicatorView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }
    private void init() {
        axesPaint.setStyle(Paint.Style.STROKE);
        axesPaint.setColor(COLOR_AXES);
        axesPaint.setStrokeWidth(2f);
        rangePaint.setStyle(Paint.Style.STROKE);
        rangePaint.setColor(COLOR_RANGE);
        rangePaint.setStrokeWidth(2.5f);
        rangePaint.setStrokeCap(Paint.Cap.ROUND);
        rangePaint.setStrokeJoin(Paint.Join.ROUND);
        rangeFillPaint.setStyle(Paint.Style.FILL);
        rangeFillPaint.setColor(COLOR_RANGE_FILL);
        rangeFillPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
        pointPaint.setStyle(Paint.Style.STROKE);
        pointPaint.setColor(COLOR_INDICATOR);
        pointPaint.setStrokeWidth(2f);
    }
    public void setAxes(float x, float y) {
        this.axisX = clamp(x);
        this.axisY = clamp(y);
        recordRangePoint(this.axisX, this.axisY);
        postInvalidateOnAnimation();
    }
    public void reset() {
        axisX = 0f;
        axisY = 0f;
        clearRange();
    }
    public void clearRange() {
        rangeCount = 0;
        postInvalidateOnAnimation();
    }
    private static float clamp(float value) {
        return Math.max(-1f, Math.min(1f, value));
    }
    private void recordRangePoint(float x, float y) {
        if (rangeCount > 0) {
            float dx = x - rangeX[rangeCount - 1];
            float dy = y - rangeY[rangeCount - 1];
            if (dx * dx + dy * dy < RANGE_MIN_STEP * RANGE_MIN_STEP) {
                return;
            }
        }
        if (rangeCount >= MAX_RANGE_POINTS) {
            return;
        }
        if (rangeCount == rangeX.length) {
            int newSize = Math.min(MAX_RANGE_POINTS, rangeX.length * 2);
            float[] newRangeX = new float[newSize];
            float[] newRangeY = new float[newSize];
            System.arraycopy(rangeX, 0, newRangeX, 0, rangeCount);
            System.arraycopy(rangeY, 0, newRangeY, 0, rangeCount);
            rangeX = newRangeX;
            rangeY = newRangeY;
        }
        rangeX[rangeCount] = x;
        rangeY[rangeCount] = y;
        rangeCount++;
    }
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - 4f;
        if (radius <= 0f) {
            return;
        }
        canvas.drawCircle(cx, cy, radius, axesPaint);
        float arm = radius * 0.96f;
        canvas.drawLine(cx, cy - arm, cx, cy + arm, axesPaint);
        canvas.drawLine(cx - arm, cy, cx + arm, cy, axesPaint);
        float rangeScale = radius * 0.82f;
        drawRange(canvas, cx, cy, rangeScale);
        float px = cx + axisX * rangeScale;
        float py = cy + axisY * rangeScale;
        canvas.drawLine(cx, cy, px, py, pointPaint);
        canvas.drawCircle(px, py, 6f, pointPaint);
    }
    private void drawRange(Canvas canvas, float cx, float cy, float rangeScale) {
        if (rangeCount <= 0) {
            return;
        }
        if (rangeCount == 1) {
            canvas.drawCircle(cx + rangeX[0] * rangeScale,
                    cy + rangeY[0] * rangeScale, 2.5f, rangePaint);
            return;
        }
        int layer = canvas.saveLayer(0f, 0f, getWidth(), getHeight(), null);
        for (int i = 1; i < rangeCount; i++) {
            rangePath.reset();
            rangePath.moveTo(cx, cy);
            rangePath.lineTo(cx + rangeX[i - 1] * rangeScale,
                    cy + rangeY[i - 1] * rangeScale);
            rangePath.lineTo(cx + rangeX[i] * rangeScale,
                    cy + rangeY[i] * rangeScale);
            rangePath.close();
            canvas.drawPath(rangePath, rangeFillPaint);
        }
        canvas.restoreToCount(layer);
        rangePath.reset();
        rangePath.moveTo(cx + rangeX[0] * rangeScale, cy + rangeY[0] * rangeScale);
        for (int i = 1; i < rangeCount; i++) {
            rangePath.lineTo(cx + rangeX[i] * rangeScale, cy + rangeY[i] * rangeScale);
        }
        canvas.drawPath(rangePath, rangePaint);
    }
}
