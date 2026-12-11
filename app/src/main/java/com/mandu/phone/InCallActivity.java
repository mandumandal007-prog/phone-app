package com.mandu.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** In-call screen: light surface, big avatar, round controls, dark More sheet. */
public class InCallActivity extends Activity {

    private static InCallActivity live = null;
    private static final Map<String, String> NAME_CACHE = new HashMap<String, String>();

    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private String sig = "";
    private TextView timerView = null;
    private boolean sheetOpen = false;
    private boolean askedName = false;
    private View pulseRing = null;
    private TextView loopLine = null;
    private android.animation.ObjectAnimator pulseAnim = null;

    public static void poke() {
        final InCallActivity a = live;
        if (a == null) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override public void run() {
                a.render();
            }
        });
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        String act = getIntent() == null ? null : getIntent().getStringExtra("act");
        if ("answer".equals(act)) {
            DialerInCallService.answerCall();
        } else if ("decline".equals(act)) {
            DialerInCallService.declineCall();
            finish();
            return;
        } else if ("end".equals(act)) {
            DialerInCallService.endCall();
            finish();
        } else if ("mute".equals(act)) {
            DialerInCallService.toggleMute();
        } else if ("speaker".equals(act)) {
            DialerInCallService.toggleSpeaker();
            return;
        }
        render();
        h.postDelayed(new Runnable() {
            @Override public void run() {
                render();
                h.postDelayed(this, 500);
            }
        }, 500);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        String act = i == null ? null : i.getStringExtra("act");
        if ("answer".equals(act)) {
            DialerInCallService.answerCall();
        } else if ("decline".equals(act)) {
            DialerInCallService.declineCall();
            finish();
        } else if ("end".equals(act)) {
            DialerInCallService.endCall();
            finish();
        } else if ("mute".equals(act)) {
            DialerInCallService.toggleMute();
        } else if ("speaker".equals(act)) {
            DialerInCallService.toggleSpeaker();
        }
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        live = this;
        render();
    }

    @Override protected void onPause() {
        super.onPause();
        if (live == this) {
            live = null;
        }
    }

    @Override protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (live == this) {
            live = null;
        }
        super.onDestroy();
    }

    // ---------------- state ----------------

    private Call call() { return DialerInCallService.current(); }

    private int state() {
        try {
            Call c = call();
            return c == null ? -1 : c.getDetails().getState();
        } catch (Throwable t) { return -1; }
    }

    private String number() {
        try {
            Call c = call();
            if (c == null) return "";
            Uri u = c.getDetails().getHandle();
            return u == null ? "" : u.getSchemeSpecificPart();
        } catch (Throwable t) { return ""; }
    }

    private String name(String num) {
        if (num == null || num.isEmpty()) return "Unknown";
        String cached = NAME_CACHE.get(num);
        if (cached != null) return cached;
        if (!askedName) {
            askedName = true;
            final String n = num;
            new Thread(new Runnable() {
                @Override public void run() {
                    String found = lookup(n);
                    NAME_CACHE.put(n, found == null ? n : found);
                    poke();
                }
            }).start();
        }
        return num;
    }

    private String lookup(String num) {
        Cursor c = null;
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(num));
            c = getContentResolver().query(uri, new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                return c.getString(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    private int otherCalls() {
        try {
            return Math.max(0, DialerInCallService.allCalls().size() - 1);
        } catch (Throwable t) { return 0; }
    }

    private boolean conference() {
        try {
            Call c = call();
            return c != null && c.getChildren() != null && !c.getChildren().isEmpty();
        } catch (Throwable t) { return false; }
    }

    private String heldName() {
        try {
            List<Call> all = DialerInCallService.allCalls();
            for (Call c : all) {
                if (c.getDetails().getState() == Call.STATE_HOLDING) {
                    Uri u = c.getDetails().getHandle();
                    String n = u == null ? "" : u.getSchemeSpecificPart();
                    return name(n);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private String duration() {
        try {
            Call c = call();
            if (c == null) return "";
            long start = c.getDetails().getConnectTimeMillis();
            if (start <= 0) return "";
            long s = Math.max(0, (System.currentTimeMillis() - start) / 1000);
            return String.format("%02d:%02d", s / 60, s % 60);
        } catch (Throwable t) { return ""; }
    }

    // ---------------- render ----------------

    private void render() {
        int st = state();
        if (st == -1 || st == Call.STATE_DISCONNECTED || st == Call.STATE_DISCONNECTING) {
            finish();
            return;
        }
        boolean ringing = st == Call.STATE_RINGING || st == Call.STATE_SIMULATED_RINGING;
        boolean holding = st == Call.STATE_HOLDING;
        String num = number();
        String newSig = st + "|" + num + "|" + DialerInCallService.isMuted() + "|"
                + DialerInCallService.liveCallCount() + "|" + DialerInCallService.ringingNow() + "|"
                + DialerInCallService.isSpeaker() + "|" + otherCalls() + "|" + sheetOpen
                + "|" + conference() + "|" + name(num);
        if (newSig.equals(sig) && timerView != null) {
            timerView.setText(holding ? "On hold" : duration());
            syncLoop();
            return;
        }
        sig = newSig;
        build(ringing, holding, num);
        syncLoop();
    }

    private void build(boolean ringing, boolean holding, String num) {
        if (pulseAnim != null) {
            pulseAnim.cancel();
            pulseAnim = null;
        }
        root.removeAllViews();
        String who = name(num);

        LinearLayout col = Ui.v(this);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 24));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        col.setLayoutParams(clp);

        // second call ringing while this call is up
        if (DialerInCallService.ringingNow() && DialerInCallService.liveCallCount() > 1) {
            LinearLayout card = Ui.v(this);
            card.setBackground(Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1, 18));
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp2.bottomMargin = Ui.dp(this, 10);
            card.setLayoutParams(clp2);
            TextView t1 = Ui.text(this, "Call aa rahi hai", 13f, Ui.MUTED, true);
            card.addView(t1);
            TextView t2 = Ui.text(this, secondNumber(), 19f, Ui.TEXT, false);
            t2.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 2));
            card.addView(t2);
            TextView t3 = Ui.text(this, "Answer karne par ye call hold par chali jayegi", 12.5f, Ui.MUTED, false);
            card.addView(t3);
            LinearLayout btns = Ui.h(this);
            btns.setPadding(0, Ui.dp(this, 10), 0, 0);
            FrameLayout ans = Ui.circleButton(this, "phone", 54, Ui.OK, 0xFFFFFFFF, 24);
            ans.setOnClickListener(v -> DialerInCallService.answerRinging());
            FrameLayout dec = Ui.circleButton(this, "end", 54, Ui.END_RED, 0xFFFFFFFF, 24);
            dec.setOnClickListener(v -> DialerInCallService.rejectRinging());
            btns.addView(ans);
            btns.addView(Ui.space(this, 14));
            btns.addView(dec);
            card.addView(btns);
            col.addView(card, 0);
        }

        // top bar
        LinearLayout top = Ui.h(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View down = Ui.icon(this, "chevron", 26, Ui.TEXT);
        down.setOnClickListener(v -> moveTaskToBack(true));
        top.addView(down);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(Ui.spacer(this, 1), slp);
        TextView sim = Ui.caps(this, conference() ? "CONFERENCE" : "SIM 1");
        sim.setTextColor(Ui.MUTED);
        top.addView(sim);

        if (CallLoopService.isRunning()) {
            TextView stopLoop = Ui.text(this, "Loop band karo", 12f, 0xFFFF8A8A, false);
            stopLoop.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            stopLoop.setBackground(Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1, 20));
            stopLoop.setOnClickListener(v -> {
                try {
                    Intent si = new Intent(this, CallLoopService.class);
                    si.setAction(CallLoopService.ACTION_STOP);
                    startService(si);
                } catch (Throwable ignored) {
                }
                finish();
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = Ui.dp(this, 10);
            top.addView(stopLoop, plp);
        }
        col.addView(top);

        // held strip (this call on hold)
        if (holding) {
            LinearLayout strip = Ui.h(this);
            strip.setGravity(Gravity.CENTER_VERTICAL);
            strip.setBackground(Ui.round(this, 0xFF3C3C3C, 14));
            strip.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            TextView t = Ui.text(this, "On hold - tap to resume", 13f, 0xFFFFFFFF, false);
            strip.addView(t);
            strip.setOnClickListener(v -> DialerInCallService.setHold(false));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 6);
            col.addView(strip, lp);
        }

        // middle block
        LinearLayout mid = Ui.v(this);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        col.addView(mid, mlp);

        mid.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(1, 0, 1f));

        if (conference()) {
            TextView conf = Ui.text(this, "Conference call", 13f, Ui.MUTED, true);
            mid.addView(conf);
            mid.addView(Ui.spacer(this, 8));
        }
        FrameLayout hero = new FrameLayout(this);
        pulseRing = new View(this);
        GradientDrawable ringBg = new GradientDrawable();
        ringBg.setShape(GradientDrawable.OVAL);
        ringBg.setColor(0x00000000);
        ringBg.setStroke(Ui.dp(this, 1.6f), Ui.INK);
        pulseRing.setBackground(ringBg);
        pulseRing.setAlpha(0f);
        int ps = Ui.dp(this, 128);
        hero.addView(pulseRing, new FrameLayout.LayoutParams(ps, ps, Gravity.CENTER));
        hero.addView(Ui.avatar(this, who, 104),
                new FrameLayout.LayoutParams(Ui.dp(this, 104), Ui.dp(this, 104), Gravity.CENTER));
        mid.addView(hero);
        mid.addView(Ui.spacer(this, 20));
        TextView nameT = Ui.text(this, who, 30f, Ui.TEXT, false);
        nameT.setGravity(Gravity.CENTER);
        nameT.setMaxLines(2);
        mid.addView(nameT);
        mid.addView(Ui.spacer(this, 6));
        String sub = ringing ? "Incoming call" : ("Mobile" + (num.isEmpty() || num.equals(who) ? "" : " • " + num));
        TextView subT = Ui.text(this, sub, 14.5f, Ui.MUTED, false);
        subT.setGravity(Gravity.CENTER);
        mid.addView(subT);
        mid.addView(Ui.spacer(this, 10));
        timerView = Ui.text(this, holding ? "On hold" : (ringing ? "" : duration()), 15f, Ui.MUTED, false);
        timerView.setGravity(Gravity.CENTER);
        mid.addView(timerView);
        loopLine = Ui.text(this, "", 12.5f, Ui.MUTED, false);
        loopLine.setGravity(Gravity.CENTER);
        loopLine.setPadding(0, Ui.dp(this, 6), 0, 0);
        mid.addView(loopLine);
        if (conference()) {
            TextView manage = Ui.text(this, "Manage", 14f, 0xFF2F5FA8, true);
            manage.setPadding(0, Ui.dp(this, 14), 0, 0);
            manage.setOnClickListener(v -> showParticipants());
            mid.addView(manage);
        }
        mid.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(1, 0, 1f));

        // held other call bar
        String held = heldName();
        if (held != null && !holding) {
            LinearLayout bar = Ui.h(this);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setBackground(Ui.roundStroke(this, Ui.SURFACE, Ui.STROKE, 1, 16));
            bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            bar.addView(Ui.avatar(this, held, 32));
            LinearLayout txt = Ui.v(this);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = Ui.dp(this, 12);
            txt.setLayoutParams(tlp);
            txt.addView(Ui.text(this, held, 15f, Ui.TEXT, false));
            txt.addView(Ui.text(this, "On hold", 12f, Ui.MUTED, false));
            bar.addView(txt);
            TextView swap = Ui.text(this, "Swap", 13.5f, 0xFF2F5FA8, true);
            bar.addView(swap);
            bar.setOnClickListener(v -> DialerInCallService.swapCalls());
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.bottomMargin = Ui.dp(this, 14);
            col.addView(bar, blp);
        }

        // controls
        if (ringing) {
            LinearLayout ansRow = Ui.h(this);
            ansRow.setGravity(Gravity.CENTER);
            FrameLayout decline = Ui.circleButton(this, "end", 72, Ui.END_RED, 0xFFFFFFFF, 30);
            decline.setOnClickListener(v -> {
                DialerInCallService.declineCall();
                finish();
            });
            FrameLayout answer = Ui.circleButton(this, "phone", 72, Ui.OK, 0xFFFFFFFF, 30);
            answer.setOnClickListener(v -> DialerInCallService.answerCall());
            ansRow.addView(decline);
            ansRow.addView(Ui.space(this, 64));
            ansRow.addView(answer);
            col.addView(ansRow);
            col.addView(Ui.spacer(this, 18));
            LinearLayout labs = Ui.h(this);
            labs.setGravity(Gravity.CENTER);
            TextView dl = Ui.text(this, "Decline", 12f, Ui.MUTED, false);
            dl.setGravity(Gravity.CENTER);
            labs.addView(dl, new LinearLayout.LayoutParams(Ui.dp(this, 72), ViewGroup.LayoutParams.WRAP_CONTENT));
            labs.addView(Ui.space(this, 64));
            TextView al = Ui.text(this, "Answer", 12f, Ui.MUTED, false);
            al.setGravity(Gravity.CENTER);
            labs.addView(al, new LinearLayout.LayoutParams(Ui.dp(this, 72), ViewGroup.LayoutParams.WRAP_CONTENT));
            col.addView(labs);
        } else {
            LinearLayout row1 = Ui.h(this);
            row1.setGravity(Gravity.CENTER);
            row1.addView(ctl("mic", "Mute", "mic", DialerInCallService.isMuted(),
                    v -> DialerInCallService.toggleMute()));
            row1.addView(ctl("speaker", "Speaker", "speaker", DialerInCallService.isSpeaker(),
                    v -> DialerInCallService.toggleSpeaker()));
            row1.addView(ctl("keypad", "Keypad", "grid", false, v -> openKeypad()));
            row1.addView(ctl("hold", "Hold", "hold", DialerInCallService.isHeld(),
                    v -> DialerInCallService.setHold(!DialerInCallService.isHeld())));
            col.addView(row1);

            LinearLayout row2 = Ui.h(this);
            row2.setGravity(Gravity.CENTER);
            row2.addView(ctl("rec", "Recording", "record", false, v -> recordingNote()));
            row2.addView(ctl("vid", "Video", "video", false, v -> videoNote()));
            row2.addView(ctl("add", "Add call", "addcall", false, v -> addCall()));
            row2.addView(ctl("more", "More", "dots", false, v -> callInfo()));
            col.addView(row2);
            col.addView(Ui.spacer(this, 16));
            FrameLayout end = Ui.circleButton(this, "end", 64, Ui.END_RED, 0xFFFFFFFF, 28);
            end.setOnClickListener(v -> {
                DialerInCallService.endCall();
                finish();
            });
            LinearLayout endRow = Ui.h(this);
            endRow.setGravity(Gravity.CENTER);
            endRow.addView(end);
            col.addView(endRow);
        }

        root.addView(col);

        if (sheetOpen && !ringing) {
            root.addView(sheet());
        }
    }

    private View ctl(String tag, String label, String icon, boolean active, View.OnClickListener click) {
        LinearLayout box = Ui.v(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        box.setLayoutParams(lp);
        int fill = "more".equals(tag) ? Ui.DARK : (active ? Ui.SOFT : Ui.SURFACE);
        int ink = "more".equals(tag) ? 0xFFFFFFFF : (active ? Ui.INK : Ui.TEXT);
        FrameLayout btn = Ui.circleButton(this, icon, 62, fill, ink, 26);
        btn.setOnClickListener(click);
        box.addView(btn);
        TextView t = Ui.text(this, label, 11.5f, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 6), 0, 0);
        box.addView(t);
        return box;
    }

    private View sheet() {
        LinearLayout card = Ui.v(this);
        card.setBackground(Ui.round(this, Ui.DARK, 26));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 14));

        if (otherCalls() > 0 && !conference()) {
            card.addView(sheetRow("merge", "Merge calls", v -> {
                if (!DialerInCallService.mergeCalls()) {
                    Toast.makeText(this, "Merge nahi ho paya", Toast.LENGTH_SHORT).show();
                }
                sheetOpen = false;
                render();
            }));
            card.addView(sheetRow("addcall", "Add call", v -> openKeypad()));
            card.addView(sheetRow("swap", "Swap", v -> DialerInCallService.swapCalls()));
        } else if (conference()) {
            card.addView(sheetRow("addcall", "Add call", v -> openKeypad()));
            card.addView(sheetRow("group", "Manage", v -> showParticipants()));
            card.addView(sheetRow("hold", "Hold", v -> DialerInCallService.setHold(true)));
        } else {
            card.addView(sheetRow("addcall", "Add call", v -> openKeypad()));
            card.addView(sheetRow("record", "Record", v -> recordingNote()));
            card.addView(sheetRow("video", "Video call", v -> videoNote()));
            card.addView(sheetRow("hold", "Hold", v -> DialerInCallService.setHold(true)));
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        lp.leftMargin = Ui.dp(this, 12);
        lp.rightMargin = Ui.dp(this, 12);
        lp.bottomMargin = Ui.dp(this, 150);
        card.setLayoutParams(lp);
        return card;
    }

    private View sheetRow(String icon, String label, View.OnClickListener click) {
        LinearLayout r = Ui.h(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(this, 8), Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 13));
        r.addView(Ui.icon(this, icon, 24, 0xFFFFFFFF));
        TextView t = Ui.text(this, label, 16f, 0xFFFFFFFF, false);
        t.setPadding(Ui.dp(this, 18), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(click);
        return r;
    }

    private void syncLoop() {
        boolean running = false;
        String line = null;
        try {
            running = CallLoopService.isRunning();
            line = CallLoopService.cardStatus();
        } catch (Throwable ignored) {
        }
        if (loopLine != null) {
            loopLine.setText(running ? (line == null || line.isEmpty() ? "Loop chalu hai" : line) : "");
        }
        if (pulseRing == null) {
            return;
        }
        if (running && pulseAnim == null) {
            pulseRing.setAlpha(0.45f);
            pulseAnim = android.animation.ObjectAnimator.ofPropertyValuesHolder(pulseRing,
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.35f),
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.35f),
                    android.animation.PropertyValuesHolder.ofFloat(View.ALPHA, 0.45f, 0f));
            pulseAnim.setDuration(1800);
            pulseAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            pulseAnim.start();
        } else if (!running && pulseAnim != null) {
            pulseAnim.cancel();
            pulseAnim = null;
            pulseRing.setAlpha(0f);
            pulseRing.setScaleX(1f);
            pulseRing.setScaleY(1f);
        }
    }

    private String secondNumber() {
        try {
            Call c = DialerInCallService.ringingCall();
            if (c != null && c.getDetails().getHandle() != null) {
                String n = c.getDetails().getHandle().getSchemeSpecificPart();
                if (n != null && !n.isEmpty()) {
                    return name(n);
                }
            }
        } catch (Throwable ignored) {
        }
        return "Unknown";
    }

    private void openKeypad() {
        sheetOpen = false;
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        for (String[] rowKeys : keys) {
            LinearLayout row = Ui.h(this);
            for (final String k : rowKeys) {
                TextView b = Ui.text(this, k, 22f, Ui.TEXT, true);
                b.setGravity(Gravity.CENTER);
                b.setBackground(Ui.round(this, Ui.SURFACE_ALT, 14));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1f);
                lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
                row.addView(b, lp);
                b.setOnClickListener(v -> DialerInCallService.playDtmf(k.charAt(0)));
            }
            box.addView(row);
        }
        holder[0] = new AlertDialog.Builder(this)
                .setTitle("Keypad")
                .setView(box)
                .setNegativeButton("Band karo", null)
                .create();
        holder[0].setOnDismissListener(d -> DialerInCallService.stopDtmf());
        holder[0].show();
        render();
    }

    private void videoNote() {
        sheetOpen = false;
        render();
        new AlertDialog.Builder(this)
                .setTitle("Video call")
                .setMessage("VoLTE voice call me video add nahi ho sakta, aur koi dialer ye nahi kar sakta. Video ke liye alag app chahiye, isliye ye control band hai.")
                .setPositiveButton("Theek hai", null)
                .show();
    }

    private void addCall() {
        new AlertDialog.Builder(this)
                .setTitle("Add call")
                .setMessage("Keypad khulta hai - wahan se doosra number dial karo, pehli call apne aap hold par chali jayegi.")
                .setPositiveButton("Keypad kholo", (d, w) -> {
                    try {
                        startActivity(new Intent(this, DialerActivity.class));
                    } catch (Throwable ignored) {
                    }
                })
                .setNegativeButton("Rehne do", null)
                .show();
    }

    private void callInfo() {
        new AlertDialog.Builder(this)
                .setTitle("Call info")
                .setMessage("Sab controls screen par hi hain. Conference ke liye doosri call jodo, phir Manage dikhega.")
                .setPositiveButton("Theek hai", null)
                .show();
    }

    private void recordingNote() {
        sheetOpen = false;
        render();
        new AlertDialog.Builder(this)
                .setTitle("Call recording")
                .setMessage("Android 10 se third-party app call ki awaaz record nahi kar sakti - system dialer ke paas ye permission hai. Ye button jhooth nahi bolta, isliye recording yahan band hai.")
                .setPositiveButton("Theek hai", null)
                .show();
    }

    private void showParticipants() {
        StringBuilder sb = new StringBuilder();
        try {
            Call c = call();
            sb.append(name(number())).append(" (aap)\n");
            if (c != null && c.getChildren() != null) {
                for (Call ch : c.getChildren()) {
                    Uri u = ch.getDetails().getHandle();
                    sb.append(name(u == null ? "" : u.getSchemeSpecificPart())).append('\n');
                }
            }
        } catch (Throwable ignored) {
        }
        new AlertDialog.Builder(this)
                .setTitle("Conference")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Theek hai", null)
                .show();
    }
}
