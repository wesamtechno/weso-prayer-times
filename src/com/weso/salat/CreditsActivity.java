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

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/** The licences and credits for the recordings, fonts and text the app ships. */
public class CreditsActivity extends Activity {

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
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
        title.setText(getString(R.string.credits_title));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        title.setTextColor(getColor(R.color.text));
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
        card.setPadding(dp(16), dp(14), dp(16), dp(16));

        TextView body = new TextView(this);
        body.setText(readCredits());
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        body.setTextColor(getColor(R.color.textSecondary));
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setLineSpacing(dp(3), 1f);
        // the file is written in English with the Arabic names inline, so it reads
        // left to right without the bidi ordering scrambling the links
        body.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        body.setGravity(Gravity.START);
        card.addView(body);

        root.addView(card);
        setContentView(scroll);
    }

    private String readCredits() {
        StringBuilder sb = new StringBuilder();
        InputStream in = null;
        try {
            in = getAssets().open("credits.txt");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored) {
            }
        }
        return sb.toString();
    }
}
