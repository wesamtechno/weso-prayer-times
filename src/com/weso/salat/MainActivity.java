package com.weso.salat;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {

    private static final int REQ_PERM = 100;
    private static final String[] WEEKDAYS = {
            "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };
    private static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };

    private TextView dateView;
    private TextView hijriView;
    private TextView nextLabelView;
    private TextView nextNameView;
    private TextView nextTimeView;
    private TextView countdownView;
    private TextView warnView;
    private CompassView compass;
    private TextView qiblaView;
    private LinearLayout stopCard;
    private TextView travelView;
    private boolean showingCrash;
    private boolean nearQibla;

    private final TextView[] rowName = new TextView[5];
    private final TextView[] rowTime = new TextView[5];
    private final TextView[] rowMode = new TextView[5];
    private final TextView[] rowRemain = new TextView[5];
    /** The five obligatory prayers in PrayerCalc order. Sunrise is not a prayer. */
    private static final int[] ROW_PC = {PrayerCalc.FAJR, PrayerCalc.DHUHR, PrayerCalc.ASR,
            PrayerCalc.MAGHRIB, PrayerCalc.ISHA};
    private static final int[] ROW_LABELS = {R.string.fajr, R.string.dhuhr,
            R.string.asr, R.string.maghrib, R.string.isha};

    private PrayerCalc.Times todayTimes;
    private PrayerCalc.Times tomorrowTimes;
    private long nextAt = Long.MAX_VALUE;
    private int nextPrayerIndex = PrayerCalc.FAJR;
    private boolean nextIsTomorrow;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateCountdown();
            updateStopCard();
            handler.postDelayed(this, 1000L);
        }
    };

    private SensorManager sensorManager;
    private Sensor rotSensor;
    private Sensor accelSensor;
    private Sensor magSensor;
    private final float[] accelValues = new float[3];
    private final float[] magValues = new float[3];
    private boolean hasAccel;
    private boolean hasMag;
    private float lastAzimuth = 0f;
    private LocationListener locListener;

    /**
     * PrayerCalc indexes 0..5 and include sunrise; the alarm slots are 0..4 without it.
     * Everything that names a prayer goes through here so the two cannot drift apart.
     */
    public static int slotOf(int pcIndex) {
        if (pcIndex <= PrayerCalc.FAJR) {
            return 0;
        }
        return Math.min(4, pcIndex - 1);
    }

    public static int prayerNameRes(int prayer) {
        switch (prayer) {
            case 0:
                return R.string.fajr;
            case 1:
                return R.string.dhuhr;
            case 2:
                return R.string.asr;
            case 3:
                return R.string.maghrib;
            case 4:
                return R.string.isha;
            default:
                return R.string.app_name;
        }
    }

    public static double qiblaBearing(double lat, double lon) {
        double kaLat = Math.toRadians(21.4225);
        double kaLon = Math.toRadians(39.8262);
        double la = Math.toRadians(lat);
        double dLon = kaLon - Math.toRadians(lon);
        double y = Math.sin(dLon) * Math.cos(kaLat);
        double x = Math.cos(la) * Math.sin(kaLat) - Math.sin(la) * Math.cos(kaLat) * Math.cos(dLon);
        double b = Math.toDegrees(Math.atan2(y, x));
        return (b + 360.0) % 360.0;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashLog.install(this);
        CrashLog.mark("onCreate");
        try {
            getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        } catch (Throwable ignored) {
        }
        // If the last run died, show that report first. The report is the whole point
        // of this build, so nothing else may run before it.
        String last = null;
        try {
            last = CrashLog.read(this);
        } catch (Throwable ignored) {
        }
        if (last != null && last.trim().length() > 0) {
            showCrashScreen(last);
            return;
        }
        // Every step below is isolated: one broken feature must not stop the app opening.
        try {
            CrashLog.mark("بناء الشاشة");
            buildUi();
        } catch (Throwable t) {
            CrashLog.soft(this, "بناء الشاشة", t);
            showCrashScreen(CrashLog.read(this));
            return;
        }
        try {
            CrashLog.mark("جدولة الأذان");
            AdhanScheduler.reschedule(this);
        } catch (Throwable t) {
            CrashLog.soft(this, "جدولة الأذان", t);
        }
        try {
            CrashLog.mark("الأذونات");
            requestPermissionsIfNeeded();
        } catch (Throwable t) {
            CrashLog.soft(this, "الأذونات", t);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (showingCrash) {
            return;
        }
        CrashLog.mark("onResume");
        try {
            recompute();
        } catch (Throwable t) {
            CrashLog.soft(this, "حساب المواقيت", t);
        }
        try {
            updateModes();
        } catch (Throwable t) {
            CrashLog.soft(this, "حالة الصلوات", t);
        }
        try {
            updateStopCard();
        } catch (Throwable t) {
            CrashLog.soft(this, "زر إيقاف الأذان", t);
        }
        try {
            Notifier.updateLock(this);
        } catch (Throwable t) {
            CrashLog.soft(this, "الإشعار الدائم", t);
        }
        handler.removeCallbacks(ticker);
        handler.post(ticker);
        try {
            startLocation();
        } catch (Throwable t) {
            CrashLog.soft(this, "الموقع", t);
        }
        try {
            startSensors();
        } catch (Throwable t) {
            CrashLog.soft(this, "الحساسات", t);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        try {
            stopSensors();
        } catch (Throwable ignored) {
        }
        try {
            stopLocation();
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- UI

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private int color(int res) {
        return getColor(res);
    }

    private GradientDrawable round(int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView text(String s, float sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color(colorRes));
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        }
        return t;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(Style.panel(this, dp(20f)));
        l.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        l.setLayoutParams(lp);
        return l;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.drawable.pattern_bg);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(18), dp(14), dp(24));
        scroll.addView(root);


        // ---- stop adhan (visible only while the adhan plays)
        stopCard = new LinearLayout(this);
        stopCard.setOrientation(LinearLayout.VERTICAL);
        stopCard.setGravity(Gravity.CENTER);
        GradientDrawable stopBg = new GradientDrawable();
        stopBg.setColor(color(R.color.stopBg));
        stopBg.setCornerRadius(dp(18));
        stopCard.setBackground(stopBg);
        stopCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView stopHint = text(getString(R.string.stop_hint), 13f, R.color.stopText, false);
        stopHint.setGravity(Gravity.CENTER);
        stopCard.addView(stopHint);
        TextView stopBtn = text(getString(R.string.stop_adhan), 22f, R.color.stopText, true);
        stopBtn.setGravity(Gravity.CENTER);
        stopBtn.setPadding(dp(20), dp(8), dp(20), dp(8));
        stopBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent svc = new Intent(MainActivity.this, AdhanService.class);
                svc.setAction(AdhanService.ACTION_STOP);
                try {
                    startService(svc);
                } catch (Throwable ignored) {
                }
                Player.release();
                AdhanService.playing = false;
                AdhanService.playingSlot = -1;
                Notifier.updateLock(MainActivity.this);
                updateStopCard();
            }
        });
        stopCard.addView(stopBtn);
        stopCard.setVisibility(View.GONE);



        // ---- prayer times, inside a mihrab shaped panel
        MihrabPanel times = new MihrabPanel(this);
        times.setPadding(dp(22), 0, dp(22), dp(14));
        LinearLayout.LayoutParams timesLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timesLp.bottomMargin = dp(12);
        times.setLayoutParams(timesLp);

        TextView timesTitle = text(getString(R.string.app_name), 21f, R.color.text, true);
        Style.kufiFont(timesTitle);
        timesTitle.setGravity(Gravity.CENTER);
        times.addView(timesTitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dateView = text("", 13f, R.color.textSecondary, false);
        dateView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dvLp.topMargin = dp(4);
        times.addView(dateView, dvLp);

        hijriView = text("", 12f, R.color.accent, false);
        hijriView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hjLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hjLp.topMargin = dp(2);
        hjLp.bottomMargin = dp(8);
        times.addView(hijriView, hjLp);

        for (int i = 0; i < ROW_PC.length; i++) {
            LinearLayout rowBox = new LinearLayout(this);
            rowBox.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(6), dp(10), dp(6));
            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setColor(0x00000000);
            rowBg.setCornerRadius(dp(12));
            row.setBackground(rowBg);

            rowName[i] = text(getString(ROW_LABELS[i]), 16f, R.color.text, false);
            LinearLayout.LayoutParams rnLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(rowName[i], rnLp);

            rowTime[i] = text("--:--", 16f, R.color.text, false);
            row.addView(rowTime[i]);

            rowMode[i] = text("", 11f, R.color.textSecondary, false);
            rowMode[i].setPadding(dp(8), dp(3), dp(8), dp(3));
            GradientDrawable chipBg = new GradientDrawable();
            chipBg.setColor(color(R.color.chip));
            chipBg.setCornerRadius(dp(20));
            rowMode[i].setBackground(chipBg);
            LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rmLp.leftMargin = dp(10);
            row.addView(rowMode[i], rmLp);

            rowBox.addView(row);

            rowRemain[i] = text("", 11f, R.color.accent, true);
            rowRemain[i].setPadding(dp(10), 0, dp(10), dp(6));
            rowRemain[i].setVisibility(View.GONE);
            rowBox.addView(rowRemain[i]);

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < ROW_PC.length - 1) {
                rowLp.bottomMargin = dp(2);
            }
            times.addView(rowBox, rowLp);
        }
        root.addView(times);

        // ---- qibla card
        LinearLayout qibla = card();
        qibla.addView(text(getString(R.string.qibla), 15f, R.color.textSecondary, false));
        qibla.addView(Style.divider(this));

        compass = new CompassView(this);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(220), dp(220));
        cLp.topMargin = dp(10);
        cLp.gravity = Gravity.CENTER_HORIZONTAL;
        qibla.addView(compass, cLp);

        qiblaView = text("", 16f, R.color.accent, true);
        qiblaView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp.topMargin = dp(10);
        qibla.addView(qiblaView, qLp);

        TextView hint = text(getString(R.string.qibla_hint), 12f, R.color.textSecondary, false);
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.topMargin = dp(6);
        qibla.addView(hint, hLp);
        root.addView(qibla);

        // ---- one button that opens everything else
        LinearLayout menuCard = card();
        menuCard.setOrientation(LinearLayout.HORIZONTAL);
        menuCard.setGravity(Gravity.CENTER_VERTICAL);
        menuCard.setPadding(dp(18), dp(15), dp(18), dp(15));
        TextView menuLabel = text(getString(R.string.menu_open), 17f, R.color.text, true);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mLp.rightMargin = dp(14);
        menuCard.addView(menuLabel, mLp);
        menuCard.addView(menuIcon());
        menuCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, MenuActivity.class));
            }
        });
        root.addView(menuCard);

        // ---- shown only when something needs his attention
        warnView = text(getString(R.string.exact_denied), 12f, R.color.warn, false);
        warnView.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable warnBg = new GradientDrawable();
        warnBg.setColor(color(R.color.warnBg));
        warnBg.setCornerRadius(dp(12));
        warnView.setBackground(warnBg);
        warnView.setVisibility(View.GONE);
        warnView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        LinearLayout.LayoutParams warnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        warnLp.topMargin = dp(12);
        root.addView(warnView, warnLp);

        travelView = text("", 13f, R.color.warn, true);
        travelView.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable travelBg = new GradientDrawable();
        travelBg.setColor(color(R.color.warnBg));
        travelBg.setCornerRadius(dp(14));
        travelView.setBackground(travelBg);
        travelView.setVisibility(View.GONE);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(12);
        root.addView(travelView, trLp);

        // the stop card floats over the bottom of the screen, so while the adhan plays
        // it can never push the prayer times down and hide the end of the day
        FrameLayout shell = new FrameLayout(this);
        shell.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams scLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scLp.gravity = Gravity.BOTTOM;
        scLp.setMargins(dp(14), 0, dp(14), dp(16));
        shell.addView(stopCard, scLp);
        setContentView(shell);
    }

    /** Three lines, so the menu button needs no drawable. */
    private View menuIcon() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        for (int i = 0; i < 3; i++) {
            View line = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setColor(color(R.color.accent));
            g.setCornerRadius(dp(2));
            line.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(2));
            if (i < 2) {
                lp.bottomMargin = dp(5);
            }
            b.addView(line, lp);
        }
        return b;
    }

    private TextView pill(String label, View.OnClickListener l) {
        TextView t = text(label, 13f, R.color.primary, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color(R.color.chip));
        bg.setCornerRadius(dp(30));
        t.setBackground(bg);
        t.setOnClickListener(l);
        return t;
    }

    private LinearLayout navRow(View left, View right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        row.setLayoutParams(lp);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.leftMargin = dp(3);
        half.rightMargin = dp(3);
        row.addView(left, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.leftMargin = dp(3);
        half2.rightMargin = dp(3);
        row.addView(right, half2);
        return row;
    }

    private void updateStopCard() {
        if (stopCard == null) {
            return;
        }
        stopCard.setVisibility(AdhanService.playing ? View.VISIBLE : View.GONE);
    }

    private void updateModes() {
        for (int i = 0; i < ROW_PC.length; i++) {
            if (rowMode[i] == null) {
                continue;
            }
            int mode = Prefs.adhanMode(this, i);
            rowMode[i].setVisibility(View.VISIBLE);
            rowMode[i].setText(mode == Prefs.ADHAN_OFF ? R.string.mode_short_off
                    : mode == Prefs.ADHAN_TAKBIR ? R.string.mode_short_takbir : R.string.mode_short_full);
        }
    }

    // ------------------------------------------------------------ state

    private void recompute() {
        Method m = Prefs.method(this);
        double lat = Prefs.lat(this);
        double lon = Prefs.lon(this);

        Calendar now = Calendar.getInstance();
        todayTimes = PrayerCalc.compute(lat, lon, now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
                m.fajrAngle, m.ishaAngle, m.ishaMinutes);
        Calendar tm = Calendar.getInstance();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        tomorrowTimes = PrayerCalc.compute(lat, lon, tm.get(Calendar.YEAR),
                tm.get(Calendar.MONTH) + 1, tm.get(Calendar.DAY_OF_MONTH),
                m.fajrAngle, m.ishaAngle, m.ishaMinutes);

        long nowMs = System.currentTimeMillis();
        int[] order = {PrayerCalc.FAJR, PrayerCalc.DHUHR, PrayerCalc.ASR,
                PrayerCalc.MAGHRIB, PrayerCalc.ISHA};
        nextAt = Long.MAX_VALUE;
        nextIsTomorrow = false;
        for (int pi : order) {
            if (todayTimes.millis[pi] > nowMs) {
                nextAt = todayTimes.millis[pi];
                nextPrayerIndex = pi;
                break;
            }
        }
        if (nextAt == Long.MAX_VALUE) {
            nextAt = tomorrowTimes.millis[PrayerCalc.FAJR];
            nextPrayerIndex = PrayerCalc.FAJR;
            nextIsTomorrow = true;
        }

        for (int i = 0; i < ROW_PC.length; i++) {
            rowTime[i].setText(formatTime(todayTimes.millis[ROW_PC[i]]));
        }
        if (dateView != null) {
            dateView.setText(formatDate(now));
        }
        if (hijriView != null) {
            hijriView.setText(HijriDate.format(this, now));
        }
        updateHighlight();
        updateQibla();
        updateTravelBanner();
        updateCountdown();
    }

    private String formatTime(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms + 59999L);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int mi = c.get(Calendar.MINUTE);
        int h12 = h % 12;
        if (h12 == 0) {
            h12 = 12;
        }
        return String.format(Locale.US, "%d:%02d %s", h12, mi, h < 12 ? "ص" : "م");
    }

    private String formatDate(Calendar c) {
        int wd = c.get(Calendar.DAY_OF_WEEK) - 1;
        int mo = c.get(Calendar.MONTH);
        if (wd < 0 || wd > 6) {
            wd = 0;
        }
        if (mo < 0 || mo > 11) {
            mo = 0;
        }
        return WEEKDAYS[wd] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[mo];
    }

    private void updateHighlight() {
        for (int i = 0; i < ROW_PC.length; i++) {
            boolean isNext = !nextIsTomorrow && ROW_PC[i] == nextPrayerIndex;
            int c = isNext ? color(R.color.accent) : color(R.color.text);
            rowName[i].setTextColor(c);
            rowTime[i].setTextColor(c);
            rowName[i].setTypeface(Typeface.create("sans-serif-medium",
                    isNext ? Typeface.BOLD : Typeface.NORMAL));
            rowTime[i].setTypeface(Typeface.create("sans-serif-medium",
                    isNext ? Typeface.BOLD : Typeface.NORMAL));
        }
        for (int i = 0; i < ROW_PC.length; i++) {
            if (rowRemain[i] != null) {
                boolean next = !nextIsTomorrow && ROW_PC[i] == nextPrayerIndex;
                rowRemain[i].setVisibility(next ? View.VISIBLE : View.GONE);
            }
        }
        if (nextNameView != null) {
            nextNameView.setText(getString(prayerNameRes(slotOf(nextPrayerIndex))));
        }
        if (nextTimeView != null) {
            nextTimeView.setText(formatTime(nextAt));
        }
        if (nextLabelView != null) {
            nextLabelView.setText(nextIsTomorrow
                    ? getString(R.string.next_prayer_tomorrow)
                    : getString(R.string.next_prayer));
        }
        warnView.setVisibility(Prefs.exactDenied(this) ? View.VISIBLE : View.GONE);
        if (warnView != null && warnView.getTag() == null) {
            warnView.setTag("click");
            warnView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openExactAlarmSettings();
                }
            });
        }
    }

    private void openExactAlarmSettings() {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            i.setData(android.net.Uri.fromParts("package", getPackageName(), null));
            startActivity(i);
        } catch (Throwable t) {
            try {
                startActivity(new Intent(this, SettingsActivity.class));
            } catch (Throwable ignored) {
            }
        }
    }

    private void updateCountdown() {
        long nowMs = System.currentTimeMillis();
        if (nowMs >= nextAt) {
            recompute();
        }
        long left = Math.max(0L, nextAt - nowMs) / 1000L;
        if (countdownView != null) {
            countdownView.setText(String.format(Locale.US, "%02d:%02d:%02d",
                    left / 3600L, (left % 3600L) / 60L, left % 60L));
        }
        int rowForSlot = nextIsTomorrow ? 0 : slotOf(nextPrayerIndex);
        if (rowForSlot >= 0 && rowForSlot < rowRemain.length && rowRemain[rowForSlot] != null
                && rowRemain[rowForSlot].getVisibility() == View.VISIBLE) {
            if (left < 60L) {
                rowRemain[rowForSlot].setText(getString(R.string.row_remaining_soon));
            } else {
                long mins = (left + 59L) / 60L;
                rowRemain[rowForSlot].setText(getString(R.string.row_remaining,
                        String.valueOf(mins)));
            }
        }
    }

    private void updateTravelBanner() {
        if (travelView == null) {
            return;
        }
        if (Prefs.cityMode(this) || !Prefs.hasHome(this)) {
            travelView.setVisibility(View.GONE);
            return;
        }
        double d = Cities.distanceKm(Prefs.homeLat(this), Prefs.homeLon(this),
                Prefs.lat(this), Prefs.lon(this));
        if (d > 60) {
            final String city = Cities.nearest(Prefs.lat(this), Prefs.lon(this));
            travelView.setText(getString(R.string.travel_banner, city));
            travelView.setVisibility(View.VISIBLE);
            travelView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int idx = Cities.indexOf(city);
                    Prefs.setCity(MainActivity.this, city, Cities.COORDS[idx][0], Cities.COORDS[idx][1]);
                    AdhanScheduler.reschedule(MainActivity.this);
                    recompute();
                }
            });
        } else {
            travelView.setVisibility(View.GONE);
        }
    }

    private void updateQibla() {
        float bearing = (float) qiblaBearing(Prefs.lat(this), Prefs.lon(this));
        if (compass != null) {
            compass.setAngles(lastAzimuth, bearing);
        }
        if (qiblaView != null) {
            qiblaView.setText(getString(R.string.qibla_deg, String.valueOf(Math.round(bearing))));
        }
        buzzWhenAligned(lastAzimuth, bearing);
    }

    /** One short tap when the phone lines up with the qibla, so he can keep his eyes off the screen. */
    private void buzzWhenAligned(float heading, float bearing) {
        float delta = Math.abs(((bearing - heading) % 360f + 540f) % 360f - 180f);
        if (delta <= 3f) {
            if (!nearQibla) {
                nearQibla = true;
                try {
                    android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                    if (v != null) {
                        if (Build.VERSION.SDK_INT >= 26) {
                            v.vibrate(android.os.VibrationEffect.createOneShot(45L,
                                    android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                        } else {
                            v.vibrate(45L);
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        } else if (delta > 7f) {
            nearQibla = false;
        }
    }

    // -------------------------------------------------------- location

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
            }, REQ_PERM);
            return;
        }
        if (!hasLocationPermission()) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_PERM);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) {
            startLocation();
            recompute();
        }
    }

    private void startLocation() {
        if (!hasLocationPermission()) {
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm == null) {
            return;
        }
        Location best = null;
        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER};
        for (String p : providers) {
            try {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) {
                    best = l;
                }
            } catch (Throwable ignored) {
            }
        }
        if (best != null) {
            applyLocation(best);
        }
        // ask for one fresh fix from every provider that is on
        try {
            final LocationManager manager = lm;
            locListener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    applyLocation(location);
                    stopLocation();
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onProviderDisabled(String provider) {
                }
            };
            for (String p : new String[]{LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER}) {
                try {
                    if (manager.isProviderEnabled(p)) {
                        manager.requestLocationUpdates(p, 0L, 0f, locListener,
                                Looper.getMainLooper());
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopLocation() {
        if (locListener == null) {
            return;
        }
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm != null) {
                lm.removeUpdates(locListener);
            }
        } catch (Throwable ignored) {
        }
        locListener = null;
    }

    private void applyLocation(Location l) {
        if (l == null) {
            return;
        }
        double lat = l.getLatitude();
        double lon = l.getLongitude();
        if (Math.abs(lat) > 90 || Math.abs(lon) > 180) {
            return;
        }
        if (!Prefs.hasHome(this)) {
            Prefs.setHome(this, lat, lon);
        }
        if (Prefs.cityMode(this)) {
            return;
        }
        double oldLat = Prefs.lat(this);
        double oldLon = Prefs.lon(this);
        boolean firstFix = !Prefs.hasFix(this);
        Prefs.setLocation(this, lat, lon);
        boolean moved = Math.abs(oldLat - lat) > 0.01 || Math.abs(oldLon - lon) > 0.01;
        if (firstFix || moved) {
            AdhanScheduler.reschedule(this);
            recompute();
        }
    }

    // ---------------------------------------------------------- sensors

    private void startSensors() {
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager == null) {
            return;
        }
        rotSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotSensor != null) {
            sensorManager.registerListener(this, rotSensor, SensorManager.SENSOR_DELAY_UI);
            return;
        }
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (accelSensor != null) {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_UI);
        }
        if (magSensor != null) {
            sensorManager.registerListener(this, magSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    private void stopSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rm = new float[9];
            SensorManager.getRotationMatrixFromVector(rm, event.values);
            float[] ori = new float[3];
            SensorManager.getOrientation(rm, ori);
            lastAzimuth = Declination.trueHeading(MainActivity.this,
                    (float) ((Math.toDegrees(ori[0]) + 360.0) % 360.0));
            updateQibla();
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, accelValues, 0, 3);
            hasAccel = true;
            computeFromAccelMag();
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, magValues, 0, 3);
            hasMag = true;
            computeFromAccelMag();
        }
    }

    private void computeFromAccelMag() {
        if (!hasAccel || !hasMag) {
            return;
        }
        float[] rm = new float[9];
        float[] im = new float[9];
        if (SensorManager.getRotationMatrix(rm, im, accelValues, magValues)) {
            float[] ori = new float[3];
            SensorManager.getOrientation(rm, ori);
            lastAzimuth = Declination.trueHeading(MainActivity.this,
                    (float) ((Math.toDegrees(ori[0]) + 360.0) % 360.0));
            updateQibla();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    // ------------------------------------------------------------ crash screen

    /**
     * The report is drawn with hard-coded text and colours on purpose: if the thing
     * that broke is a resource, a theme or a preference, this screen still has to work.
     */
    private void showCrashScreen(String text) {
        showingCrash = true;
        try {
            handler.removeCallbacks(ticker);
        } catch (Throwable ignored) {
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0E0F12);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(26), dp(16), dp(26));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("التطبيق وقف في المرة اللي فاتت");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        title.setTextColor(0xFFFF8A80);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("انسخ النص ده وابعته. فيه سبب التوقف بالتفصيل.");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        hint.setTextColor(0xFFB0B3BA);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = dp(8);
        hintLp.bottomMargin = dp(14);
        root.addView(hint, hintLp);

        final TextView body = new TextView(this);
        body.setText(text == null || text.trim().length() == 0 ? "(مفيش تفاصيل)" : text);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        body.setTextColor(0xFFE8E8EA);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setLineSpacing(dp(4), 1f);
        body.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable box = new GradientDrawable();
        box.setColor(0xFF17181C);
        box.setCornerRadius(dp(14));
        body.setBackground(box);
        root.addView(body);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(18);
        root.addView(buttons, rowLp);

        TextView copy = crashButton("نسخ");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyCrashText(body.getText().toString());
            }
        });
        buttons.addView(copy, crashButtonParams());

        TextView go = crashButton("متابعة");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CrashLog.clear(MainActivity.this);
                recreate();
            }
        });
        buttons.addView(go, crashButtonParams());

        setContentView(scroll);
    }

    private TextView crashButton(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        t.setTextColor(0xFF101216);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(15), dp(8), dp(15));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFFE9E9EC);
        g.setCornerRadius(dp(30));
        t.setBackground(g);
        return t;
    }

    private LinearLayout.LayoutParams crashButtonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(4);
        lp.rightMargin = dp(4);
        return lp;
    }

    private void copyCrashText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null) {
                return;
            }
            cm.setPrimaryClip(ClipData.newPlainText("salat crash", text));
            Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            try {
                Toast.makeText(this, "مش قادر أنسخ، حدد النص وانسخه بإيدك", Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }
}
