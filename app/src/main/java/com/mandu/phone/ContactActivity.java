package com.mandu.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.database.Cursor;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Contact page: big avatar, four action pills, number row, contact settings. */
public class ContactActivity extends Activity {

    private String number = "";
    private String name = "";
    private long contactId = -1;
    private int linked = 0;
    private boolean starred = false;
    private SharedPreferences p;
    private ScrollView scroller;
    private LinearLayout settingsAnchor;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        p = getSharedPreferences("loop", MODE_PRIVATE);
        if (getIntent() != null) {
            number = getIntent().getStringExtra("number");
            name = getIntent().getStringExtra("name");
        }
        if (number == null) number = "";
        if (name == null) name = "";
        lookup();
        build();
    }

    private void lookup() {
        Cursor c = null;
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
            c = getContentResolver().query(uri,
                    new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup._ID,
                            ContactsContract.PhoneLookup.STARRED},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                if (name.isEmpty()) name = c.getString(0);
                contactId = c.getLong(1);
                starred = c.getInt(2) == 1;
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (name == null || name.isEmpty()) name = pretty(number);
        try {
            if (contactId > 0) {
                Cursor r = getContentResolver().query(ContactsContract.RawContacts.CONTENT_URI,
                        new String[]{ContactsContract.RawContacts._ID},
                        ContactsContract.RawContacts.CONTACT_ID + "=" + contactId, null, null);
                if (r != null) {
                    linked = r.getCount();
                    r.close();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private String pretty(String n) {
        String d = n == null ? "" : n.replaceAll("[^0-9+]", "");
        if (d.length() > 10) d = d.substring(d.length() - 10);
        if (d.length() == 10) return d.substring(0, 5) + " " + d.substring(5);
        return d;
    }

    private void build() {
        scroller = new ScrollView(this);
        scroller.setBackgroundColor(Ui.BG);
        LinearLayout col = Ui.v(this);
        col.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 24));
        scroller.addView(col);

        // top bar
        LinearLayout top = Ui.h(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        View back = Ui.icon(this, "chevron", 26, Ui.TEXT);
        back.setRotation(90);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View star = Ui.icon(this, starred ? "star" : "starline", 24, starred ? Ui.INK : Ui.TEXT);
        star.setOnClickListener(v -> toggleStar());
        top.addView(star);
        top.addView(Ui.space(this, 22));
        View pencil = Ui.icon(this, "pencil", 24, Ui.TEXT);
        pencil.setOnClickListener(v -> editContact());
        top.addView(pencil);
        top.addView(Ui.space(this, 22));
        View gear = Ui.icon(this, "gear", 24, Ui.TEXT);
        gear.setOnClickListener(v -> {
            if (settingsAnchor != null) scroller.smoothScrollTo(0, settingsAnchor.getTop());
        });
        top.addView(gear);
        col.addView(top);

        // big avatar + name
        LinearLayout hero = Ui.v(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 10));
        hero.addView(Ui.avatar(this, name, 190));
        TextView nm = Ui.text(this, name, 34f, Ui.TEXT, false);
        nm.setGravity(Gravity.CENTER);
        nm.setMaxLines(2);
        nm.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20), 0);
        hero.addView(nm);
        col.addView(hero);

        // four pills
        LinearLayout pills = Ui.h(this);
        pills.setGravity(Gravity.CENTER);
        pills.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 6));
        pills.addView(pill("phone", "Call", true, v -> call()));
        pills.addView(pill("chat", "Message", true, v -> message()));
        pills.addView(pill("video", "Video", true, v -> videoNote()));
        pills.addView(pill("mail", "Email", false, null));
        col.addView(pills);

        // calling card promo
        if (!p.getBoolean("promoOff", false)) col.addView(promo());

        // number row
        LinearLayout numRow = Ui.h(this);
        numRow.setGravity(Gravity.CENTER_VERTICAL);
        numRow.setBackground(Ui.round(this, Ui.SURFACE, 22));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.leftMargin = Ui.dp(this, 16);
        nlp.rightMargin = Ui.dp(this, 16);
        nlp.topMargin = Ui.dp(this, 8);
        numRow.setLayoutParams(nlp);
        numRow.setPadding(Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20));
        numRow.addView(Ui.icon(this, "phone", 22, Ui.MUTED));
        TextView numT = Ui.text(this, pretty(number), 18f, Ui.TEXT, false);
        numT.setPadding(Ui.dp(this, 18), 0, 0, 0);
        numRow.addView(numT, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View msgIcon = Ui.icon(this, "chat", 22, Ui.MUTED);
        msgIcon.setOnClickListener(v -> message());
        numRow.addView(msgIcon);
        col.addView(numRow);

        // contact settings
        TextView label = Ui.text(this, "Contact settings", 15f, Ui.TEXT, true);
        label.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), 0, Ui.dp(this, 8));
        settingsAnchor = Ui.v(this);
        settingsAnchor.addView(label);

        LinearLayout g1 = group();
        g1.addView(row("music", "Contact ringtone", "Default ringtone (ringtone_000)", v -> systemNote("Contact ringtone")));
        settingsAnchor.addView(g1);

        LinearLayout g2 = group();
        g2.addView(row("copy", "Reminders", null, v -> systemNote("Reminders")));
        g2.addView(Ui.divider(this, 64));
        g2.addView(row("shield", "Verify keys", "Verify end-to-end encryption with this contact", v -> systemNote("Verify keys")));
        settingsAnchor.addView(g2);

        LinearLayout g3 = group();
        g3.addView(row("share", "Share contact", null, v -> shareContact()));
        g3.addView(Ui.divider(this, 64));
        g3.addView(row("grid", "Add to home screen", null, v -> addShortcut()));
        g3.addView(Ui.divider(this, 64));
        g3.addView(row("voicemail", "Send to voicemail", "System dialer chahiye - ye routing system ka hissa hai", null));
        settingsAnchor.addView(g3);

        LinearLayout g4 = group();
        g4.addView(rowRed("block", "Block numbers", v -> blockNumber()));
        g4.addView(Ui.divider(this, 64));
        g4.addView(rowRed("trash", "Delete", v -> deleteContact()));
        settingsAnchor.addView(g4);
        col.addView(settingsAnchor);

        if (linked > 1) {
            LinearLayout foot = Ui.h(this);
            foot.setGravity(Gravity.CENTER_VERTICAL);
            foot.setBackground(Ui.round(this, Ui.SURFACE, 20));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.leftMargin = Ui.dp(this, 16);
            flp.rightMargin = Ui.dp(this, 16);
            flp.topMargin = Ui.dp(this, 14);
            foot.setLayoutParams(flp);
            foot.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));
            foot.addView(Ui.text(this, "Contact info from", 14.5f, Ui.TEXT, false));
            foot.addView(Ui.space(this, 10));
            foot.addView(Ui.avatar(this, "G", 26));
            foot.addView(Ui.space(this, 4));
            foot.addView(Ui.avatar(this, "P", 26));
            TextView n = Ui.text(this, " " + linked + " linked contacts", 14.5f, 0xFF2F5FA8, true);
            n.setPadding(Ui.dp(this, 8), 0, 0, 0);
            foot.addView(n);
            col.addView(foot);
        }

        TextView help = Ui.text(this, "Help & feedback", 14f, Ui.MUTED, false);
        help.setGravity(Gravity.CENTER);
        help.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 8));
        help.setOnClickListener(v -> systemNote("Help & feedback"));
        col.addView(help);

        setContentView(scroller);
    }

    private LinearLayout group() {
        LinearLayout g = Ui.v(this);
        g.setBackground(Ui.round(this, Ui.SURFACE, 22));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 16);
        lp.rightMargin = Ui.dp(this, 16);
        lp.topMargin = Ui.dp(this, 10);
        g.setLayoutParams(lp);
        return g;
    }

    private View pill(String icon, String label, boolean enabled, View.OnClickListener click) {
        LinearLayout box = Ui.v(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        box.setLayoutParams(lp);
        FrameLayout b = new FrameLayout(this);
        int fill = enabled ? Ui.SOFT : Ui.SURFACE_ALT;
        int ink = enabled ? Ui.INK : Ui.MUTED;
        b.setBackground(Ui.round(this, fill, 26));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 64));
        blp.leftMargin = Ui.dp(this, 4);
        blp.rightMargin = Ui.dp(this, 4);
        b.setLayoutParams(blp);
        b.addView(Ui.icon(this, icon, 26, ink), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        box.addView(b);
        TextView t = Ui.text(this, label, 13.5f, enabled ? Ui.TEXT : Ui.MUTED, false);
        t.setPadding(0, Ui.dp(this, 8), 0, 0);
        box.addView(t);
        if (enabled && click != null) box.setOnClickListener(click);
        return box;
    }

    private View promo() {
        LinearLayout card = Ui.h(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.round(this, Ui.SURFACE, 22));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 16);
        lp.rightMargin = Ui.dp(this, 16);
        lp.topMargin = Ui.dp(this, 10);
        card.setLayoutParams(lp);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16));

        FrameLayout art = new FrameLayout(this);
        art.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 62), Ui.dp(this, 62)));
        View circle = new View(this);
        circle.setBackground(Ui.oval(this, 0xFFF5B21A));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        clp.leftMargin = Ui.dp(this, 20);
        circle.setLayoutParams(clp);
        art.addView(circle);
        View phone = new View(this);
        phone.setBackground(Ui.roundStroke(this, Ui.SURFACE, 0xFF3C3F46, 1.4f, 6));
        FrameLayout.LayoutParams php = new FrameLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 44));
        php.topMargin = Ui.dp(this, 14);
        php.leftMargin = Ui.dp(this, 10);
        phone.setLayoutParams(php);
        art.addView(phone);
        card.addView(art);

        LinearLayout txt = Ui.v(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 12);
        txt.setLayoutParams(tlp);
        txt.addView(Ui.text(this, "Try adding a calling card", 17f, Ui.TEXT, true));
        TextView sub = Ui.text(this, "Customise how " + name + " appears during calls", 14f, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 3), 0, 0);
        txt.addView(sub);
        card.addView(txt);

        View x = Ui.icon(this, "x", 20, Ui.TEXT);
        x.setOnClickListener(v -> {
            p.edit().putBoolean("promoOff", true).apply();
            build();
        });
        card.addView(x);
        return card;
    }

    private View row(String icon, String title, String note, View.OnClickListener click) {
        LinearLayout r = Ui.h(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(this, 18), Ui.dp(this, 15), Ui.dp(this, 18), Ui.dp(this, 15));
        r.addView(Ui.icon(this, icon, 24, 0xFF3C3F46));
        LinearLayout txt = Ui.v(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Ui.dp(this, 22);
        txt.setLayoutParams(lp);
        txt.addView(Ui.text(this, title, 17.5f, Ui.TEXT, false));
        if (note != null && !note.isEmpty()) {
            TextView n = Ui.text(this, note, 13.5f, Ui.MUTED, false);
            n.setPadding(0, Ui.dp(this, 3), 0, 0);
            txt.addView(n);
        }
        r.addView(txt);
        if (click != null) r.setOnClickListener(click);
        return r;
    }

    private View rowRed(String icon, String title, View.OnClickListener click) {
        LinearLayout r = Ui.h(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));
        r.addView(Ui.icon(this, icon, 24, Ui.DANGER));
        TextView t = Ui.text(this, title, 17.5f, Ui.DANGER, false);
        t.setPadding(Ui.dp(this, 22), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(click);
        return r;
    }

    // ---------------- actions ----------------

    private void call() {
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(number))));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))));
            } catch (Throwable t2) {
                Toast.makeText(this, "Call shuru nahi ho payi", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void message() {
        try {
            startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))));
        } catch (Throwable t) {
            Toast.makeText(this, "Message app nahi mila", Toast.LENGTH_SHORT).show();
        }
    }

    private void videoNote() {
        systemNote("Video call");
    }

    private void systemNote(String what) {
        new AlertDialog.Builder(this)
                .setTitle(what)
                .setMessage("Ye row reference app me hai, par Android is kaam ke liye system dialer ya system app maangta hai. Hum jhooth bolne wala switch nahi lagate - jo sach me ho sakta hai wahi chalta hai.")
                .setPositiveButton("Theek hai", null)
                .show();
    }

    private void toggleStar() {
        try {
            ContentValues cv = new ContentValues();
            cv.put(ContactsContract.RawContacts.STARRED, starred ? 0 : 1);
            getContentResolver().update(ContactsContract.RawContacts.CONTENT_URI, cv,
                    ContactsContract.RawContacts.CONTACT_ID + "=" + contactId, null);
            starred = !starred;
            build();
        } catch (Throwable t) {
            Toast.makeText(this, "Favourite set nahi ho paya", Toast.LENGTH_SHORT).show();
        }
    }

    private void editContact() {
        try {
            if (contactId > 0) {
                Intent i = new Intent(Intent.ACTION_EDIT);
                i.setData(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId));
                startActivity(i);
            } else {
                Intent i = new Intent(Intent.ACTION_INSERT);
                i.setType(ContactsContract.Contacts.CONTENT_TYPE);
                i.putExtra(ContactsContract.Intents.Insert.PHONE, number);
                startActivity(i);
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Contacts app nahi khula", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareContact() {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, name + "\n" + number);
            startActivity(Intent.createChooser(i, "Share contact"));
        } catch (Throwable t) {
            Toast.makeText(this, "Share nahi ho paya", Toast.LENGTH_SHORT).show();
        }
    }

    private void addShortcut() {
        try {
            ShortcutManager sm = getSystemService(ShortcutManager.class);
            if (sm == null) { systemNote("Add to home screen"); return; }
            Intent target = new Intent(this, ContactActivity.class);
            target.putExtra("number", number);
            target.putExtra("name", name);
            ShortcutInfo info = new ShortcutInfo.Builder(this, "contact-" + number.replaceAll("[^0-9]", ""))
                    .setShortLabel(name)
                    .setIcon(Icon.createWithResource(this, R.drawable.ic_fg))
                    .setIntent(target)
                    .build();
            if (sm.isRequestPinShortcutSupported()) {
                sm.requestPinShortcut(info, null);
                Toast.makeText(this, "Home screen par shortcut add karne ko kaha", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Is phone par shortcut support nahi hai", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Shortcut add nahi ho paya", Toast.LENGTH_SHORT).show();
        }
    }

    private void blockNumber() {
        new AlertDialog.Builder(this)
                .setTitle("Block " + pretty(number) + "?")
                .setMessage("Is number se aane wali calls app reject kar dega (blocked numbers list me chala jayega).")
                .setNegativeButton("Rehne do", null)
                .setPositiveButton("Block", (d, w) -> {
                    String b = p.getString("blocked", "");
                    String digits = number.replaceAll("[^0-9]", "");
                    b = b.trim().isEmpty() ? digits : b + "," + digits;
                    p.edit().putString("blocked", b).apply();
                    Toast.makeText(this, "Block ho gaya", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void deleteContact() {
        if (contactId <= 0) { systemNote("Delete"); return; }
        new AlertDialog.Builder(this)
                .setTitle("Contact delete karein?")
                .setMessage(name + " phone ke contacts se hat jayega. Undo nahi hoga.")
                .setNegativeButton("Rehne do", null)
                .setPositiveButton("Delete", (d, w) -> {
                    try {
                        getContentResolver().delete(
                                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
                                null, null);
                        Toast.makeText(this, "Delete ho gaya", Toast.LENGTH_SHORT).show();
                        finish();
                    } catch (Throwable t) {
                        Toast.makeText(this, "Delete nahi ho paya (WRITE_CONTACTS permission?)", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
