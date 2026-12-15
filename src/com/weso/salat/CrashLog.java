package com.weso.salat;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Writes any crash to a plain text file inside the app's own storage, so the next
 * launch can show it. No network, no permissions, nothing leaves the phone unless
 * the user copies the text himself.
 */
public final class CrashLog {

    private static final String FILE = "crash.txt";
    private static final long MAX_BYTES = 300000L;

    /** The startup step that was running, so the report says where it died. */
    private static volatile String phase = "البداية";
    private static volatile boolean installed;

    private CrashLog() {
    }

    public static void mark(String where) {
        phase = where;
    }

    public static void install(Context anyContext) {
        if (installed) {
            return;
        }
        installed = true;
        final Context app;
        try {
            app = anyContext.getApplicationContext();
        } catch (Throwable t) {
            return;
        }
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable error) {
                try {
                    save(app, thread, error, "توقف كامل", phase);
                } catch (Throwable ignored) {
                }
                if (previous != null) {
                    previous.uncaughtException(thread, error);
                }
            }
        });
    }

    private static final java.util.Set<String> seen = new java.util.HashSet<String>();

    /**
     * A failure we caught and survived: still worth recording, never fatal.
     * The same failure in the same place is written once per run, so a step that
     * fails on every resume does not bury the report.
     */
    public static void soft(Context context, String where, Throwable error) {
        String key = where + "|" + (error == null ? "?" : error.getClass().getName());
        synchronized (seen) {
            if (!seen.add(key)) {
                return;
            }
        }
        try {
            save(context.getApplicationContext(), Thread.currentThread(), error, "خطأ غير قاتل", where);
        } catch (Throwable ignored) {
        }
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), FILE);
    }

    private static synchronized void save(Context c, Thread thread, Throwable error,
                                          String kind, String where) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        pw.println("=== " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()) + " ===");
        pw.println("النوع: " + kind);
        pw.println("المرحلة: " + where);
        pw.println("الإصدار: " + versionName(c));
        pw.println("الجهاز: " + Build.MANUFACTURER + " " + Build.MODEL
                + " · Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")");
        pw.println("الخيط: " + (thread == null ? "?" : thread.getName()));
        pw.println();
        if (error == null) {
            pw.println("(مفيش تفاصيل)");
        } else {
            error.printStackTrace(pw);
            Throwable cause = error.getCause();
            int depth = 0;
            while (cause != null && depth < 5) {
                pw.println();
                pw.println("--- السبب ---");
                cause.printStackTrace(pw);
                cause = cause.getCause();
                depth++;
            }
        }
        pw.println();
        pw.flush();

        try {
            File f = file(c);
            if (f.exists() && f.length() > MAX_BYTES) {
                f.delete();
            }
            FileOutputStream out = new FileOutputStream(f, true);
            OutputStreamWriter w = new OutputStreamWriter(out, "UTF-8");
            w.write(sw.toString());
            w.flush();
            w.close();
        } catch (Throwable ignored) {
        }
    }

    private static String versionName(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName + " (" + pi.versionCode + ")";
        } catch (Throwable t) {
            return "?";
        }
    }

    /** The whole report, or null when the last run was clean. */
    public static String read(Context c) {
        try {
            File f = file(c);
            if (!f.exists() || f.length() == 0L) {
                return null;
            }
            InputStream in = new FileInputStream(f);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                bos.write(buf, 0, r);
            }
            in.close();
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean has(Context c) {
        String s = read(c);
        return s != null && s.trim().length() > 0;
    }

    public static void clear(Context c) {
        try {
            File f = file(c);
            if (f.exists()) {
                f.delete();
            }
        } catch (Throwable ignored) {
        }
        phase = "البداية";
    }
}
