package com.weso.salat;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

public class SettingsActivity extends Activity {

    private static final int REQ_LOC = 200;
    private static final int REQ_NOTIF = 201;

    private final TextView[] prayerValue = new TextView[5];
    private TextView methodValue;
    private TextView hijriValue;
    private TextView locationValue;
    private TextView cityValue;
    private TextView exactValue;
    private TextView lastAdhanValue;
    private TextView batteryValue;
    private TextView preAlertValue;
    private TextView cardStyleValue;
    private TextView morningValue;
    private TextView eveningValue;
    private TextView afterAdhkarValue;
    private TextView sleepValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    // ---------------------------------------------------------------- ui kit

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private TextView text(String s, float sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(getColor(colorRes));
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        }
        return t;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(Style.panel(this, dp(20f)));
        l.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        l.setLayoutParams(lp);
        return l;
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout clickRow(String label, TextView value, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(12), dp(2), dp(12));
        TextView l2 = text(label, 16f, R.color.text, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(l2, lp);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        value.setTextColor(getColor(R.color.primary));
        value.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        row.addView(value);
        row.setOnClickListener(l);
        return row;
    }

    private Switch switchRow(String label, boolean checked, android.widget.CompoundButton.OnCheckedChangeListener l) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        s.setTextColor(getColor(R.color.text));
        s.setChecked(checked);
        s.setPadding(dp(2), dp(10), dp(2), dp(10));
        s.setOnCheckedChangeListener(l);
        return s;
    }

    // ------------------------------------------------------------------ build

    private void buildUi() {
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
        TextView title = text(getString(R.string.settings), 22f, R.color.text, true);
        head.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView back = text(getString(R.string.back), 15f, R.color.primary, true);
        back.setPadding(dp(10), dp(8), dp(10), dp(8));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headLp.bottomMargin = dp(14);
        root.addView(head, headLp);

        // ---- adhan per prayer
        LinearLayout adhanCard = card();
        adhanCard.addView(text(getString(R.string.adhan_per_prayer), 16f, R.color.text, true));
        adhanCard.addView(text(getString(R.string.adhan_per_prayer_hint), 12f,
                R.color.textSecondary, false));
        for (int slot = 0; slot < 5; slot++) {
            final int s = slot;
            prayerValue[slot] = text("", 14f, R.color.primary, true);
            adhanCard.addView(clickRow(getString(NextPrayer.SLOT_LABEL[slot]), prayerValue[slot],
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            chooseMode(s);
                        }
                    }));
        }
        root.addView(adhanCard);

        // ---- sound behaviour
        LinearLayout soundCard = card();
        soundCard.addView(text(getString(R.string.sound_title), 16f, R.color.text, true));
        soundCard.addView(switchRow(getString(R.string.silent_during_adhan),
                Prefs.silentDuringAdhan(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setSilentDuringAdhan(SettingsActivity.this, checked);
                    }
                }));
        soundCard.addView(text(getString(R.string.silent_hint), 12f, R.color.textSecondary, false));
        soundCard.addView(switchRow(getString(R.string.lock_toggle), Prefs.lockNotification(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setLockNotification(SettingsActivity.this, checked);
                        if (checked) {
                            Notifier.updateLock(SettingsActivity.this);
                        } else {
                            Notifier.cancel(SettingsActivity.this);
                        }
                    }
                }));
        root.addView(soundCard);

        // ---- pre-adhan (iqama) reminder
        LinearLayout preCard = card();
        preCard.addView(text(getString(R.string.pre_alert_section), 16f, R.color.text, true));
        preCard.addView(switchRow(getString(R.string.pre_alert_on), Prefs.preAlert(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setPreAlert(SettingsActivity.this, checked, Prefs.preAlertMinutes(SettingsActivity.this));
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                    }
                }));
        preAlertValue = text("", 14f, R.color.primary, true);
        preCard.addView(clickRow(getString(R.string.pre_alert_section), preAlertValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        choosePreMinutes();
                    }
                }));
        root.addView(preCard);

        // ---- adhkar reminders
        LinearLayout adhkarCard = card();
        adhkarCard.addView(text(getString(R.string.adhkar_section), 16f, R.color.text, true));
        adhkarCard.addView(switchRow(getString(R.string.adhkar_morning_time),
                Prefs.adhkarReminder(this, true),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setAdhkarReminder(SettingsActivity.this, true, checked,
                                Prefs.adhkarMinutes(SettingsActivity.this, true));
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                    }
                }));
        morningValue = text("", 14f, R.color.primary, true);
        adhkarCard.addView(clickRow(getString(R.string.adhkar_morning_time), morningValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickTime(true);
                    }
                }));
        adhkarCard.addView(switchRow(getString(R.string.adhkar_evening_time),
                Prefs.adhkarReminder(this, false),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setAdhkarReminder(SettingsActivity.this, false, checked,
                                Prefs.adhkarMinutes(SettingsActivity.this, false));
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                    }
                }));
        eveningValue = text("", 14f, R.color.primary, true);
        adhkarCard.addView(clickRow(getString(R.string.adhkar_evening_time), eveningValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickTime(false);
                    }
                }));
        adhkarCard.addView(switchRow(getString(R.string.adhkar_after_toggle),
                Prefs.afterAdhkar(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setAfterAdhkar(SettingsActivity.this, checked,
                                Prefs.afterAdhkarMinutes(SettingsActivity.this));
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                    }
                }));
        afterAdhkarValue = text("", 14f, R.color.primary, true);
        adhkarCard.addView(clickRow(getString(R.string.adhkar_after_toggle), afterAdhkarValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseAfterMinutes();
                    }
                }));
        adhkarCard.addView(switchRow(getString(R.string.kahf_toggle), Prefs.kahfReminder(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setKahfReminder(SettingsActivity.this, checked);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                    }
                }));
        adhkarCard.addView(switchRow(getString(R.string.nudge_toggle), Prefs.adhkarNudge(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setAdhkarNudge(SettingsActivity.this, checked);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                    }
                }));
        root.addView(adhkarCard);

        // ---- sleep and wake adhkar
        LinearLayout sleepCard = card();
        sleepCard.addView(text(getString(R.string.sleep_section), 16f, R.color.text, true));
        sleepCard.addView(switchRow(getString(R.string.sleep_reminder),
                Prefs.sleepReminder(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setSleepReminder(SettingsActivity.this, checked, Prefs.sleepMinutes(SettingsActivity.this));
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                    }
                }));
        sleepValue = text("", 14f, R.color.primary, true);
        sleepCard.addView(clickRow(getString(R.string.sleep_reminder), sleepValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickSleep();
                    }
                }));
        sleepCard.addView(switchRow(getString(R.string.wake_reminder),
                Prefs.wakeReminder(this),
                new android.widget.CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                        Prefs.setWakeReminder(SettingsActivity.this, checked);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                    }
                }));
        sleepCard.addView(text(getString(R.string.wake_hint), 12f, R.color.textSecondary, false));
        root.addView(sleepCard);

        // ---- method
        LinearLayout methodCard = card();
        methodValue = text("", 14f, R.color.primary, true);
        methodCard.addView(clickRow(getString(R.string.calc_method), methodValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showMethodDialog();
                    }
                }));
        methodCard.addView(text(getString(R.string.calc_method_hint), 12f,
                R.color.textSecondary, false));
        hijriValue = text("", 14f, R.color.primary, true);
        methodCard.addView(clickRow(getString(R.string.hijri_adjust), hijriValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseHijriAdjust();
                    }
                }));
        methodCard.addView(text(getString(R.string.hijri_hint), 12f, R.color.textSecondary, false));
        root.addView(methodCard);

        // ---- location
        LinearLayout locCard = card();
        locCard.addView(text(getString(R.string.location), 16f, R.color.text, false));
        cityValue = text("", 14f, R.color.primary, true);
        locCard.addView(clickRow(getString(R.string.city_title), cityValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseCity();
                    }
                }));
        locationValue = text("", 13f, R.color.textSecondary, false);
        LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lvLp.topMargin = dp(6);
        locCard.addView(locationValue, lvLp);
        locCard.addView(button(getString(R.string.update_location), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED
                        || checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED) {
                    setResult(RESULT_OK);
                    finish();
                } else {
                    requestPermissions(new String[]{
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                    }, REQ_LOC);
                }
            }
        }));
        root.addView(locCard);

        // ---- reliability
        LinearLayout bgCard = card();
        bgCard.addView(text(getString(R.string.background_title), 16f, R.color.text, false));
        bgCard.addView(text(getString(R.string.background_hint), 12f, R.color.textSecondary, false));
        exactValue = text("", 13f, R.color.textSecondary, false);
        LinearLayout.LayoutParams evLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        evLp.topMargin = dp(10);
        bgCard.addView(exactValue, evLp);
        lastAdhanValue = text("", 13f, R.color.textSecondary, false);
        LinearLayout.LayoutParams laLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        laLp.topMargin = dp(10);
        bgCard.addView(lastAdhanValue, laLp);
        bgCard.addView(button(getString(R.string.allow_exact), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openExactAlarmSettings();
            }
        }));
        batteryValue = text("", 13f, R.color.textSecondary, false);
        bgCard.addView(batteryValue);
        bgCard.addView(button(getString(R.string.allow_battery), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openBatterySettings();
            }
        }));
        if (Build.VERSION.SDK_INT >= 33) {
            bgCard.addView(button(getString(R.string.allow_notifications), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                }
            }));
        }
        bgCard.addView(text(getString(R.string.widget_hint), 12f, R.color.textSecondary, false));
        root.addView(bgCard);

        // ---- test
        LinearLayout testCard = card();
        testCard.addView(text(getString(R.string.test_title), 16f, R.color.text, false));
        testCard.addView(text(getString(R.string.test_hint), 12f, R.color.textSecondary, false));
        testCard.addView(button(getString(R.string.test_adhan), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent svc = new Intent(SettingsActivity.this, AdhanService.class);
                svc.setAction(AdhanService.ACTION_PLAY);
                svc.putExtra(AdhanReceiver.EXTRA_PRAYER, 0);
                svc.putExtra(AdhanService.EXTRA_TEST, true);
                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(svc);
                } else {
                    startService(svc);
                }
            }
        }));
        root.addView(testCard);

        // ---- the artwork the shared cards are drawn on
        LinearLayout styleCard = card();
        styleCard.addView(text(getString(R.string.card_style), 16f, R.color.text, false));
        cardStyleValue = text("", 14f, R.color.primary, true);
        styleCard.addView(clickRow(getString(R.string.card_style), cardStyleValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseCardStyle();
                    }
                }));
        root.addView(styleCard);

        // ---- credits, because two of the three adhan recordings must be attributed
        LinearLayout creditsCard = card();
        creditsCard.addView(button(getString(R.string.credits_open), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, CreditsActivity.class));
            }
        }));
        root.addView(creditsCard);

        String version = "";
        try {
            android.content.pm.PackageInfo pi = getPackageManager()
                    .getPackageInfo(getPackageName(), 0);
            version = pi.versionName + " (" + pi.versionCode + ")";
        } catch (Throwable ignored) {
        }
        TextView about = text(getString(R.string.about_text) + "\n"
                + getString(R.string.about_version, version), 12f, R.color.textSecondary, false);
        about.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.topMargin = dp(10);
        root.addView(about, aLp);

        setContentView(scroll);
    }

    // ---------------------------------------------------------------- dialogs

    private void chooseMode(final int slot) {
        final int[] modes = {Prefs.ADHAN_FULL, Prefs.ADHAN_TAKBIR, Prefs.ADHAN_OFF};
        String[] labels = {getString(R.string.adhan_full), getString(R.string.adhan_takbir),
                getString(R.string.adhan_off)};
        int checked = 0;
        for (int i = 0; i < modes.length; i++) {
            if (Prefs.adhanMode(this, slot) == modes[i]) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(NextPrayer.SLOT_LABEL[slot])
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Prefs.setAdhanMode(SettingsActivity.this, slot, modes[which]);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                        d.dismiss();
                        if (modes[which] == Prefs.ADHAN_FULL) {
                            chooseMuezzin(slot);
                        }
                    }
                })
                .show();
    }

    private void chooseCardStyle() {
        final int[] ids = {1, 2, 3};
        String[] labels = {getString(R.string.card_style_1), getString(R.string.card_style_2),
                getString(R.string.card_style_3)};
        int checked = Prefs.cardStyle(this) - 1;
        new AlertDialog.Builder(this)
                .setTitle(R.string.card_style)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Prefs.setCardStyle(SettingsActivity.this, ids[which]);
                        refreshStatus();
                        d.dismiss();
                    }
                })
                .show();
    }

    private void chooseMuezzin(final int slot) {
        // the Kuwaiti recording is the Fajr adhan, so it is only offered at Fajr
        final int[] ids = slot == 0 ? new int[]{0, 1, 2} : new int[]{0, 2};
        String[] labels = slot == 0
                ? new String[]{getString(R.string.muezzin_makkah), getString(R.string.muezzin_kuwait),
                        getString(R.string.muezzin_egypt)}
                : new String[]{getString(R.string.muezzin_makkah),
                        getString(R.string.muezzin_egypt)};
        int checked = 0;
        for (int i = 0; i < ids.length; i++) {
            if (Prefs.muezzin(this, slot) == ids[i]) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.muezzin_choose)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Prefs.setMuezzin(SettingsActivity.this, slot, ids[which]);
                        refreshStatus();
                        d.dismiss();
                    }
                })
                .show();
    }

    private void choosePreMinutes() {
        final int[] mins = {5, 10, 15, 20, 30};
        String[] labels = new String[mins.length];
        int checked = 2;
        for (int i = 0; i < mins.length; i++) {
            labels[i] = getString(R.string.pre_alert_minutes, String.valueOf(mins[i]));
            if (Prefs.preAlertMinutes(this) == mins[i]) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.pre_alert_section)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Prefs.setPreAlert(SettingsActivity.this, true, mins[which]);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                        d.dismiss();
                    }
                })
                .show();
    }

    private void pickTime(final boolean morning) {
        int minutes = Prefs.adhkarMinutes(this, morning);
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                Prefs.setAdhkarReminder(SettingsActivity.this, morning, true, hourOfDay * 60 + minute);
                AdhanScheduler.reschedule(SettingsActivity.this);
                refreshStatus();
            }
        }, minutes / 60, minutes % 60, false).show();
    }

    private void pickSleep() {
        int minutes = Prefs.sleepMinutes(this);
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                Prefs.setSleepReminder(SettingsActivity.this, true, hourOfDay * 60 + minute);
                AdhanScheduler.reschedule(SettingsActivity.this);
                refreshStatus();
            }
        }, minutes / 60, minutes % 60, false).show();
    }

    private void chooseAfterMinutes() {
        final int[] mins = {5, 10, 15, 20, 30};
        String[] labels = new String[mins.length];
        int checked = 1;
        for (int i = 0; i < mins.length; i++) {
            labels[i] = getString(R.string.adhkar_after_minutes, String.valueOf(mins[i]));
            if (mins[i] == Prefs.afterAdhkarMinutes(this)) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.adhkar_after_toggle)
                .setSingleChoiceItems(labels, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.setAfterAdhkar(SettingsActivity.this, true, mins[which]);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                        d.dismiss();
                    }
                })
                .show();
    }

    private void chooseCity() {
        final java.util.List<String> labels = new java.util.ArrayList<String>();
        labels.add(getString(R.string.city_auto));
        for (String n : Cities.NAMES) {
            labels.add(n);
        }
        int checked = 0;
        if (Prefs.cityMode(this)) {
            checked = 1 + Math.max(0, Cities.indexOf(Prefs.city(this)));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.city_title)
                .setSingleChoiceItems(labels.toArray(new String[0]), checked,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                if (which == 0) {
                                    Prefs.clearCity(SettingsActivity.this);
                                } else {
                                    int idx = which - 1;
                                    Prefs.setCity(SettingsActivity.this, Cities.NAMES[idx],
                                            Cities.COORDS[idx][0], Cities.COORDS[idx][1]);
                                }
                                AdhanScheduler.reschedule(SettingsActivity.this);
                                refreshStatus();
                                d.dismiss();
                            }
                        })
                .show();
    }

    private void chooseHijriAdjust() {
        final int[] vals = {-2, -1, 0, 1, 2};
        String[] labels = new String[vals.length];
        int checked = 2;
        for (int i = 0; i < vals.length; i++) {
            labels[i] = vals[i] == 0 ? "بدون تعديل"
                    : getString(R.string.hijri_adjust_value, (vals[i] > 0 ? "+" : "") + vals[i]);
            if (Prefs.hijriAdjust(this) == vals[i]) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.hijri_adjust)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Prefs.setHijriAdjust(SettingsActivity.this, vals[which]);
                        refreshStatus();
                        d.dismiss();
                    }
                })
                .show();
    }

    private void showMethodDialog() {
        final Method[] all = Method.values();
        String[] labels = new String[all.length];
        int checked = 0;
        Method current = Prefs.method(this);
        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
            if (all[i] == current) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.calc_method)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.setMethod(SettingsActivity.this, all[which]);
                        AdhanScheduler.reschedule(SettingsActivity.this);
                        refreshStatus();
                        dialog.dismiss();
                    }
                })
                .show();
    }

    // ----------------------------------------------------------------- status

    private void refreshStatus() {
        for (int slot = 0; slot < 5; slot++) {
            if (prayerValue[slot] == null) {
                continue;
            }
            int mode = Prefs.adhanMode(this, slot);
            String m = mode == Prefs.ADHAN_OFF ? getString(R.string.mode_short_off)
                    : mode == Prefs.ADHAN_TAKBIR ? getString(R.string.mode_short_takbir)
                    : getString(R.string.mode_short_full) + " · " + muezzinName(Prefs.muezzin(this, slot));
            prayerValue[slot].setText(m);
        }
        if (methodValue != null) {
            methodValue.setText(Prefs.method(this).label);
        }
        if (hijriValue != null) {
            int adj = Prefs.hijriAdjust(this);
            hijriValue.setText(adj == 0 ? "بدون تعديل"
                    : getString(R.string.hijri_adjust_value, (adj > 0 ? "+" : "") + adj));
        }
        if (cityValue != null) {
            cityValue.setText(Prefs.cityMode(this) ? Prefs.city(this) : getString(R.string.city_auto));
        }
        if (locationValue != null) {
            if (Prefs.hasFix(this)) {
                locationValue.setText(getString(R.string.location_fix,
                        String.format(java.util.Locale.US, "%.3f", Prefs.lat(this)),
                        String.format(java.util.Locale.US, "%.3f", Prefs.lon(this))));
            } else {
                locationValue.setText(getString(R.string.location_default));
            }
        }
        if (exactValue != null) {
            exactValue.setText(AdhanScheduler.canScheduleExact(this)
                    ? getString(R.string.exact_ok) : getString(R.string.exact_denied));
        }
        if (batteryValue != null) {
            boolean ignoring = false;
            try {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                ignoring = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
            } catch (Throwable ignored) {
            }
            batteryValue.setText(ignoring ? getString(R.string.battery_ok)
                    : getString(R.string.battery_denied));
        }
        if (lastAdhanValue != null) {
            lastAdhanValue.setText(lastAdhanText());
        }
        if (cardStyleValue != null) {
            int style = Prefs.cardStyle(this);
            cardStyleValue.setText(style == 2 ? getString(R.string.card_style_2)
                    : style == 3 ? getString(R.string.card_style_3)
                    : getString(R.string.card_style_1));
        }
        if (preAlertValue != null) {
            preAlertValue.setText(Prefs.preAlert(this)
                    ? getString(R.string.pre_alert_minutes, String.valueOf(Prefs.preAlertMinutes(this)))
                    : getString(R.string.off));
        }
        if (morningValue != null) {
            morningValue.setText(Prefs.adhkarReminder(this, true)
                    ? Prefs.formatMinutes(Prefs.adhkarMinutes(this, true)) : getString(R.string.off));
        }
        if (eveningValue != null) {
            eveningValue.setText(Prefs.adhkarReminder(this, false)
                    ? Prefs.formatMinutes(Prefs.adhkarMinutes(this, false)) : getString(R.string.off));
        }
        if (afterAdhkarValue != null) {
            afterAdhkarValue.setText(Prefs.afterAdhkar(this)
                    ? getString(R.string.adhkar_after_minutes,
                    String.valueOf(Prefs.afterAdhkarMinutes(this)))
                    : getString(R.string.off));
        }
        if (sleepValue != null) {
            sleepValue.setText(Prefs.sleepReminder(this)
                    ? Prefs.formatMinutes(Prefs.sleepMinutes(this)) : getString(R.string.off));
        }
    }

    /** Scheduled against actually fired: the honest number, not a guess. */
    private String lastAdhanText() {
        long sched = Prefs.lastAdhanScheduled(this);
        long fired = Prefs.lastAdhanFired(this);
        int slot = Prefs.lastAdhanSlot(this);
        if (sched == 0L || fired == 0L || slot < 0 || slot > 4) {
            return getString(R.string.last_adhan_none);
        }
        long diff = (fired - sched) / 1000L;
        if (diff < -60L || diff > 7200L) {
            return getString(R.string.last_adhan_old, NextPrayer.formatTime(fired));
        }
        return getString(R.string.last_adhan, getString(NextPrayer.SLOT_LABEL[slot]),
                NextPrayer.formatTime(sched), NextPrayer.formatTime(fired),
                (diff >= 0 ? "+" : "") + diff);
    }

    private String muezzinName(int id) {
        switch (id) {
            case 1:
                return getString(R.string.muezzin_kuwait);
            case 2:
                return getString(R.string.muezzin_egypt);
            default:
                return getString(R.string.muezzin_makkah);
        }
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
                return;
            } catch (Throwable ignored) {
            }
        }
        openAppDetails();
    }

    private void openBatterySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        } catch (Throwable ignored) {
        }
        openAppDetails();
    }

    private void openAppDetails() {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }
}
