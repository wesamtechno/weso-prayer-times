package com.weso.salat;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Adhkar browser: chapter list, chapter detail with counters, morning and evening checklists. */
public class AdhkarActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_CHAPTER = "chapter";
    public static final String MODE_LIST = "list";
    public static final String MODE_CHAPTER = "chapter";
    public static final String MODE_MORNING = "morning";
    public static final String MODE_EVENING = "evening";
    public static final String MODE_SEARCH = "search";
    public static final String MODE_HOME = "home";
    public static final String MODE_DUAS = "duas";

    private String mode = MODE_LIST;
    private int chapterNum = 27;
    private boolean morning = true;

    private final Map<Integer, Integer> taps = new HashMap<Integer, Integer>();
    private Set<String> done;
    private String chapterTitle = "";
    private TextView progressView;
    private final List<TextView> counterViews = new ArrayList<TextView>();
    private final List<Integer> counterItems = new ArrayList<Integer>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Intent in = getIntent();
        if (in != null) {
            mode = in.getStringExtra(EXTRA_MODE) == null ? MODE_LIST : in.getStringExtra(EXTRA_MODE);
            chapterNum = in.getIntExtra(EXTRA_CHAPTER, 27);
        }
        morning = !MODE_EVENING.equals(mode);
        if (MODE_HOME.equals(mode)) {
            buildHome();
        } else if (MODE_SEARCH.equals(mode)) {
            buildSearch();
        } else if (MODE_LIST.equals(mode)) {
            buildList();
        } else if (MODE_CHAPTER.equals(mode)) {
            buildChapter(chapterNum, false);
        } else {
            buildChapter(27, true);
        }
    }

    // ------------------------------------------------------------------ ui kit

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private TextView text(String s, float sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(getColor(colorRes));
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

    private LinearLayout header(String title, boolean showBack) {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        if (showBack) {
            TextView back = text(getString(R.string.back), 15f, R.color.primary, true);
            back.setPadding(0, dp(6), dp(14), dp(6));
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
            head.addView(back);
        }
        TextView t = text(title, 18f, R.color.text, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        head.addView(t, lp);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        hlp.topMargin = dp(6);
        head.setLayoutParams(hlp);
        return head;
    }

    // ------------------------------------------------------------------- the hub

    /**
     * One door called «الأذكار» with the two books behind it: the whole of Hisn
     * al-Muslim, and the morning and evening set with its daily checklist.
     */
    private void buildHome() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.drawable.pattern_bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(16), dp(14), dp(24));
        scroll.addView(root);
        root.addView(header(getString(R.string.adhkar), true));
        root.addView(homeRow(getString(R.string.adhkar_hisn),
                getString(R.string.adhkar_hisn_desc), MODE_LIST, 0));
        root.addView(homeRow(getString(R.string.adhkar_me),
                getString(R.string.adhkar_me_desc), MODE_MORNING, 27));
        root.addView(homeRow(getString(R.string.duas_title),
                getString(R.string.duas_desc), MODE_DUAS, 0));
        setContentView(scroll);
    }

    private View homeRow(String title, String hint, final String target, final int chapter) {
        LinearLayout box = card();
        box.addView(text(title, 17f, R.color.text, true));
        TextView h = text(hint, 12f, R.color.textSecondary, false);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(3);
        box.addView(h, hlp);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (MODE_DUAS.equals(target)) {
                    startActivity(new Intent(AdhkarActivity.this, DuasActivity.class));
                    return;
                }
                Intent i = new Intent(AdhkarActivity.this, AdhkarActivity.class);
                i.putExtra(EXTRA_MODE, target);
                if (chapter > 0) {
                    i.putExtra(EXTRA_CHAPTER, chapter);
                }
                startActivity(i);
            }
        });
        return box;
    }

    // -------------------------------------------------------------- chapter list

    private void buildList() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundResource(R.drawable.pattern_bg);
        root.setPadding(dp(14), dp(16), dp(14), dp(0));
        LinearLayout listHead = header(getString(R.string.adhkar), true);
        listHead.addView(searchButton());
        root.addView(listHead);

        final List<Adhkar.Chapter> chapters = Adhkar.chapters(this);
        List<String> titles = new ArrayList<String>();
        for (Adhkar.Chapter c : chapters) {
            titles.add(c.title);
        }
        if (chapters.isEmpty()) {
            root.addView(text(getString(R.string.adhkar_empty), 14f, R.color.textSecondary, false));
            setContentView(root);
            return;
        }
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(8));
        list.setPadding(0, 0, 0, dp(14));
        list.setClipToPadding(false);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.chapter_row, titles);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent i = new Intent(AdhkarActivity.this, AdhkarActivity.class);
                i.putExtra(EXTRA_MODE, MODE_CHAPTER);
                i.putExtra(EXTRA_CHAPTER, chapters.get(position).num);
                startActivity(i);
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    // ------------------------------------------------------------ chapter detail

    private void buildChapter(int num, boolean checklist) {
        Adhkar.Chapter chapter = checklist
                ? (morning ? Adhkar.morningEvening(this) : Adhkar.evening(this))
                : Adhkar.chapter(this, num);
        if (chapter == null) {
            setContentView(text(getString(R.string.adhkar_empty), 15f, R.color.text, false));
            return;
        }
        if (checklist) {
            done = Prefs.adhkarDone(this, morning);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.drawable.pattern_bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(16), dp(14), dp(24));
        scroll.addView(root);

        final String title = checklist
                ? getString(morning ? R.string.adhkar_morning : R.string.adhkar_evening)
                : chapter.title;
        chapterTitle = title;
        LinearLayout head = header(title, true);
        head.addView(searchButton());
        TextView shareAll = text(getString(R.string.share_all), 13f, R.color.accent, true);
        shareAll.setGravity(Gravity.CENTER);
        shareAll.setPadding(dp(12), dp(7), dp(12), dp(7));
        shareAll.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        shareAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareAll(title, chapter.items);
            }
        });
        head.addView(shareAll);
        root.addView(head);

        if (checklist) {
            root.addView(sideTabs());
        }

        if (checklist) {
            LinearLayout bar = card();
            progressView = text(progressText(chapter.items.size()), 14f, R.color.primary, true);
            bar.addView(progressView);
            bar.addView(text(getString(R.string.adhkar_checklist_hint), 12f,
                    R.color.textSecondary, false));
            root.addView(bar);
        } else {
            LinearLayout info = card();
            info.addView(text(getString(R.string.adhkar_source_line), 11f,
                    R.color.textSecondary, false));
            root.addView(info);
        }

        for (Adhkar.Item it : chapter.items) {
            root.addView(itemCard(it, checklist));
        }
        setContentView(scroll);
    }

    /** صباح / مساء. Two different sets of text, two separate tick lists. */
    private View sideTabs() {
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(10);
        tabs.setLayoutParams(tlp);
        for (int i = 0; i < 2; i++) {
            final boolean side = i == 0;
            boolean on = side == morning;
            TextView t = text(getString(side ? R.string.adhkar_morning : R.string.adhkar_evening),
                    15f, on ? R.color.accent : R.color.textSecondary, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(12), dp(6), dp(12));
            t.setBackground(Style.pill(this, getColor(R.color.chip), dp(26)));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (side != morning) {
                        morning = side;
                        buildChapter(27, true);
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            tabs.addView(t, lp);
        }
        return tabs;
    }

    private void shareItem(final Adhkar.Item it) {
        ShareCard.pickAndShare(this, chapterTitle, it.text, it.ref);
    }

    private void shareAll(String title, List<Adhkar.Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Adhkar.Item it : items) {
            sb.append(it.text.trim()).append('\n');
            if (it.repeat != null && it.repeat.length() > 0) {
                sb.append(getString(R.string.repeat_label, it.repeat)).append('\n');
            }
            sb.append('\n');
        }
        ShareCard.share(this, title, sb.toString().trim(), null, false);
    }

    private View searchButton() {
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_search);
        icon.setPadding(dp(8), dp(8), dp(8), dp(8));
        icon.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        icon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(AdhkarActivity.this, AdhkarActivity.class);
                i.putExtra(EXTRA_MODE, MODE_SEARCH);
                startActivity(i);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(38), dp(38));
        lp.leftMargin = dp(8);
        icon.setLayoutParams(lp);
        return icon;
    }

    /** The same folding as the Quran search, so both behave the same way. */
    static String norm(String in) {
        return Arab.norm(in);
    }

    private void buildSearch() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundResource(R.drawable.pattern_bg);
        root.setPadding(dp(14), dp(16), dp(14), dp(0));
        root.addView(header(getString(R.string.search_title), true));

        final EditText box = new EditText(this);
        box.setHint(getString(R.string.search_hint));
        box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        box.setTextColor(getColor(R.color.text));
        box.setHintTextColor(getColor(R.color.textSecondary));
        box.setBackground(Style.pill(this, getColor(R.color.chip), dp(14)));
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setSingleLine(true);
        box.setInputType(InputType.TYPE_CLASS_TEXT);
        box.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        box.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView count = text("", 12f, R.color.textSecondary, false);
        LinearLayout.LayoutParams countLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        countLp.topMargin = dp(8);
        countLp.bottomMargin = dp(4);
        root.addView(count, countLp);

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
                runSearch(e == null ? "" : e.toString(), results, count);
            }
        });

        setContentView(root);
        box.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    }

    private void runSearch(String query, LinearLayout results, TextView count) {
        results.removeAllViews();
        String q = norm(query);
        if (q.length() < 2) {
            count.setText("");
            return;
        }
        int shown = 0;
        int total = 0;
        for (Adhkar.Chapter c : Adhkar.chapters(this)) {
            boolean titleHit = norm(c.title).contains(q);
            if (titleHit) {
                total++;
                if (shown < 40) {
                    results.addView(resultCard(c, null));
                    shown++;
                }
            }
            for (Adhkar.Item it : c.items) {
                if (norm(it.text).contains(q)) {
                    total++;
                    if (shown < 40) {
                        results.addView(resultCard(c, it));
                        shown++;
                    }
                }
            }
        }
        if (total == 0) {
            count.setText(getString(R.string.search_empty));
        } else {
            count.setText(getString(R.string.search_results, String.valueOf(total)));
        }
    }

    private View resultCard(final Adhkar.Chapter c, final Adhkar.Item it) {
        LinearLayout box = card();
        TextView head = text(c.title, 12f, R.color.primary, true);
        box.addView(head);
        if (it == null) {
            TextView sub = text(getString(R.string.search_open_chapter), 13f, R.color.textSecondary, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(6);
            box.addView(sub, lp);
        } else {
            String body = it.text.trim();
            if (body.length() > 260) {
                body = body.substring(0, 260) + "…";
            }
            TextView dhikr = text(body, 16f, R.color.text, false);
            Style.displayFont(dhikr);
            dhikr.setLineSpacing(dp(4), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(6);
            box.addView(dhikr, lp);
        }
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(AdhkarActivity.this, AdhkarActivity.class);
                i.putExtra(EXTRA_MODE, MODE_CHAPTER);
                i.putExtra(EXTRA_CHAPTER, c.num);
                startActivity(i);
            }
        });
        return box;
    }

    private String progressText(int total) {
        int d = 0;
        if (done != null) {
            for (String s : done) {
                try {
                    if (Integer.parseInt(s) > 0) {
                        d++;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return getString(R.string.adhkar_progress, String.valueOf(d), String.valueOf(total));
    }

    private View itemCard(final Adhkar.Item it, final boolean checklist) {
        LinearLayout box = card();
        TextView dhikr = text(it.text, 19f, R.color.text, false);
        Style.displayFont(dhikr);
        dhikr.setLineSpacing(dp(5), 1f);
        box.addView(dhikr);

        if (it.repeat != null && it.repeat.length() > 0) {
            TextView rep = text(getString(R.string.repeat_label, it.repeat), 13f, R.color.accent, true);
            rep.setPadding(0, dp(8), 0, 0);
            box.addView(rep);
        }

        final int target = it.count > 1 ? it.count : 1;
        final int start = checklist && done != null && done.contains(String.valueOf(it.n)) ? target : 0;
        taps.put(it.n, start);

        final TextView counter = text(counterText(start, target), 14f, R.color.primary, true);
        counter.setGravity(Gravity.CENTER);
        counter.setPadding(dp(18), dp(9), dp(18), dp(9));
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(getColor(R.color.chip));
        pill.setCornerRadius(dp(30));
        counter.setBackground(pill);
        counter.setTag(it.n);
        counter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int cur = taps.containsKey(it.n) ? taps.get(it.n) : 0;
                cur = cur + 1;
                if (cur > target) {
                    cur = 0;
                }
                taps.put(it.n, cur);
                counter.setText(counterText(cur, target));
                counter.setTextColor(getColor(cur >= target ? R.color.accent : R.color.primary));
                if (checklist) {
                    Set<String> d = Prefs.adhkarDone(AdhkarActivity.this, morning);
                    if (cur >= target) {
                        d.add(String.valueOf(it.n));
                    } else {
                        d.remove(String.valueOf(it.n));
                    }
                    Prefs.setAdhkarDone(AdhkarActivity.this, morning, d);
                    done = d;
                    if (progressView != null) {
                        progressView.setText(progressText(Adhkar.morningEvening(AdhkarActivity.this).items.size()));
                    }
                }
            }
        });
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(10);
        actions.addView(counter, clp);

        TextView shareBtn = text(getString(R.string.share), 13f, R.color.accent, true);
        shareBtn.setGravity(Gravity.CENTER);
        shareBtn.setPadding(dp(14), dp(9), dp(14), dp(9));
        shareBtn.setBackground(Style.pill(this, getColor(R.color.chip), dp(30)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(10);
        slp.rightMargin = dp(10);
        actions.addView(shareBtn, slp);
        shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareItem(it);
            }
        });
        box.addView(actions);
        counter.setTextColor(getColor(start >= target ? R.color.accent : R.color.primary));

        if (it.ref != null && it.ref.length() > 0) {
            TextView ref = text(getString(R.string.source_label, it.ref), 11f,
                    R.color.textSecondary, false);
            ref.setPadding(0, dp(10), 0, 0);
            box.addView(ref);
        }
        return box;
    }

    private String counterText(int cur, int target) {
        if (cur >= target) {
            return getString(R.string.counter_done, String.valueOf(target));
        }
        return getString(R.string.counter_progress, String.valueOf(cur), String.valueOf(target));
    }
}
