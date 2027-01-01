package com.limelight.utils;

import android.annotation.TargetApi;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Process;
import android.preference.PreferenceManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class CrashReporter {
    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = "moonlight-neko.log";
    private static final String CRASH_DIR = "crash_reports";
    private static final String CRASH_FILE_PREFIX = "crash-";
    private static final String CRASH_FILE_SUFFIX = ".txt";
    private static final String PREF_LAST_HANDLED_CRASH_TIME = "debug_last_handled_crash_time";
    private static final String PREF_DEBUG_ENABLED_SINCE = "debug_enabled_since";
    private static final int MAX_STORED_REPORTS = 20;
    private static final int MAX_LOG_TAIL_CHARS = 32 * 1024;
    private static final int MAX_TRACE_CHARS = 128 * 1024;
    private static final long JAVA_CRASH_DEDUP_WINDOW_MS = 5000;
    private static final long REPORT_TIME_MARGIN_MS = 2000;

    private static Thread.UncaughtExceptionHandler previousHandler;
    private static boolean installed;
    private static boolean handlingCrash;
    private static Context appContext;

    private CrashReporter() {
    }

    public static synchronized void install(Context context) {
        appContext = context.getApplicationContext();
        if (installed) {
            return;
        }
        previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable throwable) {
                handleUncaughtException(thread, throwable);
            }
        });
        installed = true;
    }

    public static synchronized void uninstall() {
        if (!installed) {
            return;
        }
        Thread.setDefaultUncaughtExceptionHandler(previousHandler);
        previousHandler = null;
        installed = false;
        handlingCrash = false;
    }

    private static void handleUncaughtException(Thread thread, Throwable throwable) {
        Thread.UncaughtExceptionHandler handler = previousHandler;
        if (handlingCrash) {
            if (handler != null) {
                handler.uncaughtException(thread, throwable);
            }
            return;
        }
        handlingCrash = true;
        try {
            Context context = appContext;
            if (context != null) {
                DebugLogger.flush();
                long now = System.currentTimeMillis();
                String content = buildJavaCrashReport(context, thread, throwable, now);
                File report = writeReport(context, now, content);
                if (report != null) {
                    markCrashHandled(context, now + JAVA_CRASH_DEDUP_WINDOW_MS);
                }
            }
        } catch (Throwable ignored) {
        }
        if (handler != null) {
            handler.uncaughtException(thread, throwable);
        } else {
            Process.killProcess(Process.myPid());
            System.exit(10);
        }
    }

    private static void markCrashHandled(Context context, long timestamp) {
        try {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            long lastHandled = getLongPreference(prefs, PREF_LAST_HANDLED_CRASH_TIME, 0L);
            if (timestamp > lastHandled) {
                prefs.edit().putLong(PREF_LAST_HANDLED_CRASH_TIME, timestamp).commit();
            }
        } catch (Throwable ignored) {
        }
    }

    private static long getLongPreference(SharedPreferences prefs, String key, long defaultValue) {
        try {
            return prefs.getLong(key, defaultValue);
        } catch (ClassCastException e) {
            Object value = prefs.getAll().get(key);
            long restored = defaultValue;
            if (value instanceof Number) {
                restored = ((Number) value).longValue();
            }
            prefs.edit().putLong(key, restored).apply();
            return restored;
        }
    }

    private static long getEnabledSince(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        long since = getLongPreference(prefs, PREF_DEBUG_ENABLED_SINCE, 0L);
        if (since <= 0L) {
            since = System.currentTimeMillis();
            prefs.edit().putLong(PREF_DEBUG_ENABLED_SINCE, since).apply();
        }
        return since;
    }

    public static void ensureEnabledSince(Context context) {
        getEnabledSince(context);
    }

    public static void clearEnabledSince(Context context) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .remove(PREF_DEBUG_ENABLED_SINCE).apply();
    }

    public static File getCrashDir(Context context) {
        File dir = new File(context.getFilesDir(), CRASH_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File[] getCrashReportFiles(Context context) {
        File dir = getCrashDir(context);
        File[] files = dir.listFiles();
        if (files == null) {
            return new File[0];
        }
        List<File> reports = new ArrayList<>();
        for (File file : files) {
            if (file.isFile() && file.length() > 0
                    && file.getName().startsWith(CRASH_FILE_PREFIX)
                    && file.getName().endsWith(CRASH_FILE_SUFFIX)) {
                reports.add(file);
            }
        }
        Collections.sort(reports, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getName().compareTo(right.getName());
            }
        });
        return reports.toArray(new File[0]);
    }

    public static boolean hasCrashReports(Context context) {
        return getCrashReportFiles(context).length > 0;
    }

    public static void clearReports(Context context) {
        File[] files = getCrashDir(context).listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isFile()) {
                file.delete();
            }
        }
    }

    public static void captureHistoricalExitInfo(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return;
        }
        ExitInfoCollector.capture(context);
    }

    @TargetApi(Build.VERSION_CODES.R)
    private static final class ExitInfoCollector {
        private ExitInfoCollector() {
        }

        static void capture(Context context) {
            final Context app = context.getApplicationContext();
            try {
                ActivityManager activityManager =
                        (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
                if (activityManager == null) {
                    return;
                }
                List<ApplicationExitInfo> infos =
                        activityManager.getHistoricalProcessExitReasons(app.getPackageName(), 0, 20);
                if (infos == null || infos.isEmpty()) {
                    return;
                }
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
                long lastHandled = getLongPreference(prefs, PREF_LAST_HANDLED_CRASH_TIME, 0L);
                long enabledSince = getEnabledSince(app) - REPORT_TIME_MARGIN_MS;
                long now = System.currentTimeMillis();
                long newestHandled = lastHandled;

                List<ApplicationExitInfo> sorted = new ArrayList<>(infos);
                Collections.sort(sorted, new Comparator<ApplicationExitInfo>() {
                    @Override
                    public int compare(ApplicationExitInfo left, ApplicationExitInfo right) {
                        return Long.compare(left.getTimestamp(), right.getTimestamp());
                    }
                });

                for (ApplicationExitInfo info : sorted) {
                    long timestamp = info.getTimestamp();
                    if (timestamp <= lastHandled || timestamp < enabledSince || timestamp > now) {
                        continue;
                    }
                    int reason = info.getReason();
                    if (reason != ApplicationExitInfo.REASON_CRASH
                            && reason != ApplicationExitInfo.REASON_CRASH_NATIVE
                            && reason != ApplicationExitInfo.REASON_ANR
                            && reason != ApplicationExitInfo.REASON_SIGNALED) {
                        continue;
                    }
                    String content = buildExitInfoReport(app, info, timestamp);
                    File report = writeReport(app, timestamp, content);
                    if (report != null && timestamp > newestHandled) {
                        newestHandled = timestamp;
                    }
                }
                if (newestHandled != lastHandled) {
                    prefs.edit().putLong(PREF_LAST_HANDLED_CRASH_TIME, newestHandled).apply();
                }
            } catch (Throwable ignored) {
            }
        }

        private static String buildExitInfoReport(Context context, ApplicationExitInfo info, long timestamp) {
            StringBuilder builder = new StringBuilder();
            builder.append("==== Moonlight Neko Crash Report ====\n");
            builder.append("Type: ").append(reasonToString(info.getReason())).append("\n");
            appendCommonHeader(builder, context, timestamp);
            builder.append("Process: ").append(info.getProcessName()).append("\n");
            if (info.getDescription() != null && !info.getDescription().isEmpty()) {
                builder.append("Description: ").append(info.getDescription()).append("\n");
            }
            builder.append("Status: ").append(info.getStatus()).append("\n");
            builder.append("Importance: ").append(info.getImportance()).append("\n");
            builder.append("\nTrace:\n");
            String trace = readTrace(info);
            if (trace == null || trace.isEmpty()) {
                builder.append("(No trace available)\n");
            } else {
                if (trace.length() > MAX_TRACE_CHARS) {
                    trace = trace.substring(0, MAX_TRACE_CHARS);
                }
                builder.append(trace);
                if (!trace.endsWith("\n")) {
                    builder.append('\n');
                }
            }
            appendRecentLog(builder, context);
            return DebugLogger.sanitizeSensitiveInfo(builder.toString());
        }

        private static String reasonToString(int reason) {
            if (reason == ApplicationExitInfo.REASON_CRASH) {
                return "Java crash";
            }
            if (reason == ApplicationExitInfo.REASON_CRASH_NATIVE) {
                return "Native crash";
            }
            if (reason == ApplicationExitInfo.REASON_ANR) {
                return "ANR";
            }
            if (reason == ApplicationExitInfo.REASON_SIGNALED) {
                return "Signaled";
            }
            return "Exit reason " + reason;
        }

        private static String readTrace(ApplicationExitInfo info) {
            InputStream inputStream = null;
            try {
                inputStream = info.getTraceInputStream();
                if (inputStream == null) {
                    return null;
                }
                StringBuilder builder = new StringBuilder();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                char[] buffer = new char[4096];
                int length;
                while ((length = reader.read(buffer)) > 0 && builder.length() < MAX_TRACE_CHARS) {
                    builder.append(buffer, 0, Math.min(length, MAX_TRACE_CHARS - builder.length()));
                }
                return builder.toString();
            } catch (Throwable ignored) {
                return null;
            } finally {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
    }

    private static File writeReport(Context context, long timestamp, String content) {
        try {
            File dir = getCrashDir(context);
            String name = CRASH_FILE_PREFIX
                    + new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(new Date(timestamp))
                    + CRASH_FILE_SUFFIX;
            File file = new File(dir, name);
            int suffix = 1;
            while (file.exists()) {
                file = new File(dir, CRASH_FILE_PREFIX
                        + new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(new Date(timestamp))
                        + "-" + suffix + CRASH_FILE_SUFFIX);
                suffix++;
            }
            FileOutputStream fos = new FileOutputStream(file);
            try {
                OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
                writer.write(content);
                writer.flush();
                fos.getFD().sync();
            } finally {
                fos.close();
            }
            pruneOldReports(dir);
            return file;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void pruneOldReports(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length <= MAX_STORED_REPORTS) {
            return;
        }
        List<File> reports = new ArrayList<>();
        for (File file : files) {
            if (file.isFile() && file.getName().startsWith(CRASH_FILE_PREFIX)) {
                reports.add(file);
            }
        }
        Collections.sort(reports, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getName().compareTo(right.getName());
            }
        });
        int removeCount = reports.size() - MAX_STORED_REPORTS;
        for (int i = 0; i < removeCount; i++) {
            reports.get(i).delete();
        }
    }

    private static String buildJavaCrashReport(Context context, Thread thread, Throwable throwable, long time) {
        StringBuilder builder = new StringBuilder();
        builder.append("==== Moonlight Neko Crash Report ====\n");
        builder.append("Type: Java uncaught exception\n");
        appendCommonHeader(builder, context, time);
        builder.append("Thread: ").append(thread.getName()).append(" (id=").append(thread.getId()).append(")\n");
        builder.append("Exception: ").append(throwable.toString()).append("\n");
        builder.append("\nStack trace:\n");
        StringWriter stringWriter = new StringWriter();
        throwable.printStackTrace(new PrintWriter(stringWriter));
        builder.append(stringWriter.toString());
        appendRecentLog(builder, context);
        return DebugLogger.sanitizeSensitiveInfo(builder.toString());
    }

    private static void appendCommonHeader(StringBuilder builder, Context context, long time) {
        builder.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(new Date(time))).append("\n");
        builder.append("App: ").append(getAppVersion(context)).append("\n");
        builder.append("Package: ").append(context.getPackageName()).append("\n");
        builder.append("Device: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        builder.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        builder.append("ABIs: ").append(joinArray(Build.SUPPORTED_ABIS)).append("\n");
    }

    private static String getAppVersion(Context context) {
        try {
            PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            long versionCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? packageInfo.getLongVersionCode() : packageInfo.versionCode;
            return packageInfo.versionName + " (" + versionCode + ")";
        } catch (PackageManager.NameNotFoundException e) {
            return "unknown";
        }
    }

    private static String joinArray(String[] values) {
        if (values == null || values.length == 0) {
            return "unknown";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(values[i]);
        }
        return builder.toString();
    }

    private static void appendRecentLog(StringBuilder builder, Context context) {
        try {
            File dir = new File(context.getFilesDir(), LOG_DIR);
            File logFile = new File(dir, LOG_FILE);
            if (!logFile.exists() || logFile.length() == 0) {
                return;
            }
            String tail = readLogTail(logFile, MAX_LOG_TAIL_CHARS);
            if (tail.isEmpty()) {
                return;
            }
            builder.append("\nRecent log (tail):\n");
            builder.append(tail);
            if (!tail.endsWith("\n")) {
                builder.append('\n');
            }
        } catch (Throwable ignored) {
        }
    }

    private static String readLogTail(File file, int maxChars) throws IOException {
        long fileLength = file.length();
        long start = Math.max(0L, fileLength - maxChars);
        java.io.RandomAccessFile randomAccessFile = new java.io.RandomAccessFile(file, "r");
        try {
            randomAccessFile.seek(start);
            byte[] bytes = new byte[(int) Math.min(maxChars, fileLength - start)];
            int read = randomAccessFile.read(bytes);
            if (read <= 0) {
                return "";
            }
            String text = new String(bytes, 0, read, StandardCharsets.UTF_8);
            if (start > 0) {
                int firstLineBreak = text.indexOf('\n');
                if (firstLineBreak >= 0 && firstLineBreak + 1 < text.length()) {
                    text = text.substring(firstLineBreak + 1);
                }
            }
            return text;
        } finally {
            randomAccessFile.close();
        }
    }
}
