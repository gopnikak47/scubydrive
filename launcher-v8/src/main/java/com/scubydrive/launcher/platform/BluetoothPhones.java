package com.scubydrive.launcher.platform;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.os.ParcelUuid;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Names the paired phones that are connected right now. Android has no public call for this when the phone is the
 * audio source, so BluetoothDevice.isConnected() is called by reflection; if that fails the state stays unknown.
 */
public final class BluetoothPhones {
    private static final String TAG = "ScubyDriveBluetooth";
    /** Service every iPhone advertises for accessories. */
    private static final String APPLE_ACCESSORY_UUID = "00000000-deca-fade-deca-deafdecacafe";

    public static final class Phone {
        public final String name;
        public final String address;
        public final boolean iphone;

        Phone(String name, String address, boolean iphone) {
            this.name = name;
            this.address = address;
            this.iphone = iphone;
        }

        @Override public boolean equals(Object other) {
            return other instanceof Phone && ((Phone) other).address.equals(address)
                    && ((Phone) other).name.equals(name);
        }

        @Override public int hashCode() {
            return address.hashCode();
        }
    }

    private BluetoothPhones() {}

    /** Null when the state cannot be read. */
    public static List<Phone> connected() {
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) return null;
            List<Phone> phones = new ArrayList<>();
            for (BluetoothDevice device : adapter.getBondedDevices()) {
                boolean iphone = isIphone(device);
                if ((iphone || isPhone(device)) && isConnected(device)) {
                    String name = device.getName();
                    phones.add(new Phone(name == null || name.trim().isEmpty() ? "Điện thoại" : name.trim(),
                            device.getAddress(), iphone));
                }
            }
            return phones;
        } catch (RuntimeException ex) {
            Log.w(TAG, "Connected phones unavailable: " + ex);
            return null;
        }
    }

    /** Throws IllegalStateException when Android does not allow the question. */
    static boolean isConnected(BluetoothDevice device) {
        try {
            Method isConnected = BluetoothDevice.class.getMethod("isConnected");
            return Boolean.TRUE.equals(isConnected.invoke(device));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static boolean isPhone(BluetoothDevice device) {
        BluetoothClass type = device.getBluetoothClass();
        return type != null && type.getMajorDeviceClass() == BluetoothClass.Device.Major.PHONE;
    }

    private static boolean isIphone(BluetoothDevice device) {
        ParcelUuid[] services = device.getUuids();
        if (services == null) return false;
        for (ParcelUuid service : services) {
            if (APPLE_ACCESSORY_UUID.equalsIgnoreCase(service.toString())) return true;
        }
        return false;
    }
}
