package com.scubydrive.launcher.platform;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Handler;

/** Network shown in the header, pushed by Android while the launcher is on screen. */
public final class NetworkStatus {
    public enum Kind { NONE, WIFI, MOBILE }

    /** Wi-Fi strength steps, 0 to 4. */
    public static final int MAX_LEVEL = 4;

    public interface Listener {
        void onNetworkChanged();
    }

    private final Context context;
    private final ConnectivityManager connectivity;
    private final WifiManager wifi;
    private final Handler handler;
    private final Listener listener;
    private boolean started;

    public Kind kind = Kind.NONE;
    public int level;
    public boolean online;

    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
            show(caps);
        }

        @Override public void onLost(Network network) {
            show(null);
        }
    };

    private final BroadcastReceiver strengthReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent intent) {
            if (kind == Kind.WIFI && wifiLevel() != level) {
                level = wifiLevel();
                listener.onNetworkChanged();
            }
        }
    };

    public NetworkStatus(Context context, Handler handler, Listener listener) {
        this.context = context.getApplicationContext();
        this.connectivity = (ConnectivityManager) this.context.getSystemService(Context.CONNECTIVITY_SERVICE);
        this.wifi = (WifiManager) this.context.getSystemService(Context.WIFI_SERVICE);
        this.handler = handler;
        this.listener = listener;
    }

    public void start() {
        if (started || connectivity == null) return;
        started = true;
        // Android reports an existing network by itself, but stays silent when there is none.
        if (connectivity.getActiveNetwork() == null) show(null);
        connectivity.registerDefaultNetworkCallback(callback, handler);
        context.registerReceiver(strengthReceiver, new IntentFilter(WifiManager.RSSI_CHANGED_ACTION));
    }

    public void stop() {
        if (!started) return;
        started = false;
        connectivity.unregisterNetworkCallback(callback);
        context.unregisterReceiver(strengthReceiver);
    }

    public String label() {
        if (kind == Kind.NONE) return "Chưa có mạng";
        String name = kind == Kind.WIFI ? "Wi-Fi" : "Mạng di động";
        return online ? name : name + ", chưa vào được Internet";
    }

    private void show(NetworkCapabilities caps) {
        if (caps == null) {
            kind = Kind.NONE;
        } else {
            kind = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? Kind.MOBILE : Kind.WIFI;
        }
        online = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        level = kind == Kind.WIFI ? wifiLevel() : MAX_LEVEL;
        listener.onNetworkChanged();
    }

    private int wifiLevel() {
        return wifi == null ? MAX_LEVEL
                : WifiManager.calculateSignalLevel(wifi.getConnectionInfo().getRssi(), MAX_LEVEL + 1);
    }
}
