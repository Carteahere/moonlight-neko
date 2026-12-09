package com.limelight.binding.input.advance_setting.element;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import com.limelight.Game;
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

        View launchRow = page.findViewById(com.limelight.R.id.page_keyboard_launch_row);
        final TextView launchName = page.findViewById(com.limelight.R.id.page_keyboard_launch_name);
        if (launchRow != null) {
            launchRow.setVisibility(View.VISIBLE);
            updateKeyboardName(launchName);
            launchRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showKeyboardPicker(launchName);
                }
            });
        }
        return page;
    }

    private void updateKeyboardName(TextView launchName) {
        if (launchName == null) {
            return;
        }
        launchName.setText(getContext().getString(keyboardMode == KEYBOARD_MODE_VIRTUAL ? com.limelight.R.string.keyboard_virtual : com.limelight.R.string.keyboard_phone));
    }

    private void showKeyboardPicker(final TextView launchName) {
        final CharSequence[] names = {getContext().getString(com.limelight.R.string.keyboard_phone), getContext().getString(com.limelight.R.string.keyboard_virtual)};
        new AlertDialog.Builder(getContext())
                .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getContext(), getContext().getString(com.limelight.R.string.keyboard_launch_title)))
                .setSingleChoiceItems(names, keyboardMode, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        keyboardMode = which;
                        ContentValues values = new ContentValues();
                        values.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(keyboardMode));
                        elementController.updateElement(elementId, values);
                        updateKeyboardName(launchName);
                        dialog.dismiss();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_KEYBOARD_LAUNCH_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, "键盘");
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "null");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(KEYBOARD_MODE_VIRTUAL));
        return contentValues;
    }
}
