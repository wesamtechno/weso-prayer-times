package com.weso.salat;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The mushaf: 604 Madinah pages, an index, search, bookmarks and a night reading mode. */
public class QuranActivity extends Activity {

    public static final String EXTRA_PAGE = "page";

    private static final String MODE_HOME = "home";
    private static final String MODE_PAGE = "page";

    /** The ayah a search result sent him to, and the word he searched for. */
    private int focusAyah = -1;
    private String focusQuery = "";
    private String lastQuery = "";
    private final Map<Integer, int[]> ayahRanges = new HashMap<Integer, int[]>();
    /** First ayah of a range being picked, or -1. */
    private int rangeStart = -1;
    private static final String MODE_INDEX = "index";
    private static final String MODE_SEARCH = "search";
    private static final String MODE_MARKS = "marks";

    private String mode = MODE_HOME;
    private int page = 1;
    private int indexTab = 0;
    private boolean night;

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private int bg() {
        return night ? 0xFF14100A : getColor(R.color.bg);
    }

    private int ink() {
        return night ? 0xFFE9DCC3 : getColor(R.color.text);
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        }
        return t;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(Style.panel(this, dp(18f)));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        l.setLayoutParams(lp);
        return l;
    }

    private TextView pill(String label, View.OnClickListener click) {
        TextView t = text(label, 14f, getColor(R.color.primary), true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        t.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        t.setOnClickListener(click);
        return t;
    }

    private LinearLayout header(String title, boolean back) {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        if (back) {
            TextView b = text(getString(R.string.back), 15f, getColor(R.color.primary), true);
            b.setPadding(0, dp(6), dp(14), dp(6));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (MODE_HOME.equals(mode)) {
                        finish();
                    } else {
                        mode = MODE_HOME;
                        rebuild();
                    }
                }
            });
            head.addView(b);
        }
        TextView t = text(title, 18f, ink(), true);
        Style.displayFont(t);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        hlp.topMargin = dp(4);
        head.setLayoutParams(hlp);
        return head;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        QuranData.load(this);
        night = Prefs.quranNight(this);
        Intent in = getIntent();
        if (in != null && in.hasExtra(EXTRA_PAGE)) {
            page = Math.max(1, Math.min(QuranData.pageCount(), in.getIntExtra(EXTRA_PAGE, 1)));
            mode = MODE_PAGE;
        } else {
            page = Prefs.quranPage(this);
        }
        rebuild();
    }

    private void rebuild() {
        if (MODE_PAGE.equals(mode)) {
            buildPage();
        } else if (MODE_INDEX.equals(mode)) {
            buildIndex();
        } else if (MODE_SEARCH.equals(mode)) {
            buildSearch();
        } else if (MODE_MARKS.equals(mode)) {
            buildMarks();
        } else {
            buildHome();
        }
    }

    // ------------------------------------------------------------------ home

    private void buildHome() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg());
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(16), dp(14), dp(24));
        scroll.addView(root);
        root.addView(header(getString(R.string.quran_title), true));

        LinearLayout resume = card();
        resume.addView(text(getString(R.string.quran_resume, Arab.digits(page)), 16f,
                getColor(R.color.primary), true));
        int[] r = QuranData.pageRange(page);
        if (r[1] >= r[0]) {
            resume.addView(text(getString(R.string.quran_sura_prefix,
                    QuranData.suraName(QuranData.suraOf(r[0]))), 13f,
                    getColor(R.color.textSecondary), false));
        }
        resume.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_PAGE;
                rebuild();
            }
        });
        root.addView(resume);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(10);
        root.addView(row, rowLp);
        TextView idx = pill(getString(R.string.quran_index), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_INDEX;
                rebuild();
            }
        });
        TextView srch = pill(getString(R.string.search), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_SEARCH;
                rebuild();
            }
        });
        row.addView(idx, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gap.leftMargin = dp(6);
        row.addView(srch, gap);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(row2);
        TextView marks = pill(getString(R.string.quran_marks), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_MARKS;
                rebuild();
            }
        });
        TextView nightBtn = pill(night ? getString(R.string.quran_night) + " ✓"
                : getString(R.string.quran_night), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                night = !night;
                Prefs.setQuranNight(QuranActivity.this, night);
                rebuild();
            }
        });
        row2.addView(marks, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams gap2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gap2.leftMargin = dp(6);
        row2.addView(nightBtn, gap2);

        setContentView(scroll);
    }

    // ------------------------------------------------------------------ page

    private void buildPage() {
        page = Math.max(1, Math.min(QuranData.pageCount(), page));
        Prefs.setQuranPage(this, page);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(bg());
        root.setPadding(dp(10), dp(12), dp(10), dp(8));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text(getString(R.string.back), 15f, getColor(R.color.primary), true);
        back.setPadding(dp(6), dp(6), dp(12), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mode = MODE_HOME;
                rebuild();
            }
        });
        head.addView(back);

        int[] range = QuranData.pageRange(page);
        final int sura = QuranData.suraOf(range[0]);
        TextView title = text(getString(R.string.quran_page_of, Arab.digits(page)), 15f, ink(), true);
        Style.displayFont(title);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Set<String> marks = Prefs.quranMarks(this);
        // the star marks the ayah being read; only when nothing is focused does it
        // fall back to the first ayah on the page
        final int markAyah = focusAyah >= 0 ? focusAyah : range[0];
        final String markKey = QuranData.suraOf(markAyah) + ":" + QuranData.ayaOf(markAyah);
        TextView star = text(marks.contains(markKey) ? "★" : "☆", 22f,
                getColor(R.color.accent), false);
        star.setPadding(dp(8), 0, dp(8), 0);
        star.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Set<String> cur = Prefs.quranMarks(QuranActivity.this);
                if (cur.contains(markKey)) {
                    cur.remove(markKey);
                    Toast.makeText(QuranActivity.this, R.string.quran_mark_removed,
                            Toast.LENGTH_SHORT).show();
                } else {
                    cur.add(markKey);
                    Toast.makeText(QuranActivity.this, R.string.quran_mark_added,
                            Toast.LENGTH_SHORT).show();
                }
                Prefs.setQuranMarks(QuranActivity.this, cur);
                rebuild();
            }
        });
        head.addView(star);

        TextView share = text(getString(R.string.share), 13f, getColor(R.color.accent), true);
        share.setPadding(dp(12), dp(6), dp(12), dp(6));
        share.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (focusAyah >= 0) {
                    shareVerse(focusAyah);
                } else {
                    chooseVerseOnPage();
                }
            }
        });
        head.addView(share);
        root.addView(head);

        if (focusAyah >= 0) {
            LinearLayout chip = card();
            chip.addView(text(verseSource(focusAyah), 14f, getColor(R.color.accent), true));
            if (focusQuery.length() > 0) {
                chip.addView(text(getString(R.string.quran_found_for, focusQuery), 11f,
                        getColor(R.color.textSecondary), false));
            }
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    focusAyah = -1;
                    focusQuery = "";
                    rebuild();
                }
            });
            root.addView(chip);
        }

        ScrollView scroll = new ScrollView(this);
        final TextView body = new TextView(this);
        body.setTextColor(ink());
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        body.setLineSpacing(dp(9), 1.25f);
        body.setTypeface(Style.quran(this));
        body.setTextDirection(View.TEXT_DIRECTION_RTL);
        body.setGravity(Gravity.TOP | Gravity.RIGHT);
        body.setPadding(dp(8), dp(8), dp(8), dp(8));
        // no text selection on the page: a tap used to open selection handles, which
        // made the page feel unresponsive. The share button copies a verse instead.
        body.setTextIsSelectable(false);
        ayahRanges.clear();
        SpannableStringBuilder pageSpan = new SpannableStringBuilder(pageText(range[0], range[1]));
        int[] focusRange = focusAyah >= 0 ? ayahRanges.get(focusAyah) : null;
        if (focusRange != null) {
            pageSpan.setSpan(new BackgroundColorSpan(0x33E0B84A), focusRange[0], focusRange[1],
                    SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
            int[] hit = Arab.rangeOf(pageSpan.subSequence(focusRange[0], focusRange[1]).toString(),
                    focusQuery);
            if (hit != null) {
                int s0 = focusRange[0] + hit[0];
                int s1 = focusRange[0] + hit[1];
                pageSpan.setSpan(new BackgroundColorSpan(0x99E0B84A), s0, s1,
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
                pageSpan.setSpan(new StyleSpan(Typeface.BOLD), s0, s1,
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        body.setText(pageSpan);

        // long press opens the ayah on its own, where the system's own selection
        // handles can take part of it; while a range is being picked, a tap on
        // another ayah closes the range there
        final float[] tap = new float[]{-1f, -1f};
        body.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, android.view.MotionEvent e) {
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    tap[0] = e.getX();
                    tap[1] = e.getY();
                }
                return false;
            }
        });
        body.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                int g = ayahAt(body, tap[0], tap[1]);
                if (g > 0) {
                    openVerse(g);
                    return true;
                }
                return false;
            }
        });
        body.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (rangeStart < 0) {
                    return;
                }
                int g = ayahAt(body, tap[0], tap[1]);
                if (g < 0) {
                    return;
                }
                if (g == rangeStart) {
                    rangeStart = -1;
                    Toast.makeText(QuranActivity.this, R.string.quran_range_cancel,
                            Toast.LENGTH_SHORT).show();
                    rebuild();
                    return;
                }
                int a = Math.min(rangeStart, g);
                int b = Math.max(rangeStart, g);
                rangeStart = -1;
                openRange(a, b);
            }
        });
        if (rangeStart > 0) {
            LinearLayout pick = card();
            pick.addView(text(getString(R.string.quran_range_hint), 13f,
                    getColor(R.color.accent), true));
            root.addView(pick);
        }
        if (Build.VERSION.SDK_INT >= 26) {
            body.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        }
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final int[] fr = focusRange;
        if (fr != null) {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    android.text.Layout lay = body.getLayout();
                    if (lay == null) {
                        return;
                    }
                    int line = lay.getLineForOffset(fr[0]);
                    scroll.scrollTo(0, Math.max(0, lay.getLineTop(line) - dp(10)));
                }
            });
        }

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        TextView prev = pill(getString(R.string.quran_prev), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page > 1) {
                    page--;
                    focusAyah = -1;
                    focusQuery = "";
                    rebuild();
                }
            }
        });
        TextView next = pill(getString(R.string.quran_next), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page < QuranData.pageCount()) {
                    page++;
                    focusAyah = -1;
                    focusQuery = "";
                    rebuild();
                }
            }
        });
        nav.addView(prev, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = dp(6);
        nav.addView(next, nlp);
        root.addView(nav);

        setContentView(root);
        if (night) {
            try {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.screenBrightness = 0.35f;
                getWindow().setAttributes(lp);
            } catch (Throwable ignored) {
            }
        }
    }

    /** One page of the mushaf, with the ayah ornaments and a header when a sura starts. */
    private CharSequence pageText(int first, int last) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int lastSura = -1;
        for (int g = first; g <= last; g++) {
            int sura = QuranData.suraOf(g);
            int aya = QuranData.ayaOf(g);
            if (sura != lastSura) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                int start = sb.length();
                sb.append(getString(R.string.quran_sura_prefix, QuranData.suraName(sura)));
                sb.setSpan(new RelativeSizeSpan(1.15f), start, sb.length(),
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(getColor(R.color.primary)), start, sb.length(),
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(),
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.append("\n");
                lastSura = sura;
            }
            int ayaStart = sb.length();
            sb.append(QuranData.ayah(g)).append(" \u06DD").append(Arab.digits(aya)).append(" ");
            ayahRanges.put(g, new int[]{ayaStart, sb.length()});
        }
        return sb;
    }

    // ----------------------------------------------------------------- index

    private void buildIndex() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(bg());
        root.setPadding(dp(14), dp(16), dp(14), dp(0));
        root.addView(header(getString(R.string.quran_index), true));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {getString(R.string.quran_suras), getString(R.string.quran_juz),
                getString(R.string.quran_pages_tab)};
        for (int i = 0; i < labels.length; i++) {
            final int which = i;
            TextView t = text(labels[i], 14f,
                    i == indexTab ? getColor(R.color.accent) : getColor(R.color.textSecondary), true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(10), dp(6), dp(10));
            t.setBackground(Style.pill(this, getColor(R.color.chip), dp(20)));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    indexTab = which;
                    rebuild();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            tabs.addView(t, lp);
        }
        LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabsLp.bottomMargin = dp(10);
        root.addView(tabs, tabsLp);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (indexTab == 0) {
            for (int n = 1; n <= QuranData.SURAS; n++) {
                final int target = QuranData.pageOf(QuranData.suraStartAyah(n));
                list.addView(indexRow(getString(R.string.quran_sura_prefix, QuranData.suraName(n)),
                        getString(R.string.quran_page_n, Arab.digits(target)), target));
            }
        } else if (indexTab == 1) {
            for (int j = 0; j < QuranData.juzCount(); j++) {
                int[] start = QuranData.juzStart(j);
                final int target = QuranData.pageOf(QuranData.indexOf(start[0], start[1]));
                list.addView(indexRow(getString(R.string.quran_juz_n, Arab.digits(j + 1)),
                        QuranData.suraName(start[0]), target));
            }
        } else {
            for (int p = 1; p <= QuranData.pageCount(); p++) {
                int[] r = QuranData.pageRange(p);
                final int target = p;
                list.addView(indexRow(getString(R.string.quran_page_n, Arab.digits(p)),
                        QuranData.suraName(QuranData.suraOf(r[0])), target));
            }
        }
        setContentView(root);
    }

    private View indexRow(String title, String sub, final int target) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(11), dp(10), dp(11));
        TextView t = text(title, 15f, ink(), false);
        row.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(text(sub, 12f, getColor(R.color.textSecondary), false));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                page = target;
                mode = MODE_PAGE;
                rebuild();
            }
        });
        return row;
    }

    // ---------------------------------------------------------------- search

    private void buildSearch() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(bg());
        root.setPadding(dp(14), dp(16), dp(14), dp(0));
        root.addView(header(getString(R.string.quran_search), true));

        final EditText box = new EditText(this);
        box.setHint(getString(R.string.quran_search_hint));
        box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        box.setTextColor(ink());
        box.setHintTextColor(getColor(R.color.textSecondary));
        box.setBackground(Style.pill(this, getColor(R.color.chip), dp(14)));
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setSingleLine(true);
        box.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView count = text("", 12f, getColor(R.color.textSecondary), false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(8);
        root.addView(count, clp);

        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        box.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                results.removeAllViews();
                String q = e == null ? "" : e.toString().trim();
                if (q.length() < 2) {
                    count.setText("");
                    return;
                }
                lastQuery = q;
                List<Integer> hits = QuranData.search(q, 50);
                count.setText(hits.isEmpty() ? getString(R.string.quran_no_results)
                        : getString(R.string.quran_results, Arab.digits(hits.size())));
                for (int g : hits) {
                    results.addView(resultRow(g));
                }
            }
        });
        setContentView(root);
        box.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    }

    private View resultRow(final int global) {
        LinearLayout box = card();
        // a tall row with the whole card as the target: the old one was a thin strip
        // and a mis-tap on the share pill was as likely as a tap on the ayah
        box.setMinimumHeight(dp(96));
        box.setPadding(dp(16), dp(14), dp(16), dp(14));

        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.addView(text(getString(R.string.quran_ayah_line,
                QuranData.suraName(QuranData.suraOf(global)),
                Arab.digits(QuranData.ayaOf(global))), 13f,
                getColor(R.color.primary), true), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView chev = text("‹", 22f, getColor(R.color.accent), true);
        line.addView(chev);
        box.addView(line);

        String full = QuranData.ayah(global);
        String body = full;
        if (full.length() > 220) {
            int[] where = Arab.rangeOf(full, lastQuery);
            if (where != null && where[0] > 100) {
                int from = Math.max(0, where[0] - 70);
                body = "…" + full.substring(from, Math.min(full.length(), from + 220)) + "…";
            } else {
                body = full.substring(0, 220) + "…";
            }
        }
        SpannableString shown = new SpannableString(body);
        int[] hit = Arab.rangeOf(body, lastQuery);
        if (hit != null) {
            shown.setSpan(new BackgroundColorSpan(0x66E0B84A), hit[0], hit[1],
                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE);
            shown.setSpan(new StyleSpan(Typeface.BOLD), hit[0], hit[1],
                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView t = text("", 17f, ink(), false);
        t.setText(shown);
        t.setTypeface(Style.quran(this));
        t.setLineSpacing(dp(4), 1f);
        t.setMaxLines(3);
        t.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        box.addView(t, lp);

        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // open the ayah itself: its own page, scrolled to it, with the word marked
                focusAyah = global;
                focusQuery = lastQuery;
                page = QuranData.pageOf(global);
                mode = MODE_PAGE;
                rebuild();
            }
        });

        TextView share = text(getString(R.string.share), 13f, getColor(R.color.accent), true);
        share.setPadding(dp(12), dp(6), dp(12), dp(6));
        share.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shLp.topMargin = dp(10);
        box.addView(share, shLp);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareVerse(global);
            }
        });
        return box;
    }

    /** «الآية ٢٨ - سورة الرعد» — ayah first, then the sura, the way he asked for it. */
    private String verseSource(int global) {
        return getString(R.string.quran_verse_source,
                Arab.digits(QuranData.ayaOf(global)), QuranData.suraName(QuranData.suraOf(global)));
    }

    private void shareVerse(int global) {
        ShareCard.pickAndShare(this, getString(R.string.quran_verse_card),
                QuranData.ayah(global), verseSource(global));
    }

    /** The page holds several ayat, so he picks which one to share. */
    private void chooseVerseOnPage() {
        int[] range = QuranData.pageRange(page);
        int from = range[0];
        int to = Math.max(range[0], range[1]);
        int count = to - from + 1;
        if (count <= 0) {
            return;
        }
        final String[] labels = new String[count];
        for (int i = 0; i < count; i++) {
            labels[i] = verseSource(from + i);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.quran_verse_card)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        shareVerse(from + which);
                    }
                })
                .show();
    }

    // ------------------------------------------------------------- selection

    private int ayahAt(TextView v, float x, float y) {
        try {
            int off = v.getOffsetForPosition(x, y);
            for (Map.Entry<Integer, int[]> en : ayahRanges.entrySet()) {
                int[] r = en.getValue();
                if (off >= r[0] && off < r[1]) {
                    return en.getKey();
                }
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    /** One ayah on its own, selectable, so part of it can be taken with the handles. */
    private void openVerse(final int global) {
        final Dialog d = sheet();
        LinearLayout p = sheetBody(d);
        p.addView(text(verseSource(global), 13f, getColor(R.color.accent), true));

        TextView ay = text(QuranData.ayah(global), 20f, ink(), false);
        ay.setTypeface(Style.quran(this));
        ay.setTextDirection(View.TEXT_DIRECTION_RTL);
        ay.setLineSpacing(dp(8), 1.2f);
        ay.setTextIsSelectable(true);
        ScrollView sc = new ScrollView(this);
        sc.addView(ay);
        p.addView(sc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300)));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.setPadding(0, dp(10), 0, 0);
        row1.addView(pill(getString(R.string.quran_copy), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(QuranData.ayah(global));
                d.dismiss();
            }
        }));
        row1.addView(pill(getString(R.string.share), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareVerse(global);
                d.dismiss();
            }
        }));
        p.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        row2.setPadding(0, dp(8), 0, 0);
        row2.addView(pill(getString(R.string.quran_mark_verse), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleMark(global);
                d.dismiss();
            }
        }));
        row2.addView(pill(getString(R.string.quran_range_pick), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rangeStart = global;
                d.dismiss();
                rebuild();
            }
        }));
        p.addView(row2);
        d.show();
    }

    /** Two or more ayat together, with the reference they cover. */
    private void openRange(final int a, final int b) {
        StringBuilder sb = new StringBuilder();
        for (int g = a; g <= b; g++) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(QuranData.ayah(g));
        }
        final String joined = sb.toString();
        final String source = rangeSource(a, b);

        final Dialog d = sheet();
        LinearLayout p = sheetBody(d);
        p.addView(text(source, 13f, getColor(R.color.accent), true));

        TextView ay = text(joined, 19f, ink(), false);
        ay.setTypeface(Style.quran(this));
        ay.setTextDirection(View.TEXT_DIRECTION_RTL);
        ay.setLineSpacing(dp(8), 1.2f);
        ScrollView sc = new ScrollView(this);
        sc.addView(ay);
        p.addView(sc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, 0);
        row.addView(pill(getString(R.string.quran_copy), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(joined);
                d.dismiss();
            }
        }));
        row.addView(pill(getString(R.string.share), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShareCard.pickAndShare(QuranActivity.this,
                        getString(R.string.quran_verse_card), joined, source);
                d.dismiss();
            }
        }));
        row.addView(pill(getString(R.string.quran_close), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        }));
        p.addView(row);
        d.show();
    }

    private String rangeSource(int a, int b) {
        int suraA = QuranData.suraOf(a);
        int suraB = QuranData.suraOf(b);
        if (suraA == suraB) {
            return getString(R.string.quran_range_source, QuranData.suraName(suraA),
                    Arab.digits(QuranData.ayaOf(a)), Arab.digits(QuranData.ayaOf(b)));
        }
        return getString(R.string.quran_range_cross, QuranData.suraName(suraA),
                Arab.digits(QuranData.ayaOf(a)), QuranData.suraName(suraB),
                Arab.digits(QuranData.ayaOf(b)));
    }

    private void copy(String s) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("quran", s));
                Toast.makeText(this, R.string.quran_copied, Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable ignored) {
        }
    }

    private void toggleMark(int global) {
        Set<String> cur = Prefs.quranMarks(this);
        String key = QuranData.suraOf(global) + ":" + QuranData.ayaOf(global);
        if (cur.contains(key)) {
            cur.remove(key);
            Toast.makeText(this, R.string.quran_mark_removed, Toast.LENGTH_SHORT).show();
        } else {
            cur.add(key);
            Toast.makeText(this, R.string.quran_mark_added, Toast.LENGTH_SHORT).show();
        }
        Prefs.setQuranMarks(this, cur);
        rebuild();
    }

    private Dialog sheet() {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        return d;
    }

    private LinearLayout sheetBody(Dialog d) {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(getColor(R.color.card));
        bgd.setCornerRadius(dp(20));
        p.setBackground(bgd);
        p.setPadding(dp(16), dp(16), dp(16), dp(14));
        d.setContentView(p);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(0x00000000));
            d.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return p;
    }

    // ----------------------------------------------------------------- marks

    private void buildMarks() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(bg());
        root.setPadding(dp(14), dp(16), dp(14), dp(0));
        root.addView(header(getString(R.string.quran_marks), true));

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Set<String> marks = Prefs.quranMarks(this);
        if (marks.isEmpty()) {
            list.addView(text(getString(R.string.quran_no_marks), 14f,
                    getColor(R.color.textSecondary), false));
        } else {
            List<String> sorted = new ArrayList<String>(marks);
            java.util.Collections.sort(sorted);
            for (String m : sorted) {
                String[] parts = m.split(":");
                int sura = 1;
                int aya = 1;
                try {
                    sura = Integer.parseInt(parts[0]);
                    aya = Integer.parseInt(parts[1]);
                } catch (Throwable ignored) {
                }
                final int target = QuranData.pageOf(QuranData.indexOf(sura, aya));
                list.addView(indexRow(getString(R.string.quran_sura_prefix, QuranData.suraName(sura))
                        + " · " + Arab.digits(aya), getString(R.string.quran_page_n,
                        Arab.digits(target)), target));
            }
        }
        setContentView(root);
    }
}
