package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.limelight.Game;
import com.limelight.R;

import java.util.Map;

public class VolumeButton extends SimpleCustomElement {

    public static final int VOLUME_MODE_UP = 0;
    public static final int VOLUME_MODE_DOWN = 1;
    public static final int VOLUME_MODE_MUTE = 2;

    private static final String COLUMN_INT_VOLUME_MODE = COLUMN_INT_ELEMENT_OPACITY;

    private final Paint paintBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintIcon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path speakerPath = new Path();

    private int volumeMode = VOLUME_MODE_UP;

    public VolumeButton(Map<String, Object> attributesMap,
                        ElementController controller,
                        Context context) {
        super(attributesMap, controller, context);

        Object mode = attributesMap.get(COLUMN_INT_VOLUME_MODE);
        if (mode != null) {
            int value = ((Long) mode).intValue();
            if (value >= VOLUME_MODE_UP && value <= VOLUME_MODE_MUTE) {
                volumeMode = value;
            }
        }

        paintBackground.setStyle(Paint.Style.FILL);
        paintStroke.setStyle(Paint.Style.STROKE);
        paintIcon.setStyle(Paint.Style.FILL_AND_STROKE);
        paintIcon.setStrokeCap(Paint.Cap.ROUND);
        paintIcon.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    protected String getTypeLabel() {
        return getContext().getString(R.string.element_name_volume);
    }

    @Override
    protected void initExtraViews(LinearLayout extraContainer) {
        RadioGroup modeGroup = new RadioGroup(getContext());
        modeGroup.setOrientation(RadioGroup.VERTICAL);

        int idUp = android.view.View.generateViewId();
        int idDown = android.view.View.generateViewId();
        int idMute = android.view.View.generateViewId();

        RadioButton upButton = new RadioButton(getContext());
        upButton.setId(idUp);
        upButton.setText(getContext().getString(R.string.element_volume_up));
        RadioButton downButton = new RadioButton(getContext());
        downButton.setId(idDown);
        downButton.setText(getContext().getString(R.string.element_volume_down));
        RadioButton muteButton = new RadioButton(getContext());
        muteButton.setId(idMute);
        muteButton.setText(getContext().getString(R.string.element_volume_mute));
        modeGroup.addView(upButton);
        modeGroup.addView(downButton);
        modeGroup.addView(muteButton);

        switch (volumeMode) {
            case VOLUME_MODE_DOWN:
                modeGroup.check(idDown);
                break;
            case VOLUME_MODE_MUTE:
                modeGroup.check(idMute);
                break;
            default:
                modeGroup.check(idUp);
                break;
        }

        modeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.RadioGroup group, int checkedId) {
                if (checkedId == idDown) {
                    volumeMode = VOLUME_MODE_DOWN;
                } else if (checkedId == idMute) {
                    volumeMode = VOLUME_MODE_MUTE;
                } else {
                    volumeMode = VOLUME_MODE_UP;
                }
                invalidate();
                save();
            }
        });

        TextView modeLabel = new TextView(getContext());
        modeLabel.setText(getContext().getString(R.string.element_volume_mode));
        extraContainer.addView(modeLabel);
        extraContainer.addView(modeGroup);
    }

    @Override
    protected void putExtraValues(ContentValues contentValues) {
        contentValues.put(COLUMN_INT_VOLUME_MODE, volumeMode);
    }

    @Override
    protected void onElementDraw(Canvas canvas) {
        int width = getElementWidth();
        int height = getElementHeight();
        int color = getDrawColor();

        paintBackground.setColor(backgroundColor);
        paintStroke.setColor(color);
        paintStroke.setStrokeWidth(Math.max(thick, 1));
        paintIcon.setColor(color);

        float inset = Math.max(thick / 2f, 1f);
        rect.set(inset, inset, width - inset, height - inset);
        canvas.drawRoundRect(rect, radius, radius, paintBackground);
        canvas.drawRoundRect(rect, radius, radius, paintStroke);

        float cx = width / 2f;
        float cy = height / 2f;
        float unit = Math.min(width, height) / 5f;

        float bodyWidth = unit * 0.7f;
        float bodyHeight = unit * 0.7f;
        float coneWidth = unit * 0.9f;
        float coneHeight = unit * 1.4f;
        float startX = cx - unit * 0.9f;
        paintIcon.setStrokeWidth(Math.max(unit * 0.16f, 2f));

        speakerPath.reset();
        speakerPath.moveTo(startX, cy - bodyHeight / 2f);
        speakerPath.lineTo(startX + bodyWidth, cy - bodyHeight / 2f);
        speakerPath.lineTo(startX + bodyWidth + coneWidth, cy - coneHeight / 2f);
        speakerPath.lineTo(startX + bodyWidth + coneWidth, cy + coneHeight / 2f);
        speakerPath.lineTo(startX + bodyWidth, cy + bodyHeight / 2f);
        speakerPath.lineTo(startX, cy + bodyHeight / 2f);
        speakerPath.close();
        canvas.drawPath(speakerPath, paintIcon);

        if (volumeMode == VOLUME_MODE_MUTE) {
            paintIcon.setStrokeWidth(Math.max(unit * 0.18f, 2f));
            float xSize = unit * 0.55f;
            canvas.drawLine(startX + bodyWidth + coneWidth + unit * 0.25f, cy - xSize,
                    startX + bodyWidth + coneWidth + unit * 0.25f + xSize, cy + xSize, paintIcon);
            canvas.drawLine(startX + bodyWidth + coneWidth + unit * 0.25f + xSize, cy - xSize,
                    startX + bodyWidth + coneWidth + unit * 0.25f, cy + xSize, paintIcon);
        } else {
            float arcCx = startX + bodyWidth + coneWidth + unit * 0.15f;
            float radiusOuter = unit * 0.95f;
            float radiusInner = unit * 0.65f;
            if (volumeMode == VOLUME_MODE_UP) {
                canvas.drawArc(arcCx - radiusOuter, cy - radiusOuter,
                        arcCx + radiusOuter, cy + radiusOuter, -45, 90, false, paintIcon);
                canvas.drawArc(arcCx - radiusInner, cy - radiusInner,
                        arcCx + radiusInner, cy + radiusInner, -45, 90, false, paintIcon);
                float cross = unit * 0.45f;
                paintIcon.setStrokeWidth(Math.max(unit * 0.14f, 2f));
                canvas.drawLine(cx + cross * 0.2f, cy - cross,
                        cx + cross * 0.2f, cy + cross, paintIcon);
                canvas.drawLine(cx - cross * 0.2f, cy,
                        cx + cross * 0.6f, cy, paintIcon);
            } else {
                canvas.drawArc(arcCx - radiusOuter, cy - radiusOuter,
                        arcCx + radiusOuter, cy + radiusOuter, -45, 90, false, paintIcon);
                float cross = unit * 0.45f;
                paintIcon.setStrokeWidth(Math.max(unit * 0.14f, 2f));
                canvas.drawLine(cx - cross * 0.4f, cy,
                        cx + cross * 0.6f, cy, paintIcon);
            }
        }

        drawEditBorder(canvas);
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                elementController.buttonVibrator();
                invalidate();
                sendVolumeKey();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pressed = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void sendVolumeKey() {
        int keyCode;
        switch (volumeMode) {
            case VOLUME_MODE_DOWN:
                keyCode = KeyEvent.KEYCODE_VOLUME_DOWN;
                break;
            case VOLUME_MODE_MUTE:
                keyCode = KeyEvent.KEYCODE_VOLUME_MUTE;
                break;
            default:
                keyCode = KeyEvent.KEYCODE_VOLUME_UP;
                break;
        }
        ((Game) getContext()).sendVolumeKeyToHost(keyCode);
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_VOLUME_BUTTON);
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
        contentValues.put(COLUMN_INT_VOLUME_MODE, VOLUME_MODE_UP);
        return contentValues;
    }
}
