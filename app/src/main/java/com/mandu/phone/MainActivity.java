package com.mandu.phone;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Home: recents with search, filter chips, favourites and Today cards, keypad, contacts, drawer. */
public class MainActivity extends Activity {

    static final String[] PERMS = new String[]{
            Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.WRITE_CALL_LOG, Manifest.permission.WRITE_CONTACTS
    };

    static final class Rec {
        String number = "";
        String name = "";
        int type = 1;
        long date = 0;
        int count = 1;
        final java.util.List<Long> dates = new java.util.ArrayList<Long>();
    }

    static final class Person {
        String name = "";
        String number = "";
    }

    private final List<Rec> recents = new ArrayList<>();
    private final List<Person> contacts = new ArrayList<>();
    private String tab = "recents";
    private int filter = 0;
    private String query = "";
    private boolean favOpen = false;

    private FrameLayout root;
    private LinearLayout screen;
    private LinearLayout bottomBar;
    private View scrim;
    private LinearLayout drawer;
    private EditText searchBox;

    private static final String[] CHIPS = {"All", "Missed", "Contacts", "Non-spam"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (showCrashReport()) {
            return;
        }
        try {
            Ui.applyTheme(this);
        } catch (Throwable ignored) {
        }
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        View dv = w.getDecorView();
        dv.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout col = Ui.v(this);
        col.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        screen = Ui.v(this);
        screen.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(screen);
        bottomBar = Ui.h(this);
        bottomBar.setBackgroundColor(Ui.SURFACE);
        bottomBar.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 64)));
        col.addView(bottomBar);
        root.addView(col);

        scrim = new View(this);
        scrim.setBackgroundColor(0x66000000);
        scrim.setAlpha(0f);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> closeDrawer());
        root.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        drawer = buildDrawer();
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(drawerWidth(), ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(drawer, dlp);
        drawer.setTranslationX(-drawerWidth());

        setContentView(root);
        try {
            askPerms();
            render();
        } catch (Throwable t) {
            showStartupError(t);
        }
    }

    private int drawerWidth() {
        int w = getResources().getDisplayMetrics().widthPixels;
        return Math.min(Math.round(w * .84f), Ui.dp(this, 340));
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            load();
            render();
        } catch (Throwable t) {
            showStartupError(t);
        }
    }

    private void askPerms() {
        List<String> need = new ArrayList<>();
        for (String p : PERMS) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
        if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), 7);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        load();
        render();
    }

    // ---------------- data ----------------

    private void load() {
        recents.clear();
        contacts.clear();
        try {
            if (checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED) {
                Map<String, Rec> byNumber = new LinkedHashMap<>();
                Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI, null, null, null, CallLog.Calls.DATE + " DESC");
                if (c != null) {
                    int n = 0;
                    while (c.moveToNext() && n < 400) {
                        n++;
                        String num = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.NUMBER));
                        if (num == null) num = "";
                        String name = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME));
                        int type = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.TYPE));
                        long date = c.getLong(c.getColumnIndexOrThrow(CallLog.Calls.DATE));
                        Rec r = byNumber.get(num);
                        if (r == null) {
                            r = new Rec();
                            r.number = num;
                            r.name = name == null ? "" : name;
                            r.type = type;
                            r.date = date;
                            r.count = 1;
                            r.dates.add(date);
                            byNumber.put(num, r);
                        } else {
                            r.count++;
                            r.dates.add(date);
                        }
                    }
                    c.close();
                }
                recents.addAll(byNumber.values());
            }
            if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                Cursor c = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER},
                        null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
                if (c != null) {
                    while (c.moveToNext() && contacts.size() < 500) {
                        Person p = new Person();
                        p.name = c.getString(0) == null ? "" : c.getString(0);
                        p.number = c.getString(1) == null ? "" : c.getString(1);
                        if (!p.number.isEmpty()) contacts.add(p);
                    }
                    c.close();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private boolean isSpamish(Rec r) {
        String digits = r.number.replaceAll("[^0-9]", "");
        return r.name.isEmpty() && digits.length() <= 6;
    }

    private List<Rec> shown() {
        List<Rec> out = new ArrayList<>();
        for (Rec r : recents) {
            if (filter == 1 && r.type != CallLog.Calls.MISSED_TYPE) continue;
            if (filter == 2 && r.name.isEmpty()) continue;
            if (filter == 3 && isSpamish(r)) continue;
            if (!query.isEmpty()) {
                String q = query.toLowerCase(Locale.ROOT);
                if (!(r.name.toLowerCase(Locale.ROOT).contains(q) || r.number.toLowerCase(Locale.ROOT).contains(q))) continue;
            }
            out.add(r);
        }
        return out;
    }

    // ---------------- render ----------------

    private void render() {
        screen.removeAllViews();
        bottomBar.removeAllViews();
        if ("keypad".equals(tab)) screen.addView(keypadScreen());
        else if ("contacts".equals(tab)) screen.addView(contactsScreen());
        else screen.addView(recentsScreen());
        buildBottomBar();
    }

    private View recentsScreen() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout col = Ui.v(this);
        col.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 16));
        sv.addView(col);

        // search pill with hamburger + mic
        LinearLayout pill = Ui.h(this);
        pill.setBackground(Ui.round(this, Ui.SURFACE, 28));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 60));
        plp.leftMargin = Ui.dp(this, 16);
        plp.rightMargin = Ui.dp(this, 16);
        pill.setLayoutParams(plp);
        pill.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);

        FrameLayout menu = Ui.circleButton(this, "menu", 48, Color.TRANSPARENT, Ui.TEXT, 22);
        menu.setOnClickListener(v -> openDrawer());
        pill.addView(menu);

        searchBox = new EditText(this);
        searchBox.setHint("Search contacts");
        searchBox.setTextSize(18f);
        searchBox.setTextColor(Ui.TEXT);
        searchBox.setHintTextColor(Ui.MUTED);
        searchBox.setBackground(null);
        searchBox.setSingleLine(true);
        searchBox.setInputType(InputType.TYPE_CLASS_TEXT);
        searchBox.setText(query);
        searchBox.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                query = s.toString();
                refreshBody();
            }
        });
        pill.addView(searchBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        FrameLayout mic = Ui.circleButton(this, "mic", 48, Color.TRANSPARENT, Ui.TEXT, 22);
        mic.setOnClickListener(v -> Toast.makeText(this, "Voice search phone ke keyboard ke mic se chalta hai.", Toast.LENGTH_SHORT).show());
        pill.addView(mic);
        col.addView(pill);

        // chips
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.h(this);
        chips.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 4));
        for (int i = 0; i < CHIPS.length; i++) {
            final int idx = i;
            boolean on = filter == i;
            TextView t = Ui.text(this, CHIPS[i], 15f, on ? Ui.INK : Ui.TEXT, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(on ? Ui.round(this, Ui.SOFT, 12) : Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1f, 12));
            t.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            t.setLayoutParams(lp);
            t.setOnClickListener(v -> { filter = idx; render(); });
            chips.addView(t);
        }
        hs.addView(chips);
        col.addView(hs);

        // favourites row
        LinearLayout favRow = Ui.h(this);
        favRow.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 6));
        LinearLayout favLabel = Ui.h(this);
        TextView fl = Ui.text(this, "Favourites", 16f, Ui.INK, true);
        favLabel.addView(fl);
        favLabel.addView(Ui.icon(this, "chevron", 20, Ui.INK));
        favLabel.setOnClickListener(v -> { favOpen = !favOpen; render(); });
        favRow.addView(favLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView viewContacts = Ui.text(this, "View contacts", 14.5f, Ui.TEXT, true);
        viewContacts.setBackground(Ui.round(this, Ui.SURFACE_ALT, 20));
        viewContacts.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
        viewContacts.setOnClickListener(v -> { tab = "contacts"; render(); });
        favRow.addView(viewContacts);
        col.addView(favRow);

        if (favOpen) col.addView(favouritesStrip());

        // sections
        List<Rec> list = shown();
        if (list.isEmpty()) {
            TextView empty = Ui.text(this, "Koi call nahi. Keypad se call karo ya permission do.", 14f, Ui.MUTED, false);
            empty.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), 0);
            col.addView(empty);
            return sv;
        }
        long todayStart = startOfToday();
        List<Rec> today = new ArrayList<>();
        List<Rec> earlier = new ArrayList<>();
        for (Rec r : list) (r.date >= todayStart ? today : earlier).add(r);

        if (!today.isEmpty()) {
            col.addView(sectionLabel("Today"));
            for (Rec r : today) col.addView(contactCard(r));
        }
        if (!earlier.isEmpty()) {
            col.addView(sectionLabel("Earlier"));
            for (Rec r : earlier) col.addView(contactCard(r));
        }
        return sv;
    }

    private long startOfToday() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private TextView sectionLabel(String s) {
        TextView t = Ui.text(this, s, 14.5f, Ui.MUTED, true);
        t.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 8));
        return t;
    }

    private LinearLayout cardGroup() {
        LinearLayout card = Ui.v(this);
        card.setBackground(Ui.round(this, Ui.SURFACE, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 12);
        lp.rightMargin = Ui.dp(this, 12);
        card.setLayoutParams(lp);
        return card;
    }

    private final java.util.Set<String> expandedCards = new java.util.HashSet<String>();

    private View contactCard(Rec r) {
        boolean missed = r.type == CallLog.Calls.MISSED_TYPE;
        String label = r.name.isEmpty() ? prettyNumber(r.number) : r.name;
        LinearLayout card = Ui.v(this);
        card.setBackground(Ui.round(this, Ui.SURFACE, 22));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 12);
        lp.rightMargin = Ui.dp(this, 12);
        lp.topMargin = Ui.dp(this, 10);
        card.setLayoutParams(lp);
        card.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));

        LinearLayout head = Ui.h(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 10), 0);
        head.addView(Ui.avatar(this, label, 48));

        LinearLayout mid = Ui.v(this);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.leftMargin = Ui.dp(this, 14);
        mid.setLayoutParams(mlp);

        LinearLayout nameRow = Ui.h(this);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView nm = Ui.text(this, label, 19f, missed ? Ui.DANGER : Ui.TEXT, false);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameRow.addView(nm);
        if (!r.name.isEmpty()) {
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18));
            hlp.leftMargin = Ui.dp(this, 6);
            View hd = Ui.icon(this, "hd", 18, Ui.MUTED);
            nameRow.addView(hd, hlp);
        }
        if (r.count > 1) {
            TextView cnt = Ui.text(this, "(" + r.count + ")", 17f, missed ? Ui.DANGER : Ui.TEXT, false);
            cnt.setPadding(Ui.dp(this, 6), 0, 0, 0);
            nameRow.addView(cnt);
        }
        mid.addView(nameRow);

        LinearLayout sub = Ui.h(this);
        sub.setGravity(Gravity.CENTER_VERTICAL);
        sub.setPadding(0, Ui.dp(this, 3), 0, 0);
        sub.addView(Ui.icon(this, missed ? "missed" : (r.type == CallLog.Calls.INCOMING_TYPE ? "in" : "out"), 15, missed ? Ui.DANGER : Ui.MUTED));
        sub.addView(Ui.text(this, " " + typeLabel(r.type) + " • " + timeLabel(r.date), 15f, missed ? Ui.DANGER : Ui.MUTED, false));
        mid.addView(sub);
        head.addView(mid);

        FrameLayout callBtn = new FrameLayout(this);
        callBtn.setBackground(Ui.roundStroke(this, Color.TRANSPARENT, Ui.STROKE, 1f, 14));
        callBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));
        callBtn.addView(Ui.icon(this, "phone", 24, Ui.TEXT), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        callBtn.setOnClickListener(v -> call(r.number));
        head.addView(callBtn);
        card.addView(head);

        java.util.List<Long> dates = r.dates.isEmpty()
                ? java.util.Collections.singletonList(r.date) : r.dates;
        boolean open = expandedCards.contains(r.number);
        int limit = open ? dates.size() : Math.min(5, dates.size());
        for (int i = 0; i < limit; i++) {
            TextView t = Ui.text(this, timeLabel(dates.get(i)), 15.5f, Ui.MUTED, false);
            t.setPadding(Ui.dp(this, 78), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
            card.addView(t);
        }
        if (dates.size() > 5) {
            TextView more = Ui.text(this, open ? "Show less" : "See more in History", 14.5f, 0xFF2F5FA8, true);
            more.setPadding(Ui.dp(this, 78), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
            more.setOnClickListener(v -> {
                if (expandedCards.contains(r.number)) expandedCards.remove(r.number);
                else expandedCards.add(r.number);
                render();
            });
            card.addView(more);
        }

        LinearLayout acts = Ui.v(this);
        acts.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), 0);
        acts.addView(softButton("chat", "Message", v -> message(r.number)));
        acts.addView(Ui.spacer(this, 8));
        acts.addView(softButton("history", "History", v -> {
            if (expandedCards.contains(r.number)) expandedCards.remove(r.number);
            else expandedCards.add(r.number);
            render();
        }));
        card.addView(acts);

        card.setOnClickListener(v -> openContact(r.number, r.name));
        return card;
    }

    private View softButton(String icon, String label, View.OnClickListener click) {
        LinearLayout b = Ui.h(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(Ui.round(this, Ui.SURFACE_ALT, 16));
        b.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        b.addView(Ui.icon(this, icon, 22, Ui.TEXT));
        TextView t = Ui.text(this, label, 17f, Ui.TEXT, false);
        t.setPadding(Ui.dp(this, 18), 0, 0, 0);
        b.addView(t);
        b.setOnClickListener(click);
        return b;
    }

    private void message(String number) {
        try {
            startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))));
        } catch (Throwable t) {
            Toast.makeText(this, "Message app nahi mila", Toast.LENGTH_SHORT).show();
        }
    }

    private void openContact(String number, String name) {
        Intent i = new Intent(this, ContactActivity.class);
        i.putExtra("number", number);
        i.putExtra("name", name);
        startActivity(i);
    }

    private View favouritesStrip() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = Ui.h(this);
        strip.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 8));
        int shownN = 0;
        for (Person p : contacts) {
            if (shownN >= 8) break;
            shownN++;
            LinearLayout item = Ui.v(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, 0, Ui.dp(this, 18), 0);
            item.addView(Ui.avatar(this, p.name, 52));
            TextView t = Ui.text(this, p.name.split(" ")[0], 12.5f, Ui.MUTED, false);
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            item.addView(t);
            item.setOnClickListener(v -> call(p.number));
            strip.addView(item);
        }
        if (shownN == 0) {
            TextView t = Ui.text(this, "Contacts permission do to favourites dikhein.", 13f, Ui.MUTED, false);
            strip.addView(t);
        }
        hs.addView(strip);
        return hs;
    }

    private void refreshBody() {
        // Re-render only the list part by rebuilding the screen (cheap for a few hundred rows).
        render();
        if (searchBox != null) {
            searchBox.requestFocus();
            searchBox.setSelection(searchBox.getText().length());
        }
    }

    // ---------------- keypad ----------------

    private String dialed = "";

    private View keypadScreen() {
        LinearLayout col = Ui.v(this);
        col.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));

        TextView number = Ui.text(this, dialed.isEmpty() ? " " : prettyNumber(dialed), 32f, Ui.TEXT, false);
        number.setGravity(Gravity.CENTER);
        number.setSingleLine(true);
        col.addView(number, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        String[][] keys = {{"1", ""}, {"2", "ABC"}, {"3", "DEF"}, {"4", "GHI"}, {"5", "JKL"}, {"6", "MNO"}, {"7", "PQRS"}, {"8", "TUV"}, {"9", "WXYZ"}, {"*", ""}, {"0", "+"}, {"#", ""}};
        LinearLayout grid = Ui.v(this);
        for (int r = 0; r < 4; r++) {
            LinearLayout row = Ui.h(this);
            for (int c = 0; c < 3; c++) {
                int idx = r * 3 + c;
                LinearLayout key = Ui.v(this);
                key.setGravity(Gravity.CENTER);
                key.setBackground(Ui.round(this, Ui.SURFACE, 20));
                LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, Ui.dp(this, 62), 1f);
                klp.rightMargin = Ui.dp(this, c < 2 ? 12 : 0);
                klp.bottomMargin = Ui.dp(this, 12);
                key.setLayoutParams(klp);
                TextView digit = Ui.text(this, keys[idx][0], 26f, Ui.TEXT, false);
                digit.setGravity(Gravity.CENTER);
                key.addView(digit);
                if (!keys[idx][1].isEmpty()) {
                    TextView sub = Ui.text(this, keys[idx][1], 10f, Ui.MUTED, false);
                    sub.setGravity(Gravity.CENTER);
                    key.addView(sub);
                }
                final String d = keys[idx][0];
                key.setOnClickListener(v -> { dialed = dialed + d; render(); });
                row.addView(key);
            }
            grid.addView(row);
        }
        col.addView(grid);

        LinearLayout actions = Ui.h(this);
        actions.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        FrameLayout del = Ui.circleButton(this, "backspace", 56, Color.TRANSPARENT, Ui.TEXT, 24);
        del.setOnClickListener(v -> { if (!dialed.isEmpty()) dialed = dialed.substring(0, dialed.length() - 1); render(); });
        actions.addView(del);
        FrameLayout callBtn = new FrameLayout(this);
        callBtn.setBackground(Ui.oval(this, Ui.OK));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72));
        clp.leftMargin = Ui.dp(this, 24);
        clp.rightMargin = Ui.dp(this, 24);
        callBtn.setLayoutParams(clp);
        callBtn.addView(Ui.icon(this, "phone", 30, Color.WHITE), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        callBtn.setOnClickListener(v -> { if (!dialed.isEmpty()) call(dialed); });
        actions.addView(callBtn);
        actions.addView(Ui.space(this, 56));
        col.addView(actions);
        return col;
    }

    // ---------------- contacts ----------------

    private View contactsScreen() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = Ui.v(this);
        col.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 20));
        TextView head = Ui.text(this, "Contacts", 28f, Ui.TEXT, false);
        head.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), Ui.dp(this, 10));
        col.addView(head);
        if (contacts.isEmpty()) {
            TextView t = Ui.text(this, "Contacts permission do, phir yahan naam dikhenge.", 14f, Ui.MUTED, false);
            t.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), 0);
            col.addView(t);
        } else {
            LinearLayout card = cardGroup();
            int shownN = 0;
            for (Person p : contacts) {
                if (!query.isEmpty() && !p.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)) && !p.number.contains(query)) continue;
                if (shownN++ > 120) break;
                LinearLayout row = Ui.h(this);
                row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
                row.addView(Ui.avatar(this, p.name, 46));
                LinearLayout mid = Ui.v(this);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                mlp.leftMargin = Ui.dp(this, 14);
                mid.setLayoutParams(mlp);
                mid.addView(Ui.text(this, p.name, 17f, Ui.TEXT, false));
                mid.addView(Ui.text(this, prettyNumber(p.number), 14f, Ui.MUTED, false));
                row.addView(mid);
                FrameLayout call = new FrameLayout(this);
                call.setBackground(Ui.roundStroke(this, Color.TRANSPARENT, Ui.STROKE, 1f, 14));
                call.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
                call.addView(Ui.icon(this, "phone", 22, Ui.TEXT), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                call.setOnClickListener(v -> call(p.number));
                row.addView(call);
                card.addView(row);
                card.addView(Ui.divider(this, 72));
            }
            col.addView(card);
        }
        sv.addView(col);
        return sv;
    }

    // ---------------- bottom bar ----------------

    private boolean showCrashReport() {
        try {
            java.io.File f = new java.io.File(getFilesDir(), PhoneApp.CRASH_FILE);
            if (!f.exists() || f.length() == 0) {
                return false;
            }
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            in.read(buf);
            in.close();
            final String text = new String(buf, "UTF-8");
            ScrollView sc = new ScrollView(this);
            sc.setBackgroundColor(Ui.BG);
            LinearLayout col = Ui.v(this);
            col.setPadding(Ui.dp(this, 16), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 24));
            col.addView(Ui.text(this, "Pichhli baar app yahan ruki thi", 18f, Ui.TEXT, true));
            TextView body = Ui.text(this, text, 10.5f, Ui.MUTED, false);
            body.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
            col.addView(body);
            TextView share = Ui.text(this, "Copy / share", 14f, Ui.INK, true);
            share.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            share.setOnClickListener(v -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(i, "Share crash"));
            });
            col.addView(share);
            TextView clear = Ui.text(this, "Clear aur aage badho", 14f, Ui.INK, true);
            clear.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            clear.setOnClickListener(v -> {
                new java.io.File(getFilesDir(), PhoneApp.CRASH_FILE).delete();
                recreate();
            });
            col.addView(clear);
            sc.addView(col);
            setContentView(sc);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void showStartupError(Throwable t) {
        try {
            android.widget.ScrollView sc = new android.widget.ScrollView(this);
            TextView tv = Ui.text(this, "App khul gaya, par screen banane me dikkat aayi:\n\n"
                    + t.getClass().getSimpleName() + ": " + t.getMessage()
                    + "\n\nIska screenshot bhej do.", 13f, Ui.TEXT, false);
            tv.setPadding(Ui.dp(this, 18), Ui.dp(this, 40), Ui.dp(this, 18), Ui.dp(this, 18));
            sc.addView(tv);
            setContentView(sc);
        } catch (Throwable ignored) {
        }
    }

    private void buildBottomBar() {
        bottomBar.removeAllViews();
        bottomBar.addView(navItem("Home", "grid", "recents", true));
        bottomBar.addView(navItem("Keypad", "grid", "keypad", false));
    }

    private View navItem(String label, String icon, String target, boolean home) {
        LinearLayout item = Ui.v(this);
        item.setGravity(Gravity.CENTER);
        item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        boolean on = tab.equals(target);
        FrameLayout pill = new FrameLayout(this);
        pill.setBackground(on ? Ui.round(this, Ui.SOFT, 18) : null);
        pill.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 30)));
        pill.addView(Ui.icon(this, home ? "grid" : "grid", 20, on ? Ui.INK : Ui.MUTED), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        item.addView(pill);
        TextView t = Ui.text(this, label, 12f, on ? Ui.INK : Ui.MUTED, on);
        t.setPadding(0, Ui.dp(this, 4), 0, 0);
        item.addView(t);
        item.setOnClickListener(v -> { tab = target; render(); });
        return item;
    }

    // ---------------- drawer ----------------

    private LinearLayout buildDrawer() {
        LinearLayout panel = Ui.v(this);
        panel.setBackground(Ui.round(this, Ui.SURFACE_ALT, 28));
        panel.setPadding(Ui.dp(this, 24), Ui.dp(this, 40), Ui.dp(this, 20), Ui.dp(this, 16));
        panel.setClickable(true);

        TextView title = Ui.title(this, "Phone");
        title.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 26));
        panel.addView(title);

        panel.addView(drawerRow("contacts", "Contacts", v -> { tab = "contacts"; render(); closeDrawer(); }));
        panel.addView(drawerRow("gear", "Settings", v -> { startActivity(new Intent(this, SettingsActivity.class)); closeDrawer(); }));
        panel.addView(drawerRow("clearhistory", "Clear call history", v -> confirmClear()));
        panel.addView(drawerRow("help", "Help and feedback", v -> showHelp()));
        panel.addView(drawerRow("phone", "Call loop", v -> { startActivity(new Intent(this, CallLoopActivity.class)); closeDrawer(); }));

        View fill = new View(this);
        panel.addView(fill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        boolean isDefault = isDefaultDialer();
        TextView status = Ui.text(this, isDefault ? "Default phone app ✓" : "Default phone app nahi hai - Settings me set karo", 12.5f, isDefault ? Ui.OK : Ui.DANGER, false);
        status.setPadding(0, Ui.dp(this, 10), 0, 0);
        panel.addView(status);
        return panel;
    }

    private View drawerRow(String icon, String label, View.OnClickListener click) {
        LinearLayout row = Ui.h(this);
        row.setPadding(0, Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14));
        row.addView(Ui.icon(this, icon, 24, 0xFF44464F));
        TextView t = Ui.text(this, label, 19f, 0xFF3C3F46, false);
        t.setPadding(Ui.dp(this, 22), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(click);
        return row;
    }

    private void openDrawer() {
        scrim.setVisibility(View.VISIBLE);
        scrim.animate().alpha(1f).setDuration(200).start();
        drawer.animate().translationX(0).setDuration(240).start();
    }

    private void closeDrawer() {
        drawer.animate().translationX(-drawerWidth()).setDuration(200).start();
        scrim.animate().alpha(0f).setDuration(200).withEndAction(() -> scrim.setVisibility(View.GONE)).start();
    }

    @Override
    public void onBackPressed() {
        if (scrim.getVisibility() == View.VISIBLE) { closeDrawer(); return; }
        if (!"recents".equals(tab)) { tab = "recents"; render(); return; }
        super.onBackPressed();
    }

    // ---------------- actions ----------------

    private void confirmClear() {
        closeDrawer();
        new AlertDialog.Builder(this)
                .setTitle("Saari call history delete karein?")
                .setMessage("Phone ki call log se saari entries hat jayengi. Undo nahi hoga.")
                .setNegativeButton("Rehne do", null)
                .setPositiveButton("Delete", (d, w) -> {
                    try {
                        getContentResolver().delete(CallLog.Calls.CONTENT_URI, null, null);
                    } catch (Throwable ignored) {
                    }
                    load();
                    render();
                }).show();
    }

    private void showHelp() {
        closeDrawer();
        new AlertDialog.Builder(this)
                .setTitle("Help and feedback")
                .setMessage("1. Settings me \"Default phone app\" dabao aur Phone ko chuno - uske baad in-call screen, hold aur mute app ke andar chalta hai.\n\n"
                        + "2. Permissions: Calls, Contacts, Microphone aur Notifications allow karo.\n\n"
                        + "3. Call Loop: drawer se Call Loop kholo, number aur interval daalo, START dabao. Chalti loop ka countdown notification me dikhta hai.\n\n"
                        + "4. Realme/Oppo: Settings > Apps > Phone > Battery > \"Allow background activity\" on karo, warna loop phone restarts par nahi chalega.\n\n"
                        + "5. Call history clear karne ke liye drawer ka \"Clear call history\" use karo.")
                .setPositiveButton("Samajh gaya", null).show();
    }

    private void call(String number) {
        if (number == null || number.trim().isEmpty()) return;
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Call permission do", Toast.LENGTH_SHORT).show();
            askPerms();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(number.trim()))));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number.trim()))));
            } catch (Throwable ignored) {
            }
        }
    }

    private boolean isDefaultDialer() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                return rm != null && rm.isRoleHeld(RoleManager.ROLE_DIALER);
            }
            String d = android.provider.Settings.Secure.getString(getContentResolver(), "dialer_default_application");
            return getPackageName().equals(d);
        } catch (Throwable t) {
            return false;
        }
    }

    private String typeLabel(int type) {
        switch (type) {
            case CallLog.Calls.INCOMING_TYPE: return "Mobile";
            case CallLog.Calls.OUTGOING_TYPE: return "Other";
            case CallLog.Calls.MISSED_TYPE: return "Work";
            case CallLog.Calls.REJECTED_TYPE: return "Declined";
            default: return "Other";
        }
    }

    private String timeLabel(long date) {
        long diff = System.currentTimeMillis() - date;
        if (diff < 60000) return "Just now";
        if (diff < 3600000) return (diff / 60000) + " min ago";
        SimpleDateFormat f = new SimpleDateFormat(diff < 86400000L ? "h:mm a" : "d MMM", Locale.getDefault());
        return f.format(new Date(date));
    }

    static String prettyNumber(String n) {
        if (n == null) return "";
        String d = n.replaceAll("[^0-9+]", "");
        if (d.length() == 10) return d.substring(0, 5) + " " + d.substring(5);
        return n;
    }
}
