package com.weso.salat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.widget.LinearLayout;

/**
 * A panel shaped like a real mihrab niche: a two centred pointed arch whose centres
 * sit on the springing line, a thin gold inner border, slender colonnettes with
 * capitals, a keystone at the apex and a flat filled base.
 *
 * The arch springs from about two thirds of the panel height, which falls out of the
 * geometry: the rise of a pointed arch is fixed by its span (0.548 of the width at
 * these centres), and the panel carries its content below that springing line.
 */
public class MihrabPanel extends LinearLayout {

    /** Distance from each springing point to the centre of the opposite arc. */
    private static final float CENTRE_RATIO = 0.62f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hoodLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outer = new Path();
    private final Path inner = new Path();
    private final Path hood = new Path();
    private int appliedTop = -1;

    public MihrabPanel(Context c) {
        super(c);
        setWillNotDraw(false);
        setOrientation(VERTICAL);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(c.getColor(R.color.card));
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(dp(1f));
        edge.setColor(c.getColor(R.color.cardStroke));
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(dp(1f));
        gold.setColor(alpha(c.getColor(R.color.accent), 165));
        detail.setStyle(Paint.Style.FILL);
        detail.setColor(alpha(c.getColor(R.color.accent), 120));
        hoodLine.setStyle(Paint.Style.STROKE);
        hoodLine.setStrokeWidth(dp(1f));
        hoodLine.setColor(alpha(c.getColor(R.color.accent), 60));
    }

    private float dp(float v) {
        return getResources().getDisplayMetrics().density * v;
    }

    private static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }

    /** Height of the arch for a panel this wide. */
    public static float rise(float width) {
        float a = CENTRE_RATIO * width;
        float half = width / 2f;
        return (float) Math.sqrt(Math.max(0f, a * a - (a - half) * (a - half)));
    }

    /**
     * The arch offset is worked out before the panel is measured, so the measured
     * height already includes it. Doing this in onSizeChanged left the first measure
     * short by the offset, and the panel then clipped its own last rows: the times
     * screen lost Maghrib and Isha on some launches and had nothing to scroll.
     */
    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int top = archTop(MeasureSpec.getSize(wSpec));
        if (top != appliedTop) {
            appliedTop = top;
            super.setPadding(getPaddingLeft(), top, getPaddingRight(), getPaddingBottom());
        }
        super.onMeasure(wSpec, hSpec);
    }

    /**
     * How far the content starts below the top of the panel. The content begins inside
     * the lower part of the arch, where it is still almost the full width, so the hood
     * above it is not wasted space. Capped so a wide phone cannot push the times down.
     */
    public int archTop(int width) {
        float t = Math.min(rise(width) * 0.30f, dp(44f));
        return Math.round(t) + Math.round(dp(4f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float spring = rise(w);

        build(outer, w, h, spring, 0f);
        canvas.drawPath(outer, fill);
        canvas.drawPath(outer, edge);

        // a nested hood moulding, the way a carved mihrab has an inner order
        build(hood, w, h, spring, dp(22f));
        canvas.drawPath(hood, hoodLine);

        build(inner, w, h, spring, dp(7f));
        canvas.drawPath(inner, gold);

        drawColonnettes(canvas, w, h, spring);
        drawKeystone(canvas, w, spring);
    }

    private void build(Path path, float w, float h, float spring, float inset) {
        float a = CENTRE_RATIO * w;
        float r = a - inset;
        float half = w / 2f;
        float rise = (float) Math.sqrt(Math.max(0f, r * r - (a - half) * (a - half)));
        float apexY = spring - rise;
        double leftEnd = Math.atan2(apexY - spring, half - a);
        if (leftEnd < 0) {
            leftEnd += Math.PI * 2;
        }
        double rightStart = Math.atan2(apexY - spring, half - (w - a));
        if (rightStart < 0) {
            rightStart += Math.PI * 2;
        }

        path.reset();
        path.moveTo(inset, h);
        path.lineTo(inset, spring);
        arc(path, a, spring, r, Math.PI, leftEnd);
        arc(path, w - a, spring, r, rightStart, Math.PI * 2);
        path.lineTo(w - inset, h);
        path.close();
    }

    /** One circular arc as a cubic, in screen coordinates (y grows down). */
    private void arc(Path path, float cx, float cy, float r, double a0, double a1) {
        double d = a1 - a0;
        float k = (float) (4.0 / 3.0 * Math.tan(d / 4.0));
        float x0 = cx + r * (float) Math.cos(a0);
        float y0 = cy + r * (float) Math.sin(a0);
        float x1 = cx + r * (float) Math.cos(a1);
        float y1 = cy + r * (float) Math.sin(a1);
        float c1x = x0 - k * r * (float) Math.sin(a0);
        float c1y = y0 + k * r * (float) Math.cos(a0);
        float c2x = x1 + k * r * (float) Math.sin(a1);
        float c2y = y1 - k * r * (float) Math.cos(a1);
        path.cubicTo(c1x, c1y, c2x, c2y, x1, y1);
    }

    /** Two slender shafts down the sides, each with a small capital top and foot. */
    private void drawColonnettes(Canvas canvas, float w, float h, float spring) {
        float shaft = dp(3.5f);
        float cap = dp(9f);
        float capH = dp(3.5f);
        float top = spring + dp(14f);
        float bottom = h - dp(12f);
        if (bottom <= top) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? dp(13f) : w - dp(13f) - shaft;
            canvas.drawRect(x, top, x + shaft, bottom, detail);
            float cx = x + shaft / 2f;
            canvas.drawRect(cx - cap / 2f, top - capH, cx + cap / 2f, top, detail);
            canvas.drawRect(cx - cap / 2f, bottom, cx + cap / 2f, bottom + capH, detail);
        }
    }

    /** A small diamond keystone sitting in the point of the arch. */
    private void drawKeystone(Canvas canvas, float w, float spring) {
        float r = dp(6.5f);
        float cx = w / 2f;
        float cy = spring - rise(w) + dp(15f);
        Path p = new Path();
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r, cy);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r, cy);
        p.close();
        canvas.drawPath(p, detail);
    }
}
