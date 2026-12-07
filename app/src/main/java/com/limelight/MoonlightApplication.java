package com.limelight;

import android.app.Application;

import com.limelight.utils.DebugLogger;

public class MoonlightApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        DebugLogger.init(this);
    }
}
