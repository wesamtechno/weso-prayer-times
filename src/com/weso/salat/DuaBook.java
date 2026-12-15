package com.weso.salat;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The general supplications shipped in assets/duas.json, grouped by theme. */
public final class DuaBook {

    public static final class Dua {
        public String cat = "";
        public String title = "";
        public String text = "";
        public String ref = "";
    }

    private static List<Dua> cache;

    private DuaBook() {
    }

    public static synchronized List<Dua> all(Context ctx) {
        if (cache != null) {
            return cache;
        }
        List<Dua> out = new ArrayList<Dua>();
        try {
            InputStream in = ctx.getAssets().open("duas.json");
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
                Dua d = new Dua();
                d.cat = o.optString("c", "");
                d.title = o.optString("t", "");
                d.text = o.optString("d", "");
                d.ref = o.optString("r", "");
                if (d.text.length() > 0) {
                    out.add(d);
                }
            }
        } catch (Throwable t) {
            out.clear();
        }
        cache = out;
        return cache;
    }

    /** Category name to number of duas, in the order the file lists them. */
    public static Map<String, Integer> categories(Context ctx) {
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (Dua d : all(ctx)) {
            Integer n = out.get(d.cat);
            out.put(d.cat, n == null ? 1 : n + 1);
        }
        return out;
    }

    public static List<Dua> inCategory(Context ctx, String cat) {
        List<Dua> out = new ArrayList<Dua>();
        for (Dua d : all(ctx)) {
            if (d.cat.equals(cat)) {
                out.add(d);
            }
        }
        return out;
    }
}
