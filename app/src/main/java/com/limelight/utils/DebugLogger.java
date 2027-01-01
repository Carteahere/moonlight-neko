package com.limelight.utils;

import android.content.Context;
import android.preference.PreferenceManager;

import com.limelight.LimeLog;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DebugLogger {
    private static final String PREF_KEY = "debug_logging";
    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = "moonlight-neko.log";
    private static final long MAX_LOG_SIZE = 2 * 1024 * 1024;
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "(?<![\\d.])(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)"
                    + "(?:\\.(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}(?![\\d.])");
    private static final Pattern IPV6_PATTERN = Pattern.compile(
            "(?<![0-9A-Fa-f:])(?:"
                    + "(?:[0-9A-Fa-f]{1,4}:){7}[0-9A-Fa-f]{1,4}"
                    + "|(?:[0-9A-Fa-f]{1,4}:){1,7}:"
                    + "|(?:[0-9A-Fa-f]{1,4}:){1,6}:[0-9A-Fa-f]{1,4}"
                    + "|(?:[0-9A-Fa-f]{1,4}:){1,5}(?::[0-9A-Fa-f]{1,4}){1,2}"
                    + "|(?:[0-9A-Fa-f]{1,4}:){1,4}(?::[0-9A-Fa-f]{1,4}){1,3}"
                    + "|(?:[0-9A-Fa-f]{1,4}:){1,3}(?::[0-9A-Fa-f]{1,4}){1,4}"
                    + "|(?:[0-9A-Fa-f]{1,4}:){1,2}(?::[0-9A-Fa-f]{1,4}){1,5}"
                    + "|[0-9A-Fa-f]{1,4}:(?::[0-9A-Fa-f]{1,4}){1,6}"
                    + "|:(?:(?::[0-9A-Fa-f]{1,4}){1,7}|:)"
                    + ")(?![0-9A-Fa-f:])");

    private static AsyncFileHandler handler;

    private DebugLogger() {
    }

    public static boolean isEnabled(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(PREF_KEY, false);
    }

    public static void init(Context context) {
        if (isEnabled(context)) {
            CrashReporter.ensureEnabledSince(context);
            install(context);
            CrashReporter.captureHistoricalExitInfo(context);
        }
    }

    public static void setEnabled(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putBoolean(PREF_KEY, enabled).apply();
        if (enabled) {
            CrashReporter.ensureEnabledSince(context);
            install(context);
        }
        else {
            CrashReporter.clearEnabledSince(context);
            uninstall();
            CrashReporter.uninstall();
            CrashReporter.clearReports(context);
            clearLog(context);
        }
    }

    public static void clearLog(Context context) {
        File logFile = getLogFile(context);
        File backup = getBackupLogFile(context);
        if (backup.exists()) {
            backup.delete();
        }
        if (logFile.exists()) {
            logFile.delete();
        }
    }

    public static File getLogFile(Context context) {
        File dir = new File(context.getFilesDir(), LOG_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, LOG_FILE);
    }

    public static File getBackupLogFile(Context context) {
        File logFile = getLogFile(context);
        return new File(logFile.getParentFile(), logFile.getName() + ".1");
    }

    public static String sanitizeSensitiveInfo(String text) {
        String sanitized = IPV4_PATTERN.matcher(text).replaceAll("*.*.*.*");
        return IPV6_PATTERN.matcher(sanitized).replaceAll("*:*:*:*:*:*:*:*");
    }

    public static void flush() {
        AsyncFileHandler current = handler;
        if (current != null) {
            current.flushBlocking();
        }
    }

    private static synchronized void install(Context context) {
        if (handler != null) {
            return;
        }
        File logFile = getLogFile(context);
        if (logFile.length() > MAX_LOG_SIZE) {
            File backup = new File(logFile.getParentFile(), logFile.getName() + ".1");
            if (backup.exists()) {
                backup.delete();
            }
            logFile.renameTo(backup);
        }
        handler = new AsyncFileHandler(logFile);
        Logger.getLogger(LimeLog.class.getName()).addHandler(handler);
        CrashReporter.install(context);
    }

    private static synchronized void uninstall() {
        if (handler == null) {
            return;
        }
        Logger.getLogger(LimeLog.class.getName()).removeHandler(handler);
        handler.close();
        handler = null;
    }

    private static final class AsyncFileHandler extends Handler implements Runnable {
        private static final Object FLUSH = new Object();
        private static final Object CLOSE = new Object();
        private static final int QUEUE_CAPACITY = 2048;
        private static final SimpleDateFormat DATE_FORMAT =
                new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

        private final BlockingQueue<Object> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
        private final File logFile;
        private final Thread writerThread;
        private volatile CountDownLatch flushLatch;
        private volatile CountDownLatch closeLatch;
        private volatile boolean closed;

        AsyncFileHandler(File logFile) {
            this.logFile = logFile;
            writerThread = new Thread(this, "MoonlightDebugLog");
            writerThread.setDaemon(true);
            writerThread.start();
        }

        @Override
        public void publish(LogRecord record) {
            if (!closed) {
                queue.offer(record);
            }
        }

        @Override
        public void flush() {
            flushBlocking();
        }

        void flushBlocking() {
            if (closed) {
                return;
            }
            CountDownLatch latch = new CountDownLatch(1);
            flushLatch = latch;
            if (!queue.offer(FLUSH)) {
                latch.countDown();
            }
            try {
                latch.await(500, TimeUnit.MILLISECONDS);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override
        public void close() {
            CountDownLatch latch = new CountDownLatch(1);
            closeLatch = latch;
            closed = true;
            if (!queue.offer(CLOSE)) {
                latch.countDown();
            }
            try {
                latch.await(1000, TimeUnit.MILLISECONDS);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            writerThread.interrupt();
        }

        @Override
        public void run() {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, true))) {
                while (true) {
                    Object item = queue.take();
                    if (item == FLUSH) {
                        writer.flush();
                        CountDownLatch latch = flushLatch;
                        if (latch != null) {
                            latch.countDown();
                        }
                    }
                    else if (item == CLOSE) {
                        writer.flush();
                        CountDownLatch latch = closeLatch;
                        if (latch != null) {
                            latch.countDown();
                        }
                        break;
                    }
                    else {
                        writer.write(format((LogRecord) item));
                        writer.newLine();
                        if (queue.isEmpty()) {
                            writer.flush();
                        }
                    }
                }
            }
            catch (Exception ignored) {
            }
        }

        private String format(LogRecord record) {
            String time;
            synchronized (DATE_FORMAT) {
                time = DATE_FORMAT.format(new Date(record.getMillis()));
            }
            StringBuilder builder = new StringBuilder();
            builder.append(time).append(' ')
                    .append(record.getLevel().getName()).append(' ')
                    .append(record.getMessage());
            if (record.getThrown() != null) {
                StringWriter stringWriter = new StringWriter();
                record.getThrown().printStackTrace(new PrintWriter(stringWriter));
                builder.append('\n').append(stringWriter.toString());
            }
            return sanitizeSensitiveInfo(builder.toString());
        }
    }
}
