package com.limelight.utils;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.preference.PreferenceManager;

import com.limelight.LimeLog;
import com.limelight.R;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Checks GitHub once a day (when the "Update reminder" preference is enabled)
 * and posts a notification if a newer release is available.
 */
public final class UpdateReminder {

    private static final String PREFS_NAME = "UpdateReminder";
    private static final String KEY_LAST_CHECK = "lastCheckTime";
    private static final String KEY_ENABLED = "update_reminder";
    private static final String CHANNEL_ID = "update_reminder";
    private static final long ONE_DAY_MS = 24L * 60 * 60 * 1000;

    private UpdateReminder() {
    }

    public static void checkOncePerDay(final Context context) {
        final SharedPreferences appPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        if (!appPrefs.getBoolean(KEY_ENABLED, false)) {
            return;
        }

        final SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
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
                    String current = getVersionName(context);
                    if (tag.length() == 0 || tag.equals(current)) {
                        return;
                    }
                    String url = release.optString("html_url", "");
                    if (url.length() == 0) {
                        url = "https://github.com/Carteahere/moonlight-neko/releases/latest";
                    }
                    postNotification(context, current, tag, url);
                } catch (Exception e) {
                    // Silent: a failed background check must never disturb the user.
                    LimeLog.warning("Update reminder check failed: " + e.getMessage());
                }
            }
        }, "UpdateReminder").start();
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

    private static void postNotification(Context context, String current, String latest, String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0));

        String title = context.getString(R.string.title_check_update);
        // Reuse the localized update-available text, collapsing its newline for the small notification.
        String body = context.getString(R.string.check_update_available, latest, current)
                .replace('\n', ' ');

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, title, NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(channel);
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }
        builder.setContentTitle(title)
                .setContentText(body)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(1001, builder.build());
    }
}
