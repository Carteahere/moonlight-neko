package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.widget.Toast;

import com.limelight.LimeLog;
import com.limelight.R;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;

public final class UpdateReminder {

    private static final String PREFS_NAME = "UpdateReminder";
    private static final String KEY_LAST_CHECK = "lastCheckTime";
    private static final String KEY_ENABLED = "update_reminder";
    private static final long ONE_DAY_MS = 24L * 60 * 60 * 1000;

    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> resumedActivity;
    private static String pendingCurrentVersion;
    private static String pendingLatestVersion;
    private static String pendingReleaseUrl;
    private static boolean dialogShowing;

    private UpdateReminder() {
    }

    public static void onActivityResumed(Activity activity) {
        resumedActivity = new WeakReference<>(activity);
        showPendingDialogIfPossible();
    }

    public static void onActivityPaused(Activity activity) {
        Activity current = resumedActivity != null ? resumedActivity.get() : null;
        if (current == activity) {
            resumedActivity = null;
        }
    }

    public static void checkOncePerDay(final Context context) {
        final Context appContext = context.getApplicationContext();
        final SharedPreferences appPrefs = PreferenceManager.getDefaultSharedPreferences(appContext);
        if (!appPrefs.getBoolean(KEY_ENABLED, false)) {
            return;
        }

        final SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastCheck = prefs.getLong(KEY_LAST_CHECK, 0);
        long now = System.currentTimeMillis();
        if (now - lastCheck < ONE_DAY_MS) {
            return;
        }
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject release = fetchLatestRelease();
                    if (release == null) {
                        return;
                    }
                    String tag = release.optString("tag_name", "");
                    if (tag.startsWith("v") || tag.startsWith("V")) {
                        tag = tag.substring(1);
                    }
                    final String current = getVersionName(appContext);
                    if (tag.length() == 0 || tag.equals(current)) {
                        return;
                    }
                    String url = release.optString("html_url", "");
                    if (url.length() == 0) {
                        url = "https://github.com/Carteahere/moonlight-neko/releases/latest";
                    }
                    final String latest = tag;
                    final String releaseUrl = url;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            showOrQueueDialog(current, latest, releaseUrl);
                        }
                    });
                } catch (Exception e) {
                    LimeLog.warning("Update reminder check failed: " + e.getMessage());
                }
            }
        }, "UpdateReminder").start();
    }

    private static void showOrQueueDialog(String current, String latest, String url) {
        Activity activity = resumedActivity != null ? resumedActivity.get() : null;
        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            showUpdateDialog(activity, current, latest, url);
        } else {
            pendingCurrentVersion = current;
            pendingLatestVersion = latest;
            pendingReleaseUrl = url;
        }
    }

    private static void showPendingDialogIfPossible() {
        if (pendingLatestVersion == null) {
            return;
        }
        Activity activity = resumedActivity != null ? resumedActivity.get() : null;
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        Context appContext = activity.getApplicationContext();
        if (!PreferenceManager.getDefaultSharedPreferences(appContext)
                .getBoolean(KEY_ENABLED, false)) {
            pendingCurrentVersion = null;
            pendingLatestVersion = null;
            pendingReleaseUrl = null;
            return;
        }
        String current = pendingCurrentVersion;
        String latest = pendingLatestVersion;
        String url = pendingReleaseUrl;
        pendingCurrentVersion = null;
        pendingLatestVersion = null;
        pendingReleaseUrl = null;
        showUpdateDialog(activity, current, latest, url);
    }

    private static void showUpdateDialog(final Activity activity, String current, String latest,
                                         final String url) {
        if (dialogShowing) {
            return;
        }
        dialogShowing = true;
        String message = activity.getString(R.string.check_update_available, latest, current);
        new AlertDialog.Builder(activity)
                .setCustomTitle(UiHelper.createDialogTitle(
                        activity, activity.getString(R.string.title_check_update)))
                .setMessage(message)
                .setPositiveButton(R.string.check_update_go, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                        } catch (ActivityNotFoundException e) {
                            Toast.makeText(activity, R.string.check_update_failed,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener(new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        dialogShowing = false;
                    }
                })
                .show();
    }

    private static JSONObject fetchLatestRelease() throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL("https://api.github.com/repos/Carteahere/moonlight-neko/releases/latest");
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "moonlight-neko");
            int status = connection.getResponseCode();
            if (status != 200) {
                return null;
            }
            StringBuilder response = new StringBuilder();
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            } finally {
                reader.close();
            }
            return new JSONObject(response.toString());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String getVersionName(Context context) {
        try {
            return context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }
}
