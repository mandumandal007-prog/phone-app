package com.mandu.phone;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Handles ACTION_DIAL / tel: links so Phone can be the default phone app. */
public class DialerActivity extends Activity {

    private static final String[][] KEYS = {
            {"1", ""}, {"2", "ABC"}, {"3", "DEF"},
            {"4", "GHI"}, {"5", "JKL"}, {"6", "MNO"},
            {"7", "PQRS"}, {"8", "TUV"}, {"9", "WXYZ"},
            {"*", ""}, {"0", "+"}, {"#", ""}
    };

    private final StringBuilder typed = new StringBuilder();
    private TextView display;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        String pre = numberFrom(getIntent());
        if (pre != null && !pre.isEmpty()) typed.append(pre);
        build();
    }

    private String numberFrom(Intent i) {
        if (i == null || i.getData() == null) return null;
        String s = i.getData().getSchemeSpecificPart();
        return s == null ? null : s.replace(" ", "");
    }

    private void build() {
        LinearLayout col = Ui.v(this);
        col.setBackgroundColor(Ui.BG);
        col.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 18));
        setContentView(col);

        LinearLayout top = Ui.h(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View back = Ui.icon(this, "chevron", 26, Ui.TEXT);
        back.setRotation(90);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView title = Ui.text(this, "Keypad", 15f, Ui.MUTED, true);
        top.addView(title);
        col.addView(top);

        col.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(1, 0, 1f));

        display = Ui.text(this, typed.length() == 0 ? "" : typed.toString(), 34f, Ui.TEXT, false);
        display.setGravity(Gravity.CENTER);
        display.setSingleLine(true);
        display.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        col.addView(display);
        col.addView(Ui.spacer(this, 10));
        col.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout pad = Ui.v(this);
        for (int r = 0; r < 4; r++) {
            LinearLayout row = Ui.h(this);
            row.setGravity(Gravity.CENTER);
            for (int c = 0; c < 3; c++) {
                int idx = r * 3 + c;
                if (idx > 11) break;
                row.addView(key(KEYS[idx][0], KEYS[idx][1]));
            }
            pad.addView(row);
        }
        col.addView(pad);

        LinearLayout bottom = Ui.h(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 12);
        col.addView(bottom, blp);

        LinearLayout left = Ui.v(this);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView add = Ui.text(this, "Add contact", 13f, Ui.MUTED, false);
        add.setGravity(Gravity.CENTER);
        add.setOnClickListener(v -> addContact());
        left.addView(add);
        bottom.addView(left);

        android.widget.FrameLayout green = new android.widget.FrameLayout(this);
        View call = Ui.circleButton(this, "phone", 66, Ui.OK, 0xFFFFFFFF, 30);
        call.setOnClickListener(v -> place());
        green.addView(call);
        green.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 66)));
        bottom.addView(green);

        LinearLayout right = Ui.v(this);
        right.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View del = Ui.icon(this, "backspace", 26, Ui.MUTED);
        del.setOnClickListener(v -> {
            if (typed.length() > 0) typed.deleteCharAt(typed.length() - 1);
            display.setText(typed.toString());
        });
        LinearLayout delBox = Ui.h(this);
        delBox.setGravity(Gravity.CENTER);
        delBox.addView(del);
        right.addView(delBox);
        bottom.addView(right);
    }

    private View key(final String digit, String letters) {
        LinearLayout box = Ui.v(this);
        box.setGravity(Gravity.CENTER);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        TextView d = Ui.text(this, digit, 30f, Ui.TEXT, false);
        d.setGravity(Gravity.CENTER);
        box.addView(d);
        if (!letters.isEmpty()) {
            TextView l = Ui.text(this, letters, 10.5f, Ui.MUTED, true);
            l.setGravity(Gravity.CENTER);
            l.setLetterSpacing(0.18f);
            box.addView(l);
        }
        box.setOnClickListener(v -> {
            typed.append(digit);
            display.setText(typed.toString());
        });
        box.setOnLongClickListener(v -> {
            if ("0".equals(digit)) {
                typed.append('+');
                display.setText(typed.toString());
                return true;
            }
            return false;
        });
        return box;
    }

    private void place() {
        String n = typed.toString().trim();
        if (n.isEmpty()) { Toast.makeText(this, "Number daalo", Toast.LENGTH_SHORT).show(); return; }
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(n))));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n))));
            } catch (Throwable t2) {
                Toast.makeText(this, "Call shuru nahi ho payi", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void addContact() {
        String n = typed.toString().trim();
        if (n.isEmpty()) { Toast.makeText(this, "Pehle number daalo", Toast.LENGTH_SHORT).show(); return; }
        try {
            Intent i = new Intent(Intent.ACTION_INSERT);
            i.setType(android.provider.ContactsContract.Contacts.CONTENT_TYPE);
            i.putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, n);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "Contacts app nahi khula", Toast.LENGTH_SHORT).show();
        }
    }
}
