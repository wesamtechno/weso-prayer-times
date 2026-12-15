package com.weso.salat;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Quran text (Tanzil Uthmani) and the juz table shipped in assets. */
public final class Quran {

    public static final class Sura {
        public int n;
        public int ayat;
        public String name = "";
    }

    private static List<Sura> suras;
    private static int[][] juz;
    /** verses[sura][ayah-1] */
    private static String[][] verses;
    private static boolean loaded;

    private Quran() {
    }

    private static String readAsset(Context ctx, String name) throws Exception {
        InputStream in = ctx.getAssets().open(name);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int r;
        while ((r = in.read(buf)) > 0) {
            bos.write(buf, 0, r);
        }
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    public static synchronized void load(Context ctx) {
        if (loaded) {
            return;
        }
        loaded = true;
        suras = new ArrayList<Sura>();
        juz = new int[30][2];
        try {
            JSONObject meta = new JSONObject(readAsset(ctx, "quran_meta.json"));
            JSONArray s = meta.getJSONArray("suras");
            for (int i = 0; i < s.length(); i++) {
                JSONObject o = s.getJSONObject(i);
                Sura su = new Sura();
                su.n = o.optInt("n", i + 1);
                su.ayat = o.optInt("ayat", 0);
                su.name = o.optString("name", "");
                suras.add(su);
            }
            JSONArray j = meta.getJSONArray("juz");
            for (int i = 0; i < j.length() && i < 30; i++) {
                JSONArray p = j.getJSONArray(i);
                juz[i][0] = p.getInt(0);
                juz[i][1] = p.getInt(1);
            }
        } catch (Throwable t) {
            loaded = false;
            return;
        }
        try {
            verses = new String[115][];
            for (Sura su : suras) {
                verses[su.n] = new String[Math.max(1, su.ayat)];
            }
            String all = readAsset(ctx, "quran.txt");
            String[] lines = all.split("\n");
            for (String line : lines) {
                int a = line.indexOf('|');
                if (a < 0) {
                    continue;
                }
                int b = line.indexOf('|', a + 1);
                if (b < 0) {
                    continue;
                }
                try {
                    int sn = Integer.parseInt(line.substring(0, a).trim());
                    int an = Integer.parseInt(line.substring(a + 1, b).trim());
                    String text = line.substring(b + 1);
                    if (sn >= 1 && sn <= 114 && verses[sn] != null
                            && an >= 1 && an <= verses[sn].length) {
                        verses[sn][an - 1] = text;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable t) {
            loaded = false;
        }
    }

    public static List<Sura> suras(Context ctx) {
        load(ctx);
        return suras == null ? new ArrayList<Sura>() : suras;
    }

    public static int juzCount() {
        return 30;
    }

    public static int[] juzStart(int index) {
        if (juz == null || index < 0 || index >= 30) {
            return new int[]{1, 1};
        }
        return juz[index];
    }

    /** Verses of one juz, each rendered as "﴿sura:ayah﴾ text". */
    public static List<String> juzVerses(Context ctx, int index) {
        load(ctx);
        List<String> out = new ArrayList<String>();
        if (verses == null || index < 0 || index >= 30) {
            return out;
        }
        int startSura = juz[index][0];
        int startAyah = juz[index][1];
        int endSura;
        int endAyah;
        if (index == 29) {
            endSura = 114;
            endAyah = 6;
        } else {
            endSura = juz[index + 1][0];
            endAyah = juz[index + 1][1] - 1;
            if (endAyah < 1) {
                endSura = endSura - 1;
                endAyah = verses[endSura] == null ? 0 : verses[endSura].length;
            }
        }
        for (int s = startSura; s <= endSura; s++) {
            if (verses[s] == null) {
                continue;
            }
            int from = (s == startSura) ? startAyah : 1;
            int to = (s == endSura) ? Math.min(endAyah, verses[s].length) : verses[s].length;
            for (int a = from; a <= to; a++) {
                String t = verses[s][a - 1];
                if (t != null) {
                    out.add("﴿" + s + ":" + a + "﴾ " + t);
                }
            }
        }
        return out;
    }

    public static String suraName(Context ctx, int n) {
        load(ctx);
        if (suras == null) {
            return "";
        }
        for (Sura s : suras) {
            if (s.n == n) {
                return s.name;
            }
        }
        return "";
    }
}
