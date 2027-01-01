package com.limelight.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.limelight.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class StreamConfigManager {
    public static final long DEFAULT_CONFIG_ID = 0L;
    public static final long NO_APP_CONFIG_ID = -1L;

    private static final String META_PREFS = "stream_config_meta";
    private static final String KEY_ORDER = "order";
    private static final String KEY_ACTIVE = "active_id";
    private static final String KEY_NEXT_ID = "next_id";
    private static final String KEY_NAME_PREFIX = "name_";
    private static final String KEY_INITIALIZED_PREFIX = "initialized_";
    private static final String KEY_PC_PREFIX = "pc_";
    private static final String KEY_APP_PREFIX = "app_";
    private static final String DATA_PREFS_PREFIX = "stream_config_data_";

    private static volatile boolean initialized = false;
    private static boolean suppressSync = false;
    private static Context appContext = null;

    private static final SharedPreferences.OnSharedPreferenceChangeListener SYNC_LISTENER =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
                    if (suppressSync || appContext == null || key == null || !isProfileKey(key)) {
                        return;
                    }
                    if (sharedPreferences != live(appContext)) {
                        return;
                    }
                    SharedPreferences meta = meta(appContext);
                    long activeId = meta.getLong(KEY_ACTIVE, DEFAULT_CONFIG_ID);
                    if (!meta.getBoolean(KEY_INITIALIZED_PREFIX + activeId, false)) {
                        return;
                    }
                    SharedPreferences profile = profile(appContext, activeId);
                    SharedPreferences.Editor editor = profile.edit();
                    Object value = sharedPreferences.getAll().get(key);
                    if (value == null) {
                        editor.remove(key);
                    }
                    else {
                        putValue(editor, key, value);
                    }
                    editor.apply();
                }
            };

    private static SharedPreferences live(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    private static SharedPreferences meta(Context context) {
        return context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE);
    }

    private static SharedPreferences profile(Context context, long configId) {
        return context.getSharedPreferences(DATA_PREFS_PREFIX + configId, Context.MODE_PRIVATE);
    }

    public static boolean isProfileKey(String key) {
        if (key == null || key.isEmpty()) {
            return false;
        }
        if (key.startsWith("default_desktop_") || key.startsWith("computer_note_")
                || key.startsWith("floating_ball_position_")
                || key.startsWith("backup_export_last_")
                || key.startsWith("migrated_")
                || key.startsWith("stream_config_")) {
            return false;
        }
        if (key.startsWith("debug_")) {
            return false;
        }
        if (key.equals("current_config_id") || key.equals("custom_wallpaper")
                || key.equals("floating_ball_image") || key.equals("app_icon")
                || key.equals("update_reminder")) {
            return false;
        }
        return true;
    }

    private static void putValue(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        }
        else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        }
        else if (value instanceof Long) {
            editor.putLong(key, (Long) value);
        }
        else if (value instanceof Float) {
            editor.putFloat(key, (Float) value);
        }
        else if (value instanceof String) {
            editor.putString(key, (String) value);
        }
        else if (value instanceof Set) {
            Set<String> values = new HashSet<>();
            for (Object item : (Set<?>) value) {
                values.add(String.valueOf(item));
            }
            editor.putStringSet(key, values);
        }
    }

    private static void snapshotLiveToProfile(Context context, long configId) {
        SharedPreferences live = live(context);
        SharedPreferences profile = profile(context, configId);
        SharedPreferences.Editor editor = profile.edit();
        editor.clear();
        Map<String, ?> all = live.getAll();
        for (Map.Entry<String, ?> entry : all.entrySet()) {
            if (isProfileKey(entry.getKey())) {
                putValue(editor, entry.getKey(), entry.getValue());
            }
        }
        editor.commit();
    }

    private static void resetLiveToInitialDefaults(Context context) {
        Context app = context.getApplicationContext();
        SharedPreferences live = live(app);
        SharedPreferences.Editor editor = live.edit();
        for (String key : new ArrayList<>(live.getAll().keySet())) {
            if (isProfileKey(key)) {
                editor.remove(key);
            }
        }
        editor.commit();
        PreferenceManager.setDefaultValues(context, R.xml.preferences, true);
        PreferenceConfiguration.readPreferences(context);
    }

    private static List<Long> parseOrder(SharedPreferences meta) {
        List<Long> ids = new ArrayList<>();
        String order = meta.getString(KEY_ORDER, String.valueOf(DEFAULT_CONFIG_ID));
        if (order != null && !order.trim().isEmpty()) {
            for (String part : order.split(",")) {
                try {
                    long id = Long.parseLong(part.trim());
                    if ((id == DEFAULT_CONFIG_ID || meta.getBoolean(KEY_INITIALIZED_PREFIX + id, false))
                            && !ids.contains(id)) {
                        ids.add(id);
                    }
                }
                catch (NumberFormatException ignored) {
                }
            }
        }
        if (!ids.contains(DEFAULT_CONFIG_ID)) {
            ids.add(0, DEFAULT_CONFIG_ID);
        }
        return ids;
    }

    private static String joinOrder(List<Long> ids) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(ids.get(i));
        }
        return builder.toString();
    }

    public static void ensureInitialized(Context context) {
        if (initialized) {
            return;
        }
        synchronized (StreamConfigManager.class) {
            if (initialized) {
                return;
            }
            Context app = context.getApplicationContext();
            SharedPreferences meta = meta(app);
            SharedPreferences.Editor metaEditor = meta.edit();
            if (!meta.contains(KEY_ORDER)) {
                metaEditor.putString(KEY_ORDER, String.valueOf(DEFAULT_CONFIG_ID));
            }
            if (!meta.contains(KEY_ACTIVE)) {
                metaEditor.putLong(KEY_ACTIVE, DEFAULT_CONFIG_ID);
            }
            if (!meta.contains(KEY_NEXT_ID)) {
                metaEditor.putLong(KEY_NEXT_ID, 1L);
            }
            if (!meta.getBoolean(KEY_INITIALIZED_PREFIX + DEFAULT_CONFIG_ID, false)) {
                snapshotLiveToProfile(app, DEFAULT_CONFIG_ID);
                metaEditor.putBoolean(KEY_INITIALIZED_PREFIX + DEFAULT_CONFIG_ID, true);
            }
            metaEditor.apply();

            long activeId = meta.getLong(KEY_ACTIVE, DEFAULT_CONFIG_ID);
            if (!parseOrder(meta).contains(activeId)) {
                meta.edit().putLong(KEY_ACTIVE, DEFAULT_CONFIG_ID).apply();
            }

            appContext = app;
            live(app).registerOnSharedPreferenceChangeListener(SYNC_LISTENER);
            initialized = true;
        }
    }

    public static List<Long> getConfigIds(Context context) {
        ensureInitialized(context);
        return parseOrder(meta(context.getApplicationContext()));
    }

    public static String getProfileName(Context context, long configId) {
        ensureInitialized(context);
        if (configId == DEFAULT_CONFIG_ID) {
            return context.getString(R.string.stream_config_default);
        }
        SharedPreferences meta = meta(context.getApplicationContext());
        return meta.getString(KEY_NAME_PREFIX + configId,
                context.getString(R.string.stream_config_default));
    }

    public static long getActiveProfileId(Context context) {
        ensureInitialized(context);
        Context app = context.getApplicationContext();
        SharedPreferences meta = meta(app);
        long activeId = meta.getLong(KEY_ACTIVE, DEFAULT_CONFIG_ID);
        if (!getConfigIds(context).contains(activeId)) {
            activeId = DEFAULT_CONFIG_ID;
            meta.edit().putLong(KEY_ACTIVE, activeId).apply();
        }
        return activeId;
    }

    public static long createProfile(Context context, String name) {
        ensureInitialized(context);
        Context app = context.getApplicationContext();
        SharedPreferences meta = meta(app);
        long oldActiveId = meta.getLong(KEY_ACTIVE, DEFAULT_CONFIG_ID);
        if (meta.getBoolean(KEY_INITIALIZED_PREFIX + oldActiveId, false)) {
            snapshotLiveToProfile(app, oldActiveId);
        }

        long configId = meta.getLong(KEY_NEXT_ID, 1L);
        List<Long> ids = parseOrder(meta);
        ids.add(configId);

        suppressSync = true;
        try {
            resetLiveToInitialDefaults(context);
            snapshotLiveToProfile(app, configId);
        }
        finally {
            suppressSync = false;
        }

        meta.edit()
                .putLong(KEY_NEXT_ID, configId + 1)
                .putString(KEY_NAME_PREFIX + configId, name)
                .putBoolean(KEY_INITIALIZED_PREFIX + configId, true)
                .putString(KEY_ORDER, joinOrder(ids))
                .putLong(KEY_ACTIVE, configId)
                .apply();
        return configId;
    }

    public static void renameProfile(Context context, long configId, String name) {
        if (configId == DEFAULT_CONFIG_ID) {
            return;
        }
        ensureInitialized(context);
        meta(context.getApplicationContext()).edit()
                .putString(KEY_NAME_PREFIX + configId, name)
                .apply();
    }

    public static boolean deleteProfile(Context context, long configId) {
        if (configId == DEFAULT_CONFIG_ID) {
            return false;
        }
        ensureInitialized(context);
        Context app = context.getApplicationContext();
        SharedPreferences meta = meta(app);
        List<Long> ids = parseOrder(meta);
        if (!ids.contains(configId)) {
            return false;
        }
        if (meta.getLong(KEY_ACTIVE, DEFAULT_CONFIG_ID) == configId) {
            applyProfile(context, DEFAULT_CONFIG_ID);
        }
        ids.remove(configId);
        profile(app, configId).edit().clear().commit();

        SharedPreferences.Editor editor = meta.edit();
        editor.remove(KEY_NAME_PREFIX + configId)
                .remove(KEY_INITIALIZED_PREFIX + configId)
                .putString(KEY_ORDER, joinOrder(ids));
        for (String key : new ArrayList<>(meta.getAll().keySet())) {
            if (key.startsWith(KEY_PC_PREFIX) && meta.getLong(key, DEFAULT_CONFIG_ID) == configId) {
                editor.remove(key);
            }
            else if (key.startsWith(KEY_APP_PREFIX) && meta.getLong(key, NO_APP_CONFIG_ID) == configId) {
                editor.remove(key);
            }
        }
        editor.commit();
        return true;
    }

    public static boolean applyProfile(Context context, long configId) {
        ensureInitialized(context);
        Context app = context.getApplicationContext();
        SharedPreferences meta = meta(app);
        List<Long> ids = parseOrder(meta);
        if (!ids.contains(configId)) {
            configId = DEFAULT_CONFIG_ID;
        }
        if (!meta.getBoolean(KEY_INITIALIZED_PREFIX + configId, false)) {
            configId = DEFAULT_CONFIG_ID;
            if (!meta.getBoolean(KEY_INITIALIZED_PREFIX + configId, false)) {
                snapshotLiveToProfile(app, configId);
                meta.edit().putBoolean(KEY_INITIALIZED_PREFIX + configId, true).apply();
            }
        }
        long activeId = meta.getLong(KEY_ACTIVE, DEFAULT_CONFIG_ID);
        if (activeId == configId) {
            return false;
        }
        if (meta.getBoolean(KEY_INITIALIZED_PREFIX + activeId, false)) {
            snapshotLiveToProfile(app, activeId);
        }

        SharedPreferences target = profile(app, configId);
        SharedPreferences live = live(app);
        suppressSync = true;
        try {
            SharedPreferences.Editor editor = live.edit();
            for (String key : new ArrayList<>(live.getAll().keySet())) {
                if (isProfileKey(key)) {
                    editor.remove(key);
                }
            }
            for (Map.Entry<String, ?> entry : target.getAll().entrySet()) {
                putValue(editor, entry.getKey(), entry.getValue());
            }
            editor.commit();
            meta.edit().putLong(KEY_ACTIVE, configId).apply();
        }
        finally {
            suppressSync = false;
        }
        return true;
    }

    public static void onRestoreDefaultSettings(Context context, Runnable restoreDefaultsAction) {
        ensureInitialized(context);
        Context app = context.getApplicationContext();
        suppressSync = true;
        try {
            if (restoreDefaultsAction != null) {
                restoreDefaultsAction.run();
            }
            snapshotLiveToProfile(app, DEFAULT_CONFIG_ID);
            meta(app).edit().putLong(KEY_ACTIVE, DEFAULT_CONFIG_ID).apply();
        }
        finally {
            suppressSync = false;
        }
    }

    public static long getComputerConfigId(Context context, String uuid) {
        ensureInitialized(context);
        if (uuid == null) {
            return DEFAULT_CONFIG_ID;
        }
        SharedPreferences meta = meta(context.getApplicationContext());
        long configId = meta.getLong(KEY_PC_PREFIX + uuid, DEFAULT_CONFIG_ID);
        if (configId == DEFAULT_CONFIG_ID) {
            return DEFAULT_CONFIG_ID;
        }
        if (!getConfigIds(context).contains(configId)) {
            meta.edit().remove(KEY_PC_PREFIX + uuid).apply();
            return DEFAULT_CONFIG_ID;
        }
        return configId;
    }

    public static void setComputerConfigId(Context context, String uuid, long configId) {
        if (uuid == null) {
            return;
        }
        ensureInitialized(context);
        SharedPreferences meta = meta(context.getApplicationContext());
        if (configId == DEFAULT_CONFIG_ID || !getConfigIds(context).contains(configId)) {
            meta.edit().remove(KEY_PC_PREFIX + uuid).apply();
        }
        else {
            meta.edit().putLong(KEY_PC_PREFIX + uuid, configId).apply();
        }
    }

    public static void clearComputerConfig(Context context, String uuid) {
        if (uuid == null) {
            return;
        }
        ensureInitialized(context);
        SharedPreferences meta = meta(context.getApplicationContext());
        String appPrefix = KEY_APP_PREFIX + uuid.toLowerCase(Locale.ROOT) + ":";
        SharedPreferences.Editor editor = meta.edit();
        editor.remove(KEY_PC_PREFIX + uuid);
        for (String key : new ArrayList<>(meta.getAll().keySet())) {
            if (key.startsWith(appPrefix)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    private static String appConfigKey(String uuid, int appId) {
        return KEY_APP_PREFIX + uuid.toLowerCase(Locale.ROOT) + ":" + appId;
    }

    public static long getAppConfigId(Context context, String uuid, int appId) {
        ensureInitialized(context);
        if (uuid == null || uuid.trim().isEmpty()) {
            return NO_APP_CONFIG_ID;
        }
        SharedPreferences meta = meta(context.getApplicationContext());
        String key = appConfigKey(uuid, appId);
        if (!meta.contains(key)) {
            return NO_APP_CONFIG_ID;
        }
        long configId = meta.getLong(key, NO_APP_CONFIG_ID);
        if (!getConfigIds(context).contains(configId)) {
            meta.edit().remove(key).apply();
            return NO_APP_CONFIG_ID;
        }
        return configId;
    }

    public static void setAppConfigId(Context context, String uuid, int appId, long configId) {
        if (uuid == null || uuid.trim().isEmpty()) {
            return;
        }
        ensureInitialized(context);
        SharedPreferences meta = meta(context.getApplicationContext());
        String key = appConfigKey(uuid, appId);
        if (!getConfigIds(context).contains(configId)) {
            meta.edit().remove(key).apply();
        }
        else {
            meta.edit().putLong(key, configId).apply();
        }
    }

    public static void applyForComputer(Context context, String uuid) {
        ensureInitialized(context);
        if (uuid == null || uuid.trim().isEmpty()) {
            return;
        }
        long configId = getComputerConfigId(context, uuid);
        applyProfile(context, configId);
    }

    public static void applyForApp(Context context, String uuid, int appId) {
        ensureInitialized(context);
        long appConfigId = getAppConfigId(context, uuid, appId);
        if (appConfigId != NO_APP_CONFIG_ID) {
            applyProfile(context, appConfigId);
            return;
        }
        applyForComputer(context, uuid);
    }
}
