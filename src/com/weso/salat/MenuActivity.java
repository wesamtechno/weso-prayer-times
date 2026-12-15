package com.weso.salat;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Locale;

/** Everything that is not the prayer times, in one list instead of a wall of buttons. */
public class MenuActivity extends Activity {

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.drawable.pattern_bg);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(16), dp(14), dp(24));
        scroll.addView(root);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText(getString(R.string.back));
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        back.setTextColor(getColor(R.color.primary));
        back.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        back.setPadding(0, dp(6), dp(14), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);

        TextView title = new TextView(this);
        title.setText(getString(R.string.tools_title));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        title.setTextColor(getColor(R.color.text));
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headLp.bottomMargin = dp(14);
        headLp.topMargin = dp(4);
        root.addView(head, headLp);

        root.addView(row(R.drawable.ic_menu_adhkar, getString(R.string.adhkar),
                getString(R.string.adhkar_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(MenuActivity.this, AdhkarActivity.class);
                        i.putExtra(AdhkarActivity.EXTRA_MODE, AdhkarActivity.MODE_HOME);
                        startActivity(i);
                    }
                }));

        root.addView(row(R.drawable.ic_menu_quran, getString(R.string.quran_title),
                getString(R.string.quran_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MenuActivity.this, QuranActivity.class));
                    }
                }));

        root.addView(row(R.drawable.ic_menu_ramadan, getString(R.string.ramadan_title),
                getString(R.string.ramadan_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MenuActivity.this, RamadanActivity.class));
                    }
                }));

        // one screen, with the wudu and prayer tabs inside it
        root.addView(row(R.drawable.ic_menu_kids, getString(R.string.kids_section),
                getString(R.string.kids_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(MenuActivity.this, KidsActivity.class);
                        i.putExtra(KidsActivity.EXTRA_MODE, KidsActivity.MODE_WUDU);
                        startActivity(i);
                    }
                }));

        root.addView(row(R.drawable.ic_menu_adhkar_day, getString(R.string.dua_row_title),
                getString(R.string.dua_row_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(MenuActivity.this, DuaActivity.class);
                        i.putExtra(DuaActivity.EXTRA_MODE, DuaActivity.MODE_DUA);
                        startActivity(i);
                    }
                }));

        root.addView(row(R.drawable.ic_menu_night, getString(R.string.night_title),
                getString(R.string.night_row_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(MenuActivity.this, DuaActivity.class);
                        i.putExtra(DuaActivity.EXTRA_MODE, DuaActivity.MODE_NIGHT);
                        startActivity(i);
                    }
                }));

        root.addView(row(R.drawable.ic_menu_share, getString(R.string.share_times_row),
                getString(R.string.share_times_row_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        shareToday();
                    }
                }));

        root.addView(row(R.drawable.ic_menu_settings, getString(R.string.settings),
                getString(R.string.settings_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MenuActivity.this, SettingsActivity.class));
                    }
                }));

        setContentView(scroll);
    }

    private void shareToday() {
        Method m = Prefs.method(this);
        Calendar now = Calendar.getInstance();
        PrayerCalc.Times t = PrayerCalc.compute(Prefs.lat(this), Prefs.lon(this),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH), m.fajrAngle, m.ishaAngle, m.ishaMinutes);
        int[] order = {PrayerCalc.FAJR, PrayerCalc.DHUHR,
                PrayerCalc.ASR, PrayerCalc.MAGHRIB, PrayerCalc.ISHA};
        int[] labels = {R.string.fajr, R.string.dhuhr,
                R.string.asr, R.string.maghrib, R.string.isha};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < order.length; i++) {
            sb.append(getString(labels[i])).append("   ")
                    .append(clock(t.millis[order[i]])).append("\n");
        }
        ShareCard.pickAndShare(this, getString(R.string.times_title), sb.toString().trim(),
                HijriDate.format(this, now));
    }

    private String clock(long ms) {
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

    private View row(int iconRes, String label, String hint, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Style.panel(this, dp(16f)));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(9);
        row.setLayoutParams(lp);

        LinearLayout badge = new LinearLayout(this);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Style.pill(this, getColor(R.color.chip), dp(13)));
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        badge.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(42), dp(42));
        blp.leftMargin = dp(12);
        row.addView(badge, blp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(label);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        name.setTextColor(getColor(R.color.text));
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        texts.addView(name);
        TextView sub = new TextView(this);
        sub.setText(hint);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        sub.setTextColor(getColor(R.color.textSecondary));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(2);
        texts.addView(sub, slp);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chev = new TextView(this);
        chev.setText("‹");
        chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        chev.setTextColor(getColor(R.color.primary));
        row.addView(chev);

        row.setOnClickListener(click);
        return row;
    }
}
