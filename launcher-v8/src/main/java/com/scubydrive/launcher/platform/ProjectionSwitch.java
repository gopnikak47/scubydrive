package com.scubydrive.launcher.platform;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import com.scubydrive.launcher.model.CapabilityPolicy;

/**
 * Ends one phone projection before the other opens, because both need the same Wi-Fi Direct radio.
 * Open Headunit has a public exit command. DiPlay has none, so its own "disconnect" notification button is
 * pressed; Android only allows that once the owner grants notification access over adb.
 * Notifications are looked at only when the user switches, never stored, and only DiPlay's is used.
 */
public final class ProjectionSwitch extends NotificationListenerService {
    private static final String TAG = "ScubyDriveProjection";
    private static volatile ProjectionSwitch connected;

    @Override
    public void onListenerConnected() {
        connected = this;
    }

    @Override
    public void onListenerDisconnected() {
        connected = null;
    }

    @Override
    public void onDestroy() {
        connected = null;
        super.onDestroy();
    }

    /** False until the owner grants notification access. */
    public static boolean canSeeCarPlay() {
        return connected != null;
    }

    public static boolean isCarPlayRunning() {
        return carPlayDisconnect() != null;
    }

    /** Presses DiPlay's disconnect button; false when there was no session to end. */
    public static boolean stopCarPlay() {
        PendingIntent disconnect = carPlayDisconnect();
        if (disconnect == null) return false;
        try {
            disconnect.send();
            return true;
        } catch (PendingIntent.CanceledException ex) {
            Log.w(TAG, "DiPlay session already ended");
            return false;
        }
    }

    public static void stopAndroidAuto(Context context) {
        context.sendBroadcast(new Intent(CapabilityPolicy.ACTION_OPEN_HEADUNIT_EXIT)
                .setComponent(new ComponentName(CapabilityPolicy.PKG_OPEN_HEADUNIT,
                        CapabilityPolicy.OPEN_HEADUNIT_RECEIVER)));
    }

    private static PendingIntent carPlayDisconnect() {
        ProjectionSwitch listener = connected;
        if (listener == null) return null;
        StatusBarNotification[] active;
        try {
            active = listener.getActiveNotifications();
        } catch (RuntimeException ex) {
            Log.w(TAG, "Notification access unavailable", ex);
            return null;
        }
        if (active == null) return null;
        for (StatusBarNotification item : active) {
            if (!CapabilityPolicy.PKG_DIPLAY.equals(item.getPackageName())) continue;
            Notification note = item.getNotification();
            int buttons = note.actions == null ? 0 : note.actions.length;
            if (CapabilityPolicy.isCarPlaySession(item.getPackageName(), note.getChannelId(), buttons)) {
                return note.actions[0].actionIntent;
            }
        }
        return null;
    }
}
