package com.weso.salat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

/** Compass rose that rotates with the device and points a needle at the qibla. */
public class CompassView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needle = new Path();
    private float azimuth = 0f;
    private float qibla = 136f;
    private Drawable kaaba;

    public CompassView(Context context) {
        super(context);
    }

    public CompassView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setAngles(float azimuthDeg, float qiblaDeg) {
        this.azimuth = azimuthDeg;
        this.qibla = qiblaDeg;
        invalidate();
    }

    private float dp(float v) {
        return getResources().getDisplayMetrics().density * v;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        int fallback = Math.round(dp(220));
        if (w <= 0) {
            w = fallback;
        }
        if (h <= 0) {
            h = fallback;
        }
        int size = Math.min(w, h);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) / 2f - dp(8);

        int ring = getContext().getColor(R.color.compassRing);
        int accent = getContext().getColor(R.color.accent);
        int secondary = getContext().getColor(R.color.textSecondary);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(getContext().getColor(R.color.compassFace));
        canvas.drawCircle(cx, cy, r, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.5f));
        paint.setColor(ring);
        canvas.drawCircle(cx, cy, r, paint);

        for (int deg = 0; deg < 360; deg += 15) {
            canvas.save();
            canvas.rotate(deg - azimuth, cx, cy);
            boolean major = deg % 90 == 0;
            paint.setStrokeWidth(major ? dp(2f) : dp(1f));
            paint.setColor(major ? secondary : ring);
            canvas.drawLine(cx, cy - r, cx, cy - r + (major ? dp(14) : dp(7)), paint);
            canvas.restore();
        }

        // north marker, kept at the rim so it never fights the kaaba
        canvas.save();
        canvas.rotate(-azimuth, cx, cy);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(secondary);
        canvas.drawCircle(cx, cy - r, dp(3f), paint);
        canvas.restore();

        // qibla needle
        canvas.save();
        canvas.rotate(-azimuth + qibla, cx, cy);
        needle.reset();
        needle.moveTo(cx, cy - r * 0.55f);
        needle.lineTo(cx - dp(9f), cy - r * 0.02f);
        needle.lineTo(cx + dp(9f), cy - r * 0.02f);
        needle.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        canvas.drawPath(needle, paint);
        canvas.restore();

        // the kaaba sits at twelve o'clock: when the needle reaches it, the phone
        // is aimed at the qibla
        try {
            if (kaaba == null) {
                kaaba = getContext().getDrawable(R.drawable.kaaba);
            }
            if (kaaba != null) {
                float ky = cy - r * 0.76f;
                // a dark medallion behind the cube, so the kaaba reads on the face
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(getContext().getColor(R.color.compassHalo));
                canvas.drawCircle(cx, ky, dp(20f), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1f));
                paint.setColor(getContext().getColor(R.color.compassHaloRing));
                canvas.drawCircle(cx, ky, dp(20f), paint);

                int size = Math.round(dp(34f));
                kaaba.setBounds(Math.round(cx - size / 2f), Math.round(ky - size / 2f),
                        Math.round(cx + size / 2f), Math.round(ky + size / 2f));
                kaaba.draw(canvas);
            }
        } catch (Throwable ignored) {
        }

        // centre
        paint.setColor(ring);
        canvas.drawCircle(cx, cy, dp(5), paint);
        paint.setColor(accent);
        canvas.drawCircle(cx, cy, dp(2.5f), paint);
    }
}
