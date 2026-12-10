package com.limelight;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
public class GamepadDiagramView extends View {
    private static final float DESIGN_WIDTH = 441f;
    private static final float DESIGN_HEIGHT = 403f;
    private static final int COLOR_ART = Color.rgb(198, 217, 236);
    private static final int COLOR_GRIP_LINE = 0x4DC6D9EC;
    private static final float STROKE_WIDTH = 3f;
    private static final int BTN_A = 0;
    private static final int BTN_B = 1;
    private static final int BTN_X = 2;
    private static final int BTN_Y = 3;
    private static final int BTN_LB = 4;
    private static final int BTN_RB = 5;
    private static final int BTN_LT = 6;
    private static final int BTN_RT = 7;
    private static final int BTN_BACK = 8;
    private static final int BTN_START = 9;
    private static final int BTN_LS = 10;
    private static final int BTN_RS = 11;
    private static final int BTN_DUP = 12;
    private static final int BTN_DDOWN = 13;
    private static final int BTN_DLEFT = 14;
    private static final int BTN_DRIGHT = 15;
    private static final int BTN_GUIDE = 16;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Matrix matrix = new Matrix();
    private final Path bodyPath = svgPath(
            "M220.5 92.0001C200.5 92.0001 154 92.0001 128 92.0001"
                    + "C95.5 92.0001 66.5 109.5 55 137.5"
                    + "C43.5 165.5 4 271.1 4 317.5"
                    + "C4 363.9 17.5 378.5 49.5 378.5"
                    + "C81.5 378.5 105 294.5 150 294.5"
                    + "C195 294.5 220.5 294.5 220.5 294.5"
                    + "C220.5 294.5 245.5 294.5 290.5 294.5"
                    + "C335.5 294.5 359 378.5 391 378.5"
                    + "C423 378.5 436.5 363.9 436.5 317.5"
                    + "C436.5 271.1 397 165.5 385.5 137.5"
                    + "C374 109.5 345 92.0001 312.5 92.0001"
                    + "C286.5 92.0001 240 92.0001 220.5 92.0001Z");
    private static final String DUP =
            "M177.669 222.335C180.793 219.21 180.816 213.997 176.868 212.014"
                    + "C176.327 211.743 175.776 211.491 175.215 211.258"
                    + "C172.182 210.002 168.931 209.355 165.648 209.355"
                    + "C162.365 209.355 159.114 210.002 156.081 211.258"
                    + "C155.521 211.491 154.969 211.743 154.429 212.014"
                    + "C150.48 213.997 150.503 219.21 153.627 222.335"
                    + "L159.991 228.698C163.116 231.823 168.181 231.823 171.305 228.698"
                    + "L177.669 222.335Z";
    private static final String DRIGHT =
            "M181.447 249.669C184.571 252.793 189.785 252.816 191.768 248.868"
                    + "C192.039 248.327 192.291 247.776 192.523 247.215"
                    + "C193.78 244.182 194.426 240.931 194.426 237.648"
                    + "C194.426 234.365 193.78 231.114 192.523 228.081"
                    + "C192.291 227.521 192.039 226.969 191.768 226.429"
                    + "C189.785 222.48 184.571 222.503 181.447 225.627"
                    + "L175.083 231.991C171.959 235.116 171.959 240.181 175.083 243.305"
                    + "L181.447 249.669Z";
    private static final String DDOWN =
            "M154.113 253.447C150.989 256.571 150.966 261.785 154.914 263.767"
                    + "C155.455 264.039 156.006 264.291 156.566 264.523"
                    + "C159.6 265.78 162.85 266.426 166.134 266.426"
                    + "C169.417 266.426 172.667 265.78 175.701 264.523"
                    + "C176.261 264.291 176.812 264.039 177.353 263.767"
                    + "C181.301 261.785 181.279 256.571 178.154 253.447"
                    + "L171.79 247.083C168.666 243.959 163.601 243.959 160.477 247.083"
                    + "L154.113 253.447Z";
    private static final String DLEFT =
            "M150.335 226.113C147.21 222.989 141.997 222.966 140.014 226.914"
                    + "C139.743 227.455 139.491 228.006 139.258 228.566"
                    + "C138.002 231.6 137.355 234.85 137.355 238.134"
                    + "C137.355 241.417 138.002 244.667 139.258 247.701"
                    + "C139.491 248.261 139.743 248.812 140.014 249.353"
                    + "C141.997 253.301 147.21 253.279 150.335 250.154"
                    + "L156.698 243.79C159.823 240.666 159.823 235.601 156.698 232.477"
                    + "L150.335 226.113Z";
    private static final String FACE_TOP =
            "M340.669 144.335C343.793 141.21 343.816 135.997 339.868 134.014"
                    + "C339.327 133.743 338.776 133.491 338.215 133.258"
                    + "C335.182 132.002 331.931 131.355 328.648 131.355"
                    + "C325.365 131.355 322.114 132.002 319.081 133.258"
                    + "C318.521 133.491 317.969 133.743 317.429 134.014"
                    + "C313.48 135.997 313.503 141.21 316.627 144.335"
                    + "L322.991 150.698C326.116 153.823 331.181 153.823 334.305 150.698"
                    + "L340.669 144.335Z";
    private static final String FACE_RIGHT =
            "M344.447 171.669C347.571 174.793 352.785 174.816 354.768 170.868"
                    + "C355.039 170.327 355.291 169.776 355.523 169.215"
                    + "C356.78 166.182 357.426 162.931 357.426 159.648"
                    + "C357.426 156.365 356.78 153.114 355.523 150.081"
                    + "C355.291 149.521 355.039 148.969 354.768 148.429"
                    + "C352.785 144.48 347.571 144.503 344.447 147.627"
                    + "L338.083 153.991C334.959 157.116 334.959 162.181 338.083 165.305"
                    + "L344.447 171.669Z";
    private static final String FACE_BOTTOM =
            "M317.113 175.447C313.989 178.571 313.966 183.785 317.914 185.767"
                    + "C318.455 186.039 319.006 186.291 319.566 186.523"
                    + "C322.6 187.78 325.85 188.426 329.134 188.426"
                    + "C332.417 188.426 335.667 187.78 338.701 186.523"
                    + "C339.261 186.291 339.812 186.039 340.353 185.767"
                    + "C344.301 183.785 344.279 178.571 341.154 175.447"
                    + "L334.79 169.083C331.666 165.959 326.601 165.959 323.477 169.083"
                    + "L317.113 175.447Z";
    private static final String FACE_LEFT =
            "M313.335 148.113C310.21 144.989 304.997 144.966 303.014 148.914"
                    + "C302.743 149.455 302.491 150.006 302.258 150.566"
                    + "C301.002 153.6 300.355 156.851 300.355 160.134"
                    + "C300.355 163.417 301.002 166.668 302.258 169.701"
                    + "C302.491 170.261 302.743 170.812 303.014 171.353"
                    + "C304.997 175.301 310.21 175.279 313.335 172.154"
                    + "L319.698 165.79C322.823 162.666 322.823 157.601 319.698 154.477"
                    + "L313.335 148.113Z";
    private static final String TRIGGER_L =
            "M152.5 37C152.5 41.1421 149.142 44.5 145 44.5"
                    + "H132C127.858 44.5 124.5 41.1421 124.5 37"
                    + "V16.5C124.5 8.76801 130.768 2.5 138.5 2.5"
                    + "C146.232 2.5 152.5 8.76801 152.5 16.5V37Z";
    private static final String TRIGGER_R =
            "M317.5 37C317.5 41.1421 314.142 44.5 310 44.5"
                    + "H297C292.858 44.5 289.5 41.1421 289.5 37"
                    + "V16.5C289.5 8.76801 295.768 2.5 303.5 2.5"
                    + "C311.232 2.5 317.5 8.76801 317.5 16.5V37Z";
    private final Path dpadUp = svgPath(DUP);
    private final Path dpadRight = svgPath(DRIGHT);
    private final Path dpadDown = svgPath(DDOWN);
    private final Path dpadLeft = svgPath(DLEFT);
    private final Path faceTop = svgPath(FACE_TOP);
    private final Path faceRight = svgPath(FACE_RIGHT);
    private final Path faceBottom = svgPath(FACE_BOTTOM);
    private final Path faceLeft = svgPath(FACE_LEFT);
    private final Path triggerLeft = svgPath(TRIGGER_L);
    private final Path triggerRight = svgPath(TRIGGER_R);
    private final Path scaledBody = new Path();
    private final Path scaledDpadUp = new Path();
    private final Path scaledDpadRight = new Path();
    private final Path scaledDpadDown = new Path();
    private final Path scaledDpadLeft = new Path();
    private final Path scaledFaceTop = new Path();
    private final Path scaledFaceRight = new Path();
    private final Path scaledFaceBottom = new Path();
    private final Path scaledFaceLeft = new Path();
    private final Path scaledTriggerLeft = new Path();
    private final Path scaledTriggerRight = new Path();
    private final float[] buttons = new float[17];
    private float leftX, leftY, rightX, rightY;
    private float hatX, hatY;
    private boolean playstation;
    private float scale = 1f;
    private float offX;
    private float offY;
    private float viewW;
    private float viewH;
    public GamepadDiagramView(Context context) {
        super(context);
    }
    public GamepadDiagramView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }
    public GamepadDiagramView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }
    public void setBrand(boolean playstation) {
        if (this.playstation == playstation) {
            return;
        }
        this.playstation = playstation;
        rebuildScaledPaths();
        postInvalidateOnAnimation();
    }
    public void setKey(int keyCode, boolean down) {
        int index = buttonIndex(keyCode);
        if (index >= 0) {
            buttons[index] = down ? 1f : 0f;
        }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_L2) {
            buttons[BTN_LT] = down ? 1f : 0f;
        } else if (keyCode == KeyEvent.KEYCODE_BUTTON_R2) {
            buttons[BTN_RT] = down ? 1f : 0f;
        }
        postInvalidateOnAnimation();
    }
    public void setMotion(float leftX, float leftY, float rightX, float rightY,
                          float leftTrigger, float rightTrigger,
                          float hatX, float hatY) {
        this.leftX = clamp(leftX);
        this.leftY = clamp(leftY);
        this.rightX = clamp(rightX);
        this.rightY = clamp(rightY);
        this.buttons[BTN_LT] = clamp(leftTrigger);
        this.buttons[BTN_RT] = clamp(rightTrigger);
        this.hatX = clamp(hatX);
        this.hatY = clamp(hatY);
        postInvalidateOnAnimation();
    }
    public void reset() {
        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = 0f;
        }
        leftX = leftY = rightX = rightY = 0f;
        hatX = hatY = 0f;
        postInvalidateOnAnimation();
    }
    private static float clamp(float value) {
        return Math.max(-1f, Math.min(1f, value));
    }
    private static int buttonIndex(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_BUTTON_A:
                return BTN_A;
            case KeyEvent.KEYCODE_BUTTON_B:
                return BTN_B;
            case KeyEvent.KEYCODE_BUTTON_X:
                return BTN_X;
            case KeyEvent.KEYCODE_BUTTON_Y:
                return BTN_Y;
            case KeyEvent.KEYCODE_BUTTON_L1:
                return BTN_LB;
            case KeyEvent.KEYCODE_BUTTON_R1:
                return BTN_RB;
            case KeyEvent.KEYCODE_BUTTON_SELECT:
            case KeyEvent.KEYCODE_BACK:
                return BTN_BACK;
            case KeyEvent.KEYCODE_BUTTON_START:
                return BTN_START;
            case KeyEvent.KEYCODE_BUTTON_MODE:
                return BTN_GUIDE;
            case KeyEvent.KEYCODE_BUTTON_THUMBL:
                return BTN_LS;
            case KeyEvent.KEYCODE_BUTTON_THUMBR:
                return BTN_RS;
            case KeyEvent.KEYCODE_DPAD_UP:
                return BTN_DUP;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return BTN_DDOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return BTN_DLEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return BTN_DRIGHT;
            default:
                return -1;
        }
    }
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewW = w;
        viewH = h;
        rebuildScaledPaths();
    }
    private void rebuildScaledPaths() {
        if (viewW <= 0 || viewH <= 0) {
            return;
        }
        float padding = 8f;
        float availW = Math.max(1f, viewW - padding * 2f);
        float availH = Math.max(1f, viewH - padding * 2f);
        scale = Math.min(availW / DESIGN_WIDTH, availH / DESIGN_HEIGHT);
        offX = (viewW - DESIGN_WIDTH * scale) / 2f;
        offY = (viewH - DESIGN_HEIGHT * scale) / 2f;
        matrix.reset();
        matrix.setScale(scale, scale);
        matrix.postTranslate(offX, offY);
        bodyPath.transform(matrix, scaledBody);
        matrix.reset();
        matrix.setScale(scale, scale);
        matrix.postTranslate(offX + (playstation ? -53f : 0f) * scale,
                offY + (playstation ? -78f : 0f) * scale);
        dpadUp.transform(matrix, scaledDpadUp);
        dpadRight.transform(matrix, scaledDpadRight);
        dpadDown.transform(matrix, scaledDpadDown);
        dpadLeft.transform(matrix, scaledDpadLeft);
        matrix.reset();
        matrix.setScale(scale, scale);
        matrix.postTranslate(offX, offY);
        faceTop.transform(matrix, scaledFaceTop);
        faceRight.transform(matrix, scaledFaceRight);
        faceBottom.transform(matrix, scaledFaceBottom);
        faceLeft.transform(matrix, scaledFaceLeft);
        triggerLeft.transform(matrix, scaledTriggerLeft);
        matrix.reset();
        matrix.setScale(-scale, scale);
        matrix.postTranslate(offX + DESIGN_WIDTH * scale, offY);
        triggerLeft.transform(matrix, scaledTriggerRight);
    }
    private float px(float x) {
        return offX + x * scale;
    }
    private float py(float y) {
        return offY + y * scale;
    }
    private float ps(float value) {
        return value * scale;
    }
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (scale <= 0f) {
            return;
        }
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setAlpha(0x4D);
        fillPaint.setColor(COLOR_ART);
        canvas.save();
        canvas.translate(0f, ps(20f));
        canvas.drawPath(scaledBody, fillPaint);
        canvas.restore();
        fillPaint.setAlpha(255);
        fillPaint.setColor(Color.WHITE);
        canvas.drawPath(scaledBody, fillPaint);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(COLOR_ART);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawPath(scaledBody, strokePaint);
        float lsBaseX = playstation ? 166f : 113f;
        float lsBaseY = playstation ? 238f : 160f;
        drawCircleOutline(canvas, 113f, 160f);
        drawCircleOutline(canvas, 278f, 238f);
        drawCircleOutline(canvas, 166f, 238f);
        drawCircleOutline(canvas, 329f, 160f);
        drawStick(canvas, lsBaseX, lsBaseY, leftX, leftY, buttons[BTN_LS]);
        drawStick(canvas, 278f, 238f, rightX, rightY, buttons[BTN_RS]);
        drawButtonPath(canvas, scaledDpadUp, value(BTN_DUP, BTN_DUP));
        drawButtonPath(canvas, scaledDpadRight, value(BTN_DRIGHT, BTN_DRIGHT));
        drawButtonPath(canvas, scaledDpadDown, value(BTN_DDOWN, BTN_DDOWN));
        drawButtonPath(canvas, scaledDpadLeft, value(BTN_DLEFT, BTN_DLEFT));
        drawFaceButton(canvas, 329f, 132f, "Y", buttons[BTN_Y]);
        drawFaceButton(canvas, 357f, 160f, "B", buttons[BTN_B]);
        drawFaceButton(canvas, 329f, 188f, "A", buttons[BTN_A]);
        drawFaceButton(canvas, 301f, 160f, "X", buttons[BTN_X]);
        drawPressedCircle(canvas, 185f, 162f, 10f, buttons[BTN_BACK]);
        drawPressedCircle(canvas, 259f, 162f, 10f, buttons[BTN_START]);
        drawGuideButton(canvas, 220.5f, 134f, 15f, buttons[BTN_GUIDE]);
        drawPressedRoundRect(canvas, 111.5f, 61.5f, 41f, 13f, buttons[BTN_LB]);
        drawPressedRoundRect(canvas, 288.5f, 61.5f, 41f, 13f, buttons[BTN_RB]);
        drawButtonPath(canvas, scaledTriggerLeft, buttons[BTN_LT]);
        drawButtonPath(canvas, scaledTriggerRight, buttons[BTN_RT]);
        drawTriggerBar(canvas, 92f, buttons[BTN_LT]);
        drawTriggerBar(canvas, 349f, buttons[BTN_RT]);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(COLOR_GRIP_LINE);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawLine(px(30f), py(210f), px(130f), py(300f), strokePaint);
        canvas.drawLine(px(411f), py(210f), px(311f), py(300f), strokePaint);
    }
    private float value(int button, int hatButton) {
        float v = buttons[button];
        switch (hatButton) {
            case BTN_DUP:
                v = Math.max(v, hatY < -0.5f ? 1f : 0f);
                break;
            case BTN_DDOWN:
                v = Math.max(v, hatY > 0.5f ? 1f : 0f);
                break;
            case BTN_DLEFT:
                v = Math.max(v, hatX < -0.5f ? 1f : 0f);
                break;
            case BTN_DRIGHT:
                v = Math.max(v, hatX > 0.5f ? 1f : 0f);
                break;
            default:
                break;
        }
        return v;
    }
    private void drawCircleOutline(Canvas canvas, float cx, float cy) {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(COLOR_ART);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawCircle(px(cx), py(cy), ps(37.5f), strokePaint);
    }
    private void drawStick(Canvas canvas, float baseX, float baseY,
                           float axisX, float axisY, float pressed) {
        float cx = px(baseX + axisX * 12f);
        float cy = py(baseY + axisY * 12f);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.WHITE);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawCircle(cx, cy, ps(28f), fillPaint);
        canvas.drawCircle(cx, cy, ps(28f), strokePaint);
        fillPaint.setColor(pressed > 0.5f ? Color.BLACK : Color.rgb(226, 232, 240));
        strokePaint.setColor(Color.BLACK);
        canvas.drawCircle(cx, cy, ps(20f), fillPaint);
        canvas.drawCircle(cx, cy, ps(20f), strokePaint);
    }
    private void drawButtonPath(Canvas canvas, Path path, float value) {
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(pressedColor(value));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawPath(path, fillPaint);
        canvas.drawPath(path, strokePaint);
    }
    private void drawPressedCircle(Canvas canvas, float cx, float cy,
                                   float radius, float value) {
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(pressedColor(value));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawCircle(px(cx), py(cy), ps(radius), fillPaint);
        canvas.drawCircle(px(cx), py(cy), ps(radius), strokePaint);
    }
    private void drawPressedRoundRect(Canvas canvas, float x, float y,
                                      float w, float h, float value) {
        rect.set(px(x), py(y), px(x + w), py(y + h));
        float radius = ps(h / 2f);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(pressedColor(value));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawRoundRect(rect, radius, radius, fillPaint);
        canvas.drawRoundRect(rect, radius, radius, strokePaint);
    }
    private void drawFaceButton(Canvas canvas, float cx, float cy,
                                String label, float value) {
        float radius = ps(15f);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(pressedColor(value));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        canvas.drawCircle(px(cx), py(cy), radius, fillPaint);
        canvas.drawCircle(px(cx), py(cy), radius, strokePaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(ps(15f));
        textPaint.setColor(value > 0.5f ? Color.WHITE : Color.BLACK);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        canvas.drawText(label, px(cx), py(cy) - (fm.ascent + fm.descent) / 2f, textPaint);
    }
    private void drawGuideButton(Canvas canvas, float cx, float cy,
                                 float radius, float value) {
        float r = ps(radius);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(pressedColor(value));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH * 0.7f));
        canvas.drawCircle(px(cx), py(cy), r, fillPaint);
        canvas.drawCircle(px(cx), py(cy), r, strokePaint);
        strokePaint.setColor(value > 0.5f ? Color.WHITE : Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH * 0.7f));
        float d = r * 0.42f;
        canvas.drawLine(px(cx) - d, py(cy) - d, px(cx) + d, py(cy) + d, strokePaint);
        canvas.drawLine(px(cx) + d, py(cy) - d, px(cx) - d, py(cy) + d, strokePaint);
    }
    private void drawTriggerBar(Canvas canvas, float centerX, float value) {
        float w = ps(9f);
        float h = ps(76f);
        float top = py(2f);
        float left = px(centerX) - w / 2f;
        float right = left + w;
        float bottom = top + h;
        float radius = ps(10f);
        float v = Math.max(0f, Math.min(1f, value));
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(pressedColor(0f));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(ps(STROKE_WIDTH));
        rect.set(left, top, right, bottom);
        canvas.drawRoundRect(rect, radius, radius, fillPaint);
        canvas.drawRoundRect(rect, radius, radius, strokePaint);
        if (v > 0.01f) {
            canvas.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);
            fillPaint.setColor(pressedColor(v));
            canvas.drawRect(left, bottom - h * v, right, bottom, fillPaint);
            canvas.restore();
        }
    }
    private static int pressedColor(float value) {
        int v = 255 - Math.round(255f * Math.max(0f, Math.min(1f, value)));
        return Color.rgb(v, v, v);
    }
    private static Path svgPath(String d) {
        return parseSvg(d);
    }
    private static Path parseSvg(String d) {
        Path path = new Path();
        java.util.List<Object> tokens = new java.util.ArrayList<>();
        int i = 0;
        while (i < d.length()) {
            char c = d.charAt(i);
            if (Character.isLetter(c)) {
                tokens.add(c);
                i++;
            } else if (c == ',' || c == ' ' || c == '\n' || c == '\t') {
                i++;
            } else {
                int start = i;
                if (c == '-' || c == '+') {
                    i++;
                }
                while (i < d.length() && (Character.isDigit(d.charAt(i)) || d.charAt(i) == '.')) {
                    i++;
                }
                tokens.add(Float.parseFloat(d.substring(start, i)));
            }
        }
        char cmd = 0;
        float curX = 0f;
        float curY = 0f;
        int idx = 0;
        while (idx < tokens.size()) {
            Object token = tokens.get(idx);
            if (token instanceof Character) {
                cmd = (Character) token;
                idx++;
                if (cmd == 'Z' || cmd == 'z') {
                    path.close();
                    continue;
                }
            }
            switch (cmd) {
                case 'M':
                    curX = num(tokens, idx++);
                    curY = num(tokens, idx++);
                    path.moveTo(curX, curY);
                    cmd = 'L';
                    break;
                case 'L':
                    curX = num(tokens, idx++);
                    curY = num(tokens, idx++);
                    path.lineTo(curX, curY);
                    break;
                case 'H':
                    curX = num(tokens, idx++);
                    path.lineTo(curX, curY);
                    break;
                case 'V':
                    curY = num(tokens, idx++);
                    path.lineTo(curX, curY);
                    break;
                case 'C':
                    float x1 = num(tokens, idx++);
                    float y1 = num(tokens, idx++);
                    float x2 = num(tokens, idx++);
                    float y2 = num(tokens, idx++);
                    curX = num(tokens, idx++);
                    curY = num(tokens, idx++);
                    path.cubicTo(x1, y1, x2, y2, curX, curY);
                    break;
                default:
                    idx++;
                    break;
            }
        }
        return path;
    }
    private static float num(java.util.List<Object> tokens, int idx) {
        return idx < tokens.size() && tokens.get(idx) instanceof Float
                ? (Float) tokens.get(idx) : 0f;
    }
}
