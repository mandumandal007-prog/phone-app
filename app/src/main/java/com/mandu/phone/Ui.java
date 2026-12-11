package com.mandu.phone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Design tokens + small view helpers for the clean light "Phone" look. */
public final class Ui {

    public static int BG = 0xFFF1EFF7;
    public static int SURFACE = 0xFFFFFFFF;
    public static int SURFACE_ALT = 0xFFE9E7F1;
    public static int TEXT = 0xFF1B1B1F;
    public static int MUTED = 0xFF5B6172;
    public static int STROKE = 0xFFE3E1EC;
    public static int SOFT = 0xFFD6E3FA;
    public static int INK = 0xFF1B3B6F;
    public static int DANGER = 0xFFC5221F;
    public static int END_RED = 0xFFD32F2F;
    public static int DARK = 0xFF0B1B2B;
    public static int OK = 0xFF1E8E3E;
    public static int STRIP = 0xFF3C3C3C;

    private Ui() {}

    public static final int MODE_SYSTEM = 0;
    public static final int MODE_DARK = 1;
    public static final int MODE_LIGHT = 2;

    /** Reads the saved theme and switches the palette before any view is built. */
    public static void applyTheme(Context c) {
        int mode = c.getSharedPreferences("loop", Context.MODE_PRIVATE).getInt("theme", MODE_SYSTEM);
        boolean dark = mode == MODE_DARK;
        if (mode == MODE_SYSTEM) {
            int night = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            dark = night == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        }
        if (dark) {
            BG = 0xFF0E1116;
            SURFACE = 0xFF181C23;
            SURFACE_ALT = 0xFF232833;
            TEXT = 0xFFECEEF2;
            MUTED = 0xFF9AA3B2;
            STROKE = 0xFF2C333F;
            SOFT = 0xFF1E3355;
            INK = 0xFFA8C8FF;
            DANGER = 0xFFFF6B6B;
            DARK = 0xFF24304A;
            OK = 0xFF3DD68C;
            STRIP = 0xFF2A2F38;
        } else {
            BG = 0xFFF1EFF7;
            SURFACE = 0xFFFFFFFF;
            SURFACE_ALT = 0xFFE9E7F1;
            TEXT = 0xFF1B1B1F;
            MUTED = 0xFF5B6172;
            STROKE = 0xFFE3E1EC;
            SOFT = 0xFFD6E3FA;
            INK = 0xFF1B3B6F;
            DANGER = 0xFFC5221F;
            DARK = 0xFF0B1B2B;
            OK = 0xFF1E8E3E;
            STRIP = 0xFF3C3C3C;
        }
    }

    public static int themeMode(Context c) {
        return c.getSharedPreferences("loop", Context.MODE_PRIVATE).getInt("theme", MODE_SYSTEM);
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable round(Context c, int fill, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(Context c, int fill, int strokeColor, float strokeDp, float radiusDp) {
        GradientDrawable d = round(c, fill, radiusDp);
        d.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return d;
    }

    public static GradientDrawable oval(Context c, int fill) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fill);
        return d;
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView title(Context c, String s) {
        TextView t = text(c, s, 34f, TEXT, false);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        return t;
    }

    public static TextView caps(Context c, String s) {
        return text(c, s.toUpperCase(), 11.5f, MUTED, true);
    }

    public static LinearLayout v(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout h(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static View spacer(Context c, int hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, hDp)));
        return v;
    }

    public static View space(Context c, int wDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), 1));
        return v;
    }

    public static View divider(Context c, int leftDp) {
        View v = new View(c);
        v.setBackgroundColor(STROKE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, .7f)));
        p.leftMargin = dp(c, leftDp);
        v.setLayoutParams(p);
        return v;
    }

    /** Flat pastel circle with a dark initial, exactly like the reference. */
    public static final int[] AV_FILL = {0xFF7ED99B, 0xFFF5B21A, 0xFF8AB4F8, 0xFFF7A8C4, 0xFFC4B5FD, 0xFF7FD1C1, 0xFFFFC58A};
    public static final int[] AV_INK = {0xFF14532D, 0xFF4A2C00, 0xFF0B2B57, 0xFF5C1330, 0xFF2E1A5C, 0xFF0A3F38, 0xFF4A2400};

    public static int avIndex(String seed) {
        if (seed == null || seed.isEmpty()) return 0;
        int h = 7;
        for (int i = 0; i < seed.length(); i++) h = h * 31 + seed.charAt(i);
        return Math.abs(h) % AV_FILL.length;
    }

    public static String initial(String name) {
        if (name == null) return "#";
        String t = name.trim();
        if (t.isEmpty()) return "#";
        char ch = t.charAt(0);
        if (ch >= 'a' && ch <= 'z') ch = (char) (ch - 32);
        return String.valueOf(ch);
    }

    public static FrameLayout avatar(Context c, String name, int sizeDp) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(oval(c, AV_FILL[avIndex(name == null ? "" : name)]));
        int s = dp(c, sizeDp);
        f.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        TextView t = text(c, initial(name), sizeDp * .42f, AV_INK[avIndex(name == null ? "" : name)], true);
        t.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        f.addView(t, lp);
        return f;
    }

    /** Rounded-square button used by the recents rows (bordered, icon only). */
    public static FrameLayout squareButton(Context c, String icon, int sizeDp, int iconColor) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(round(c, Color.TRANSPARENT, 14f));
        int s = dp(c, sizeDp);
        f.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        f.addView(icon(c, icon, 24, iconColor), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return f;
    }

    public static FrameLayout circleButton(Context c, String icon, int sizeDp, int fill, int iconColor, float iconDp) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(oval(c, fill));
        int s = dp(c, sizeDp);
        f.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        f.addView(icon(c, icon, iconDp, iconColor), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return f;
    }

    public static View icon(Context c, String kind, float sizeDp, int color) {
        IconView v = new IconView(c, kind, color);
        v.wantPx = dp(c, sizeDp);
        return v;
    }

    /** Minimal SVG path parser for the 24x24 icon paths below (M/L/H/V/C/S/Q/T/Z, absolute + relative). */
    public static Path svg(String d) {
        Path p = new Path();
        if (d == null) return p;
        int i = 0, n = d.length();
        char cmd = 0;
        float cx = 0, cy = 0, sx = 0, sy = 0, lx = 0, ly = 0;
        float[] a = new float[8];
        while (i < n) {
            char ch = d.charAt(i);
            if (Character.isLetter(ch)) { cmd = ch; i++; }
            else if (cmd == 0) { i++; continue; }
            int need;
            switch (Character.toUpperCase(cmd)) {
                case 'M': case 'L': case 'T': need = 2; break;
                case 'H': case 'V': need = 1; break;
                case 'C': need = 6; break;
                case 'S': case 'Q': need = 4; break;
                case 'Z': need = 0; break;
                default: need = 0;
            }
            if (need == 0) {
                if (Character.toUpperCase(cmd) == 'Z') { p.close(); cx = sx; cy = sy; }
                cmd = 0;
                continue;
            }
            int got = 0;
            while (got < need && i < n) {
                while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
                int st = i;
                if (i < n && (d.charAt(i) == '-' || d.charAt(i) == '+')) i++;
                while (i < n && (Character.isDigit(d.charAt(i)) || d.charAt(i) == '.')) i++;
                if (i == st) break;
                try { a[got] = Float.parseFloat(d.substring(st, i)); } catch (Exception e) { a[got] = 0; }
                got++;
            }
            if (got < need) break;
            boolean rel = Character.isLowerCase(cmd);
            switch (Character.toUpperCase(cmd)) {
                case 'M':
                    cx = rel ? cx + a[0] : a[0];
                    cy = rel ? cy + a[1] : a[1];
                    p.moveTo(cx, cy); sx = cx; sy = cy; lx = cx; ly = cy;
                    cmd = rel ? 'l' : 'L';
                    break;
                case 'L':
                    cx = rel ? cx + a[0] : a[0];
                    cy = rel ? cy + a[1] : a[1];
                    p.lineTo(cx, cy); lx = cx; ly = cy;
                    break;
                case 'H':
                    cx = rel ? cx + a[0] : a[0];
                    p.lineTo(cx, cy); lx = cx; ly = cy;
                    break;
                case 'V':
                    cy = rel ? cy + a[0] : a[0];
                    p.lineTo(cx, cy); lx = cx; ly = cy;
                    break;
                case 'C': {
                    float x1 = rel ? cx + a[0] : a[0], y1 = rel ? cy + a[1] : a[1];
                    float x2 = rel ? cx + a[2] : a[2], y2 = rel ? cy + a[3] : a[3];
                    float x3 = rel ? cx + a[4] : a[4], y3 = rel ? cy + a[5] : a[5];
                    p.cubicTo(x1, y1, x2, y2, x3, y3);
                    lx = x2; ly = y2; cx = x3; cy = y3;
                    break;
                }
                case 'S': {
                    float x1 = 2 * cx - lx, y1 = 2 * cy - ly;
                    float x2 = rel ? cx + a[0] : a[0], y2 = rel ? cy + a[1] : a[1];
                    float x3 = rel ? cx + a[2] : a[2], y3 = rel ? cy + a[3] : a[3];
                    p.cubicTo(x1, y1, x2, y2, x3, y3);
                    lx = x2; ly = y2; cx = x3; cy = y3;
                    break;
                }
                case 'Q': {
                    float x1 = rel ? cx + a[0] : a[0], y1 = rel ? cy + a[1] : a[1];
                    float x2 = rel ? cx + a[2] : a[2], y2 = rel ? cy + a[3] : a[3];
                    p.quadTo(x1, y1, x2, y2);
                    lx = x1; ly = y1; cx = x2; cy = y2;
                    break;
                }
                case 'T': {
                    float x1 = 2 * cx - lx, y1 = 2 * cy - ly;
                    float x2 = rel ? cx + a[0] : a[0], y2 = rel ? cy + a[1] : a[1];
                    p.quadTo(x1, y1, x2, y2);
                    lx = x1; ly = y1; cx = x2; cy = y2;
                    break;
                }
                default: break;
            }
        }
        return p;
    }

    public static final String P_PHONE = "M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z";
    public static final String P_CALL_END = "M12 9c-1.6 0-3.15.25-4.6.72v3.1c0 .39-.23.74-.56.9-.98.49-1.87 1.12-2.66 1.85-.18.18-.43.28-.7.28-.28 0-.53-.11-.71-.29L.29 13.08c-.18-.17-.29-.42-.29-.7 0-.28.11-.53.29-.71C3.34 8.78 7.46 7 12 7s8.66 1.78 11.71 4.67c.18.18.29.43.29.71 0 .28-.11.53-.29.7l-2.48 2.48c-.18.18-.43.29-.71.29-.27 0-.52-.11-.7-.28-.79-.74-1.69-1.36-2.67-1.85-.33-.16-.56-.5-.56-.9v-3.1C15.15 9.25 13.6 9 12 9z";
    public static final String P_MIC = "M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zM17 11c0 2.76-2.24 5-5 5s-5-2.24-5-5H5c0 3.53 2.61 6.43 6 6.92V21h2v-3.08c3.39-.49 6-3.39 6-6.92h-2z";
    public static final String P_SEARCH = "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z";
    public static final String P_SPEAKER = "M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z";
    public static final String P_PERSON = "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z";
    public static final String P_GEAR = "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32c-.12-.22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54c-.04-.24-.24-.41-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58c-.18.14-.23.41-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z";
    public static final String P_CALL_MADE = "M9 5v2h6.59L4 18.59 5.41 20 17 8.41V15h2V5z";
    public static final String P_CALL_RECEIVED = "M20 5.41 18.59 4 7 15.59V9H5v10h10v-2H8.41z";
    public static final String P_CALL_MISSED = "M19.59 7 12 14.59 6.41 9H11V7H3v8h2v-4.59l7 7 9-9z";
    public static final String P_CHEVRON = "M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z";
    public static final String P_BACKSPACE = "M22 3H7c-.69 0-1.23.35-1.59.88L0 12l5.41 8.11c.36.53.9.89 1.59.89h15c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-3 12.59L17.59 17 14 13.41 10.41 17 9 15.59 12.59 12 9 8.41 10.41 7 14 10.59 17.59 7 19 8.41 15.41 12 19 15.59z";
    public static final String P_MERGE = "M17 20.41 18.41 19 15 15.59 13.59 17 17 20.41zM7.5 8H11v5.59L5.59 19 7 20.41l6-6V8h3.5L12 3.5 7.5 8z";
    public static final String P_SWAP = "M12 5.83 15.17 9l1.41-1.41L12 3 7.41 7.59 8.83 9 12 5.83zm0 12.34L8.83 15l-1.41 1.41L12 21l4.59-4.59L15.17 15 12 18.17z";
    public static final String P_HELP = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 17h-2v-2h2v2zm2.07-7.75-.9.92C13.45 12.9 13 13.5 13 15h-2v-.5c0-1.1.45-2.1 1.17-2.83l1.24-1.26c.37-.36.59-.86.59-1.41 0-1.1-.9-2-2-2s-2 .9-2 2H8c0-2.21 1.79-4 4-4s4 1.79 4 4c0 .88-.36 1.68-.93 2.25z";
    public static final String P_HISTORY = "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z";
    public static final String P_CLEAR_HISTORY = "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9z";
    public static final String P_ADD_CALL = "M20 15.5c-1.25 0-2.45-.2-3.57-.57-.35-.11-.74-.03-1.02.24l-2.2 2.2c-2.83-1.44-5.15-3.75-6.59-6.58l2.2-2.21c.28-.27.36-.66.25-1.01C8.7 6.45 8.5 5.25 8.5 4c0-.55-.45-1-1-1H4c-.55 0-1 .45-1 1 0 9.39 7.61 17 17 17 .55 0 1-.45 1-1v-3.5c0-.55-.45-1-1-1zM19 12h2v-3h3V7h-3V4h-2v3h-3v2h3z";
    public static final String P_GROUP = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
    public static final String P_STAR = "M12 17.27 18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z";
    public static final String P_STARLINE = "M22 9.24l-7.19-.62L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21 12 17.27 18.18 21l-1.63-7.03L22 9.24zM12 15.4l-3.76 2.27 1-4.28-3.32-2.88 4.38-.38L12 6.1l1.71 4.04 4.38.38-3.32 2.88 1 4.28L12 15.4z";
    public static final String P_PENCIL = "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z";
    public static final String P_VIDEO = "M17 10.5V7c0-.55-.45-1-1-1H4c-.55 0-1 .45-1 1v10c0 .55.45 1 1 1h12c.55 0 1-.45 1-1v-3.5l4 4v-11l-4 4z";
    public static final String P_MAIL = "M20 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4-8 5-8-5V6l8 5 8-5v2z";
    public static final String P_COPY = "M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z";
    public static final String P_SHIELD = "M12 1 3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4zm0 10.99h7c-.53 4.12-3.28 7.79-7 8.94V12H5V6.3l7-3.11v8.8z";
    public static final String P_SHARE = "M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92s2.92-1.31 2.92-2.92-1.31-2.92-2.92-2.92z";
    public static final String P_TRASH = "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z";

    public static final class IconView extends View {
        private final String kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        int wantPx = 0;

        IconView(Context c, String kind, int color) {
            super(c);
            this.kind = kind;
            paint.setColor(color);
        }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int w = resolveSize(wantPx, wSpec);
            int h = resolveSize(wantPx, hSpec);
            setMeasuredDimension(w, h);
        }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float s = Math.min(w, h);
            float pad = s * 0.16f;
            float box = s - pad * 2;
            float k = box / 24f;
            cv.save();
            cv.translate((w - box) / 2f, (h - box) / 2f);
            cv.scale(k, k);
            String d = null;
            switch (kind) {
                case "phone": d = P_PHONE; break;
                case "end": d = P_CALL_END; break;
                case "mic": d = P_MIC; break;
                case "search": d = P_SEARCH; break;
                case "speaker": d = P_SPEAKER; break;
                case "person": d = P_PERSON; break;
                case "contacts": d = P_GROUP; break;
                case "gear": d = P_GEAR; break;
                case "out": d = P_CALL_MADE; break;
                case "in": d = P_CALL_RECEIVED; break;
                case "missed": d = P_CALL_MISSED; break;
                case "chevron": d = P_CHEVRON; break;
                case "backspace": d = P_BACKSPACE; break;
                case "merge": d = P_MERGE; break;
                case "swap": d = P_SWAP; break;
                case "help": d = P_HELP; break;
                case "history": d = P_HISTORY; break;
                case "clearhistory": d = P_CLEAR_HISTORY; break;
                case "addcall": d = P_ADD_CALL; break;
                case "group": d = P_GROUP; break;
                case "star": d = P_STAR; break;
                case "starline": d = P_STARLINE; break;
                case "pencil": d = P_PENCIL; break;
                case "video": d = P_VIDEO; break;
                case "mail": d = P_MAIL; break;
                case "copy": d = P_COPY; break;
                case "shield": d = P_SHIELD; break;
                case "share": d = P_SHARE; break;
                case "trash": d = P_TRASH; break;
                default: d = null;
            }
            if (d != null) {
                path.reset();
                Path src = svg(d);
                cv.drawPath(src, paint);
            } else if ("menu".equals(kind)) {
                paint.setStrokeWidth(2.2f);
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(3, 6.5f, 21, 6.5f, paint);
                cv.drawLine(3, 12, 21, 12, paint);
                cv.drawLine(3, 17.5f, 21, 17.5f, paint);
            } else if ("grid".equals(kind)) {
                for (int r = 0; r < 3; r++)
                    for (int col = 0; col < 3; col++)
                        cv.drawCircle(6 + col * 6, 6 + r * 6, 1.9f, paint);
            } else if ("dots".equals(kind)) {
                cv.drawCircle(12, 5.5f, 2.1f, paint);
                cv.drawCircle(12, 12, 2.1f, paint);
                cv.drawCircle(12, 18.5f, 2.1f, paint);
            } else if ("x".equals(kind)) {
                paint.setStrokeWidth(2.2f);
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(5, 5, 19, 19, paint);
                cv.drawLine(19, 5, 5, 19, paint);
            } else if ("record".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.8f);
                cv.drawCircle(12, 12, 9.5f, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(12, 12, 5f, paint);
            } else if ("pause".equals(kind)) {
                RectF a = new RectF(7.5f, 5, 10.5f, 19);
                RectF b = new RectF(13.5f, 5, 16.5f, 19);
                cv.drawRoundRect(a, 1.4f, 1.4f, paint);
                cv.drawRoundRect(b, 1.4f, 1.4f, paint);
            } else if ("hold".equals(kind)) {
                paint.setStrokeWidth(2.0f);
                paint.setStyle(Paint.Style.STROKE);
                RectF a = new RectF(8, 5, 11, 19);
                RectF b = new RectF(13, 5, 16, 19);
                cv.drawRoundRect(a, 1.4f, 1.4f, paint);
                cv.drawRoundRect(b, 1.4f, 1.4f, paint);
            } else if ("plus".equals(kind)) {
                paint.setStrokeWidth(2.2f);
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(12, 5, 12, 19, paint);
                cv.drawLine(5, 12, 19, 12, paint);
            } else if ("block".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                cv.drawCircle(12, 12, 9f, paint);
                cv.drawLine(5.8f, 5.8f, 18.2f, 18.2f, paint);
            } else if ("chat".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                cv.drawRoundRect(new RectF(3.5f, 5f, 20.5f, 16.5f), 2.5f, 2.5f, paint);
                cv.drawLine(8f, 16.5f, 8f, 20.5f, paint);
                cv.drawLine(8f, 20.5f, 12f, 16.5f, paint);
            } else if ("music".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                cv.drawLine(10f, 17f, 10f, 6.5f, paint);
                cv.drawLine(10f, 6.5f, 19f, 5f, paint);
                cv.drawLine(19f, 5f, 19f, 15f, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(7.6f, 17.4f, 2.5f, paint);
                cv.drawCircle(16.6f, 15.4f, 2.5f, paint);
            } else if ("card".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                cv.drawRoundRect(new RectF(6f, 3.5f, 18f, 20.5f), 2f, 2f, paint);
                cv.drawLine(9f, 8f, 15f, 8f, paint);
                cv.drawLine(9f, 12f, 15f, 12f, paint);
            } else if ("megaphone".equals(kind)) {
                paint.setStyle(Paint.Style.FILL);
                Path mp = new Path();
                mp.moveTo(4, 10); mp.lineTo(14, 5.5f); mp.lineTo(14, 18.5f); mp.lineTo(4, 14); mp.close();
                cv.drawPath(mp, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.8f);
                cv.drawArc(new RectF(13.5f, 7f, 21f, 17f), -50, 100, false, paint);
            } else if ("rotate".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                cv.drawArc(new RectF(5f, 5f, 19f, 19f), 40, 280, false, paint);
                paint.setStyle(Paint.Style.FILL);
                Path ar = new Path();
                ar.moveTo(17.5f, 3.5f); ar.lineTo(20.5f, 8f); ar.lineTo(15.5f, 8.5f); ar.close();
                cv.drawPath(ar, paint);
            } else if ("sim".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                Path sp = new Path();
                sp.moveTo(6, 3.5f); sp.lineTo(15, 3.5f); sp.lineTo(19, 7.5f); sp.lineTo(19, 20.5f); sp.lineTo(6, 20.5f); sp.close();
                cv.drawPath(sp, paint);
                cv.drawLine(10f, 10f, 10f, 16f, paint);
                cv.drawLine(14f, 10f, 14f, 16f, paint);
            } else if ("list".equals(kind)) {
                for (int i = 0; i < 3; i++) {
                    cv.drawCircle(5.5f, 7 + i * 5, 1.5f, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(1.8f);
                    cv.drawLine(9.5f, 7 + i * 5, 20f, 7 + i * 5, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            } else if ("globe".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.8f);
                cv.drawCircle(12, 12, 9f, paint);
                cv.drawLine(3f, 12, 21f, 12, paint);
                cv.drawOval(new RectF(8f, 3f, 16f, 21f), paint);
            } else if ("voicemail".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.9f);
                cv.drawCircle(7f, 12, 3.6f, paint);
                cv.drawCircle(17f, 12, 3.6f, paint);
                cv.drawLine(7f, 15.6f, 17f, 15.6f, paint);
            } else if ("hd".equals(kind)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.4f);
                cv.drawRoundRect(new RectF(2.5f, 7.5f, 21.5f, 16.5f), 2f, 2f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setTextSize(7.5f);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                cv.drawText("HD", 6.2f, 13.6f, paint);
            }
            cv.restore();
        }
    }
}
