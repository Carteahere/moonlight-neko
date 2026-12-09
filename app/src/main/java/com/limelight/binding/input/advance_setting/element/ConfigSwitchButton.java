package com.limelight.binding.input.advance_setting.element;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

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

        View switchRow = page.findViewById(com.limelight.R.id.page_config_switch_row);
        final TextView switchName = page.findViewById(com.limelight.R.id.page_config_switch_name);
        if (switchRow != null) {
            switchRow.setVisibility(View.VISIBLE);
            updateConfigName(switchName);
            switchRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showConfigPicker(switchName);
                }
            });
        }
        return page;
    }

    private void updateConfigName(TextView switchName) {
        if (switchName == null) {
            return;
        }
        if (targetConfigId < 0 || !elementController.getConfigIds().contains(targetConfigId)) {
            switchName.setText(com.limelight.R.string.config_switch_none);
        }
        else {
            switchName.setText(elementController.getConfigName(targetConfigId));
        }
    }

    private void showConfigPicker(final TextView switchName) {
        final List<Long> configIds = elementController.getConfigIds();
        if (configIds.isEmpty()) {
            return;
        }
        CharSequence[] names = new CharSequence[configIds.size()];
        int checkedIndex = -1;
        for (int i = 0; i < configIds.size(); i++) {
            names[i] = elementController.getConfigName(configIds.get(i));
            if (configIds.get(i).longValue() == targetConfigId) {
                checkedIndex = i;
            }
        }

        new AlertDialog.Builder(getContext())
                .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getContext(), getContext().getString(com.limelight.R.string.config_switch_title)))
                .setSingleChoiceItems(names, checkedIndex, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        targetConfigId = configIds.get(which);
                        ContentValues values = new ContentValues();
                        values.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, String.valueOf(targetConfigId));
                        elementController.updateElement(elementId, values);
                        updateConfigName(switchName);
                        dialog.dismiss();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_CONFIG_SWITCH_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, "配置");
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "null");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE, "");
        return contentValues;
    }
}
