package com.limelight.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;
import android.widget.Toast;

import com.limelight.R;
import com.limelight.computers.ComputerDatabaseManager;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.wol.WakeOnLanSender;
import com.limelight.utils.ComputerIconHelper;

import java.io.File;
import java.io.IOException;

public class WolWidgetProvider extends AppWidgetProvider {
    static final String PREFS_NAME = "wol_widget_prefs";
    static final String PREF_PC_UUID_PREFIX = "pc_uuid_";
    static final String PREF_PC_NAME_PREFIX = "pc_name_";
    static final String PREF_PC_MODE_PREFIX = "pc_mode_";
    private static final String ACTION_WAKE = "com.limelight.widget.action.WOL_WAKE";
    private static final String ACTION_START = "com.limelight.widget.action.WOL_START";
    private static final int BACKGROUND_COLOR = 0xFF303030;

    protected boolean isStartMode() {
        return false;
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        for (int appWidgetId : appWidgetIds) {
            editor.remove(PREF_PC_UUID_PREFIX + appWidgetId);
            editor.remove(PREF_PC_NAME_PREFIX + appWidgetId);
            editor.remove(PREF_PC_MODE_PREFIX + appWidgetId);
        }
        editor.apply();
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        final String action = intent.getAction();
        if (!ACTION_WAKE.equals(action) && !ACTION_START.equals(action)) {
            super.onReceive(context, intent);
            return;
        }

        final int appWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return;
        }

        final boolean startRequested = ACTION_START.equals(action);
        final Context appContext = context.getApplicationContext();
        final BroadcastReceiver.PendingResult pendingResult = goAsync();
        final Handler mainHandler = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                int messageRes = 0;
                String pcName = null;
                ComputerDatabaseManager dbManager = null;
                try {
                    String uuid = getWidgetComputerUuid(appContext, appWidgetId);
                    if (uuid == null) {
                        return;
                    }

                    dbManager = new ComputerDatabaseManager(appContext);
                    ComputerDetails computer = dbManager.getComputerByUUID(uuid);
                    if (computer == null) {
                        messageRes = R.string.wol_widget_pc_missing;
                    } else if (!hasAnyAddress(computer)) {
                        messageRes = R.string.wol_fail;
                    } else {
                        pcName = computer.name;
                        try {
                            WakeOnLanSender.sendWolPacket(computer);
                            if (!startRequested) {
                                messageRes = R.string.wol_waking_pc;
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                            messageRes = R.string.wol_fail;
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    messageRes = R.string.wol_fail;
                } finally {
                    if (dbManager != null) {
                        dbManager.close();
                    }
                    final int toastRes = messageRes;
                    final String toastPcName = pcName;
                    if (toastRes != 0) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(appContext, toastRes, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                    if (startRequested && toastPcName != null) {
                        Intent trampoline = new Intent(appContext, com.limelight.ShortcutTrampoline.class);
                        trampoline.putExtra(com.limelight.AppView.NAME_EXTRA, toastPcName);
                        trampoline.putExtra(com.limelight.AppView.UUID_EXTRA,
                                getWidgetComputerUuid(appContext, appWidgetId));
                        trampoline.setAction(Intent.ACTION_DEFAULT);
                        trampoline.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            appContext.startActivity(trampoline);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    pendingResult.finish();
                }
            }
        }).start();
    }

    private static boolean hasAnyAddress(ComputerDetails computer) {
        return computer.localAddress != null
                || computer.remoteAddress != null
                || computer.manualAddress != null
                || computer.ipv6Address != null;
    }

    static void saveWidgetComputer(Context context, int appWidgetId, String uuid, String name) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(PREF_PC_UUID_PREFIX + appWidgetId, uuid)
                .putString(PREF_PC_NAME_PREFIX + appWidgetId, name == null ? "" : name)
                .apply();
    }

    static void saveWidgetMode(Context context, int appWidgetId, String mode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(PREF_PC_MODE_PREFIX + appWidgetId,
                        WolWidgetConfigureActivity.MODE_START.equals(mode)
                                ? WolWidgetConfigureActivity.MODE_START
                                : WolWidgetConfigureActivity.MODE_WAKE)
                .apply();
    }

    static String getWidgetMode(Context context, int appWidgetId) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PREF_PC_MODE_PREFIX + appWidgetId, WolWidgetConfigureActivity.MODE_WAKE);
    }

    static String getWidgetComputerUuid(Context context, int appWidgetId) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PREF_PC_UUID_PREFIX + appWidgetId, null);
    }

    static String getWidgetComputerName(Context context, int appWidgetId) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PREF_PC_NAME_PREFIX + appWidgetId, "");
    }

    public static void updateWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        updateWidget(context, appWidgetManager, appWidgetId, WolWidgetProvider.class);
    }

    static void updateWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId,
                             Class<? extends WolWidgetProvider> providerClass) {
        String uuid = getWidgetComputerUuid(context, appWidgetId);
        String name = getWidgetComputerName(context, appWidgetId);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_wol);

        if (uuid == null) {
            String label = context.getString(R.string.wol_widget_name);
            views.setImageViewResource(R.id.wol_widget_icon, R.drawable.ic_computer);
            views.setTextViewText(R.id.wol_widget_label, label);
            views.setContentDescription(R.id.wol_widget_root, label);
            views.setOnClickPendingIntent(R.id.wol_widget_root,
                    createConfigurePendingIntent(context, appWidgetId, providerClass));
        } else {
            String label = name == null || name.trim().isEmpty()
                    ? context.getString(R.string.wol_widget_name) : name;
            int iconSize = Math.min(Math.max(Math.round(56 * context.getResources().getDisplayMetrics().density), 96), 192);
            Bitmap icon = loadComputerIcon(context, name, iconSize);
            if (icon != null) {
                views.setImageViewBitmap(R.id.wol_widget_icon, icon);
            } else {
                views.setImageViewResource(R.id.wol_widget_icon, R.drawable.ic_computer);
            }
            views.setTextViewText(R.id.wol_widget_label, label);
            views.setContentDescription(R.id.wol_widget_root, label);
            if (WolWidgetConfigureActivity.MODE_START.equals(getWidgetMode(context, appWidgetId))) {
                views.setOnClickPendingIntent(R.id.wol_widget_root,
                        createStartPendingIntent(context, appWidgetId, providerClass));
            } else {
                views.setOnClickPendingIntent(R.id.wol_widget_root,
                        createWakePendingIntent(context, appWidgetId, providerClass));
            }
        }

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    public static void updateWidgetsForProvider(Context context, AppWidgetManager appWidgetManager,
                                                Class<? extends WolWidgetProvider> providerClass) {
        ComponentName provider = new ComponentName(context, providerClass);
        for (int appWidgetId : appWidgetManager.getAppWidgetIds(provider)) {
            updateWidget(context, appWidgetManager, appWidgetId, providerClass);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        updateWidgetsForProvider(context, appWidgetManager, WolWidgetProvider.class);
        updateWidgetsForProvider(context, appWidgetManager, WolStartWidgetProvider.class);
    }

    public static void onComputerRemoved(Context context, String uuid) {
        if (uuid == null) {
            return;
        }
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        SharedPreferences preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = preferences.edit();
        Class<? extends WolWidgetProvider>[] providers = new Class[]{
                WolWidgetProvider.class, WolStartWidgetProvider.class};
        for (Class<? extends WolWidgetProvider> providerClass : providers) {
            ComponentName provider = new ComponentName(context, providerClass);
            for (int appWidgetId : appWidgetManager.getAppWidgetIds(provider)) {
                if (uuid.equals(preferences.getString(PREF_PC_UUID_PREFIX + appWidgetId, null))) {
                    editor.remove(PREF_PC_UUID_PREFIX + appWidgetId);
                    editor.remove(PREF_PC_NAME_PREFIX + appWidgetId);
                    editor.remove(PREF_PC_MODE_PREFIX + appWidgetId);
                }
            }
        }
        editor.apply();
        updateAllWidgets(context);
    }

    public static Bitmap loadComputerIcon(Context context, String deviceName, int sizePx) {
        if (deviceName == null || sizePx <= 0) {
            return null;
        }
        File iconFile = ComputerIconHelper.getIconFile(context, deviceName);
        if (iconFile == null) {
            return null;
        }

        Bitmap source = ComputerIconHelper.loadIconBitmap(iconFile, sizePx);
        if (source == null) {
            return null;
        }

        try {
            return createWidgetStyleIcon(source, sizePx);
        } catch (Exception e) {
            return null;
        } finally {
            source.recycle();
        }
    }

    public static Bitmap createWidgetStyleIcon(Bitmap source, int sizePx) {
        if (source == null || sizePx <= 0) {
            return null;
        }

        Bitmap safeSource = source;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && source.getConfig() == Bitmap.Config.HARDWARE) {
            try {
                Bitmap copied = source.copy(Bitmap.Config.ARGB_8888, false);
                if (copied == null) {
                    return null;
                }
                safeSource = copied;
            } catch (Exception e) {
                return null;
            }
        }

        Bitmap output;
        try {
            output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        } catch (Exception e) {
            if (safeSource != source) {
                safeSource.recycle();
            }
            return null;
        }

        Canvas canvas = new Canvas(output);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        paint.setColor(BACKGROUND_COLOR);
        float radius = sizePx * 0.22f;
        canvas.drawRoundRect(new RectF(0, 0, sizePx, sizePx), radius, radius, paint);
        paint.setAlpha(255);

        float inset = sizePx * 0.12f;
        float inner = sizePx - inset * 2;
        float scale = Math.min(inner / safeSource.getWidth(), inner / safeSource.getHeight());
        float width = safeSource.getWidth() * scale;
        float height = safeSource.getHeight() * scale;
        float left = (sizePx - width) / 2f;
        float top = (sizePx - height) / 2f;
        try {
            canvas.drawBitmap(safeSource, null, new RectF(left, top, left + width, top + height), paint);
        } catch (Exception e) {
            output.recycle();
            if (safeSource != source) {
                safeSource.recycle();
            }
            return null;
        }
        if (safeSource != source) {
            safeSource.recycle();
        }
        return output;
    }

    private static PendingIntent createWakePendingIntent(Context context, int appWidgetId,
                                                         Class<? extends WolWidgetProvider> providerClass) {
        Intent intent = new Intent(context, providerClass);
        intent.setAction(ACTION_WAKE);
        intent.setData(Uri.parse("moonlight://wol-widget/wake/" + appWidgetId));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getBroadcast(context, appWidgetId, intent, getPendingIntentFlags());
    }

    private static PendingIntent createStartPendingIntent(Context context, int appWidgetId,
                                                          Class<? extends WolWidgetProvider> providerClass) {
        Intent intent = new Intent(context, providerClass);
        intent.setAction(ACTION_START);
        intent.setData(Uri.parse("moonlight://wol-widget/start/" + appWidgetId));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getBroadcast(context, appWidgetId, intent, getPendingIntentFlags());
    }

    private static PendingIntent createConfigurePendingIntent(Context context, int appWidgetId,
                                                              Class<? extends WolWidgetProvider> providerClass) {
        Intent intent;
        if (WolStartWidgetProvider.class.equals(providerClass)) {
            intent = new Intent(context, WolStartWidgetConfigureActivity.class);
        } else {
            intent = new Intent(context, WolWidgetConfigureActivity.class);
        }
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
        intent.setData(Uri.parse("moonlight://wol-widget/configure/" + appWidgetId));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getActivity(context, appWidgetId, intent, getPendingIntentFlags());
    }

    private static int getPendingIntentFlags() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return flags;
    }
}
