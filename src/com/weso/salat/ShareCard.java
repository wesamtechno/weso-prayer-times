package com.weso.salat;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;

import java.io.File;
import java.io.FileOutputStream;

/** Renders a dua, a dhikr or a verse as a shareable picture, and hands it to the share sheet. */
public final class ShareCard {

    public static final int FORMAT_TEXT = 0;
    public static final int FORMAT_STATUS = 1;
    public static final int FORMAT_SQUARE = 2;

    private static final int STATUS_W = 1080;
    private static final int STATUS_H = 1920;
    private static final int SQUARE = 1080;

    private ShareCard() {
    }

    /** Old two-way entry point: text or the vertical card. */
    public static void share(Context c, String title, String body, String source, boolean asImage) {
        shareFormat(c, title, body, source, asImage ? FORMAT_STATUS : FORMAT_TEXT);
    }

    /** Asks how he wants it: text, story picture, or square picture. */
    public static void pickAndShare(final Context c, final String title, final String body,
                                    final String source) {
        final String[] options = {
                c.getString(R.string.share_text),
                c.getString(R.string.share_image_status),
                c.getString(R.string.share_image_square)
        };
        try {
            new android.app.AlertDialog.Builder(c)
                    .setTitle(c.getString(R.string.share_dialog_title))
                    .setItems(options, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            shareFormat(c, title, body, source,
                                    which == 1 ? FORMAT_STATUS
                                            : which == 2 ? FORMAT_SQUARE : FORMAT_TEXT);
                        }
                    })
                    .show();
        } catch (Throwable t) {
            CrashLog.soft(c, "اختيار الشير", t);
        }
    }

    public static void shareFormat(Context c, String title, String body, String source, int format) {
        if (format == FORMAT_TEXT) {
            shareText(c, title, body, source);
            return;
        }
        if (format == FORMAT_SQUARE) {
            shareImage(c, title, body, source, SQUARE, SQUARE);
        } else {
            shareImage(c, title, body, source, STATUS_W, STATUS_H);
        }
    }

    private static String caption(Context c, String title, String body, String source) {
        StringBuilder sb = new StringBuilder();
        sb.append(body);
        if (source != null && source.length() > 0) {
            sb.append("\n\n").append(source);
        }
        sb.append("\n\n").append(c.getString(R.string.app_name));
        return sb.toString();
    }

    private static void shareText(Context c, String title, String body, String source) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT, title);
            i.putExtra(Intent.EXTRA_TEXT, caption(c, title, body, source));
            c.startActivity(Intent.createChooser(i, c.getString(R.string.share)));
        } catch (Throwable t) {
            CrashLog.soft(c, "مشاركة نص", t);
        }
    }

    private static void shareImage(Context c, String title, String body, String source,
                                   int w, int h) {
        try {
            Bitmap bmp = render(c, title, body, source, w, h);
            File dir = SalatFiles.dir(c);
            File out = new File(dir, "card-" + System.currentTimeMillis() + ".png");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            fos.close();
            bmp.recycle();

            Uri uri = SalatFiles.uriFor(out);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_TEXT, caption(c, title, body, source));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(i, c.getString(R.string.share)));
        } catch (Throwable t) {
            CrashLog.soft(c, "مشاركة صورة", t);
            try {
                android.widget.Toast.makeText(c, R.string.share_failed,
                        android.widget.Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * The frame's inner width as a fraction of the card. Measured from the artwork
     * itself: on the ornamental frame the border's inner edge sits at 0.103 and 0.896 of
     * the width, so 0.78 keeps every line clear of it on all three styles.
     */
    private static final float SAFE_WIDTH = 0.78f;

    private static android.text.StaticLayout wrap(String text, TextPaint paint, float width) {
        return new android.text.StaticLayout(text, paint, Math.max(40, Math.round(width)),
                android.text.Layout.Alignment.ALIGN_CENTER, 1f, 0f, false);
    }

    public static Bitmap render(Context c, String title, String body, String source) {
        return render(c, title, body, source, STATUS_W, STATUS_H);
    }

    public static Bitmap render(Context c, String title, String body, String source,
                                int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean tall = h > w;

        boolean art = drawArt(c, cv, w, h, p);
        drawScrim(cv, w, h);

        // hairline frame only on the plain fallback; the artwork brings its own edge
        if (!art) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(withAlpha(c.getColor(R.color.accent), 70));
            float inset = w * 0.028f;
            cv.drawRoundRect(new RectF(inset, inset, w - inset, h - inset), 28, 28, p);
        }

        // kicker
        TextPaint kick = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        kick.setTypeface(Style.display(c));
        kick.setTextSize(tall ? 42f : 34f);
        kick.setColor(withAlpha(c.getColor(R.color.primary), 235));
        kick.setTextAlign(Paint.Align.CENTER);
        String kicker = title == null ? "" : title.trim();
        float[] field = field(c, tall);
        float kickY = h * field[0];
        if (kicker.length() > 0) {
            cv.drawText(kicker, w / 2f, kickY, kick);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(withAlpha(c.getColor(R.color.accent), 130));
            float ry = kickY + (tall ? 34f : 28f);
            cv.drawLine(w / 2f - 70, ry, w / 2f + 70, ry, p);
        }

        // body, shrunk to fit the space between the kicker and the footer
        String text = body == null ? "" : body.trim();
        int maxW = Math.round(w * field[3]);
        float top = h * field[1];
        float bottom = h * field[2];

        // The reference footnote is laid out FIRST, because it decides how much room the
        // words get. It is wrapped inside the ornament and stepped down in size until it
        // fits; only if it still cannot fit is it cut. Nothing may cross the frame.
        String src = source == null ? "" : source.trim();
        float safeW = w * SAFE_WIDTH;
        float bandBottom = h * (tall ? 0.836f : 0.812f);
        TextPaint sp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        sp.setTypeface(Style.display(c));
        sp.setColor(withAlpha(c.getColor(R.color.accent), 235));
        sp.setTextAlign(Paint.Align.CENTER);
        float[] srcSizes = tall
                ? new float[]{26f, 24f, 22f, 20f, 18f, 16f}
                : new float[]{22f, 20f, 18f, 17f, 15f};
        StaticLayout srcLayout = null;
        float srcTop = bandBottom;
        if (src.length() > 0) {
            // the footnote may not swallow the card: a quarter of the height at most
            float room = Math.min(bandBottom - top - (tall ? 300f : 220f), h * 0.24f);
            for (int i = 0; i < srcSizes.length; i++) {
                sp.setTextSize(srcSizes[i]);
                srcLayout = wrap(src, sp, safeW);
                if (srcLayout.getHeight() <= room) {
                    break;
                }
            }
            if (srcLayout.getHeight() > room) {
                int cutLo = 0;
                int cutHi = src.length();
                String best = "…";
                while (cutLo <= cutHi) {
                    int mid = (cutLo + cutHi) / 2;
                    if (wrap(src.substring(0, mid) + "…", sp, safeW).getHeight() <= room) {
                        best = src.substring(0, mid) + "…";
                        cutLo = mid + 1;
                    } else {
                        cutHi = mid - 1;
                    }
                }
                srcLayout = wrap(best, sp, safeW);
            }
            srcTop = bandBottom - srcLayout.getHeight();
            bottom = Math.min(bottom, srcTop - (tall ? 18f : 14f));
            float floor = top + (tall ? 220f : 150f);
            if (bottom < floor) {
                bottom = floor;
            }
        }

        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(Style.card(c));
        tp.setColor(c.getColor(R.color.text));
        tp.setShadowLayer(tall ? 14f : 10f, 0f, 4f, 0xAA000000);

        float min = tall ? 44f : 36f;
        float max = tall ? 132f : 108f;
        float lo = min;
        float hi = max;
        while (hi - lo > 1f) {
            float mid = (lo + hi) / 2f;
            if (layout(text, tp, mid, maxW).getHeight() <= bottom - top) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        float size = lo;
        StaticLayout sl = layout(text, tp, size, maxW);
        if (sl.getHeight() > bottom - top) {
            String cut = text;
            while (cut.length() > 40 && layout(cut + "…", tp, size, maxW).getHeight() > bottom - top) {
                cut = cut.substring(0, cut.length() - 12);
            }
            text = cut.trim() + "…";
            sl = layout(text, tp, size, maxW);
        }

        float blockTop = top + Math.max(0f, (bottom - top - sl.getHeight()) / 2f);
        float left = (w - maxW) / 2f;

        // where the footnote band starts, for the glow behind the words
        float sourceY = srcTop;

        // a soft plate behind the words, so they read on any artwork
        float plateTop = blockTop - (tall ? 54f : 42f);
        float plateBottom = src.length() > 0 ? sourceY + (tall ? 46f : 36f)
                : blockTop + sl.getHeight() + (tall ? 54f : 42f);
        // a soft glow behind the words: no edges, so it never reads as a box
        Paint plate = new Paint(Paint.ANTI_ALIAS_FLAG);
        float plateCx = w / 2f;
        float plateCy = (plateTop + plateBottom) / 2f;
        float plateR = Math.max(maxW * 0.80f, (plateBottom - plateTop) * 0.80f);
        plate.setShader(new RadialGradient(plateCx, plateCy, plateR,
                new int[]{0x70000000, 0x38000000, 0x00000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        cv.drawRect(0, plateTop - plateR * 0.3f, w, plateBottom + plateR * 0.3f, plate);

        cv.save();
        cv.translate(left, blockTop);
        sl.draw(cv);
        cv.restore();

        if (src.length() > 0 && srcLayout != null) {
            cv.save();
            cv.translate((w - safeW) / 2f, srcTop);
            srcLayout.draw(cv);
            cv.restore();
        }

        // footer
        TextPaint fp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        fp.setTypeface(Style.display(c));
        fp.setTextSize(tall ? 32f : 27f);
        fp.setColor(withAlpha(c.getColor(R.color.textSecondary), 220));
        fp.setTextAlign(Paint.Align.CENTER);
        cv.drawText(c.getString(R.string.app_name), w / 2f,
                tall ? h * 0.912f : h * 0.885f, fp);
        drawStar(cv, w / 2f, tall ? h * 0.876f : h * 0.852f, tall ? 11f : 9f,
                withAlpha(c.getColor(R.color.accent), 190));

        return bmp;
    }

    /**
     * Each artwork leaves a different clear field, so the words follow the style:
     * {kicker, body top, body bottom, width fraction}.
     */
    private static float[] field(Context c, boolean tall) {
        int style = Prefs.cardStyle(c);
        if (tall) {
            if (style == 2) {
                return new float[]{0.300f, 0.355f, 0.776f, 0.72f};
            }
            if (style == 3) {
                return new float[]{0.285f, 0.340f, 0.776f, 0.76f};
            }
            return new float[]{0.300f, 0.355f, 0.776f, 0.76f};
        }
        if (style == 2) {
            // the arch owns the top half of this one, so the words go under it
            return new float[]{0.275f, 0.470f, 0.752f, 0.56f};
        }
        if (style == 3) {
            return new float[]{0.270f, 0.320f, 0.752f, 0.72f};
        }
        return new float[]{0.275f, 0.325f, 0.752f, 0.72f};
    }

    /** The Flow artwork when it is installed, the flat app background otherwise. */
    private static boolean drawArt(Context c, Canvas cv, int w, int h, Paint p) {
        boolean drawn = false;
        try {
            String name = "share_bg_" + Prefs.cardStyle(c) + (h > w ? "_portrait" : "_square");
            int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
            if (id != 0) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inScaled = false;
                Bitmap src = BitmapFactory.decodeResource(c.getResources(), id, o);
                if (src != null) {
                    float s = Math.max((float) w / src.getWidth(), (float) h / src.getHeight());
                    Matrix m = new Matrix();
                    m.setScale(s, s);
                    m.postTranslate((w - src.getWidth() * s) / 2f, (h - src.getHeight() * s) / 2f);
                    cv.drawBitmap(src, m, p);
                    src.recycle();
                    drawn = true;
                }
            }
        } catch (Throwable ignored) {
        }
        if (drawn) {
            return true;
        }
        cv.drawColor(c.getColor(R.color.bg));
        try {
            Bitmap tile = BitmapFactory.decodeResource(c.getResources(), R.drawable.pattern_tile);
            if (tile != null) {
                Shader sh = new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setShader(sh);
                tp.setAlpha(26);
                cv.drawRect(0, 0, w, h, tp);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** Darkens the artwork top to bottom so white text never sits on a bright patch. */
    private static void drawScrim(Canvas cv, int w, int h) {
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0x33000000, 0x66000000, 0x66000000, 0x4D000000},
                new float[]{0f, 0.32f, 0.74f, 1f}, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, g);
    }

    private static StaticLayout layout(String text, TextPaint tp, float size, int width) {
        tp.setTextSize(size);
        return StaticLayout.Builder.obtain(text, 0, text.length(), tp, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.38f)
                .setIncludePad(false)
                .build();
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    static void drawStar(Canvas cv, float cx, float cy, float r, int color) {
        Path path = new Path();
        for (int k = 0; k < 16; k++) {
            float rad = (k % 2 == 0) ? r : r * 0.42f;
            double a = Math.toRadians(-90 + k * 22.5);
            float x = cx + (float) (rad * Math.cos(a));
            float y = cy + (float) (rad * Math.sin(a));
            if (k == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        cv.drawPath(path, p);
    }
}
