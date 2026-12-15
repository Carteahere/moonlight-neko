package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public class GamepadButton extends DigitalCommonButton {

    private boolean linearTrigger;
    private int triggerMax;
    private int triggerRampTime;

    public GamepadButton(Map<String, Object> attributesMap,
                         ElementController controller,
                         PageDeviceController pageDeviceController,
                         Context context) {
        super(attributesMap, controller, pageDeviceController, context);
        linearTrigger = readIntAttribute(attributesMap, COLUMN_INT_ELEMENT_LINEAR_TRIGGER, 0) != 0;
        triggerMax = readIntAttribute(attributesMap, COLUMN_INT_ELEMENT_TRIGGER_MAX, 100);
        triggerRampTime = readIntAttribute(attributesMap, COLUMN_INT_ELEMENT_TRIGGER_RAMP_TIME, 1000);
        triggerMax = Math.max(0, Math.min(100, triggerMax));
        triggerRampTime = Math.max(0, triggerRampTime);
        applyLinearTriggerSettings();
    }

    private boolean isTriggerValue() {
        String value = getElementValue();
        return "lt".equals(value) || "rt".equals(value);
    }

    @Override
    protected void applyLinearTriggerSettings() {
        elementController.applyLinearTrigger(getValueSendHandler(), linearTrigger, triggerMax, triggerRampTime);
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        SuperPageLayout page = super.getInfoPage();

        View normalValueRow = page.findViewById(R.id.page_digital_common_button_value_row);
        if (normalValueRow != null) {
            normalValueRow.setVisibility(View.GONE);
        }

        final View gamepadValueRow = page.findViewById(R.id.page_gamepad_button_value_row);
        final TextView valueTextView = page.findViewById(R.id.page_gamepad_button_value);
        if (gamepadValueRow != null && valueTextView != null) {
            gamepadValueRow.setVisibility(View.VISIBLE);
            valueTextView.setText(pageDeviceController.getKeyNameByValue(getElementValue()));
            valueTextView.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    PageDeviceController.DeviceCallBack deviceCallBack = new PageDeviceController.DeviceCallBack() {
                        @Override
                        public void OnKeyClick(TextView key) {
                            valueTextView.setText(key.getText());
                            setElementValue(key.getTag().toString());
                            updateTriggerRows();
                            save();
                        }
                    };
                    pageDeviceController.openGamepad(deviceCallBack);
                }
            });
        }

        final View linearRow = page.findViewById(R.id.page_linear_trigger_row);
        final NumberSeekbar maxSeekbar = page.findViewById(R.id.page_trigger_max);
        final NumberSeekbar rampSeekbar = page.findViewById(R.id.page_trigger_ramp_time);

        Switch linearSwitch = page.findViewById(R.id.page_linear_trigger);
        linearSwitch.setOnCheckedChangeListener(null);
        linearSwitch.setChecked(linearTrigger);
        linearSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                linearTrigger = isChecked;
                applyLinearTriggerSettings();
                updateTriggerRows();
                save();
            }
        });

        if (maxSeekbar != null) {
            maxSeekbar.setValueWithNoCallBack(triggerMax);
            maxSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    triggerMax = progress;
                    applyLinearTriggerSettings();
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    save();
                }
            });
        }

        if (rampSeekbar != null) {
            rampSeekbar.setValueWithNoCallBack(triggerRampTime);
            rampSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    triggerRampTime = progress;
                    applyLinearTriggerSettings();
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    save();
                }
            });
        }

        updateTriggerRows();
        return page;
    }

    private void updateTriggerRows() {
        SuperPageLayout page = digitalButtonPage;
        if (page == null) {
            return;
        }
        boolean trigger = isTriggerValue();
        View linearRow = page.findViewById(R.id.page_linear_trigger_row);
        View maxSeekbar = page.findViewById(R.id.page_trigger_max);
        View rampSeekbar = page.findViewById(R.id.page_trigger_ramp_time);
        if (linearRow != null) {
            linearRow.setVisibility(trigger ? View.VISIBLE : View.GONE);
        }
        if (maxSeekbar != null) {
            maxSeekbar.setVisibility(trigger && linearTrigger ? View.VISIBLE : View.GONE);
        }
        if (rampSeekbar != null) {
            rampSeekbar.setVisibility(trigger && linearTrigger ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    protected void putExtraCopyValues(ContentValues contentValues) {
        contentValues.put(COLUMN_INT_ELEMENT_LINEAR_TRIGGER, linearTrigger ? 1 : 0);
        contentValues.put(COLUMN_INT_ELEMENT_TRIGGER_MAX, triggerMax);
        contentValues.put(COLUMN_INT_ELEMENT_TRIGGER_RAMP_TIME, triggerRampTime);
    }

    @Override
    public void save() {
        super.save();
        ContentValues values = new ContentValues();
        values.put(COLUMN_INT_ELEMENT_LINEAR_TRIGGER, linearTrigger ? 1 : 0);
        values.put(COLUMN_INT_ELEMENT_TRIGGER_MAX, triggerMax);
        values.put(COLUMN_INT_ELEMENT_TRIGGER_RAMP_TIME, triggerRampTime);
        elementController.updateElement(elementId, values);
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = DigitalCommonButton.getInitialInfo();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, Element.ELEMENT_TYPE_GAMEPAD_BUTTON);
        contentValues.put(COLUMN_STRING_ELEMENT_TEXT, "LT");
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE, "lt");
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS, 55);
        contentValues.put(COLUMN_INT_ELEMENT_LINEAR_TRIGGER, 0);
        contentValues.put(COLUMN_INT_ELEMENT_TRIGGER_MAX, 100);
        contentValues.put(COLUMN_INT_ELEMENT_TRIGGER_RAMP_TIME, 1000);
        return contentValues;
    }
}
