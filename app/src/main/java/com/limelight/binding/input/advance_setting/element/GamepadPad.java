package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public class GamepadPad extends DigitalPad {

    public GamepadPad(Map<String, Object> attributesMap,
                      ElementController controller,
                      PageDeviceController pageDeviceController,
                      Context context) {
        super(attributesMap, controller, pageDeviceController, context);
    }

    @Override
    protected void openPicker(PageDeviceController.DeviceCallBack deviceCallBack) {
        pageDeviceController.openGamepad(deviceCallBack);
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        SuperPageLayout page = super.getInfoPage();
        TextView typeView = page.findViewById(R.id.page_digital_pad_type);
        if (typeView != null) {
            typeView.setText(getContext().getString(R.string.page_digital_pad_type_gamepad));
        }
        return page;
    }

    public static ContentValues getInitialInfo() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_GAMEPAD_PAD);
        contentValues.put(COLUMN_STRING_ELEMENT_UP_VALUE, "g1");
        contentValues.put(COLUMN_STRING_ELEMENT_DOWN_VALUE, "g2");
        contentValues.put(COLUMN_STRING_ELEMENT_LEFT_VALUE, "g4");
        contentValues.put(COLUMN_STRING_ELEMENT_RIGHT_VALUE, "g8");
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, 300);
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, 300);
        contentValues.put(COLUMN_INT_ELEMENT_LAYER, 50);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, 100);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, 100);
        contentValues.put(COLUMN_INT_ELEMENT_THICK, 5);
        contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR, 0xF0888888);
        contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR, 0xF00000FF);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, 0x00FFFFFF);
        return contentValues;
    }
}
