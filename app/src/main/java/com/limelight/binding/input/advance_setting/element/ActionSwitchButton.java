package com.limelight.binding.input.advance_setting.element;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public class ActionSwitchButton extends DigitalCommonButton {

    public static final int ACTION_TOUCH_TOGGLE = 0;
    public static final int ACTION_SINGLE_TOUCH = 1;
    public static final int ACTION_MULTI_TOUCH = 2;
    public static final int ACTION_TRACKPAD = 3;

    private int actionType = ACTION_TRACKPAD;

    public ActionSwitchButton(Map<String, Object> attributesMap,
                              ElementController controller,
                              PageDeviceController pageDeviceController,
                              Context context) {
        super(attributesMap, controller, pageDeviceController, context);
        Object value = attributesMap.get(COLUMN_STRING_ELEMENT_MIDDLE_VALUE);
        if (value != null) {
            try {
                actionType = Integer.parseInt(value.toString());
            }
            catch (NumberFormatException ignored) {
                actionType = ACTION_TRACKPAD;
            }
        }
        if (actionType < ACTION_TOUCH_TOGGLE || actionType > ACTION_TRACKPAD) {
            actionType = ACTION_TRACKPAD;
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
                performAction();
                return true;
        }
        return true;
    }

    private void performAction() {
        switch (actionType) {
            case ACTION_TOUCH_TOGGLE:
                elementController.toggleTouchEnable();
                break;
            case ACTION_SINGLE_TOUCH:
                elementController.applyTouchSingle();
                break;
            case ACTION_MULTI_TOUCH:
                elementController.applyTouchMulti();
                break;
            case ACTION_TRACKPAD:
            default:
                elementController.applyTouchTrackpad();
                break;
        }
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        SuperPageLayout page = super.getInfoPage();
        View valueRow = page.findViewById(com.limelight.R.id.page_digital_common_button_value_row);
        if (valueRow != null) {
            valueRow.setVisibility(View.GONE);
        }

        View actionRow = page.findViewById(com.limelight.R.id.page_action_switch_row);
        final TextView actionName = page.findViewById(com.limelight.R.id.page_action_switch_name);
        if (actionRow != null) {
            actionRow.setVisibility(View.VISIBLE);
            updateActionName(actionName);
            actionRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showActionPicker(actionName);
                }
            });
        }
        return page;
    }

    private void updateActionName(TextView actionName) {
        if (actionName == null) {
            return;
        }
        actionName.setText(getContext().getString(getActionLabelRes(actionType)));
    }

    private static int getActionLabelRes(int action) {
        switch (action) {
            case ACTION_TOUCH_TOGGLE:
                return R.string.action_switch_option_touch_toggle;
            case ACTION_SINGLE_TOUCH:
                return R.string.action_switch_option_single_touch;
            case ACTION_MULTI_TOUCH:
                return R.string.action_switch_option_multi_touch;
            case ACTION_TRACKPAD:
            default:
                return R.string.action_switch_option_trackpad;
        }
    }

    private void showActionPicker(final TextView actionName) {
        final CharSequence[] names = {
                getContext().getString(R.string.action_switch_option_touch_toggle),
                getContext().getString(R.string.action_switch_option_single_touch),
                getContext().getString(R.string.action_switch_option_multi_touch),
                getContext().getString(R.string.action_switch_option_trackpad)
        };
        new AlertDialog.Builder(getContext())
                .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getContext(), getContext().getString(R.string.action_switch_title)))
                .setSingleChoiceItems(names, actionType, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        actionType = which;
                        ContentValues values = new ContentValues();
                        values.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(actionType));
                        elementController.updateElement(elementId, values);
                        updateActionName(actionName);
                        dialog.dismiss();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_ACTION_SWITCH_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, "操作");
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "null");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(ACTION_TRACKPAD));
        return contentValues;
    }
}
