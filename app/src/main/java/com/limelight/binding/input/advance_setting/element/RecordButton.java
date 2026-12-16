package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

import com.limelight.Game;
import com.limelight.R;

import java.util.Map;

public class RecordButton extends SimpleCustomElement {

    private final Paint paintBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public RecordButton(Map<String, Object> attributesMap,
                        ElementController controller,
                        Context context) {
        super(attributesMap, controller, context);

        paintBackground.setStyle(Paint.Style.FILL);
        paintStroke.setStyle(Paint.Style.STROKE);
        paintText.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected String getTypeLabel() {
        return getContext().getString(R.string.element_name_record);
    }

    private boolean isRecording() {
        Game game = (Game) getContext();
        return game != null && game.isStreamRecording();
    }

    @Override
    protected void onElementDraw(Canvas canvas) {
        int width = getElementWidth();
        int height = getElementHeight();
        boolean recording = isRecording();
        int color = recording ? 0xF0FF3B30 : getDrawColor();

        paintBackground.setColor(backgroundColor);
        paintStroke.setColor(color);
        paintStroke.setStrokeWidth(Math.max(thick, 1));
        paintText.setColor(color);

        float inset = Math.max(thick / 2f, 1f);
        rect.set(inset, inset, width - inset, height - inset);
        canvas.drawRoundRect(rect, radius, radius, paintBackground);
        canvas.drawRoundRect(rect, radius, radius, paintStroke);

        float textSize = Math.min(width * 0.42f, height * 0.5f);
        paintText.setTextSize(Math.max(textSize, 10f));
        Paint.FontMetrics fontMetrics = paintText.getFontMetrics();
        float baseline = height / 2f - (fontMetrics.top + fontMetrics.bottom) / 2f;
        canvas.drawText(getContext().getString(recording
                        ? R.string.record_button_label_stop : R.string.record_button_label_start),
                width / 2f, baseline, paintText);

        drawEditBorder(canvas);
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                elementController.buttonVibrator();
                invalidate();
                ((Game) getContext()).toggleStreamRecording();
                return true;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:
                pressed = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_RECORD_BUTTON);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, 100);
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, 100);
        contentValues.put(COLUMN_INT_ELEMENT_LAYER, 50);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, 100);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, 100);
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS, 0);
        contentValues.put(COLUMN_INT_ELEMENT_THICK, 5);
        contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR, 0xF0888888);
        contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR, 0xF00000FF);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, 0x00FFFFFF);
        return contentValues;
    }
}
