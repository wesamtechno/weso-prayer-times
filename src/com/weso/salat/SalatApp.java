package com.weso.salat;

import android.app.Application;

/** Installs the crash logger before anything else in the process runs. */
public class SalatApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            CrashLog.install(this);
            CrashLog.mark("تشغيل التطبيق");
        } catch (Throwable ignored) {
        }
    }
}
