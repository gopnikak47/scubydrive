package com.scubydrive.launcher.platform;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.SystemClock;
import android.telecom.TelecomManager;
import android.telephony.PhoneNumberUtils;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.util.Log;

/**
 * Hands-free calls on the head unit. Android announces the state; the number comes from its Bluetooth hands-free
 * service. Answering and hanging up need ANSWER_PHONE_CALLS, which the owner grants over adb.
 * Contacts and call history are never read, and numbers are never stored or logged.
 */
public final class PhoneCalls {
    private static final String TAG = "ScubyDriveCalls";
    private static final String ACTION_CALL_CHANGED = "android.bluetooth.headsetclient.profile.action.AG_CALL_CHANGED";
    private static final String EXTRA_CALL = "android.bluetooth.headsetclient.extra.CALL";
    // States of Android's hands-free call object.
    private static final int BT_ACTIVE = 0;
    private static final int BT_INCOMING = 4;
    private static final int BT_WAITING = 5;
    private static final int BT_TERMINATED = 7;

    public enum State { IDLE, RINGING, ACTIVE }

    public interface Listener {
        void onCallChanged();
    }

    private final Context context;
    private final TelephonyManager telephony;
    private final TelecomManager telecom;
    private final Listener listener;
    private State phoneState = State.IDLE;
    private State bluetoothState = State.IDLE;
    /** Empty when unknown. */
    public String number = "";
    /** Elapsed-time clock when the talk started; 0 when unknown. */
    public long activeSince;

    private final PhoneStateListener phoneListener = new PhoneStateListener() {
        @Override public void onCallStateChanged(int state, String ignored) {
            phoneState = state == TelephonyManager.CALL_STATE_RINGING ? State.RINGING
                    : state == TelephonyManager.CALL_STATE_OFFHOOK ? State.ACTIVE : State.IDLE;
            if (phoneState == State.IDLE) {
                bluetoothState = State.IDLE;
                number = "";
                activeSince = 0L;
            }
            listener.onCallChanged();
        }
    };

    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent intent) {
            Parcelable call = intent.getParcelableExtra(EXTRA_CALL);
            if (call != null) read(call);
        }
    };

    public PhoneCalls(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.telephony = (TelephonyManager) this.context.getSystemService(Context.TELEPHONY_SERVICE);
        this.telecom = (TelecomManager) this.context.getSystemService(Context.TELECOM_SERVICE);
        this.listener = listener;
    }

    public void start() {
        if (telephony != null) telephony.listen(phoneListener, PhoneStateListener.LISTEN_CALL_STATE);
        context.registerReceiver(bluetoothReceiver, new IntentFilter(ACTION_CALL_CHANGED));
    }

    public void stop() {
        if (telephony != null) telephony.listen(phoneListener, PhoneStateListener.LISTEN_NONE);
        context.unregisterReceiver(bluetoothReceiver);
    }

    public State state() {
        return phoneState != State.IDLE ? phoneState : bluetoothState;
    }

    public boolean canControl() {
        return telecom != null && context.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // canControl() is checked before the buttons are shown.
    public void answer() {
        telecom.acceptRingingCall();
    }

    @SuppressLint("MissingPermission")
    public boolean hangUp() {
        return telecom.endCall();
    }

    /** The call class is hidden, so its fields are read in the order it writes them to a parcel. */
    private void read(Parcelable call) {
        Parcel parcel = Parcel.obtain();
        try {
            call.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            parcel.readParcelable(BluetoothDevice.class.getClassLoader());
            parcel.readInt(); // id
            parcel.readString(); // uuid
            int state = parcel.readInt();
            String from = parcel.readString();
            if (state < 0 || state > BT_TERMINATED) return;
            bluetoothState = state == BT_TERMINATED ? State.IDLE
                    : state == BT_INCOMING || state == BT_WAITING ? State.RINGING : State.ACTIVE;
            number = state == BT_TERMINATED ? "" : readable(from);
            if (state == BT_TERMINATED) activeSince = 0L;
            else if (state == BT_ACTIVE && activeSince == 0L) activeSince = SystemClock.elapsedRealtime();
            listener.onCallChanged();
        } catch (RuntimeException ex) {
            Log.w(TAG, "Unknown call format: " + ex.getClass().getSimpleName());
        } finally {
            parcel.recycle();
        }
    }

    private static String readable(String from) {
        if (from == null || !from.matches("[+*#0-9 ()-]{2,20}")) return "";
        String formatted = PhoneNumberUtils.formatNumber(from, "VN");
        return formatted == null ? from : formatted;
    }
}
