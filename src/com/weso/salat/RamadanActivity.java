package com.weso.salat;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

/** Imsakiya: suhoor and iftar, the countdown to the next one, and the Eid dates. */
public class RamadanActivity extends Activity {

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        }
        return t;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(Style.panel(this, dp(18f)));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        l.setLayoutParams(lp);
        return l;
    }

    /** Hijri date of a day, shifted by the user's moon sighting adjustment. */
    private int[] hijri(Calendar day) {
        return HijriDate.ymdShifted(this, day);
    }

    /** Days from today until the next occurrence of this Hijri month and day. */
    private int daysUntil(int hMonth, int hDay) {
        Calendar c = Calendar.getInstance();
        for (int i = 0; i <= 400; i++) {
            int[] y = hijri(c);
            if (y[1] == hMonth && y[2] == hDay) {
                return i;
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return -1;
    }

    private String timeOf(int prayerIndex) {
        Method m = Prefs.method(this);
        Calendar now = Calendar.getInstance();
        PrayerCalc.Times t = PrayerCalc.compute(Prefs.lat(this), Prefs.lon(this),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
                m.fajrAngle, m.ishaAngle, m.ishaMinutes);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t.millis[prayerIndex]);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int mi = c.get(Calendar.MINUTE);
        int h12 = h % 12;
        if (h12 == 0) {
            h12 = 12;
        }
        return String.format(java.util.Locale.US, "%d:%02d %s", h12, mi, h < 12 ? "ص" : "م");
    }

    private long millisOf(int prayerIndex) {
        Method m = Prefs.method(this);
        Calendar now = Calendar.getInstance();
        PrayerCalc.Times t = PrayerCalc.compute(Prefs.lat(this), Prefs.lon(this),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
                m.fajrAngle, m.ishaAngle, m.ishaMinutes);
        long at = t.millis[prayerIndex];
        if (at < System.currentTimeMillis()) {
            Calendar tm = Calendar.getInstance();
            tm.add(Calendar.DAY_OF_MONTH, 1);
            PrayerCalc.Times t2 = PrayerCalc.compute(Prefs.lat(this), Prefs.lon(this),
                    tm.get(Calendar.YEAR), tm.get(Calendar.MONTH) + 1, tm.get(Calendar.DAY_OF_MONTH),
                    m.fajrAngle, m.ishaAngle, m.ishaMinutes);
            at = t2.millis[prayerIndex];
        }
        return at;
    }

    private String remaining(long at) {
        long left = at - System.currentTimeMillis();
        if (left <= 0) {
            return "—";
        }
        long mins = left / 60000L;
        long h = mins / 60L;
        long m = mins % 60L;
        return h + " س " + m + " د";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.drawable.pattern_bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(16), dp(14), dp(24));
        scroll.addView(root);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text(getString(R.string.back), 15f, getColor(R.color.primary), true);
        back.setPadding(0, dp(6), dp(14), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        TextView title = text(getString(R.string.ramadan_title), 20f, getColor(R.color.text), true);
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        root.addView(head, hlp);

        Calendar today = Calendar.getInstance();
        final int[] y = hijri(today);

        LinearLayout todayCard = card();
        todayCard.addView(text(getString(R.string.hijri_today, Arab.digits(y[2]),
                HijriDate.monthName(y[1]), Arab.digits(y[0])), 17f, getColor(R.color.text), true));
        Style.displayFont((TextView) todayCard.getChildAt(0));
        root.addView(todayCard);

        boolean ramadan = y[1] == 9;
        LinearLayout imsak = card();
        imsak.addView(text(getString(R.string.ramadan_suhoor), 14f,
                getColor(R.color.textSecondary), false));
        imsak.addView(text(timeOf(PrayerCalc.FAJR), 30f, getColor(R.color.primary), true));
        imsak.addView(Style.divider(this));
        imsak.addView(text(getString(R.string.ramadan_iftar), 14f,
                getColor(R.color.textSecondary), false));
        imsak.addView(text(timeOf(PrayerCalc.MAGHRIB), 30f, getColor(R.color.accent), true));
        long nextAt = millisOf(PrayerCalc.FAJR);
        long iftarAt = millisOf(PrayerCalc.MAGHRIB);
        if (iftarAt < nextAt) {
            nextAt = iftarAt;
        }
        final TextView left = text(getString(R.string.ramadan_left, remaining(nextAt)), 14f,
                getColor(R.color.text), true);
        final android.os.Handler ticker = new android.os.Handler();
        ticker.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    long a = millisOf(PrayerCalc.FAJR);
                    long b = millisOf(PrayerCalc.MAGHRIB);
                    left.setText(getString(R.string.ramadan_left, remaining(Math.min(a, b))));
                    ticker.postDelayed(this, 20000L);
                } catch (Throwable ignored) {
                }
            }
        }, 20000L);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(10);
        imsak.addView(left, llp);
        root.addView(imsak);

        if (!ramadan) {
            int days = daysUntil(9, 1);
            LinearLayout note = card();
            note.addView(text(getString(R.string.ramadan_not_ramadan,
                    getString(R.string.hijri_today, Arab.digits(y[2]),
                            HijriDate.monthName(y[1]), Arab.digits(y[0]))), 13f,
                    getColor(R.color.textSecondary), false));
            if (days >= 0) {
                note.addView(text("فاضل " + Arab.digits(days) + " يوم على رمضان", 15f,
                        getColor(R.color.primary), true));
            }
            root.addView(note);
        }

        LinearLayout eids = card();
        int fitr = daysUntil(10, 1);
        int arafah = daysUntil(12, 9);
        int adha = daysUntil(12, 10);
        eids.addView(eidRow(getString(R.string.eid_fitr), fitr));
        eids.addView(eidRow(getString(R.string.arafah), arafah));
        eids.addView(eidRow(getString(R.string.eid_adha), adha));
        root.addView(eids);

        LinearLayout shift = card();
        shift.addView(text(getString(R.string.ramadan_shift), 14f,
                getColor(R.color.textSecondary), false));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(10);
        shift.addView(row, rlp);
        for (final int delta : new int[]{-1, 0, 1}) {
            TextView b = text(delta == 0 ? "زي ما هو" : (delta > 0 ? "+١ يوم" : "−١ يوم"),
                    14f, Prefs.ramadanShift(this) == delta ? getColor(R.color.accent)
                            : getColor(R.color.primary), true);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(6), dp(11), dp(6), dp(11));
            b.setBackground(Style.pill(this, getColor(R.color.chip), dp(26)));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setRamadanShift(RamadanActivity.this, delta);
                    recreate();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            row.addView(b, lp);
        }
        root.addView(shift);

        root.addView(text(getString(R.string.ramadan_note), 12f,
                getColor(R.color.textSecondary), false));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(14);
        root.addView(actions, alp);
        TextView share = text(getString(R.string.share_image), 15f, getColor(R.color.primary), true);
        share.setGravity(Gravity.CENTER);
        share.setPadding(0, dp(13), 0, dp(13));
        share.setBackground(Style.panel(this, dp(30f)));
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String body = getString(R.string.ramadan_suhoor) + "  " + timeOf(PrayerCalc.FAJR)
                        + "\n" + getString(R.string.ramadan_iftar) + "  " + timeOf(PrayerCalc.MAGHRIB);
                ShareCard.share(RamadanActivity.this, getString(R.string.ramadan_title), body,
                        getString(R.string.ramadan_note), true);
            }
        });
        actions.addView(share, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(scroll);
    }

    private View eidRow(String label, int days) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(7), 0, dp(7));
        row.addView(text(label, 15f, getColor(R.color.text), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(text(days < 0 ? "—" : (days == 0 ? "النهاردة" : "فاضل " + Arab.digits(days) + " يوم"),
                13f, getColor(R.color.primary), true));
        return row;
    }
}
