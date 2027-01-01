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
 * Notifications are looked at only when the user opens CarPlay or Android Auto and are never stored.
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

    /** Presses DiPlay's disconnect button; false when there was no session to end. */
    public static boolean stopCarPlay() {
        Notification session = carPlaySession();
        return session != null && send(session.actions[0].actionIntent);
    }

    /** Brings the running CarPlay picture back, as tapping DiPlay's notification does. */
    public static boolean showCarPlay() {
        Notification session = carPlaySession();
        return session != null && send(session.contentIntent);
    }

    /** True unless notification access proves Open Headunit has nothing running. */
    public static boolean mayAndroidAutoBeRunning() {
        if (connected == null) return true;
        for (StatusBarNotification item : activeNotifications()) {
            if (CapabilityPolicy.PKG_OPEN_HEADUNIT.equals(item.getPackageName())) return true;
        }
        return false;
    }

    public static void stopAndroidAuto(Context context) {
        context.sendBroadcast(openHeadunitCommand(CapabilityPolicy.ACTION_OPEN_HEADUNIT_EXIT));
    }

    /** Asks Open Headunit to connect to one paired phone. */
    public static void connectAndroidAuto(Context context, String address) {
        context.sendBroadcast(openHeadunitCommand(CapabilityPolicy.ACTION_OPEN_HEADUNIT_CONNECT)
                .putExtra("mac", address));
    }

    private static Intent openHeadunitCommand(String action) {
        return new Intent(action).setComponent(new ComponentName(CapabilityPolicy.PKG_OPEN_HEADUNIT,
                CapabilityPolicy.OPEN_HEADUNIT_RECEIVER));
    }

    private static boolean send(PendingIntent intent) {
        if (intent == null) return false;
        try {
            intent.send();
            return true;
        } catch (PendingIntent.CanceledException ex) {
            Log.w(TAG, "DiPlay session already ended");
            return false;
        }
    }

    /** True only when notification access shows a CarPlay or Android Auto session. */
    public static boolean isProjecting() {
        return carPlaySession() != null || (connected != null && mayAndroidAutoBeRunning());
    }

    private static Notification carPlaySession() {
        for (StatusBarNotification item : activeNotifications()) {
            if (!CapabilityPolicy.PKG_DIPLAY.equals(item.getPackageName())) continue;
            Notification note = item.getNotification();
            int buttons = note.actions == null ? 0 : note.actions.length;
            if (CapabilityPolicy.isCarPlaySession(item.getPackageName(), note.getChannelId(), buttons)) return note;
        }
        return null;
    }

    private static StatusBarNotification[] activeNotifications() {
        ProjectionSwitch listener = connected;
        StatusBarNotification[] active = null;
        if (listener != null) {
            try {
                active = listener.getActiveNotifications();
            } catch (RuntimeException ex) {
                Log.w(TAG, "Notification access unavailable", ex);
            }
        }
        return active == null ? new StatusBarNotification[0] : active;
    }
}
