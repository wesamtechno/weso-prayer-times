package com.weso.salat;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared look: the emerald palette, the Amiri display face, and the ornament pieces. */
public final class Style {

    private static Typeface display;
    private static Typeface quran;

    private Style() {
    }

    public static int dp(Context c, float v) {
        return Math.round(c.getResources().getDisplayMetrics().density * v);
    }

    /** Amiri (SIL Open Font License) for headings, dhikr and the share card. */
    public static synchronized Typeface display(Context c) {
        if (display == null) {
            try {
                display = Typeface.createFromAsset(c.getAssets(), "fonts/amiri.ttf");
            } catch (Throwable t) {
                display = Typeface.SERIF;
            }
        }
        return display;
    }

    /** Amiri Quran (SIL Open Font License) for the mushaf pages. */
    public static synchronized Typeface quran(Context c) {
        if (quran == null) {
            try {
                quran = Typeface.createFromAsset(c.getAssets(), "fonts/amiri-quran.ttf");
            } catch (Throwable t) {
                quran = display(c);
            }
        }
        return quran;
    }

    /** Card surface: dark fill, hairline emerald border. */
    public static GradientDrawable panel(Context c, int radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(c.getColor(R.color.card));
        g.setCornerRadius(radiusPx);
        g.setStroke(Math.max(1, dp(c, 1f)), c.getColor(R.color.cardStroke));
        return g;
    }

    public static GradientDrawable pill(Context c, int fillColor, int radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fillColor);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static void displayFont(TextView t) {
        try {
            t.setTypeface(display(t.getContext()));
        } catch (Throwable ignored) {
        }
    }

    /** Thin rule with a small eight point star in the middle. */
    public static LinearLayout divider(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 6), 0, dp(c, 6));
        View left = new View(c);
        left.setBackgroundColor(c.getColor(R.color.cardStroke));
        row.addView(left, new LinearLayout.LayoutParams(0, Math.max(1, dp(c, 1f)), 1f));
        ImageView star = new ImageView(c);
        star.setImageResource(R.drawable.ornament_star);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(c, 13), dp(c, 13));
        sp.leftMargin = dp(c, 10);
        sp.rightMargin = dp(c, 10);
        row.addView(star, sp);
        View right = new View(c);
        right.setBackgroundColor(c.getColor(R.color.cardStroke));
        row.addView(right, new LinearLayout.LayoutParams(0, Math.max(1, dp(c, 1f)), 1f));
        return row;
    }

    public static ImageView star(Context c, int sizeDp, int colorRes) {
        ImageView v = new ImageView(c);
        v.setImageResource(R.drawable.ornament_star);
        v.setColorFilter(c.getColor(colorRes));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    public static int sp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics());
    }

    private static Typeface kufi;

    public static synchronized Typeface kufi(Context c) {
        if (kufi == null) {
            try {
                kufi = Typeface.createFromAsset(c.getAssets(), "fonts/reemkufi.ttf");
            } catch (Throwable t) {
                kufi = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            }
        }
        return kufi;
    }

    public static void kufiFont(TextView t) {
        if (t != null) {
            t.setTypeface(kufi(t.getContext()));
        }
    }

    private static Typeface card;

    /** Heavier naskh for the shared cards, so the words carry at status size. */
    public static synchronized Typeface card(Context c) {
        if (card == null) {
            try {
                card = Typeface.createFromAsset(c.getAssets(), "fonts/notonaskh-bold.ttf");
            } catch (Throwable t) {
                card = display(c);
            }
        }
        return card;
    }
}
