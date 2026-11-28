package com.xync.apksigner;

import android.app.Application;
import android.os.Build;
import android.util.Log;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class DebugApp extends Application {

    public static final boolean DEBUG_ENABLED = false;

    private static final String TAG = "DebugApp";
    private static final String LOG_DIR_NAME = "logs";
    private static final String FILE_PREFIX = "xync_debug_";
    private static final long MAX_LOG_BYTES = 5 * 1024 * 1024;

    private static DebugApp sInstance;
    private static File sLogDir;
    private static File sCurrentLog;
    private static PrintWriter sWriter;
    private static final Object LOCK = new Object();
    private static final AtomicBoolean sLogcat = new AtomicBoolean(false);

    private static final SimpleDateFormat TIME_FMT =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
    private static final SimpleDateFormat FILE_FMT =
            new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US);

    @Override
    public void onCreate() {
        super.onCreate();
        sInstance = this;
        if (!DEBUG_ENABLED) return;
        initLogDir();
        rotateIfNeeded();
        installUncaughtHandler();
        redirectStdStreams();
        startLogcatCapture();

        i("================ APK SIGNAPP START ================");
        i("Package : " + getPackageName());
        i("Device  : " + Build.MANUFACTURER + " " + Build.MODEL);
        i("Android : " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        i("LogDir  : " + (sLogDir != null ? sLogDir.getAbsolutePath() : "n/a"));
        i("LogFile : " + (sCurrentLog != null ? sCurrentLog.getName() : "n/a"));
        i("===================================================");
    }

    private void initLogDir() {
        File base = getExternalFilesDir(null);
        if (base == null) base = getFilesDir();
        sLogDir = new File(base, LOG_DIR_NAME);
        if (!sLogDir.exists()) sLogDir.mkdirs();
    }

    private static void rotateIfNeeded() {
        if (!DEBUG_ENABLED || sLogDir == null) return;
        synchronized (LOCK) {
            if (sCurrentLog != null && sCurrentLog.length() >= MAX_LOG_BYTES) {
                if (sWriter != null) sWriter.close();
                sWriter = null;
            }
            if (sWriter == null) {
                String name = FILE_PREFIX + FILE_FMT.format(new Date()) + ".log";
                sCurrentLog = new File(sLogDir, name);
                try {
                    sWriter = new PrintWriter(new FileWriter(sCurrentLog, true), true);
                } catch (IOException e) {
                    Log.e(TAG, "Cannot open log file", e);
                }
                pruneOldLogs(5);
            }
        }
    }

    private static void pruneOldLogs(int keep) {
        File[] files = sLogDir.listFiles((d, n) -> n.startsWith(FILE_PREFIX) && n.endsWith(".log"));
        if (files == null || files.length <= keep) return;
        java.util.Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        for (int k = 0; k < files.length - keep; k++) {
            if (!files[k].equals(sCurrentLog)) files[k].delete();
        }
    }

    private void installUncaughtHandler() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            StringWriter sw = new StringWriter();
            throwable.printStackTrace(new PrintWriter(sw));
            synchronized (LOCK) {
                writeLine("FATAL", "Uncaught on [" + thread.getName() + "]\n" + sw);
                if (sWriter != null) sWriter.flush();
            }
            if (prev != null) prev.uncaughtException(thread, throwable);
        });
    }

    private void redirectStdStreams() {
        System.setOut(new PrintStream(new LogOutputStream("STDOUT"), true));
        System.setErr(new PrintStream(new LogOutputStream("STDERR"), true));
    }

    private void startLogcatCapture() {
        if (!DEBUG_ENABLED) return;
        if (!sLogcat.compareAndSet(false, true)) return;
        Thread t = new Thread(() -> {
            java.lang.Process p = null;
            try {
                p = Runtime.getRuntime().exec(
                        new String[]{"logcat", "-v", "time", "--pid=" + android.os.Process.myPid()});
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String line;
                while ((line = r.readLine()) != null) {
                    synchronized (LOCK) {
                        if (sWriter != null) {
                            sWriter.println(line);
                            sWriter.flush();
                        }
                    }
                }
            } catch (Exception e) {
                i("logcat capture ended: " + e.getMessage());
            } finally {
                if (p != null) p.destroy();
                sLogcat.set(false);
            }
        }, "DebugApp-Logcat");
        t.setDaemon(true);
        t.start();
    }

    public static void d(String msg) { log("DEBUG", msg); }
    public static void i(String msg) { log("INFO", msg); }
    public static void w(String msg) { log("WARN", msg); }
    public static void e(String msg) { log("ERROR", msg); }
    public static void e(String msg, Throwable t) {
        if (!DEBUG_ENABLED) return;
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        log("ERROR", msg + "\n" + sw);
    }

    public static void log(String level, String message) {
        if (!DEBUG_ENABLED) return;
        synchronized (LOCK) {
            rotateIfNeeded();
            writeLine(level, message);
            int prio = "FATAL".equals(level) || "ERROR".equals(level) ? Log.ERROR
                    : "WARN".equals(level) ? Log.WARN
                    : "DEBUG".equals(level) ? Log.DEBUG
                    : Log.INFO;
            Log.println(prio, TAG, message);
        }
    }

    private static void writeLine(String level, String msg) {
        if (!DEBUG_ENABLED || sWriter == null) return;
        sWriter.println(TIME_FMT.format(new Date()) + " [" + level + "] " + msg);
        sWriter.flush();
    }

    public static DebugApp get() { return sInstance; }
    public static File getLogDir() { return sLogDir; }
    public static File getCurrentLogFile() { return sCurrentLog; }

    private static class LogOutputStream extends ByteArrayOutputStream {
        private final String tag;
        LogOutputStream(String tag) { this.tag = tag; }
        @Override public synchronized void flush() {
            String s = toString();
            reset();
            if (s.isEmpty()) return;
            for (String line : s.split("\n")) {
                String t = line.trim();
                if (!t.isEmpty()) log(tag, t);
            }
        }
    }
}
