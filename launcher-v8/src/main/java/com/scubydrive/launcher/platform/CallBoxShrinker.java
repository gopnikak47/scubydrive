package com.scubydrive.launcher.platform;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import com.scubydrive.launcher.model.CapabilityPolicy;

import java.util.List;

/**
 * Shrinks the head unit's large call box to its own small button by tapping the caller row, as the driver could.
 * That row is the only thing it ever taps. It works once per call, so a box the driver opens again stays open, and
 * only over screens that have call buttons of their own; elsewhere the box is the way to answer.
 */
public final class CallBoxShrinker extends AccessibilityService {
    private static final String CALLER_ROW = CapabilityPolicy.PKG_CAR_APP + ":id/bt_call_lv";

    private boolean shrunk;
    private TelephonyManager telephony;

    private final PhoneStateListener callListener = new PhoneStateListener() {
        @Override public void onCallStateChanged(int state, String number) {
            if (state == TelephonyManager.CALL_STATE_IDLE) shrunk = false;
        }
    };

    @Override
    protected void onServiceConnected() {
        telephony = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (telephony != null) telephony.listen(callListener, PhoneStateListener.LISTEN_CALL_STATE);
    }

    /** The box updates its timer every second, so a later return to ScubyDrive is noticed too. */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (shrunk) return;
        AccessibilityNodeInfo row = null;
        boolean ownCallButtons = false;
        for (AccessibilityWindowInfo window : getWindows()) {
            AccessibilityNodeInfo root = window.getRoot();
            if (root == null || root.getPackageName() == null) continue;
            String pkg = root.getPackageName().toString();
            if (CapabilityPolicy.PKG_CAR_APP.equals(pkg)) {
                List<AccessibilityNodeInfo> rows = root.findAccessibilityNodeInfosByViewId(CALLER_ROW);
                for (AccessibilityNodeInfo found : rows) {
                    if (found.isVisibleToUser() && found.isClickable()) row = found;
                }
            } else if (window.isActive()) {
                ownCallButtons = CapabilityPolicy.hasOwnCallButtons(pkg);
            }
        }
        if (row != null && ownCallButtons) shrunk = row.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        if (telephony != null) telephony.listen(callListener, PhoneStateListener.LISTEN_NONE);
        super.onDestroy();
    }
}
