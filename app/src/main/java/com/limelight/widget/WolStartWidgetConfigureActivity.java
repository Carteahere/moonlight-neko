package com.limelight.widget;

import android.content.Intent;

public class WolStartWidgetConfigureActivity extends WolWidgetConfigureActivity {
    @Override
    protected String resolveWidgetMode(Intent intent) {
        return MODE_START;
    }
}
