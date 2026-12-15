package com.weso.salat;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Loads the adhkar text shipped in assets/adhkar.json. */
public final class Adhkar {

    public static final class Item {
        public int n;
        public String text = "";
        public String repeat = "";
        public int count;
        public String ref = "";
    }

    public static final class Chapter {
        public int num;
        public String title = "";
        public final List<Item> items = new ArrayList<Item>();
    }

    private static List<Chapter> cache;

    private Adhkar() {
    }

    public static synchronized List<Chapter> chapters(Context ctx) {
        if (cache != null) {
            return cache;
        }
        List<Chapter> out = new ArrayList<Chapter>();
        try {
            InputStream in = ctx.getAssets().open("adhkar.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                bos.write(buf, 0, r);
            }
            in.close();
            JSONArray arr = new JSONArray(new String(bos.toByteArray(), "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Chapter c = new Chapter();
                c.num = o.optInt("num", i + 1);
                c.title = o.optString("title", "");
                JSONArray items = o.optJSONArray("items");
                if (items != null) {
                    for (int j = 0; j < items.length(); j++) {
                        JSONObject io = items.getJSONObject(j);
                        Item it = new Item();
                        it.n = io.optInt("n", j + 1);
                        it.text = io.optString("text", "");
                        it.repeat = io.optString("repeat", "");
                        it.count = io.optInt("count", 0);
                        it.ref = io.optString("ref", "");
                        if (it.text.length() > 0) {
                            c.items.add(it);
                        }
                    }
                }
                if (c.title.length() > 0) {
                    out.add(c);
                }
            }
        } catch (Throwable t) {
            out.clear();
        }
        cache = out;
        return cache;
    }


    private static String strip(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]", "");
    }

    /** chapter number whose title contains the keyword, or 0 */
    public static int findChapter(Context ctx, String keyword) {
        String k = strip(keyword);
        for (Chapter c : chapters(ctx)) {
            if (strip(c.title).contains(k)) {
                return c.num;
            }
        }
        return 0;
    }

    public static Chapter chapter(Context ctx, int num) {
        for (Chapter c : chapters(ctx)) {
            if (c.num == num) {
                return c;
            }
        }
        return null;
    }

    private static Chapter eveningCache;

    /**
     * أذكار المساء with its own wording, from assets/adhkar_evening.json. The shipped
     * book chapter carries the morning wording («أصبحنا»), so the evening side is its
     * own list rather than the same text relabelled.
     */
    public static synchronized Chapter evening(Context ctx) {
        if (eveningCache != null) {
            return eveningCache;
        }
        Chapter c = new Chapter();
        c.num = 27;
        c.title = "أذكار المساء";
        try {
            InputStream in = ctx.getAssets().open("adhkar_evening.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                bos.write(buf, 0, r);
            }
            in.close();
            JSONArray arr = new JSONArray(new String(bos.toByteArray(), "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.n = o.optInt("n", i + 1);
                it.text = o.optString("text", "");
                it.repeat = o.optString("repeat", "");
                it.ref = o.optString("ref", "");
                if (it.text.length() > 0) {
                    c.items.add(it);
                }
            }
        } catch (Throwable t) {
            c.items.clear();
        }
        eveningCache = c;
        return c;
    }

    /** chapter 27 of the book: أذكار الصباح والمساء */
    public static Chapter morningEvening(Context ctx) {
        Chapter c = chapter(ctx, 27);
        if (c != null && c.items.size() > 0) {
            return c;
        }
        return chapters(ctx).isEmpty() ? null : chapters(ctx).get(0);
    }
}
