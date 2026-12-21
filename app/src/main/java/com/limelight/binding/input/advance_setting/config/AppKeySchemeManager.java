package com.limelight.binding.input.advance_setting.config;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AppKeySchemeManager {
    public static final long DEFAULT_SCHEME_ID = 0L;
    public static final long NO_SCHEME_ID = -1L;

    private static final String APP_SCHEME_PREFS = "AppKeySchemes";

    private AppKeySchemeManager() {
    }

    public static final class KeyScheme {
        public final long id;
        public final String name;

        public KeyScheme(long id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static List<KeyScheme> loadKeySchemes(Context context) {
        SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(context);
        List<Long> configIds = db.queryAllConfigIds();
        if (!configIds.contains(DEFAULT_SCHEME_ID)) {
            ContentValues values = new ContentValues();
            values.put(PageConfigController.COLUMN_LONG_CONFIG_ID, DEFAULT_SCHEME_ID);
            values.put(PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
            values.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(true));
            values.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(true));
            values.put(PageConfigController.COLUMN_INT_TOUCH_SENSE, 100);
            db.insertConfig(values);
            configIds = db.queryAllConfigIds();
        }

        List<KeyScheme> schemes = new ArrayList<>();
        for (Long configId : configIds) {
            String name = (String) db.queryConfigAttribute(configId,
                    PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
            schemes.add(new KeyScheme(configId, name));
        }
        return schemes;
    }

    public static long getSelectedSchemeId(Context context, String uuid, int appId) {
        if (uuid == null || uuid.isEmpty() || appId <= 0) {
            return NO_SCHEME_ID;
        }
        return appPrefs(context).getLong(buildKey(uuid, appId), NO_SCHEME_ID);
    }

    public static void setSelectedSchemeId(Context context, String uuid, int appId, long schemeId) {
        if (uuid == null || uuid.isEmpty() || appId <= 0) {
            return;
        }
        appPrefs(context).edit().putLong(buildKey(uuid, appId), schemeId).apply();
    }

    public static long resolveSelectedSchemeId(Context context, String uuid, int appId) {
        long schemeId = getSelectedSchemeId(context, uuid, appId);
        if (schemeId == NO_SCHEME_ID) {
            return NO_SCHEME_ID;
        }
        List<Long> configIds = new SuperConfigDatabaseHelper(context).queryAllConfigIds();
        if (!configIds.contains(schemeId)) {
            schemeId = DEFAULT_SCHEME_ID;
            setSelectedSchemeId(context, uuid, appId, schemeId);
        }
        return schemeId;
    }

    public static void applyForApp(Context context, String uuid, int appId) {
        long schemeId = resolveSelectedSchemeId(context, uuid, appId);
        if (schemeId == NO_SCHEME_ID) {
            return;
        }
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putLong(PageConfigController.CURRENT_CONFIG_KEY, schemeId).apply();
    }

    private static SharedPreferences appPrefs(Context context) {
        return context.getSharedPreferences(APP_SCHEME_PREFS, Context.MODE_PRIVATE);
    }

    private static String buildKey(String uuid, int appId) {
        return uuid.toLowerCase(Locale.ROOT) + ":" + appId;
    }
}
