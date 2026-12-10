package com.limelight;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
public class JoystickIndicatorView extends View {
    private static final int COLOR_AXES = Color.argb(70, 148, 163, 184);
    private static final int COLOR_INDICATOR = Color.rgb(96, 165, 250);
    private final Paint axesPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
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
        pointPaint.setStyle(Paint.Style.STROKE);
        pointPaint.setColor(COLOR_INDICATOR);
        pointPaint.setStrokeWidth(2f);
    }
    public void setAxes(float x, float y) {
        this.axisX = Math.max(-1f, Math.min(1f, x));
        this.axisY = Math.max(-1f, Math.min(1f, y));
        postInvalidateOnAnimation();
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
        float px = cx + axisX * radius * 0.82f;
        float py = cy + axisY * radius * 0.82f;
        canvas.drawLine(cx, cy, px, py, pointPaint);
        canvas.drawCircle(px, py, 6f, pointPaint);
    }
}
