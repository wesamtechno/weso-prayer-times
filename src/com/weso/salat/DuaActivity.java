package com.weso.salat;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.Random;

/** The dua of the day and the last third of the night, off the home screen and into the menu. */
public class DuaActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final int MODE_DUA = 0;
    public static final int MODE_NIGHT = 1;

    private TextView duaText;
    private TextView duaSource;
    private String currentDua = "";
    private String currentDuaRef = "";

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

    private TextView pill(String label, View.OnClickListener l) {
        TextView t = text(label, 13f, R.color.primary, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        t.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        t.setOnClickListener(l);
        return t;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int mode = getIntent().getIntExtra(EXTRA_MODE, MODE_DUA);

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
        TextView back = text(getString(R.string.back), 15f, R.color.primary, true);
        back.setPadding(0, dp(6), dp(14), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        TextView title = text(mode == MODE_NIGHT ? getString(R.string.night_title)
                : getString(R.string.dua_row_title), 22f, R.color.text, true);
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headLp.bottomMargin = dp(14);
        headLp.topMargin = dp(4);
        root.addView(head, headLp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Style.panel(this, dp(20f)));
        card.setPadding(dp(18), dp(16), dp(18), dp(16));

        if (mode == MODE_NIGHT) {
            long[] third = Night.lastThird(this);
            String left = Night.remaining(third[0]);
            TextView body = text(getString(R.string.night_body, Night.format(third[0]),
                    Night.format(third[1]), left.length() > 0 ? left : "—"), 17f, R.color.text, false);
            body.setLineSpacing(dp(4), 1f);
            card.addView(body);
        } else {
            duaText = text("", 18f, R.color.text, false);
            Style.displayFont(duaText);
            duaText.setLineSpacing(dp(5), 1f);
            card.addView(duaText);

            duaSource = text("", 11f, R.color.textSecondary, false);
            LinearLayout.LayoutParams dsLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dsLp.topMargin = dp(10);
            card.addView(duaSource, dsLp);

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            TextView another = pill(getString(R.string.dua_another), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showRandomDua();
                }
            });
            TextView share = pill(getString(R.string.dua_share), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shareDua();
                }
            });
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            half.leftMargin = dp(3);
            half.rightMargin = dp(3);
            btns.addView(another, half);
            LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            half2.leftMargin = dp(3);
            half2.rightMargin = dp(3);
            btns.addView(share, half2);
            LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            btLp.topMargin = dp(14);
            card.addView(btns, btLp);
        }

        root.addView(card);
        setContentView(scroll);

        if (mode != MODE_NIGHT) {
            showRandomDua();
        }
    }

    private void showRandomDua() {
        List<Adhkar.Chapter> chapters = Adhkar.chapters(this);
        if (chapters.isEmpty() || duaText == null) {
            return;
        }
        Random rnd = new Random();
        for (int tries = 0; tries < 20; tries++) {
            Adhkar.Chapter c = chapters.get(rnd.nextInt(chapters.size()));
            if (c.items.isEmpty()) {
                continue;
            }
            Adhkar.Item it = c.items.get(rnd.nextInt(c.items.size()));
            if (it.text == null || it.text.length() < 30) {
                continue;
            }
            String t = it.text;
            if (t.length() > 340) {
                t = t.substring(0, 340) + "…";
            }
            currentDua = t;
            currentDuaRef = it.ref == null ? "" : it.ref;
            break;
        }
        if (currentDua.length() == 0) {
            return;
        }
        duaText.setText(currentDua);
        if (currentDuaRef.length() > 0) {
            duaSource.setText(getString(R.string.source_label, currentDuaRef));
            duaSource.setVisibility(View.VISIBLE);
        } else {
            duaSource.setVisibility(View.GONE);
        }
    }

    private void shareDua() {
        if (currentDua.length() == 0) {
            return;
        }
        ShareCard.pickAndShare(this, getString(R.string.dua_row_title), currentDua, currentDuaRef);
    }
}
