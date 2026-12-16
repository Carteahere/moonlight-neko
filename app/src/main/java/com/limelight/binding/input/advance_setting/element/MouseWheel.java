package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;

import java.util.Map;

public class MouseWheel extends SimpleCustomElement {

    private static final String COLUMN_INT_MOUSE_WHEEL_REVERSED = COLUMN_INT_ELEMENT_SENSE;
    private static final String COLUMN_INT_MOUSE_WHEEL_LINES = COLUMN_INT_ELEMENT_OPACITY;

    private boolean reversed;
    private int scrollLines = 1;
    private float lastY;
    private float downY;
    private float accumulate;
    private boolean moved;

    private final Paint paintBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintMark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path arrowPath = new Path();

    public MouseWheel(Map<String, Object> attributesMap,
                      ElementController controller,
                      Context context) {
        super(attributesMap, controller, context);

        Object sense = attributesMap.get(COLUMN_INT_MOUSE_WHEEL_REVERSED);
        reversed = sense != null && ((Long) sense).intValue() != 0;
        Object lines = attributesMap.get(COLUMN_INT_MOUSE_WHEEL_LINES);
        if (lines != null) {
            scrollLines = Math.max(1, ((Long) lines).intValue());
        }

        paintBackground.setStyle(Paint.Style.FILL);
        paintStroke.setStyle(Paint.Style.STROKE);
        paintMark.setStyle(Paint.Style.FILL_AND_STROKE);
        paintStroke.setStrokeCap(Paint.Cap.ROUND);
        paintMark.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected String getTypeLabel() {
        return getContext().getString(R.string.element_name_mouse_wheel);
    }

    @Override
    protected void initExtraViews(LinearLayout extraContainer) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (40 * getDensity())));

        TextView label = new TextView(getContext());
        label.setText(getContext().getString(R.string.element_mouse_wheel_reverse));
        label.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        label.setLayoutParams(labelParams);

        Switch reverseSwitch = new Switch(getContext());
        reverseSwitch.setChecked(reversed);
        reverseSwitch.setLayoutParams(new LinearLayout.LayoutParams(
                (int) (50 * getDensity()), LinearLayout.LayoutParams.MATCH_PARENT));
        reverseSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                reversed = isChecked;
                save();
            }
        });

        row.addView(label);
        row.addView(reverseSwitch);
        extraContainer.addView(row);

        NumberSeekbar linesSeekbar = new NumberSeekbar(getContext());
        linesSeekbar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (60 * getDensity())));
        linesSeekbar.setTitle(getContext().getString(R.string.element_mouse_wheel_lines));
        linesSeekbar.setProgressMin(1);
        linesSeekbar.setProgressMax(50);
        linesSeekbar.setValueWithNoCallBack(scrollLines);
        linesSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                scrollLines = Math.max(1, progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                scrollLines = Math.max(1, seekBar.getProgress());
                save();
            }
        });
        extraContainer.addView(linesSeekbar);
    }

    @Override
    protected void putExtraValues(ContentValues contentValues) {
        contentValues.put(COLUMN_INT_MOUSE_WHEEL_REVERSED, reversed ? 1 : 0);
        contentValues.put(COLUMN_INT_MOUSE_WHEEL_LINES, scrollLines);
    }

    @Override
    protected void onElementDraw(Canvas canvas) {
        int width = getElementWidth();
        int height = getElementHeight();
        int color = getDrawColor();

        paintBackground.setColor(backgroundColor);
        paintStroke.setColor(color);
        paintStroke.setStrokeWidth(Math.max(thick, 1));
        paintMark.setColor(color);
        paintMark.setStrokeWidth(Math.max(width * 0.06f, 2f));

        float inset = Math.max(thick / 2f, 1f);
        rect.set(inset, inset, width - inset, height - inset);
        canvas.drawRoundRect(rect, radius, radius, paintBackground);
        canvas.drawRoundRect(rect, radius, radius, paintStroke);

        int notchCount = 5;
        float left = width * 0.32f;
        float right = width * 0.68f;
        float top = height * 0.24f;
        float bottom = height * 0.76f;
        float step = (bottom - top) / (notchCount - 1);
        for (int i = 0; i < notchCount; i++) {
            float y = top + step * i;
            canvas.drawLine(left, y, right, y, paintMark);
        }

        float arrowSize = Math.min(width, height) * 0.12f;
        float cx = width / 2f;
        drawArrow(canvas, cx, height * 0.09f, arrowSize, true);
        drawArrow(canvas, cx, height * 0.91f, arrowSize, false);

        drawEditBorder(canvas);
    }

    private void drawArrow(Canvas canvas, float cx, float cy, float size, boolean up) {
        arrowPath.reset();
        if (up) {
            arrowPath.moveTo(cx, cy - size);
            arrowPath.lineTo(cx - size, cy + size * 0.4f);
            arrowPath.lineTo(cx + size, cy + size * 0.4f);
        } else {
            arrowPath.moveTo(cx, cy + size);
            arrowPath.lineTo(cx - size, cy - size * 0.4f);
            arrowPath.lineTo(cx + size, cy - size * 0.4f);
        }
        arrowPath.close();
        canvas.drawPath(arrowPath, paintMark);
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                moved = false;
                accumulate = 0;
                lastY = event.getY();
                downY = event.getY();
                elementController.buttonVibrator();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float y = event.getY();
                accumulate += lastY - y;
                lastY = y;
                if (Math.abs(y - downY) > Math.max(getHeight() / 12f, 1f)) {
                    moved = true;
                }
                float notchStep = Math.max(getHeight() / 6f, 1f);
                while (accumulate >= notchStep) {
                    scroll(1);
                    accumulate -= notchStep;
                }
                while (accumulate <= -notchStep) {
                    scroll(-1);
                    accumulate += notchStep;
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:
                if (!moved && event.getActionMasked() == MotionEvent.ACTION_UP) {
                    scroll(event.getY() < getHeight() / 2f ? 1 : -1);
                }
                pressed = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void scroll(int direction) {
        if (reversed) {
            direction = -direction;
        }
        elementController.sendMouseScrollLines(direction, Math.max(1, scrollLines));
    }

    public void setReversed(boolean reversed) {
        this.reversed = reversed;
        invalidate();
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_MOUSE_WHEEL);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, 72);
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, 240);
        contentValues.put(COLUMN_INT_ELEMENT_LAYER, 50);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, 100);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, 100);
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS, 36);
        contentValues.put(COLUMN_INT_ELEMENT_THICK, 5);
        contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR, 0xF0888888);
        contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR, 0xF00000FF);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, 0x00FFFFFF);
        contentValues.put(COLUMN_INT_ELEMENT_SENSE, 0);
        contentValues.put(COLUMN_INT_ELEMENT_OPACITY, 1);
        return contentValues;
    }
}
