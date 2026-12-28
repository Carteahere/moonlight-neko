package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;

import java.util.Map;

public class OperationRecordButton extends SimpleCustomElement {

    public static final int MODE_TOGGLE_RECORD = 0;
    public static final int MODE_TOGGLE_RUN = 1;
    public static final int DEFAULT_LOOP_INTERVAL_MS = 1000;
    private static final int MAX_LOOP_INTERVAL_MS = 9999999;

    private final Paint paintBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int operationMode = MODE_TOGGLE_RECORD;
    private int loopIntervalMs = DEFAULT_LOOP_INTERVAL_MS;
    private String text;
    private ElementEditText textEdit;

    public OperationRecordButton(Map<String, Object> attributesMap,
                                 ElementController controller,
                                 Context context) {
        super(attributesMap, controller, context);

        Object modeValue = attributesMap.get(COLUMN_INT_ELEMENT_MODE);
        if (modeValue instanceof Number) {
            int mode = ((Number) modeValue).intValue();
            if (mode == MODE_TOGGLE_RECORD || mode == MODE_TOGGLE_RUN) {
                operationMode = mode;
            }
        }
        Object intervalValue = attributesMap.get(COLUMN_INT_ELEMENT_SENSE);
        if (intervalValue instanceof Number) {
            int interval = ((Number) intervalValue).intValue();
            loopIntervalMs = Math.max(0, Math.min(MAX_LOOP_INTERVAL_MS, interval));
        }
        Object textValue = attributesMap.get(COLUMN_STRING_ELEMENT_TEXT);
        if (textValue instanceof String) {
            text = (String) textValue;
        }

        paintBackground.setStyle(Paint.Style.FILL);
        paintStroke.setStyle(Paint.Style.STROKE);
        paintText.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected String getTypeLabel() {
        return getContext().getString(R.string.element_name_operation_record);
    }

    private String getDefaultLabel() {
        return getContext().getString(operationMode == MODE_TOGGLE_RUN
                ? R.string.operation_record_button_run
                : R.string.operation_record_button_record);
    }

    private String getDisplayText() {
        return text != null ? text : getDefaultLabel();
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

        textEdit = new ElementEditText(getContext());
        textEdit.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(100),
                ViewGroup.LayoutParams.MATCH_PARENT));
        textEdit.setGravity(Gravity.CENTER);
        textEdit.setPadding(dpToPx(4), 0, dpToPx(4), 0);
        textEdit.setBackgroundResource(R.drawable.enabled_square);
        textEdit.setTextSize(15);
        textEdit.setTextWithNoTextChangedCallBack(getDisplayText());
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

        RadioGroup modeGroup = new RadioGroup(getContext());
        modeGroup.setOrientation(RadioGroup.VERTICAL);

        int recordId = View.generateViewId();
        int runId = View.generateViewId();

        RadioButton recordButton = new RadioButton(getContext());
        recordButton.setId(recordId);
        recordButton.setText(R.string.operation_record_mode_record);
        RadioButton runButton = new RadioButton(getContext());
        runButton.setId(runId);
        runButton.setText(R.string.operation_record_mode_run);

        modeGroup.addView(recordButton);
        modeGroup.addView(runButton);
        modeGroup.check(operationMode == MODE_TOGGLE_RUN ? runId : recordId);
        modeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                operationMode = checkedId == runId ? MODE_TOGGLE_RUN : MODE_TOGGLE_RECORD;
                if (text == null && textEdit != null) {
                    textEdit.setTextWithNoTextChangedCallBack(getDefaultLabel());
                }
                invalidate();
                save();
            }
        });
        extraContainer.addView(modeGroup);

        LinearLayout intervalRow = new LinearLayout(getContext());
        intervalRow.setOrientation(LinearLayout.HORIZONTAL);
        intervalRow.setGravity(Gravity.CENTER_VERTICAL);
        intervalRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(40)));
        intervalRow.setPadding(0, 0, 0, 0);

        TextView intervalLabel = new TextView(getContext());
        intervalLabel.setText(R.string.operation_record_loop_interval);
        intervalLabel.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        intervalLabel.setGravity(Gravity.CENTER_VERTICAL);

        ElementEditText intervalEdit = new ElementEditText(getContext());
        intervalEdit.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(100),
                ViewGroup.LayoutParams.MATCH_PARENT));
        intervalEdit.setGravity(Gravity.CENTER);
        intervalEdit.setPadding(dpToPx(4), 0, dpToPx(4), 0);
        intervalEdit.setBackgroundResource(R.drawable.enabled_square);
        intervalEdit.setTextSize(15);
        intervalEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        intervalEdit.setSingleLine(true);
        intervalEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        intervalEdit.setTextWithNoTextChangedCallBack(String.valueOf(loopIntervalMs));
        intervalEdit.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text == null || text.isEmpty()) {
                    return;
                }
                try {
                    int value = Integer.parseInt(text);
                    loopIntervalMs = Math.max(0, Math.min(MAX_LOOP_INTERVAL_MS, value));
                    save();
                } catch (NumberFormatException ignored) {
                }
            }
        });

        intervalRow.addView(intervalLabel);
        intervalRow.addView(intervalEdit);
        extraContainer.addView(intervalRow);
    }

    @Override
    protected void putExtraValues(ContentValues contentValues) {
        contentValues.put(COLUMN_INT_ELEMENT_MODE, operationMode);
        contentValues.put(COLUMN_INT_ELEMENT_SENSE, loopIntervalMs);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, text);
    }

    private boolean isActive() {
        OperationRecorder recorder = elementController.getOperationRecorder();
        return operationMode == MODE_TOGGLE_RUN ? recorder.isPlaying() : recorder.isRecording();
    }

    public void onRecorderStateChanged() {
        invalidate();
    }

    @Override
    protected void onElementDraw(Canvas canvas) {
        int width = getElementWidth();
        int height = getElementHeight();
        int color = (pressed || isActive()) ? pressedColor : normalColor;

        paintBackground.setColor(backgroundColor);
        paintStroke.setColor(color);
        paintStroke.setStrokeWidth(Math.max(thick, 1));
        paintText.setColor(color);

        float inset = Math.max(thick / 2f, 1f);
        rect.set(inset, inset, width - inset, height - inset);
        canvas.drawRoundRect(rect, radius, radius, paintBackground);
        canvas.drawRoundRect(rect, radius, radius, paintStroke);

        drawFittedCenteredText(canvas, getDisplayText(), paintText,
                Math.min(width * 0.42f, height * 0.5f));

        drawEditBorder(canvas);
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                elementController.buttonVibrator();
                OperationRecorder recorder = elementController.getOperationRecorder();
                if (operationMode == MODE_TOGGLE_RUN) {
                    recorder.togglePlayback(loopIntervalMs);
                } else {
                    recorder.toggleRecording();
                }
                invalidate();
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
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_OPERATION_RECORD_BUTTON);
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
        contentValues.put(COLUMN_INT_ELEMENT_MODE, MODE_TOGGLE_RECORD);
        contentValues.put(COLUMN_INT_ELEMENT_SENSE, DEFAULT_LOOP_INTERVAL_MS);
        return contentValues;
    }
}
