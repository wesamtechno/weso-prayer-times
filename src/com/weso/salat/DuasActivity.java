package com.weso.salat;

import android.app.Activity;
import android.content.Intent;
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
import java.util.Map;

/** أدعية: themes first, then the supplications of that theme, each with its source. */
public class DuasActivity extends Activity {

    public static final String EXTRA_CATEGORY = "category";

    private String category = "";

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
        l.setBackground(Style.panel(this, dp(18f)));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        l.setLayoutParams(lp);
        return l;
    }

    private String arabicDigits(int n) {
        StringBuilder sb = new StringBuilder();
        String s = String.valueOf(n);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            sb.append(ch >= '0' && ch <= '9' ? (char) (0x0660 + (ch - '0')) : ch);
        }
        return sb.toString();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getIntent() != null && getIntent().getStringExtra(EXTRA_CATEGORY) != null) {
            category = getIntent().getStringExtra(EXTRA_CATEGORY);
        }
        if (category.length() == 0) {
            buildCategories();
        } else {
            buildDuas(category);
        }
    }

    private void buildCategories() {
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
        TextView back = text(getString(R.string.back), 15f, R.color.primary, true);
        back.setPadding(0, dp(6), dp(14), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        TextView title = text(getString(R.string.duas_title), 18f, R.color.text, true);
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        hlp.topMargin = dp(6);
        root.addView(head, hlp);

        LinearLayout note = card();
        note.addView(text(getString(R.string.duas_source), 11f, R.color.textSecondary, false));
        root.addView(note);

        final Map<String, Integer> cats = DuaBook.categories(this);
        if (cats.isEmpty()) {
            root.addView(text(getString(R.string.adhkar_empty), 14f, R.color.textSecondary, false));
            setContentView(scroll);
            return;
        }
        for (Map.Entry<String, Integer> e : cats.entrySet()) {
            final String name = e.getKey();
            LinearLayout row = card();
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            TextView t = text(name, 16f, R.color.text, true);
            line.addView(t, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView c = text(getString(R.string.duas_count, arabicDigits(e.getValue())),
                    12f, R.color.accent, true);
            line.addView(c);
            row.addView(line);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(DuasActivity.this, DuasActivity.class);
                    i.putExtra(EXTRA_CATEGORY, name);
                    startActivity(i);
                }
            });
            root.addView(row);
        }
        setContentView(scroll);
    }

    private void buildDuas(String cat) {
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
        TextView back = text(getString(R.string.back), 15f, R.color.primary, true);
        back.setPadding(0, dp(6), dp(14), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        TextView title = text(cat, 18f, R.color.text, true);
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        hlp.topMargin = dp(6);
        root.addView(head, hlp);

        List<DuaBook.Dua> list = DuaBook.inCategory(this, cat);
        for (final DuaBook.Dua d : list) {
            LinearLayout box = card();
            if (d.title.length() > 0) {
                box.addView(text(d.title, 14f, R.color.accent, true));
            }
            TextView body = text(d.text, 17f, R.color.text, false);
            body.setTypeface(Style.quran(this));
            body.setLineSpacing(dp(5), 1f);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(6);
            box.addView(body, blp);
            if (d.ref.length() > 0) {
                TextView ref = text(d.ref, 11f, R.color.textSecondary, false);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(8);
                box.addView(ref, rlp);
            }
            TextView share = text(getString(R.string.share), 13f, R.color.accent, true);
            share.setGravity(Gravity.CENTER);
            share.setPadding(dp(12), dp(6), dp(12), dp(6));
            share.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
            LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            shLp.topMargin = dp(10);
            box.addView(share, shLp);
            share.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ShareCard.pickAndShare(DuasActivity.this,
                            d.title.length() > 0 ? d.title : getString(R.string.duas_title),
                            d.text, d.ref);
                }
            });
            root.addView(box);
        }
        setContentView(scroll);
    }
}
