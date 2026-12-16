package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public class KeyboardLaunchButton extends DigitalCommonButton {

    public static final int KEYBOARD_MODE_PHONE = 0;
    public static final int KEYBOARD_MODE_VIRTUAL = 1;

    private int keyboardMode = KEYBOARD_MODE_VIRTUAL;

    public KeyboardLaunchButton(Map<String, Object> attributesMap,
                                ElementController controller,
                                PageDeviceController pageDeviceController,
                                Context context) {
        super(attributesMap, controller, pageDeviceController, context);
        Object value = attributesMap.get(COLUMN_STRING_ELEMENT_MIDDLE_VALUE);
        if (value != null) {
            try {
                keyboardMode = Integer.parseInt(value.toString());
            }
            catch (NumberFormatException ignored) {
                keyboardMode = KEYBOARD_MODE_VIRTUAL;
            }
        }
        if (keyboardMode != KEYBOARD_MODE_PHONE && keyboardMode != KEYBOARD_MODE_VIRTUAL) {
            keyboardMode = KEYBOARD_MODE_VIRTUAL;
        }
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                setPressed(true);
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                return true;

            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                setPressed(false);
                invalidate();
                launchKeyboard();
                return true;
        }
        return true;
    }

    private void launchKeyboard() {
        if (keyboardMode == KEYBOARD_MODE_VIRTUAL) {
            elementController.getControllerManager().getKeyboardUIController().toggle();
        }
        else {
            ((Game) getContext()).toggleKeyboard();
        }
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        SuperPageLayout page = super.getInfoPage();
        View valueRow = page.findViewById(com.limelight.R.id.page_digital_common_button_value_row);
        if (valueRow != null) {
            valueRow.setVisibility(View.GONE);
        }

        android.widget.RadioGroup keyboardGroup = page.findViewById(com.limelight.R.id.page_keyboard_launch_group);
        View launchRow = page.findViewById(com.limelight.R.id.page_keyboard_launch_row);
        if (keyboardGroup != null && launchRow != null) {
            launchRow.setVisibility(View.VISIBLE);
            bindKeyboardOptions(keyboardGroup);
        }
        return page;
    }

    private void bindKeyboardOptions(android.widget.RadioGroup group) {
        final int[] modes = {KEYBOARD_MODE_PHONE, KEYBOARD_MODE_VIRTUAL};
        final int[] labels = {
                com.limelight.R.string.keyboard_phone,
                com.limelight.R.string.keyboard_virtual
        };
        group.setOnCheckedChangeListener(null);
        group.removeAllViews();
        for (int i = 0; i < modes.length; i++) {
            android.widget.RadioButton button = new android.widget.RadioButton(getContext());
            button.setText(labels[i]);
            group.addView(button);
        }
        for (int i = 0; i < modes.length; i++) {
            ((android.widget.RadioButton) group.getChildAt(i)).setChecked(modes[i] == keyboardMode);
        }
        group.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.RadioGroup radioGroup, int checkedId) {
                for (int i = 0; i < radioGroup.getChildCount(); i++) {
                    if (radioGroup.getChildAt(i).getId() == checkedId) {
                        keyboardMode = modes[i];
                        ContentValues values = new ContentValues();
                        values.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(keyboardMode));
                        elementController.updateElement(elementId, values);
                        break;
                    }
                }
            }
        });
    }

    public static ContentValues getInitialInfo(Context context) {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_KEYBOARD_LAUNCH_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, context.getString(R.string.element_default_keyboard));
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "null");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(KEYBOARD_MODE_VIRTUAL));
        return contentValues;
    }
}
