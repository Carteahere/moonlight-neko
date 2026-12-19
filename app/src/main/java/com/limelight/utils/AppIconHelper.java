package com.limelight.utils;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.widget.Toast;

import com.limelight.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

public final class AppIconHelper {
    public static final String PREF_KEY = "app_icon";
    public static final String ICON_MOONLIGHT = "moonlight";
    public static final String ICON_SIMPLE = "simple";
    public static final String ICON_WACROWN = "wacrown";
    public static final String ICON_MOONSAKI = "moonsaki";
    public static final String ICON_CYBER = "cyber";
    public static final String ICON_CUSTOM = "custom";
    public static final int CUSTOM_RESULT_FAILED = 0;
    public static final int CUSTOM_RESULT_PIN_REQUESTED = 1;
    public static final int CUSTOM_RESULT_UPDATED = 2;
    public static final int CUSTOM_RESULT_LEGACY_REQUESTED = 3;
    public static final int CUSTOM_RESULT_SHORTCUT_READY = 4;

    private static final String ACTION_INSTALL_SHORTCUT = "com.android.launcher.action.INSTALL_SHORTCUT";
    private static final String ACTION_UNINSTALL_SHORTCUT = "com.android.launcher.action.UNINSTALL_SHORTCUT";
    private static final String EXTRA_SHORTCUT_DUPLICATE = "duplicate";
    private static final String MIUI_HOME_PACKAGE = "com.miui.home";
    private static final String MIUI_GLOBAL_HOME_PACKAGE = "com.mi.android.globallauncher";

    private static final String COMPONENT_MOONLIGHT = "com.limelight.PcViewMoonlight";
    private static final String COMPONENT_SIMPLE = "com.limelight.PcViewSimple";
    private static final String COMPONENT_WACROWN = "com.limelight.PcViewWacrown";
    private static final String COMPONENT_MOONSAKI = "com.limelight.PcViewMoonSaki";
    private static final String COMPONENT_CYBER = "com.limelight.PcViewCyber";
    private static final String[] BUILT_IN_ICONS = {
            ICON_MOONLIGHT, ICON_SIMPLE, ICON_WACROWN, ICON_MOONSAKI, ICON_CYBER
    };
    private static final String CUSTOM_ICON_FILE_NAME = "custom_app_icon.png";
    private static final String SHORTCUT_PREFS = "app_icon_shortcut";
    private static final String PREF_CUSTOM_SHORTCUT_ID = "custom_shortcut_id";
    private static final String CUSTOM_SHORTCUT_ID_PREFIX = "custom_app_icon_";
    private static final String PREF_LEGACY_SHORTCUT_ACTIVE = "legacy_shortcut_active";
    private static final String PREF_LEGACY_SHORTCUT_LABEL = "legacy_shortcut_label";
    private static final String PREF_LEGACY_SHORTCUT_COMPONENT = "legacy_shortcut_component";
    public static final int ICON_SIZE = 192;
    private static final int MAX_ICON_BYTES = 8 * 1024 * 1024;
    private static final int MAX_SOURCE_DIMENSION = 4096;
    private static final long PIN_FALLBACK_DELAY_MS = 4000;

    private static Handler sMainHandler;
    private static BroadcastReceiver sPinResultReceiver;
    private static Context sPinTrackingContext;
    private static Runnable sPinFallbackRunnable;

    private AppIconHelper() {
    }

    private static SharedPreferences prefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static String getSelectedIcon(Context context) {
        String value = prefs(context).getString(PREF_KEY, ICON_MOONLIGHT);
        if (isBuiltInIcon(value) || ICON_CUSTOM.equals(value)) {
            return value;
        }
        return ICON_MOONLIGHT;
    }

    public static boolean isBuiltInIcon(String value) {
        for (String icon : BUILT_IN_ICONS) {
            if (icon.equals(value)) {
                return true;
            }
        }
        return false;
    }

    public static void setSelectedIcon(Context context, String value) {
        prefs(context).edit().putString(PREF_KEY, value).apply();
    }

    public static File getCustomIconFile(Context context) {
        return new File(context.getFilesDir(), CUSTOM_ICON_FILE_NAME);
    }

    public static boolean hasCustomIcon(Context context) {
        File file = getCustomIconFile(context);
        return file.isFile() && file.length() > 0;
    }

    public static Bitmap loadCustomIcon(Context context) {
        File file = getCustomIconFile(context);
        if (!file.isFile() || file.length() <= 0) {
            return null;
        }
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (bitmap == null) {
            return null;
        }
        return scaleToIconSize(bitmap);
    }

    public static boolean saveCustomIcon(Context context, Bitmap bitmap) {
        if (bitmap == null) {
            return false;
        }
        if (bitmap.getWidth() != ICON_SIZE || bitmap.getHeight() != ICON_SIZE) {
            bitmap = scaleToIconSize(bitmap);
        }
        File target = getCustomIconFile(context);
        File temp = new File(context.getFilesDir(), CUSTOM_ICON_FILE_NAME + ".tmp");
        if (temp.exists()) {
            temp.delete();
        }
        try (FileOutputStream output = new FileOutputStream(temp)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                temp.delete();
                return false;
            }
            output.flush();
        }
        catch (IOException e) {
            temp.delete();
            return false;
        }
        if (target.exists() && !target.delete()) {
            temp.delete();
            return false;
        }
        if (!temp.renameTo(target)) {
            temp.delete();
            return false;
        }
        return true;
    }

    private static boolean isComponentEnabled(PackageManager pm, ComponentName component,
                                               boolean defaultEnabled) {
        int state = pm.getComponentEnabledSetting(component);
        if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
            return defaultEnabled;
        }
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    private static void setComponentEnabled(PackageManager pm, ComponentName component,
                                            boolean enabled, boolean defaultEnabled) {
        if (isComponentEnabled(pm, component, defaultEnabled) == enabled) {
            return;
        }
        pm.setComponentEnabledSetting(component,
                enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }

    private static ComponentName component(Context context, String className) {
        return new ComponentName(context.getPackageName(), className);
    }

    private static String getComponentClass(String type) {
        if (ICON_SIMPLE.equals(type)) {
            return COMPONENT_SIMPLE;
        }
        if (ICON_WACROWN.equals(type)) {
            return COMPONENT_WACROWN;
        }
        if (ICON_MOONSAKI.equals(type)) {
            return COMPONENT_MOONSAKI;
        }
        if (ICON_CYBER.equals(type)) {
            return COMPONENT_CYBER;
        }
        return COMPONENT_MOONLIGHT;
    }

    public static void applyBuiltInIcon(Context context, String type) {
        String selected = isBuiltInIcon(type) ? type : ICON_MOONLIGHT;
        PackageManager pm = context.getPackageManager();
        for (String icon : BUILT_IN_ICONS) {
            ComponentName component = component(context, getComponentClass(icon));
            setComponentEnabled(pm, component, icon.equals(selected),
                    ICON_MOONLIGHT.equals(icon));
        }
    }

    private static ComponentName getEnabledLauncherComponent(Context context) {
        PackageManager pm = context.getPackageManager();
        ComponentName enabled = null;
        for (String icon : BUILT_IN_ICONS) {
            ComponentName component = component(context, getComponentClass(icon));
            if (isComponentEnabled(pm, component, ICON_MOONLIGHT.equals(icon))) {
                if (enabled != null) {
                    applyBuiltInIcon(context, ICON_MOONLIGHT);
                    return component(context, COMPONENT_MOONLIGHT);
                }
                enabled = component;
            }
        }
        if (enabled == null) {
            applyBuiltInIcon(context, ICON_MOONLIGHT);
            return component(context, COMPONENT_MOONLIGHT);
        }
        return enabled;
    }

    public static void syncLauncherIcon(Context context) {
        String selected = getSelectedIcon(context);
        if (isBuiltInIcon(selected)) {
            applyBuiltInIcon(context, selected);
            return;
        }
        getEnabledLauncherComponent(context);
    }

    public static void selectBuiltInIcon(Context context, String type) {
        String normalized = isBuiltInIcon(type) ? type : ICON_MOONLIGHT;
        setSelectedIcon(context, normalized);
        applyBuiltInIcon(context, normalized);
        disableCustomShortcut(context);
    }

    private static SharedPreferences shortcutPrefs(Context context) {
        return context.getSharedPreferences(SHORTCUT_PREFS, Context.MODE_PRIVATE);
    }

    private static boolean isPinShortcutSupported(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return false;
        }
        ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);
        return shortcutManager != null && shortcutManager.isRequestPinShortcutSupported();
    }

    private static boolean hasShortcut(ShortcutManager shortcutManager, String id) {
        for (ShortcutInfo info : shortcutManager.getPinnedShortcuts()) {
            if (id.equals(info.getId())) {
                return true;
            }
        }
        for (ShortcutInfo info : shortcutManager.getDynamicShortcuts()) {
            if (id.equals(info.getId())) {
                return true;
            }
        }
        return false;
    }

    private static void disableCustomShortcut(Context context) {
        cancelPendingPinTracking();
        uninstallLegacyShortcut(context);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        SharedPreferences iconPrefs = shortcutPrefs(context);
        String id = iconPrefs.getString(PREF_CUSTOM_SHORTCUT_ID, null);
        if (id == null) {
            return;
        }
        ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);
        if (shortcutManager != null) {
            try {
                if (hasShortcut(shortcutManager, id)) {
                    shortcutManager.disableShortcuts(Collections.singletonList(id));
                }
                shortcutManager.removeDynamicShortcuts(Collections.singletonList(id));
            }
            catch (RuntimeException ignored) {
            }
        }
        iconPrefs.edit().remove(PREF_CUSTOM_SHORTCUT_ID).apply();
    }

    private static Intent createLauncherIntent(ComponentName launcherComponent) {
        Intent intent = new Intent();
        intent.setComponent(launcherComponent);
        intent.setAction(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return intent;
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.O)
    private static ShortcutInfo buildCustomShortcutInfo(Activity activity, String id,
                                                         CharSequence label, Bitmap iconBitmap,
                                                         ComponentName launcherComponent) {
        return new ShortcutInfo.Builder(activity, id)
                .setActivity(launcherComponent)
                .setIntent(createLauncherIntent(launcherComponent))
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(Icon.createWithAdaptiveBitmap(iconBitmap))
                .build();
    }

    private static Handler getMainHandler() {
        if (sMainHandler == null) {
            sMainHandler = new Handler(Looper.getMainLooper());
        }
        return sMainHandler;
    }

    private static void cancelPendingPinTracking() {
        if (sPinResultReceiver != null && sPinTrackingContext != null) {
            try {
                sPinTrackingContext.unregisterReceiver(sPinResultReceiver);
            }
            catch (RuntimeException ignored) {
            }
        }
        sPinResultReceiver = null;
        sPinTrackingContext = null;
        if (sPinFallbackRunnable != null) {
            getMainHandler().removeCallbacks(sPinFallbackRunnable);
            sPinFallbackRunnable = null;
        }
    }

    private static boolean isShortcutPinned(Context context, String id) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return false;
        }
        ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);
        if (shortcutManager == null) {
            return false;
        }
        try {
            for (ShortcutInfo info : shortcutManager.getPinnedShortcuts()) {
                if (id.equals(info.getId())) {
                    return true;
                }
            }
        }
        catch (RuntimeException ignored) {
        }
        return false;
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.O)
    private static boolean requestPinnedShortcut(final Activity activity,
                                                 ShortcutManager shortcutManager,
                                                 ShortcutInfo shortcutInfo,
                                                 final String shortcutId) {
        cancelPendingPinTracking();
        final Context appContext = activity.getApplicationContext();
        final String action = appContext.getPackageName() + ".action.APP_ICON_PIN_RESULT";
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                cancelPendingPinTracking();
                Toast.makeText(appContext, R.string.icon_custom_pinned,
                        Toast.LENGTH_SHORT).show();
            }
        };
        IntentFilter filter = new IntentFilter(action);
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
            }
            else {
                appContext.registerReceiver(receiver, filter);
            }
        }
        catch (RuntimeException e) {
            return false;
        }
        sPinResultReceiver = receiver;
        sPinTrackingContext = appContext;

        Intent resultIntent = new Intent(action);
        resultIntent.setPackage(appContext.getPackageName());
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            pendingFlags |= PendingIntent.FLAG_MUTABLE;
        }
        PendingIntent resultPendingIntent = PendingIntent.getBroadcast(appContext,
                shortcutId.hashCode(), resultIntent, pendingFlags);
        boolean requested;
        try {
            requested = shortcutManager.requestPinShortcut(shortcutInfo,
                    resultPendingIntent.getIntentSender());
        }
        catch (RuntimeException e) {
            requested = false;
        }
        if (!requested) {
            cancelPendingPinTracking();
            return false;
        }
        Runnable fallback = new Runnable() {
            @Override
            public void run() {
                sPinFallbackRunnable = null;
                if (!isShortcutPinned(appContext, shortcutId)) {
                    Toast.makeText(appContext, R.string.icon_custom_shortcut_ready,
                            Toast.LENGTH_LONG).show();
                }
            }
        };
        sPinFallbackRunnable = fallback;
        getMainHandler().postDelayed(fallback, PIN_FALLBACK_DELAY_MS);
        return true;
    }

    private static String getDefaultHomePackage(Context context) {
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo info = context.getPackageManager()
                    .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            if (info != null && info.activityInfo != null) {
                return info.activityInfo.packageName;
            }
        }
        catch (RuntimeException ignored) {
        }
        return null;
    }

    private static boolean hasBroadcastReceiver(Context context, String action) {
        try {
            List<ResolveInfo> receivers = context.getPackageManager()
                    .queryBroadcastReceivers(new Intent(action), 0);
            return receivers != null && !receivers.isEmpty();
        }
        catch (RuntimeException ignored) {
            return false;
        }
    }

    private static String getLegacyReceiverPackage(Context context) {
        try {
            List<ResolveInfo> receivers = context.getPackageManager()
                    .queryBroadcastReceivers(new Intent(ACTION_INSTALL_SHORTCUT), 0);
            if (receivers != null) {
                for (ResolveInfo info : receivers) {
                    if (info.activityInfo != null && info.activityInfo.packageName != null) {
                        return info.activityInfo.packageName;
                    }
                }
            }
        }
        catch (RuntimeException ignored) {
        }
        return null;
    }

    private static boolean hasLegacyShortcutReceiver(Context context) {
        return getLegacyReceiverPackage(context) != null;
    }

    private static boolean isMiuiHome(Context context) {
        String homePackage = getDefaultHomePackage(context);
        if (MIUI_HOME_PACKAGE.equals(homePackage)
                || MIUI_GLOBAL_HOME_PACKAGE.equals(homePackage)) {
            return true;
        }
        String receiverPackage = getLegacyReceiverPackage(context);
        return MIUI_HOME_PACKAGE.equals(receiverPackage)
                || MIUI_GLOBAL_HOME_PACKAGE.equals(receiverPackage);
    }

    private static boolean isLegacyShortcutSupported(Context context) {
        return hasLegacyShortcutReceiver(context);
    }

    private static boolean preferLegacyShortcut(Context context) {
        return isMiuiHome(context) && hasLegacyShortcutReceiver(context);
    }

    private static String findLegacyReceiverPackage(Context context) {
        String receiverPackage = getLegacyReceiverPackage(context);
        return receiverPackage != null ? receiverPackage : getDefaultHomePackage(context);
    }

    private static void uninstallLegacyShortcut(Context context) {
        SharedPreferences iconPrefs = shortcutPrefs(context);
        if (!iconPrefs.getBoolean(PREF_LEGACY_SHORTCUT_ACTIVE, false)) {
            return;
        }
        String label = iconPrefs.getString(PREF_LEGACY_SHORTCUT_LABEL, null);
        String componentValue = iconPrefs.getString(PREF_LEGACY_SHORTCUT_COMPONENT, null);
        ComponentName component = componentValue != null
                ? ComponentName.unflattenFromString(componentValue) : null;
        if (component == null) {
            component = getEnabledLauncherComponent(context);
        }
        if (label != null && component != null) {
            Intent uninstallIntent = new Intent(ACTION_UNINSTALL_SHORTCUT);
            uninstallIntent.putExtra(Intent.EXTRA_SHORTCUT_INTENT,
                    createLauncherIntent(component));
            uninstallIntent.putExtra(Intent.EXTRA_SHORTCUT_NAME, label);
            String targetPackage = findLegacyReceiverPackage(context);
            if (targetPackage != null) {
                uninstallIntent.setPackage(targetPackage);
            }
            try {
                context.sendBroadcast(uninstallIntent);
            }
            catch (RuntimeException ignored) {
            }
        }
        iconPrefs.edit()
                .remove(PREF_LEGACY_SHORTCUT_ACTIVE)
                .remove(PREF_LEGACY_SHORTCUT_LABEL)
                .remove(PREF_LEGACY_SHORTCUT_COMPONENT)
                .apply();
    }

    private static boolean addLegacyCustomIcon(Context context, Bitmap iconBitmap) {
        if (!isLegacyShortcutSupported(context)) {
            return false;
        }
        uninstallLegacyShortcut(context);
        PackageManager pm = context.getPackageManager();
        ComponentName launcherComponent = getEnabledLauncherComponent(context);
        CharSequence label = context.getApplicationInfo().loadLabel(pm);
        Intent installIntent = new Intent(ACTION_INSTALL_SHORTCUT);
        installIntent.putExtra(Intent.EXTRA_SHORTCUT_INTENT,
                createLauncherIntent(launcherComponent));
        installIntent.putExtra(Intent.EXTRA_SHORTCUT_NAME, label.toString());
        installIntent.putExtra(Intent.EXTRA_SHORTCUT_ICON,
                scaleToIconSize(iconBitmap));
        boolean canUninstall = hasBroadcastReceiver(context, ACTION_UNINSTALL_SHORTCUT);
        installIntent.putExtra(EXTRA_SHORTCUT_DUPLICATE, !canUninstall);
        String targetPackage = findLegacyReceiverPackage(context);
        if (targetPackage != null) {
            installIntent.setPackage(targetPackage);
        }
        try {
            context.sendBroadcast(installIntent);
        }
        catch (RuntimeException e) {
            return false;
        }
        shortcutPrefs(context).edit()
                .putBoolean(PREF_LEGACY_SHORTCUT_ACTIVE, true)
                .putString(PREF_LEGACY_SHORTCUT_LABEL, label.toString())
                .putString(PREF_LEGACY_SHORTCUT_COMPONENT, launcherComponent.flattenToString())
                .apply();
        setSelectedIcon(context, ICON_CUSTOM);
        return true;
    }

    private static void removeDynamicShortcut(Context context, String id) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || id == null) {
            return;
        }
        ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);
        if (shortcutManager == null) {
            return;
        }
        try {
            shortcutManager.removeDynamicShortcuts(Collections.singletonList(id));
        }
        catch (RuntimeException ignored) {
        }
    }

    public static int selectCustomIcon(Activity activity, Bitmap iconBitmap) {
        if (iconBitmap == null) {
            return CUSTOM_RESULT_FAILED;
        }
        if (iconBitmap.getWidth() != ICON_SIZE || iconBitmap.getHeight() != ICON_SIZE) {
            iconBitmap = scaleToIconSize(iconBitmap);
        }
        boolean legacyPreferred = preferLegacyShortcut(activity);
        boolean legacySupported = isLegacyShortcutSupported(activity);
        boolean pinSupported = isPinShortcutSupported(activity);
        boolean dynamicReady = false;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ShortcutManager shortcutManager = activity.getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                PackageManager pm = activity.getPackageManager();
                CharSequence label = activity.getApplicationInfo().loadLabel(pm);
                ComponentName launcherComponent = getEnabledLauncherComponent(activity);
                SharedPreferences iconPrefs = shortcutPrefs(activity);
                String existingId = iconPrefs.getString(PREF_CUSTOM_SHORTCUT_ID, null);

                if (pinSupported && existingId != null
                        && isShortcutPinned(activity, existingId)) {
                    ShortcutInfo updated = buildCustomShortcutInfo(activity, existingId,
                            label, iconBitmap, launcherComponent);
                    try {
                        if (shortcutManager.updateShortcuts(Collections.singletonList(updated))) {
                            uninstallLegacyShortcut(activity);
                            setSelectedIcon(activity, ICON_CUSTOM);
                            return CUSTOM_RESULT_UPDATED;
                        }
                    }
                    catch (RuntimeException ignored) {
                    }
                }

                if (existingId != null) {
                    removeDynamicShortcut(activity, existingId);
                }
                String newId = CUSTOM_SHORTCUT_ID_PREFIX + System.currentTimeMillis();
                ShortcutInfo shortcutInfo = buildCustomShortcutInfo(activity, newId, label,
                        iconBitmap, launcherComponent);
                try {
                    dynamicReady = shortcutManager.addDynamicShortcuts(
                            Collections.singletonList(shortcutInfo));
                }
                catch (RuntimeException ignored) {
                }
                if (dynamicReady) {
                    iconPrefs.edit().putString(PREF_CUSTOM_SHORTCUT_ID, newId).apply();
                }

                if (!legacyPreferred && pinSupported) {
                    if (requestPinnedShortcut(activity, shortcutManager, shortcutInfo, newId)) {
                        iconPrefs.edit().putString(PREF_CUSTOM_SHORTCUT_ID, newId).apply();
                        uninstallLegacyShortcut(activity);
                        setSelectedIcon(activity, ICON_CUSTOM);
                        return CUSTOM_RESULT_PIN_REQUESTED;
                    }
                    // Pinned shortcut request failed; keep the dynamic shortcut as fallback.
                }
            }
        }

        if (legacySupported && addLegacyCustomIcon(activity, iconBitmap)) {
            return CUSTOM_RESULT_LEGACY_REQUESTED;
        }
        if (dynamicReady) {
            setSelectedIcon(activity, ICON_CUSTOM);
            return CUSTOM_RESULT_SHORTCUT_READY;
        }
        return CUSTOM_RESULT_FAILED;
    }

    public static boolean isCustomShortcutSupported(Context context) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                || isLegacyShortcutSupported(context);
    }

    public static void resetToDefault(Context context) {
        disableCustomShortcut(context);
        setSelectedIcon(context, ICON_MOONLIGHT);
        applyBuiltInIcon(context, ICON_MOONLIGHT);
        File customFile = getCustomIconFile(context);
        if (customFile.exists()) {
            customFile.delete();
        }
    }

    public static Bitmap decodePng(InputStream input) throws IOException {
        if (input == null) {
            throw new IOException("No input stream");
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > MAX_ICON_BYTES) {
                throw new IOException("Icon file is too large");
            }
            output.write(buffer, 0, read);
        }
        return decodePng(output.toByteArray());
    }

    public static Bitmap decodePng(byte[] data) throws IOException {
        if (data == null || !isPngSignature(data, 0, data.length)) {
            throw new IOException("Invalid PNG file");
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        int width = bounds.outWidth;
        int height = bounds.outHeight;
        if (width <= 0 || height <= 0
                || width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION) {
            throw new IOException("Invalid PNG dimensions");
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        int sampleSize = 1;
        while (width / (sampleSize * 2) >= ICON_SIZE
                && height / (sampleSize * 2) >= ICON_SIZE) {
            sampleSize *= 2;
        }
        options.inSampleSize = sampleSize;
        Bitmap decoded = null;
        try {
            decoded = BitmapFactory.decodeByteArray(data, 0, data.length, options);
        }
        catch (RuntimeException ignored) {
        }
        if (decoded == null) {
            throw new IOException("Unable to decode PNG");
        }
        return scaleToIconSize(decoded);
    }

    private static Bitmap scaleToIconSize(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= 0 || height <= 0) {
            return bitmap;
        }
        if (width == ICON_SIZE && height == ICON_SIZE) {
            return bitmap;
        }
        Bitmap result = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        float scale = Math.min((float) ICON_SIZE / width, (float) ICON_SIZE / height);
        int targetWidth = Math.max(1, Math.round(width * scale));
        int targetHeight = Math.max(1, Math.round(height * scale));
        int left = (ICON_SIZE - targetWidth) / 2;
        int top = (ICON_SIZE - targetHeight) / 2;
        canvas.drawBitmap(bitmap, new Rect(0, 0, width, height),
                new Rect(left, top, left + targetWidth, top + targetHeight), paint);
        return result;
    }

    private static boolean isPngSignature(byte[] data, int offset, int length) {
        if (length < 8 || offset < 0 || offset + 8 > data.length) {
            return false;
        }
        return (data[offset] & 0xFF) == 0x89
                && data[offset + 1] == 0x50
                && data[offset + 2] == 0x4E
                && data[offset + 3] == 0x47
                && data[offset + 4] == 0x0D
                && data[offset + 5] == 0x0A
                && data[offset + 6] == 0x1A
                && data[offset + 7] == 0x0A;
    }
}
