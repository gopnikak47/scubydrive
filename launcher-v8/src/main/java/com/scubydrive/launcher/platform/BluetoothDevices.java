package com.scubydrive.launcher.platform;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.util.Log;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Paired and nearby devices for the Bluetooth screen. Searching and pairing use public Android calls. Connecting,
 * the connected state and forgetting a device have no public call, so those are tried by reflection and every
 * failure is reported to the caller instead of being hidden.
 */
public final class BluetoothDevices {
    private static final String TAG = "ScubyDriveBluetooth";
    /** Head-unit side of music and calls. */
    private static final int PROFILE_A2DP_SINK = 11;
    private static final int PROFILE_HEADSET_CLIENT = 16;
    private static final long SETTLE_MS = 400L;

    public interface Listener {
        void onDevicesChanged();
    }

    public static final class Item {
        public final String name;
        public final String address;
        public final boolean connected;
        public final boolean phone;
        public final boolean pairing;

        public Item(String name, String address, boolean connected, boolean phone, boolean pairing) {
            this.name = name;
            this.address = address;
            this.connected = connected;
            this.phone = phone;
            this.pairing = pairing;
        }
    }

    private final Context context;
    private final Handler handler;
    private final Listener listener;
    private final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
    private final Map<String, BluetoothDevice> found = new LinkedHashMap<>();
    private final List<BluetoothProfile> profiles = new ArrayList<>();
    private boolean started;

    private final Runnable announce = new Runnable() {
        @Override public void run() { listener.onDevicesChanged(); }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent intent) {
            if (BluetoothDevice.ACTION_FOUND.equals(intent.getAction())) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null) found.put(device.getAddress(), device);
            }
            changed();
        }
    };

    private final BluetoothProfile.ServiceListener profileListener = new BluetoothProfile.ServiceListener() {
        @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (started) profiles.add(proxy);
            else adapter.closeProfileProxy(profile, proxy);
        }

        @Override public void onServiceDisconnected(int profile) {}
    };

    public BluetoothDevices(Context context, Handler handler, Listener listener) {
        this.context = context.getApplicationContext();
        this.handler = handler;
        this.listener = listener;
    }

    public void start() {
        if (started || adapter == null) return;
        started = true;
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothDevice.ACTION_NAME_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        context.registerReceiver(receiver, filter);
        try {
            adapter.getProfileProxy(context, profileListener, PROFILE_HEADSET_CLIENT);
            adapter.getProfileProxy(context, profileListener, PROFILE_A2DP_SINK);
        } catch (RuntimeException ex) {
            Log.w(TAG, "Head-unit profiles unavailable: " + ex);
        }
    }

    public void stop() {
        if (!started) return;
        started = false;
        stopSearch();
        context.unregisterReceiver(receiver);
        handler.removeCallbacks(announce);
        for (BluetoothProfile proxy : profiles) {
            adapter.closeProfileProxy(proxy.getClass().getSimpleName().contains("Sink")
                    ? PROFILE_A2DP_SINK : PROFILE_HEADSET_CLIENT, proxy);
        }
        profiles.clear();
        found.clear();
    }

    public boolean exists() {
        return adapter != null;
    }

    public boolean isOn() {
        return adapter != null && adapter.isEnabled();
    }

    public boolean turnOn() {
        try {
            return adapter != null && adapter.enable();
        } catch (SecurityException ex) {
            return false;
        }
    }

    /** Name to look for on the phone. */
    public String carName() {
        try {
            String name = adapter == null ? null : adapter.getName();
            return name == null ? "" : name.trim();
        } catch (SecurityException ex) {
            return "";
        }
    }

    /** Android hides nearby devices from apps without this permission. */
    public boolean maySearch() {
        return context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isSearching() {
        try {
            return isOn() && adapter.isDiscovering();
        } catch (SecurityException ex) {
            return false;
        }
    }

    public boolean search() {
        try {
            if (!isOn()) return false;
            if (adapter.isDiscovering()) return true;
            found.clear();
            return adapter.startDiscovery();
        } catch (SecurityException ex) {
            Log.w(TAG, "Search refused: " + ex.getMessage());
            return false;
        }
    }

    public void stopSearch() {
        try {
            if (isOn() && adapter.isDiscovering()) adapter.cancelDiscovery();
        } catch (SecurityException ex) {
            Log.w(TAG, "Stop search refused: " + ex.getMessage());
        }
    }

    /** Connected devices first. */
    public List<Item> paired() {
        List<Item> result = new ArrayList<>();
        try {
            if (!isOn()) return result;
            int connected = 0;
            for (BluetoothDevice device : adapter.getBondedDevices()) {
                Item item = item(device);
                if (item.connected) result.add(connected++, item);
                else result.add(item);
            }
        } catch (SecurityException ex) {
            Log.w(TAG, "Paired devices refused: " + ex.getMessage());
        }
        return result;
    }

    /** Devices without a name are left out: nobody could tell which one they are. */
    public List<Item> nearby() {
        List<Item> result = new ArrayList<>();
        try {
            for (BluetoothDevice device : found.values()) {
                if (device.getBondState() != BluetoothDevice.BOND_BONDED && device.getName() != null) {
                    result.add(item(device));
                }
            }
        } catch (SecurityException ex) {
            Log.w(TAG, "Nearby devices refused: " + ex.getMessage());
        }
        return result;
    }

    public boolean pair(String address) {
        stopSearch(); // Searching makes pairing slow and unreliable.
        try {
            return adapter.getRemoteDevice(address).createBond();
        } catch (SecurityException ex) {
            return false;
        }
    }

    /** The head unit keeps one phone at a time, so other phones are released first. */
    public boolean connect(String address) {
        stopSearch();
        BluetoothDevice target = adapter.getRemoteDevice(address);
        boolean accepted = false;
        for (BluetoothProfile proxy : profiles) {
            try {
                java.lang.reflect.Method connect = proxy.getClass().getMethod("connect", BluetoothDevice.class);
                java.lang.reflect.Method disconnect = proxy.getClass().getMethod("disconnect", BluetoothDevice.class);
                for (BluetoothDevice other : proxy.getConnectedDevices()) {
                    if (!other.equals(target)) disconnect.invoke(proxy, other);
                }
                accepted |= Boolean.TRUE.equals(connect.invoke(proxy, target));
            } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException
                    | RuntimeException ex) {
                Log.w(TAG, "Connect not allowed on " + proxy.getClass().getSimpleName() + ": " + ex);
            }
        }
        return accepted;
    }

    public boolean forget(String address) {
        try {
            BluetoothDevice device = adapter.getRemoteDevice(address);
            return Boolean.TRUE.equals(BluetoothDevice.class.getMethod("removeBond").invoke(device));
        } catch (ReflectiveOperationException | RuntimeException ex) {
            Log.w(TAG, "Forget not allowed: " + ex);
            return false;
        }
    }

    private Item item(BluetoothDevice device) {
        String name = device.getName();
        BluetoothClass type = device.getBluetoothClass();
        return new Item(name == null || name.trim().isEmpty() ? "Thiết bị chưa có tên" : name.trim(),
                device.getAddress(), connected(device),
                type != null && type.getMajorDeviceClass() == BluetoothClass.Device.Major.PHONE,
                device.getBondState() == BluetoothDevice.BOND_BONDING);
    }

    private static boolean connected(BluetoothDevice device) {
        try {
            return BluetoothPhones.isConnected(device);
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    private void changed() {
        handler.removeCallbacks(announce);
        handler.postDelayed(announce, SETTLE_MS);
    }
}
