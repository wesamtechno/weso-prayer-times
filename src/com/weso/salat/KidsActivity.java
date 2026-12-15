package com.weso.salat;

import android.app.Activity;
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

/**
 * One teaching section: wudu and prayer, eight steps each. The pictures are looked up
 * by name (kids_w1..w8, kids_p1..p8) so a step shows a placeholder until its picture
 * is added, instead of failing the build.
 */
public class KidsActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final String MODE_WUDU = "wudu";
    public static final String MODE_PRAYER = "prayer";

    private static final int[] WUDU_STEPS = {R.string.kids_w1, R.string.kids_w2, R.string.kids_w3,
            R.string.kids_w4, R.string.kids_w5, R.string.kids_w6, R.string.kids_w7, R.string.kids_w8};
    private static final int[] PRAYER_STEPS = {R.string.kids_p1, R.string.kids_p2, R.string.kids_p3,
            R.string.kids_p4, R.string.kids_p5, R.string.kids_p6, R.string.kids_p7, R.string.kids_p8};

    private boolean wudu = true;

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

    private int drawableFor(String name) {
        try {
            return getResources().getIdentifier(name, "drawable", getPackageName());
        } catch (Throwable t) {
            return 0;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getIntent() != null && MODE_PRAYER.equals(getIntent().getStringExtra(EXTRA_MODE))) {
            wudu = false;
        }
        build();
    }

    private void build() {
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
        TextView title = text(getString(R.string.kids_section), 19f, getColor(R.color.text), true);
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        root.addView(head, hlp);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(12);
        root.addView(tabs, tlp);
        for (int i = 0; i < 2; i++) {
            final boolean isWudu = i == 0;
            boolean on = isWudu == wudu;
            TextView t = text(getString(isWudu ? R.string.kids_wudu_tab : R.string.kids_prayer_tab),
                    15f, on ? getColor(R.color.accent) : getColor(R.color.textSecondary), true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(12), dp(6), dp(12));
            t.setBackground(Style.pill(this, getColor(R.color.chip), dp(26)));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    wudu = isWudu;
                    build();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            tabs.addView(t, lp);
        }

        int[] steps = wudu ? WUDU_STEPS : PRAYER_STEPS;
        for (int i = 0; i < steps.length; i++) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Style.panel(this, dp(20f)));
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = dp(12);
            card.setLayoutParams(clp);

            card.addView(text(getString(R.string.kids_step, Arab.digits(i + 1)), 12f,
                    getColor(R.color.textSecondary), false));
            TextView name = text(getString(steps[i]), 18f, getColor(R.color.text), true);
            Style.displayFont(name);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = dp(4);
            card.addView(name, nlp);

            int res = drawableFor((wudu ? "kids_w" : "kids_p") + (i + 1));
            if (res != 0) {
                ImageView img = new ImageView(this);
                img.setImageResource(res);
                img.setAdjustViewBounds(true);
                img.setScaleType(ImageView.ScaleType.FIT_CENTER);
                // square pictures keep their shape at the full card width
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ilp.topMargin = dp(10);
                img.setLayoutParams(ilp);
                card.addView(img);
            } else {
                LinearLayout placeholder = new LinearLayout(this);
                placeholder.setGravity(Gravity.CENTER);
                placeholder.setBackground(Style.pill(this, getColor(R.color.chip), dp(14)));
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
                plp.topMargin = dp(10);
                placeholder.setLayoutParams(plp);
                placeholder.addView(text(getString(R.string.kids_image_pending), 13f,
                        getColor(R.color.textSecondary), false));
                card.addView(placeholder);
            }
            root.addView(card);
        }
        setContentView(scroll);
    }
}
