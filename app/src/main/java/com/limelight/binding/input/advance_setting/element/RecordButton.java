package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;

import java.util.Map;

public class RecordButton extends SimpleCustomElement {

    private final Paint paintBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private String text;

    public RecordButton(Map<String, Object> attributesMap,
                        ElementController controller,
                        Context context) {
        super(attributesMap, controller, context);

        Object textValue = attributesMap.get(COLUMN_STRING_ELEMENT_TEXT);
        if (textValue instanceof String) {
            text = (String) textValue;
        } else {
            text = getContext().getString(R.string.record_button_label_start);
        }

        paintBackground.setStyle(Paint.Style.FILL);
        paintStroke.setStyle(Paint.Style.STROKE);
        paintText.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected String getTypeLabel() {
        return getContext().getString(R.string.element_name_record);
    }

    @Override
    protected void initExtraViews(LinearLayout extraContainer) {
        LinearLayout textRow = new LinearLayout(getContext());
        textRow.setOrientation(LinearLayout.HORIZONTAL);
        textRow.setGravity(Gravity.CENTER_VERTICAL);
        textRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(40)));

        TextView textLabel = new TextView(getContext());
        textLabel.setText(R.string.element_label_display_text);
        textLabel.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        textLabel.setGravity(Gravity.CENTER_VERTICAL);

        ElementEditText textEdit = new ElementEditText(getContext());
        textEdit.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(100),
                ViewGroup.LayoutParams.MATCH_PARENT));
        textEdit.setGravity(Gravity.CENTER);
        textEdit.setPadding(dpToPx(4), 0, dpToPx(4), 0);
        textEdit.setBackgroundResource(R.drawable.enabled_square);
        textEdit.setTextSize(15);
        textEdit.setTextWithNoTextChangedCallBack(text);
        textEdit.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String value) {
                text = value;
                invalidate();
                save();
            }
        });

        textRow.addView(textLabel);
        textRow.addView(textEdit);
        extraContainer.addView(textRow);
    }

    @Override
    protected void putExtraValues(ContentValues contentValues) {
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, text);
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

        String label = recording
                ? getContext().getString(R.string.record_button_label_stop)
                : text;
        drawFittedCenteredText(canvas, label, paintText,
                Math.min(width * 0.42f, height * 0.5f));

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

    public static ContentValues getInitialInfo(Context context) {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_RECORD_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, context.getString(R.string.record_button_label_start));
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
