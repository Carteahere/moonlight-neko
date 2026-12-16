package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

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

        android.widget.RadioGroup actionGroup = page.findViewById(com.limelight.R.id.page_action_switch_group);
        View actionRow = page.findViewById(com.limelight.R.id.page_action_switch_row);
        if (actionGroup != null && actionRow != null) {
            actionRow.setVisibility(View.VISIBLE);
            bindActionOptions(actionGroup);
        }
        return page;
    }

    private void bindActionOptions(android.widget.RadioGroup group) {
        final int[] actions = {ACTION_TOUCH_TOGGLE, ACTION_SINGLE_TOUCH, ACTION_MULTI_TOUCH, ACTION_TRACKPAD};
        final int[] labels = {
                com.limelight.R.string.action_switch_option_touch_toggle,
                com.limelight.R.string.action_switch_option_single_touch,
                com.limelight.R.string.action_switch_option_multi_touch,
                com.limelight.R.string.action_switch_option_trackpad
        };
        group.setOnCheckedChangeListener(null);
        group.removeAllViews();
        for (int i = 0; i < actions.length; i++) {
            android.widget.RadioButton button = new android.widget.RadioButton(getContext());
            button.setText(labels[i]);
            group.addView(button);
        }
        for (int i = 0; i < actions.length; i++) {
            ((android.widget.RadioButton) group.getChildAt(i)).setChecked(actions[i] == actionType);
        }
        group.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.RadioGroup radioGroup, int checkedId) {
                int checkedIndex = -1;
                for (int i = 0; i < radioGroup.getChildCount(); i++) {
                    if (radioGroup.getChildAt(i).getId() == checkedId) {
                        checkedIndex = i;
                        break;
                    }
                }
                if (checkedIndex < 0) {
                    return;
                }
                actionType = actions[checkedIndex];
                ContentValues values = new ContentValues();
                values.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(actionType));
                elementController.updateElement(elementId, values);
            }
        });
    }

    public static ContentValues getInitialInfo(Context context) {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_ACTION_SWITCH_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, context.getString(R.string.element_default_action));
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "null");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(ACTION_TRACKPAD));
        return contentValues;
    }
}
