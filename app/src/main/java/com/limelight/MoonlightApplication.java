package com.limelight;

import android.app.Activity;
import android.app.Application;
import android.content.pm.ActivityInfo;
import android.os.Bundle;

import com.limelight.preferences.PreferenceConfiguration;
import com.limelight.utils.AppIconHelper;
import com.limelight.utils.DebugLogger;
import com.limelight.utils.UpdateReminder;

public class MoonlightApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        DebugLogger.init(this);
        UpdateReminder.checkOncePerDay(this);
        AppIconHelper.syncLauncherIcon(this);

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                applyAutoRotateOrientation(activity);
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
                UpdateReminder.onActivityResumed(activity);
            }

            @Override
            public void onActivityPaused(Activity activity) {
                UpdateReminder.onActivityPaused(activity);
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
            }
        });
    }

    private static void applyAutoRotateOrientation(Activity activity) {
        if (activity instanceof Game || activity instanceof GamepadTestActivity
                || activity instanceof QrScannerActivity
                || activity instanceof com.limelight.preferences.StreamSettings) {
            return;
        }
        if (PreferenceConfiguration.isAutoRotateEnabled(activity)) {
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
        }
    }
}
