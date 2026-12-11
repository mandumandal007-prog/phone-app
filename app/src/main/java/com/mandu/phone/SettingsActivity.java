package com.mandu.phone;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Settings in the reference app's shape: section headers, white card groups, honest rows. */
public class SettingsActivity extends Activity {

    private SharedPreferences p;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        p = getSharedPreferences("loop", MODE_PRIVATE);
        build();
    }

    @Override protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout col = Ui.v(this);
        col.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 28));

        LinearLayout head = Ui.h(this);
        View back = Ui.icon(this, "chevron", 24, Ui.TEXT);
        back.setRotation(90);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = Ui.text(this, "Settings", 28f, Ui.TEXT, false);
        title.setPadding(Ui.dp(this, 18), 0, 0, 0);
        head.addView(title);
        head.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        col.addView(head);

        section(col, "Call Assist");
        LinearLayout g1 = group();
        g1.addView(row("help", "Caller ID and spam", "System dialer chahiye - Android third-party app ko caller ID database nahi deta", v -> needsSystem("Caller ID and spam")));
        col.addView(g1);

        section(col, "General");
        LinearLayout g2 = group();
        g2.addView(row("person", "Accessibility", null, v -> open(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("globe", "Assisted dialling", "System dialer chahiye - country code assist sirf system dialer me hai", v -> needsSystem("Assisted dialling")));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("block", "Blocked numbers", blockedSummary(), v -> editBlocked()));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("sim", "Calling accounts", null, v -> {
            try {
                if (Build.VERSION.SDK_INT >= 26) open(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS);
                else needsSystem("Calling accounts");
            } catch (Throwable t) { needsSystem("Calling accounts"); }
        }));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("record", "Call recording", "Android 10+ par third-party app call record nahi kar sakti - system dialer chahiye", v -> needsSystem("Call recording")));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("list", "Display options", displaySummary(), v -> editDisplay()));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("phone", "Call aane par", incomingSummary(), v -> incomingNote()));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("in", "Incoming call gesture", "System dialer chahiye - swipe gesture system ka hissa hai", v -> needsSystem("Incoming call gesture")));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("chat", "Quick responses", quickSummary(), v -> editQuick()));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("speaker", "Sounds and vibration", "Phone ki system sound settings khulti hai", v -> open(Settings.ACTION_SOUND_SETTINGS)));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("voicemail", "Voicemail", voicemailSummary(), v -> dialVoicemail()));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("music", "Contact ringtones", "System dialer chahiye - per-contact ringtone system set karta hai", v -> needsSystem("Contact ringtones")));
        g2.addView(Ui.divider(this, 56));
        g2.addView(row("card", "Calling card", "System dialer chahiye - calling card system ke call flow me lagta hai", v -> needsSystem("Calling card")));
        col.addView(g2);

        section(col, "Advanced");
        LinearLayout g4 = group();
        g4.addView(row("megaphone", "Caller ID announcement", "System dialer chahiye - announcement system ke ringtone engine se aata hai", v -> needsSystem("Caller ID announcement")));
        g4.addView(Ui.divider(this, 56));
        g4.addView(row("rotate", "Flip to silence", "System dialer chahiye - sensor gesture system ka hai", v -> needsSystem("Flip to silence")));
        col.addView(g4);

        section(col, "App setup");
        LinearLayout g5 = group();
        g5.addView(row("phone", "Default phone app", isDefault() ? "Set hai ✓" : "Set karo - iske bina in-call screen, hold aur mute app ke andar nahi chalte", v -> requestDialer()));
        g5.addView(Ui.divider(this, 56));
        g5.addView(row("help", "Permissions", permsSummary(), v -> requestPerms()));
        g5.addView(Ui.divider(this, 56));
        g5.addView(row("grid", "Battery (background me chale)", null, v -> open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        g5.addView(Ui.divider(this, 56));
        g5.addView(row("chat", "Notifications", null, v -> openAppNotifications()));
        col.addView(g5);

        TextView ver = Ui.text(this, "Phone 1.0 - Call Loop built in", 12.5f, Ui.MUTED, false);
        ver.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, 0);
        col.addView(ver);

        sv.addView(col);
        setContentView(sv);
    }

    private void section(LinearLayout col, String name) {
        TextView t = Ui.text(this, name, 14f, 0xFF2F5FA8, true);
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, Ui.dp(this, 8));
        col.addView(t);
    }

    private LinearLayout group() {
        LinearLayout g = Ui.v(this);
        g.setBackground(Ui.round(this, Ui.SURFACE, 20));
        return g;
    }

    private View row(String icon, String title, String note, View.OnClickListener click) {
        LinearLayout r = Ui.h(this);
        r.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        r.addView(Ui.icon(this, icon, 24, 0xFF3C3F46));
        LinearLayout txt = Ui.v(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Ui.dp(this, 20);
        txt.setLayoutParams(lp);
        txt.addView(Ui.text(this, title, 18f, Ui.TEXT, false));
        if (note != null && !note.isEmpty()) {
            TextView n = Ui.text(this, note, 12.5f, Ui.MUTED, false);
            n.setPadding(0, Ui.dp(this, 3), 0, 0);
            n.setMaxLines(3);
            txt.addView(n);
        }
        r.addView(txt);
        r.setOnClickListener(click);
        return r;
    }

    private String incomingSummary() {
        return "Sirf notification - upar banner, Answer aur Decline ke saath. Screen khud kabhi nahi khulti.";
    }

    private void incomingNote() {
        new AlertDialog.Builder(this)
                .setTitle("Call aane par")
                .setMessage("Incoming call hamesha upar banner ki tarah aayegi - Answer aur Decline banner me hi rehte hain. App khud koi full-screen screen nahi kholti.")
                .setPositiveButton("Theek hai", null)
                .show();
    }

    private boolean fullScreenBlocked() {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                android.app.NotificationManager nm =
                        (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                return nm != null && !nm.canUseFullScreenIntent();
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void editIncoming() {
        String[] items = {"Full screen", "Sirf notification"};
        int cur = p.getInt("incomingUi", 0);
        new AlertDialog.Builder(this)
                .setTitle("Call aane par kaisa dikhe")
                .setSingleChoiceItems(items, cur, (d, which) -> {
                    p.edit().putInt("incomingUi", which).apply();
                    d.dismiss();
                    build();
                })
                .setNegativeButton("Band karo", null)
                .show();
        if (fullScreenBlocked() && cur == 0) {
            toast("Android ne full-screen intent band kar diya hai - banner hi chalega");
        }
    }

    private void open(String action) {
        try { startActivity(new Intent(action)); } catch (Throwable t) { toast("Ye setting is phone par nahi khul payi"); }
    }

    private void openAppNotifications() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Throwable t) { toast("Notification settings nahi khuli"); }
    }

    private void needsSystem(String what) {
        new AlertDialog.Builder(this)
                .setTitle(what)
                .setMessage("Ye row sirf dekhne ke liye hai. Android is kaam ke liye system dialer (ya system-level permission) maangta hai, isliye yahan switch jhooth bolta - hum use nahi lagate. Phone ko default phone app banane se jo cheezein sach me ho sakti hain, wo app ke andar chalti hain.")
                .setPositiveButton("Theek hai", null).show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // ---------- blocked numbers ----------

    private String blockedList() { return p.getString("blocked", ""); }

    private String blockedSummary() {
        String b = blockedList().trim();
        if (b.isEmpty()) return "Koi number blocked nahi";
        String[] parts = b.split(",");
        return parts.length + " number blocked";
    }

    private void editBlocked() {
        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), 0);
        final EditText in = new EditText(this);
        in.setHint("Number daalo");
        in.setInputType(InputType.TYPE_CLASS_PHONE);
        in.setSingleLine(true);
        box.addView(in);
        final LinearLayout listBox = Ui.v(this);
        box.addView(listBox);
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            listBox.removeAllViews();
            String b = blockedList();
            if (b.trim().isEmpty()) {
                listBox.addView(Ui.text(this, "List khali hai.", 14f, Ui.MUTED, false));
            } else {
                for (String num : b.split(",")) {
                    if (num.trim().isEmpty()) continue;
                    LinearLayout row = Ui.h(this);
                    row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                    row.addView(Ui.text(this, num, 15f, Ui.TEXT, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    TextView rm = Ui.text(this, "Hatao", 13f, Ui.DANGER, true);
                    rm.setOnClickListener(v -> {
                        StringBuilder sb = new StringBuilder();
                        for (String x : blockedList().split(",")) {
                            if (x.trim().isEmpty() || x.trim().equals(num.trim())) continue;
                            if (sb.length() > 0) sb.append(',');
                            sb.append(x.trim());
                        }
                        p.edit().putString("blocked", sb.toString()).apply();
                        refresh[0].run();
                    });
                    row.addView(rm);
                    listBox.addView(row);
                }
            }
        };
        refresh[0].run();
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("Blocked numbers")
                .setView(box)
                .setNegativeButton("Band karo", null)
                .setPositiveButton("Add", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String num = in.getText().toString().trim();
            if (num.length() < 3) { toast("Number chhota hai"); return; }
            String b = blockedList();
            b = b.trim().isEmpty() ? num : b + "," + num;
            p.edit().putString("blocked", b).apply();
            in.setText("");
            refresh[0].run();
        }));
        d.show();
    }

    // ---------- display options ----------

    private String displaySummary() {
        return "HD badge: " + (p.getBoolean("showHd", true) ? "on" : "off") + " • call type: " + (p.getBoolean("showKind", true) ? "on" : "off");
    }

    private void editDisplay() {
        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), 0);
        box.addView(toggleRow("HD badge dikhao", "showHd", true));
        box.addView(toggleRow("Call type aur time dikhao", "showKind", true));
        box.addView(toggleRow("Compact rows", "compactRows", false));
        new AlertDialog.Builder(this).setTitle("Display options").setView(box).setPositiveButton("Band karo", null).show();
    }

    private View toggleRow(String label, String key, boolean def) {
        LinearLayout r = Ui.h(this);
        r.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        r.addView(Ui.text(this, label, 15.5f, Ui.TEXT, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(p.getBoolean(key, def));
        sw.setOnCheckedChangeListener((b, v) -> p.edit().putBoolean(key, v).apply());
        r.addView(sw);
        return r;
    }

    // ---------- quick responses ----------

    private static final String DEFAULT_QUICK = "Busy hoon, baad me call karta hoon\nMeeting me hoon\nAbhi nahi utha sakta\nGhar par hoon, thodi der me";

    private String quickText() {
        String q = p.getString("quick", DEFAULT_QUICK);
        return q;
    }

    private String quickSummary() {
        String q = quickText().trim();
        if (q.isEmpty()) return "Koi response nahi";
        return q.split("\n").length + " response set hain";
    }

    private void editQuick() {
        EditText in = new EditText(this);
        in.setText(quickText());
        in.setMinLines(4);
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        in.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), 0);
        new AlertDialog.Builder(this)
                .setTitle("Quick responses (ek line = ek response)")
                .setView(in)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> p.edit().putString("quick", in.getText().toString()).apply())
                .show();
    }

    // ---------- voicemail ----------

    private String voicemailSummary() {
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);
            String n = tm == null ? null : tm.getVoiceMailNumber();
            if (n != null && !n.isEmpty()) return "Voicemail number: " + n;
        } catch (Throwable ignored) {
        }
        return "Voicemail number system se nahi mila";
    }

    private void dialVoicemail() {
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);
            String n = tm == null ? null : tm.getVoiceMailNumber();
            if (n == null || n.isEmpty()) { needsSystem("Voicemail"); return; }
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n))));
        } catch (Throwable t) { needsSystem("Voicemail"); }
    }

    // ---------- setup ----------

    private boolean isDefault() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                return rm != null && rm.isRoleHeld(RoleManager.ROLE_DIALER);
            }
            String d = Settings.Secure.getString(getContentResolver(), "dialer_default_application");
            return getPackageName().equals(d);
        } catch (Throwable t) { return false; }
    }

    private void requestDialer() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 21);
                    return;
                }
            }
            Intent i = new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER);
            i.putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName());
            startActivity(i);
        } catch (Throwable t) { toast("Default phone app is phone par set nahi ho paya"); }
    }

    private String permsSummary() {
        int ok = 0, total = 0;
        for (String s : MainActivity.PERMS) {
            total++;
            if (checkSelfPermission(s) == PackageManager.PERMISSION_GRANTED) ok++;
        }
        return ok + "/" + total + " permissions granted";
    }

    private void requestPerms() {
        java.util.List<String> need = new java.util.ArrayList<>();
        for (String s : MainActivity.PERMS) if (checkSelfPermission(s) != PackageManager.PERMISSION_GRANTED) need.add(s);
        if (need.isEmpty()) { toast("Sab permissions mil chuke hain"); return; }
        requestPermissions(need.toArray(new String[0]), 8);
    }
}
