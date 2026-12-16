package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.List;
import java.util.Map;

public class ConfigSwitchButton extends DigitalCommonButton {

    private long targetConfigId = -1L;

    public ConfigSwitchButton(Map<String, Object> attributesMap,
                              ElementController controller,
                              PageDeviceController pageDeviceController,
                              Context context) {
        super(attributesMap, controller, pageDeviceController, context);
        Object value = attributesMap.get(COLUMN_STRING_ELEMENT_MIDDLE_VALUE);
        if (value != null) {
            try {
                targetConfigId = Long.parseLong(value.toString());
            }
            catch (NumberFormatException ignored) {
            }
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
                elementController.switchConfig(targetConfigId);
                return true;
        }
        return true;
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        SuperPageLayout page = super.getInfoPage();
        View valueRow = page.findViewById(com.limelight.R.id.page_digital_common_button_value_row);
        if (valueRow != null) {
            valueRow.setVisibility(View.GONE);
        }

        android.widget.RadioGroup configGroup = page.findViewById(com.limelight.R.id.page_config_switch_group);
        View switchRow = page.findViewById(com.limelight.R.id.page_config_switch_row);
        if (configGroup != null && switchRow != null) {
            switchRow.setVisibility(View.VISIBLE);
            bindConfigOptions(configGroup);
        }
        return page;
    }

    private void bindConfigOptions(final android.widget.RadioGroup group) {
        final List<Long> configIds = elementController.getConfigIds();
        group.setOnCheckedChangeListener(null);
        group.removeAllViews();
        if (configIds.isEmpty()) {
            return;
        }
        for (int i = 0; i < configIds.size(); i++) {
            android.widget.RadioButton button = new android.widget.RadioButton(getContext());
            button.setText(elementController.getConfigName(configIds.get(i)));
            group.addView(button);
        }
        for (int i = 0; i < configIds.size(); i++) {
            ((android.widget.RadioButton) group.getChildAt(i))
                    .setChecked(configIds.get(i).longValue() == targetConfigId);
        }
        group.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.RadioGroup radioGroup, int checkedId) {
                for (int i = 0; i < radioGroup.getChildCount(); i++) {
                    if (radioGroup.getChildAt(i).getId() == checkedId) {
                        targetConfigId = configIds.get(i);
                        ContentValues values = new ContentValues();
                        values.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(targetConfigId));
                        elementController.updateElement(elementId, values);
                        break;
                    }
                }
            }
        });
    }

    public static ContentValues getInitialInfo(Context context) {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_CONFIG_SWITCH_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, context.getString(R.string.element_default_config));
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "null");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, "");
        return contentValues;
    }
}
