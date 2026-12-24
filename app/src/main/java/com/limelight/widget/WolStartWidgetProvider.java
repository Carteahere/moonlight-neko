package com.limelight.widget;

import android.content.Context;

public class WolStartWidgetProvider extends WolWidgetProvider {
    @Override
    protected boolean isStartMode() {
        return true;
    }

    public static void updateAllWidgets(Context context) {
        WolWidgetProvider.updateWidgetsForProvider(context,
                android.appwidget.AppWidgetManager.getInstance(context), WolStartWidgetProvider.class);
    }
}
