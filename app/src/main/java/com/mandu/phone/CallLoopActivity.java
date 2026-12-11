package com.mandu.phone;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telecom.TelecomManager;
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

/** The one added feature: repeat-dial loop with both timer modes, countdown and six switches. */
public class CallLoopActivity extends Activity {

    private SharedPreferences p;
    private EditText numberBox;
    private EditText intervalBox;
    private EditText maxBox;
    private EditText cutBox;
    private TextView status;
    private TextView toggle;
    private TextView roleStatus;
    private TextView roleBtn;
    private TextView muteChip;
    private TextView spkChip;
    private TextView modeA;
    private TextView modeB;
    private int timerMode = 2;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (status != null) {
                boolean run = CallLoopService.isRunning();
                String line = CallLoopService.cardStatus();
                status.setText(run ? (line == null || line.isEmpty() ? "Chalu hai" : line) : "Band hai");
                status.setTextColor(run ? Ui.OK : Ui.MUTED);
                toggle.setText(run ? "STOP" : "START");
                toggle.setBackground(Ui.round(CallLoopActivity.this, run ? Ui.END_RED : Ui.DARK, 26));
                boolean def = isDefaultDialer();
                if (roleStatus != null) {
                    roleStatus.setText(def ? "Default dialer: set" : "Default dialer set nahi hai");
                    roleStatus.setTextColor(def ? Ui.OK : Ui.MUTED);
                }
                if (roleBtn != null) {
                    roleBtn.setText(def ? "Default dialer hai" : "Set as default dialer");
                }
                if (muteChip != null) {
                    boolean m = CallLoopService.liveMute;
                    muteChip.setText(m ? "Unmute" : "Mute");
                    muteChip.setTextColor(m ? 0xFFFFFFFF : Ui.TEXT);
                    muteChip.setBackground(Ui.round(CallLoopActivity.this,
                            m ? Ui.INK : Ui.SURFACE_ALT, 20));
                }
                if (spkChip != null) {
                    boolean sp = CallLoopService.liveSpeaker;
                    spkChip.setTextColor(sp ? 0xFFFFFFFF : Ui.TEXT);
                    spkChip.setBackground(Ui.round(CallLoopActivity.this,
                            sp ? Ui.INK : Ui.SURFACE_ALT, 20));
                }
            }
            h.postDelayed(this, 800);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        p = getSharedPreferences("loop", MODE_PRIVATE);
        timerMode = p.getInt("timerMode", 2);

        LinearLayout root = Ui.v(this);
        root.setBackgroundColor(Ui.BG);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout col = Ui.v(this);
        col.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(col);

        LinearLayout head = Ui.h(this);
        head.addView(Ui.icon(this, "chevron", 24, Ui.TEXT), new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        ((View) head.getChildAt(0)).setRotation(90);
        head.getChildAt(0).setOnClickListener(v -> finish());
        TextView title = Ui.text(this, "Call Loop", 28f, Ui.TEXT, false);
        title.setPadding(Ui.dp(this, 18), 0, 0, 0);
        head.addView(title);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 12));
        root.addView(head);

        // START / STOP pinned at the very top, always visible
        LinearLayout bar = Ui.v(this);
        bar.setBackground(Ui.round(this, Ui.SURFACE, 20));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.leftMargin = Ui.dp(this, 16);
        barLp.rightMargin = Ui.dp(this, 16);
        barLp.bottomMargin = Ui.dp(this, 10);
        bar.setLayoutParams(barLp);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 16));
        status = Ui.text(this, "Band hai", 14f, Ui.MUTED, true);
        bar.addView(status);
        toggle = Ui.text(this, "START", 16f, 0xFFFFFFFF, true);
        toggle.setGravity(Gravity.CENTER);
        toggle.setBackground(Ui.round(this, Ui.DARK, 26));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 52));
        tlp.topMargin = Ui.dp(this, 10);
        toggle.setLayoutParams(tlp);
        toggle.setOnClickListener(v -> startStop());
        bar.addView(toggle);

        LinearLayout roleRow = Ui.h(this);
        roleRow.setGravity(Gravity.CENTER_VERTICAL);
        roleRow.setPadding(0, Ui.dp(this, 10), 0, 0);
        roleStatus = Ui.text(this, "Default dialer set nahi hai", 12.5f, Ui.MUTED, false);
        roleRow.addView(roleStatus, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        roleBtn = Ui.text(this, "Set as default dialer", 13f, Ui.INK, true);
        roleBtn.setBackground(Ui.round(this, Ui.SOFT, 16));
        roleBtn.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        roleBtn.setOnClickListener(v -> askDialer());
        roleRow.addView(roleBtn);
        bar.addView(roleRow);

        LinearLayout liveRow = Ui.h(this);
        liveRow.setGravity(Gravity.CENTER_VERTICAL);
        liveRow.setPadding(0, Ui.dp(this, 8), 0, 0);
        muteChip = liveChip("Mute");
        muteChip.setOnClickListener(v -> sendService(CallLoopService.ACTION_MUTE));
        liveRow.addView(muteChip, new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f));
        spkChip = liveChip("Speaker");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f);
        slp.leftMargin = Ui.dp(this, 8);
        spkChip.setOnClickListener(v -> sendService(CallLoopService.ACTION_SPEAKER));
        liveRow.addView(spkChip, slp);
        bar.addView(liveRow);

        root.addView(bar);

        TextView note = Ui.text(this, "Number par baar baar call - jab tak tum STOP na dabao. Ye feature app me alag se joda gaya hai.", 13.5f, Ui.MUTED, false);
        note.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 14));
        col.addView(note);

        LinearLayout card1 = card();
        numberBox = field("Number", p.getString("s_number", ""), InputType.TYPE_CLASS_PHONE);
        card1.addView(label("NUMBER"));
        card1.addView(numberBox);
        card1.addView(label("INTERVAL (MINUTE)"));
        intervalBox = field("1", String.valueOf(Math.max(1, p.getInt("s_interval", 60) / 60)), InputType.TYPE_CLASS_NUMBER);
        card1.addView(intervalBox);
        card1.addView(label("KITNI CALL KE BAAD RUKNA (0 = kabhi nahi)"));
        maxBox = field("0", String.valueOf(p.getInt("s_max", 0)), InputType.TYPE_CLASS_NUMBER);
        card1.addView(maxBox);
        col.addView(card1);

        col.addView(sectionLabel("Timer ka tareeka"));
        LinearLayout card2 = card();
        LinearLayout seg = Ui.h(this);
        modeA = segBtn("Call ke baad", timerMode == 1);
        modeB = segBtn("Call ke saath", timerMode != 1);
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f);
        s1.rightMargin = Ui.dp(this, 8);
        seg.addView(modeA, s1);
        seg.addView(modeB, new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f));
        card2.addView(seg);
        TextView modeNote = Ui.text(this, "Call ke saath = call lagate hi timer shuru, poora hote hi call cut aur nayi call. Call ke baad = call khatam hone ke baad timer.", 12.5f, Ui.MUTED, false);
        modeNote.setPadding(0, Ui.dp(this, 10), 0, 0);
        card2.addView(modeNote);
        modeA.setOnClickListener(v -> { timerMode = 1; save(); renderModes(); });
        modeB.setOnClickListener(v -> { timerMode = 2; save(); renderModes(); });
        col.addView(card2);

        col.addView(sectionLabel("Features - har ek ka apna switch"));
        LinearLayout card3 = card();
        card3.addView(switchRow("Smart data check", "Data chal raha ho to call nahi lagegi", "dataCheck", false, true));
        card3.addView(divider());
        card3.addView(switchRow("Auto-cut", "Call lage to itne second baad khud cut", "autoCutOn", false, true));
        card3.addView(fieldRow("Call kitne second chale", cutBox = field("30", String.valueOf(p.getInt("autoCutSec", 30)), InputType.TYPE_CLASS_NUMBER)));
        card3.addView(divider());
        card3.addView(switchRow("Call mute", "Call lage to mic band", "muteCall", false, true));
        card3.addView(divider());
        card3.addView(switchRow("Speaker auto ON", "Call lage to awaaz speaker par", "speakerCall", false, true));
        card3.addView(divider());
        card3.addView(switchRow("Hold auto", "Default phone app hona chahiye", "holdCall", false, true));
        card3.addView(divider());
        card3.addView(switchRow("Restart ke baad chalu", "Phone restart ho to loop wapas shuru", "bootRestart", true, false));
        col.addView(card3);

        TextView warn = Ui.text(this, "Dhyan rakho: lagatar calls se operator ka number spam me ja sakta hai. Hold aur mute tabhi chalte hain jab Phone default phone app ho. Android kisi third-party app ko system ka in-call screen hatane nahi deta.", 12.5f, Ui.MUTED, false);
        warn.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 4), 0);
        col.addView(warn);

        col.addView(sectionLabel("Theme"));
        LinearLayout card5 = card();
        TextView themeNote = Ui.text(this, "App bhar me lagu hota hai - ye screen bhi badal jayegi", 12.5f, Ui.MUTED, false);
        card5.addView(themeNote);
        LinearLayout seg2 = Ui.h(this);
        LinearLayout.LayoutParams s2lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 44));
        s2lp.topMargin = Ui.dp(this, 10);
        seg2.setLayoutParams(s2lp);
        int cur = Ui.themeMode(this);
        String[] tnames = {"System", "Dark", "Light"};
        for (int i = 0; i < 3; i++) {
            final int mode = i;
            boolean on = cur == i;
            TextView chip = Ui.text(this, tnames[i], 14f, on ? Ui.INK : Ui.TEXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(on ? Ui.round(this, Ui.SOFT, 12)
                    : Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1f, 12));
            chip.setOnClickListener(v -> {
                p.edit().putInt("theme", mode).apply();
                Ui.applyTheme(this);
                recreate();
            });
            seg2.addView(chip, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        card5.addView(seg2);
        col.addView(card5);

        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        renderModes();
    }

    private TextView liveChip(String label) {
        TextView t = Ui.text(this, label, 13f, Ui.TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(this, Ui.SURFACE_ALT, 20));
        return t;
    }

    private void sendService(String action) {
        try {
            Intent i = new Intent(this, CallLoopService.class);
            i.setAction(action);
            startService(i);
        } catch (Throwable t) {
            Toast.makeText(this, "Control nahi chala", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isDefaultDialer() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                return rm != null && rm.isRoleHeld(RoleManager.ROLE_DIALER);
            }
            String d = Settings.Secure.getString(getContentResolver(), "dialer_default_application");
            return getPackageName().equals(d);
        } catch (Throwable t) {
            return false;
        }
    }

    private void askDialer() {
        try {
            if (isDefaultDialer()) {
                startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
                return;
            }
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 41);
                    return;
                }
            }
            Intent i = new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER);
            i.putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName());
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "Default dialer set nahi ho paya", Toast.LENGTH_SHORT).show();
        }
    }

    private void renderModes() {
        modeA.setBackground(timerMode == 1 ? Ui.round(this, Ui.SOFT, 12) : Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1f, 12));
        modeA.setTextColor(timerMode == 1 ? Ui.INK : Ui.TEXT);
        modeB.setBackground(timerMode != 1 ? Ui.round(this, Ui.SOFT, 12) : Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1f, 12));
        modeB.setTextColor(timerMode != 1 ? Ui.INK : Ui.TEXT);
    }

    private TextView segBtn(String s, boolean on) {
        TextView t = Ui.text(this, s, 14f, on ? Ui.INK : Ui.TEXT, true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void startStop() {
        if (CallLoopService.isRunning()) {
            Intent i = new Intent(this, CallLoopService.class).setAction(CallLoopService.ACTION_STOP);
            startService(i);
            return;
        }
        String num = numberBox.getText().toString().trim();
        if (num.length() < 2) { Toast.makeText(this, "Pehle number daalo", Toast.LENGTH_SHORT).show(); return; }
        save();
        Intent i = new Intent(this, CallLoopService.class).setAction(CallLoopService.ACTION_START);
        i.putExtra("number", num);
        i.putExtra("interval", Math.max(1, parseInt(intervalBox.getText().toString(), 1)) * 60);
        i.putExtra("max", parseInt(maxBox.getText().toString(), 0));
        i.putExtra("mode", p.getBoolean("notifOnly", false) ? 1 : 0);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
    }

    private void save() {
        p.edit()
                .putString("s_number", numberBox.getText().toString().trim())
                .putInt("s_interval", Math.max(1, parseInt(intervalBox.getText().toString(), 1)) * 60)
                .putInt("s_max", parseInt(maxBox.getText().toString(), 0))
                .putInt("autoCutSec", Math.max(5, parseInt(cutBox.getText().toString(), 30)))
                .putInt("timerMode", timerMode)
                .apply();
    }

    private static int parseInt(String s, int d) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; }
    }

    private LinearLayout card() {
        LinearLayout c = Ui.v(this);
        c.setBackground(Ui.round(this, Ui.SURFACE, 22));
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 11f, Ui.MUTED, true);
        t.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        return t;
    }

    private EditText field(String hint, String value, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(17f);
        e.setSingleLine(true);
        e.setInputType(type);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.MUTED);
        e.setBackground(Ui.round(this, 0xFFF6F5FA, 14));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        return e;
    }

    private View fieldRow(String label, EditText box) {
        LinearLayout r = Ui.h(this);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        TextView t = Ui.text(this, label, 14f, Ui.MUTED, false);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 72), ViewGroup.LayoutParams.WRAP_CONTENT));
        r.addView(box);
        return r;
    }

    private View switchRow(String title, String sub, String key, boolean def, boolean dividerNeeded) {
        LinearLayout r = Ui.h(this);
        r.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        LinearLayout txt = Ui.v(this);
        txt.addView(Ui.text(this, title, 16f, Ui.TEXT, false));
        TextView s = Ui.text(this, sub, 12.5f, Ui.MUTED, false);
        s.setPadding(0, Ui.dp(this, 2), 0, 0);
        txt.addView(s);
        r.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(p.getBoolean(key, def));
        sw.setOnCheckedChangeListener((b, v) -> p.edit().putBoolean(key, v).apply());
        r.addView(sw);
        return r;
    }

    private View divider() {
        return Ui.divider(this, 0);
    }

    private TextView sectionLabel(String s) {
        TextView t = Ui.text(this, s, 13.5f, 0xFF2F5FA8, true);
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 16), 0, Ui.dp(this, 8));
        return t;
    }

    @Override protected void onResume() { super.onResume(); h.post(tick); }

    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); save(); }
}
