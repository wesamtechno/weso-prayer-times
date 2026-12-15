package com.weso.salat;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The Uthmani text shipped in assets, with the Madinah 604 page division, the sura
 * table and the juz table. Everything is indexed by one global ayah number 0..6235.
 */
public final class QuranData {

    public static final int AYAHS = 6236;
    public static final int PAGES = 604;
    public static final int SURAS = 114;

    private static String[] text;
    private static int[] suraOf;
    private static int[] ayaOf;
    private static int[] suraStart = new int[SURAS];
    private static int[] suraCount = new int[SURAS];
    private static String[] suraName = new String[SURAS];
    private static int[][] pageStart;
    private static int[][] juzStart;
    private static String[] normCache;
    private static String[] looseCache;

    /**
     * The ayah count of every sura. It lives in the code because the index of a
     * sura:ayah pair is needed while quran.txt is being parsed, before
     * quran_meta.json has been read. Deriving it afterwards left every sura's
     * ayat on top of the previous sura's, so only 286 of the 6236 slots were
     * filled and search found almost nothing.
     */
    private static final int[] AYAT = {
            7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128,
            111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30,
            73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29,
            18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18,
            12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
            29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19,
            5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4,
            5, 6};

    private QuranData() {
    }

    public static synchronized void load(Context ctx) {
        if (text != null) {
            return;
        }
        String all = null;
        try {
            InputStream in = ctx.getAssets().open("quran.txt");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) {
                bos.write(buf, 0, r);
            }
            in.close();
            all = new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable err) {
            CrashLog.soft(ctx, "تحميل القرآن", err);
        }
        loadText(all);
        try {
            InputStream in = ctx.getAssets().open("quran_meta.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                bos.write(buf, 0, r);
            }
            in.close();
            JSONObject meta = new JSONObject(new String(bos.toByteArray(), "UTF-8"));
            JSONArray suras = meta.optJSONArray("suras");
            if (suras != null) {
                for (int i = 0; i < suras.length() && i < SURAS; i++) {
                    JSONObject o = suras.getJSONObject(i);
                    suraName[i] = o.optString("name", "");
                }
            }
            JSONArray juz = meta.optJSONArray("juz");
            if (juz != null) {
                juzStart = new int[juz.length()][];
                for (int i = 0; i < juz.length(); i++) {
                    JSONArray pair = juz.getJSONArray(i);
                    juzStart[i] = new int[]{pair.getInt(0), pair.getInt(1)};
                }
            }
            JSONArray pages = meta.optJSONArray("pages");
            if (pages != null) {
                pageStart = new int[pages.length()][];
                for (int i = 0; i < pages.length(); i++) {
                    JSONArray pair = pages.getJSONArray(i);
                    pageStart[i] = new int[]{pair.getInt(0), pair.getInt(1)};
                }
            }
        } catch (Throwable err) {
            CrashLog.soft(ctx, "بيانات القرآن", err);
        }
    }

    private static void initSuraTable() {
        int g0 = 0;
        for (int i = 0; i < SURAS; i++) {
            suraCount[i] = AYAT[i];
            suraStart[i] = g0;
            g0 += AYAT[i];
        }
    }

    /**
     * Fills the tables from the text of quran.txt. Kept separate from load() so the
     * shipped parse and search can be run against the real asset outside Android.
     */
    static void loadText(String all) {
        initSuraTable();
        String[] t = new String[AYAHS];
        int[] s = new int[AYAHS];
        int[] a = new int[AYAHS];
        if (all != null) {
            for (String line : all.split("\n")) {
                if (line.length() == 0) {
                    continue;
                }
                int p1 = line.indexOf('|');
                int p2 = line.indexOf('|', p1 + 1);
                if (p1 <= 0 || p2 <= 0) {
                    continue;
                }
                int sura;
                int aya;
                try {
                    sura = Integer.parseInt(line.substring(0, p1).trim());
                    aya = Integer.parseInt(line.substring(p1 + 1, p2).trim());
                } catch (Throwable bad) {
                    continue;
                }
                int g = indexOf(sura, aya);
                if (g < 0 || g >= AYAHS) {
                    continue;
                }
                t[g] = line.substring(p2 + 1);
                s[g] = sura;
                a[g] = aya;
            }
        }
        text = t;
        suraOf = s;
        ayaOf = a;
    }

    /** 0 based global index of a sura:aya pair, or -1. */
    public static int indexOf(int sura, int aya) {
        if (sura < 1 || sura > SURAS || aya < 1) {
            return -1;
        }
        if (suraCount[sura - 1] > 0 && aya > suraCount[sura - 1]) {
            return -1;
        }
        return suraStart[sura - 1] + aya - 1;
    }

    public static String ayah(int global) {
        if (text == null || global < 0 || global >= AYAHS) {
            return "";
        }
        String s = text[global];
        return s == null ? "" : s;
    }

    public static int suraOf(int global) {
        return suraOf == null ? 1 : suraOf[Math.max(0, Math.min(AYAHS - 1, global))];
    }

    public static int ayaOf(int global) {
        return ayaOf == null ? 1 : ayaOf[Math.max(0, Math.min(AYAHS - 1, global))];
    }

    public static String suraName(int n) {
        if (n < 1 || n > SURAS) {
            return "";
        }
        String s = suraName[n - 1];
        return s == null ? "" : s;
    }

    public static int suraAyahCount(int n) {
        return (n < 1 || n > SURAS) ? 0 : suraCount[n - 1];
    }

    public static int suraStartAyah(int n) {
        return (n < 1 || n > SURAS) ? 0 : suraStart[n - 1];
    }

    public static int juzCount() {
        return juzStart == null ? 0 : juzStart.length;
    }

    public static int[] juzStart(int index) {
        if (juzStart == null || index < 0 || index >= juzStart.length) {
            return new int[]{1, 1};
        }
        return juzStart[index];
    }

    public static int pageCount() {
        return pageStart == null ? 0 : pageStart.length;
    }

    /** {firstGlobal, lastGlobal} for a 1 based page number. */
    public static int[] pageRange(int page) {
        if (pageStart == null || page < 1 || page > pageStart.length) {
            return new int[]{0, 0};
        }
        int first = indexOf(pageStart[page - 1][0], pageStart[page - 1][1]);
        int last;
        if (page < pageStart.length) {
            last = indexOf(pageStart[page][0], pageStart[page][1]) - 1;
        } else {
            last = AYAHS - 1;
        }
        if (first < 0) {
            first = 0;
        }
        if (last < first) {
            last = first;
        }
        return new int[]{first, Math.min(AYAHS - 1, last)};
    }

    /** 1 based page containing this ayah. */
    public static int pageOf(int global) {
        if (pageStart == null) {
            return 1;
        }
        int lo = 0;
        int hi = pageStart.length - 1;
        int best = 0;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            int idx = indexOf(pageStart[mid][0], pageStart[mid][1]);
            if (idx <= global) {
                best = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return best + 1;
    }

    public static int juzOf(int global) {
        if (juzStart == null) {
            return 1;
        }
        int best = 0;
        for (int i = 0; i < juzStart.length; i++) {
            if (indexOf(juzStart[i][0], juzStart[i][1]) <= global) {
                best = i;
            }
        }
        return best + 1;
    }

    /** Ayah numbers whose normalised text contains the query, capped. */
    public static List<Integer> search(String query, int limit) {
        List<Integer> out = new ArrayList<Integer>();
        String q = Arab.norm(query);
        if (q.length() < 2 || text == null) {
            return out;
        }
        if (normCache == null) {
            String[] cache = new String[AYAHS];
            for (int i = 0; i < AYAHS; i++) {
                cache[i] = Arab.norm(text[i] == null ? "" : text[i]);
            }
            normCache = cache;
        }
        for (int i = 0; i < AYAHS && out.size() < limit; i++) {
            if (normCache[i] != null && normCache[i].contains(q)) {
                out.add(i);
            }
        }
        if (!out.isEmpty()) {
            return out;
        }
        // Nothing on the exact form: try again with the weak letters dropped, which
        // is what lets «الصلاة» find the Uthmani «الصلوة» and «الزكاة» the «الزكوة».
        String lq = Arab.loose(query);
        if (lq.length() < 3) {
            return out;
        }
        if (looseCache == null) {
            String[] cache = new String[AYAHS];
            for (int i = 0; i < AYAHS; i++) {
                cache[i] = Arab.loose(text[i] == null ? "" : text[i]);
            }
            looseCache = cache;
        }
        for (int i = 0; i < AYAHS && out.size() < limit; i++) {
            if (looseCache[i] != null && looseCache[i].contains(lq)) {
                out.add(i);
            }
        }
        return out;
    }
}
