package com.mandu.phone;

import android.content.SharedPreferences;
import android.telecom.Call;
import android.telecom.CallScreeningService;

/** Rejects calls from numbers the user blocked in Settings (a real, third-party-safe feature). */
public class BlockedScreeningService extends CallScreeningService {

    @Override
    public void onScreenCall(Call.Details details) {
        try {
            String num = details.getHandle() == null ? "" : details.getHandle().getSchemeSpecificPart();
            String digits = num == null ? "" : num.replaceAll("[^0-9]", "");
            SharedPreferences p = getSharedPreferences("loop", MODE_PRIVATE);
            String blocked = p.getString("blocked", "");
            boolean hit = false;
            for (String b : blocked.split(",")) {
                String bd = b.replaceAll("[^0-9]", "");
                if (bd.length() >= 7 && (bd.equals(digits) || digits.endsWith(bd))) { hit = true; break; }
            }
            CallResponse.Builder rb = new CallResponse.Builder();
            if (hit) {
                rb.setDisallowCall(true).setRejectCall(true).setSkipCallLog(false).setSkipNotification(true);
            }
            respondToCall(details, rb.build());
        } catch (Throwable ignored) {
        }
    }
}
