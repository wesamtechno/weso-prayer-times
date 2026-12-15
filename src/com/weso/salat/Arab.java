package com.weso.salat;

import java.util.Locale;

/** Arabic text helpers shared by the adhkar and Quran search. */
public final class Arab {

    private Arab() {
    }

    /** A haraka, a Quranic annotation mark, a tatweel: not a letter. */
    private static boolean mark(char ch) {
        return (ch >= 0x0610 && ch <= 0x061A) || (ch >= 0x064B && ch <= 0x065F)
                || ch == 0x0670 || (ch >= 0x06D6 && ch <= 0x06ED) || ch == 0x0640
                || (ch >= 0x08D3 && ch <= 0x08FF);
    }

    /** The letter shapes that Arabic writes differently but reads the same. */
    private static char fold(char ch) {
        if (ch == 0x0623 || ch == 0x0625 || ch == 0x0622 || ch == 0x0671) {
            return 0x0627;
        }
        if (ch == 0x0629) {
            return 0x0647;
        }
        if (ch == 0x0649) {
            return 0x064A;
        }
        if (ch == 0x0624) {
            return 0x0648;
        }
        if (ch == 0x0626) {
            return 0x064A;
        }
        return ch;
    }

    /**
     * Drops the harakat, the tatweel and the Quranic annotation marks, and folds the
     * letter shapes that Arabic writes differently but reads the same. Without this a
     * search for a plain word never matches the fully vocalised text.
     */
    public static String norm(String in) {
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char ch = in.charAt(i);
            if (mark(ch)) {
                continue;
            }
            sb.append(fold(ch));
        }
        String s = sb.toString();
        // A hamza sitting on an alef is the same word as the alef alone, so
        // «ٱلْقُرْءَان» meets «القرآن» and «ءَالَآءِ» meets «آلاء». A hamza that
        // stands on its own stays, otherwise «شيء» and «شي» would become one word.
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == 0x0621 && i + 1 < s.length() && s.charAt(i + 1) == 0x0627) {
                continue;
            }
            out.append(ch);
        }
        return out.toString().trim().toLowerCase(Locale.US);
    }

    /**
     * The normal form with the weak letters dropped. The Uthmani text writes
     * «ٱلصَّلَوٰة» where a keyboard writes «الصلاة», so a plain search for the
     * modern spelling finds nothing; without alef, waw and ya the two meet.
     */
    public static String loose(String in) {
        String n = norm(in);
        StringBuilder sb = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (ch == 0x0627 || ch == 0x0648 || ch == 0x064A) {
                continue;
            }
            sb.append(ch);
        }
        return sb.toString();
    }

    /**
     * Where the query sits inside the original text, ignoring harakat and letter shapes,
     * so the match can be highlighted in place. Returns {start, end} or null.
     */
    public static int[] rangeOf(String haystack, String query) {
        int[] exact = range(haystack, query, false);
        // «الصلاة» is written «ٱلصَّلَوٰة» in the Uthmani text: fall back to the form
        // with the weak letters dropped, the same trick the search itself uses
        return exact != null ? exact : range(haystack, query, true);
    }

    private static int[] range(String haystack, String query, boolean loose) {
        if (haystack == null || query == null) {
            return null;
        }
        String q = loose ? loose(query) : norm(query);
        if (q.length() < 2) {
            return null;
        }
        for (int i = 0; i < haystack.length(); i++) {
            char first = haystack.charAt(i);
            if (mark(first) || (loose && weak(first))) {
                continue;
            }
            StringBuilder acc = new StringBuilder(q.length());
            int j = i;
            while (j < haystack.length() && acc.length() < q.length()) {
                char ch = haystack.charAt(j);
                if (!mark(ch)) {
                    char f = fold(ch);
                    if (!(loose && weak(f))) {
                        acc.append(f);
                    }
                }
                j++;
            }
            if (acc.length() == q.length() && q.contentEquals(acc)) {
                return new int[]{i, j};
            }
        }
        return null;
    }

    private static boolean weak(char ch) {
        return ch == 0x0627 || ch == 0x0648 || ch == 0x064A;
    }

    /** 123 -> "١٢٣" */
    public static String digits(int n) {
        StringBuilder sb = new StringBuilder();
        String s = String.valueOf(Math.abs(n));
        for (int i = 0; i < s.length(); i++) {
            sb.append((char) (0x0660 + (s.charAt(i) - '0')));
        }
        return (n < 0 ? "-" : "") + sb;
    }
}
