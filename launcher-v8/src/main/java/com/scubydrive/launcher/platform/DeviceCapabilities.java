package com.scubydrive.launcher.platform;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.scubydrive.launcher.model.CapabilityPolicy;

/**
 * Reads what the device offers through Android APIs and opens allowed apps; uses no vehicle APIs.
 */
public final class DeviceCapabilities {
    private final Context context;
    private final PackageManager pm;
    private final AudioManager audioManager;

    public boolean mapsInstalled;
    public boolean youtubeMusicInstalled;
    public boolean spotifyInstalled;
    public boolean androidAutoInstalled;
    public boolean openHeadunitInstalled;
    public boolean diplayInstalled;
    public boolean tpmsAppInstalled;
    public boolean camera360Installed;
    public boolean vietmapInstalled;
    public boolean youtubeInstalled;
    public boolean hasGeoIntent;
    public boolean hasMusicCategoryIntent;
    public boolean hasDialerIntent;
    public boolean hasBluetoothFeature;
    public boolean hasBluetoothSettingsIntent;
    public boolean hasPipFeature;
    public boolean isSystemPipSupported;
    /** Null while the state cannot be read. */
    private List<BluetoothPhones.Phone> phones;

    public DeviceCapabilities(Context context) {
        this.context = context.getApplicationContext();
        this.pm = this.context.getPackageManager();
        this.audioManager = (AudioManager) this.context.getSystemService(Context.AUDIO_SERVICE);
        refresh();
    }

    /** Re-probes public capabilities; returns true when anything shown in the UI changed. */
    public boolean refresh() {
        boolean[] before = snapshot();
        mapsInstalled = canLaunchPackage(CapabilityPolicy.PKG_MAPS);
        youtubeMusicInstalled = canLaunchPackage(CapabilityPolicy.PKG_YOUTUBE_MUSIC);
        spotifyInstalled = canLaunchPackage(CapabilityPolicy.PKG_SPOTIFY);
        androidAutoInstalled = canLaunchPackage(CapabilityPolicy.PKG_ANDROID_AUTO);
        openHeadunitInstalled = canLaunchPackage(CapabilityPolicy.PKG_OPEN_HEADUNIT);
        diplayInstalled = canLaunchPackage(CapabilityPolicy.PKG_DIPLAY);
        tpmsAppInstalled = canLaunchPackage(CapabilityPolicy.PKG_TPMS);
        camera360Installed = pm.resolveActivity(camera360(), 0) != null;
        vietmapInstalled = canLaunchPackage(CapabilityPolicy.PKG_VIETMAP);
        youtubeInstalled = canLaunchPackage(CapabilityPolicy.PKG_YOUTUBE_VANCED)
                || canLaunchPackage(CapabilityPolicy.PKG_YOUTUBE);
        hasGeoIntent = canResolve(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")));
        hasMusicCategoryIntent = canResolve(makeMusicAppIntent());
        hasDialerIntent = canResolve(new Intent(Intent.ACTION_DIAL));
        hasBluetoothFeature = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH);
        hasBluetoothSettingsIntent = canResolve(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
        hasPipFeature = pm.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
        isSystemPipSupported = CapabilityPolicy.isSystemPipSupported(Build.VERSION.SDK_INT, hasPipFeature);
        return refreshPhones() | !Arrays.equals(before, snapshot());
    }

    /** Returns true when a different set of phones is connected. */
    public boolean refreshPhones() {
        List<BluetoothPhones.Phone> now = hasBluetoothFeature ? BluetoothPhones.connected() : null;
        boolean changed = now == null ? phones != null : !now.equals(phones);
        phones = now;
        return changed;
    }

    public String bluetoothStatus() {
        if (phones == null) {
            return CapabilityPolicy.bluetoothStatusShort(hasBluetoothFeature, hasBluetoothSettingsIntent);
        }
        List<String> names = new ArrayList<>();
        for (BluetoothPhones.Phone phone : phones) names.add(phone.name);
        return CapabilityPolicy.connectedPhonesLabel(names);
    }

    public String versionName() {
        try {
            return pm.getPackageInfo(context.getPackageName(), 0).versionName.split("-")[0];
        } catch (PackageManager.NameNotFoundException ex) {
            return "";
        }
    }

    /** Empty unless exactly one phone is connected. */
    public String onlyPhoneName() {
        return phones != null && phones.size() == 1 ? phones.get(0).name : "";
    }

    /** Connected phones that can run Android Auto. */
    public List<BluetoothPhones.Phone> androidPhones() {
        List<BluetoothPhones.Phone> result = new ArrayList<>();
        if (phones != null) {
            for (BluetoothPhones.Phone phone : phones) if (!phone.iphone) result.add(phone);
        }
        return result;
    }

    private static Intent camera360() {
        return new Intent(Intent.ACTION_MAIN)
                .setClassName(CapabilityPolicy.PKG_CAR_CAMERA, CapabilityPolicy.CAR_CAMERA_SCREEN);
    }

    public void launchCamera360() {
        launchSafe(camera360(), "Xe này không có camera 360.");
    }

    /** Tells the tire app that the car is on, as some head units do; it then starts reading without its screen. */
    public void wakeTpms() {
        context.sendBroadcast(new Intent("android.intent.action.ACC_EVENT")
                .setComponent(new ComponentName(CapabilityPolicy.PKG_TPMS, CapabilityPolicy.TPMS_RECEIVER))
                .putExtra("android.intent.extra.ACC_STATE", 1));
    }

    public boolean isIphoneConnected() {
        if (phones != null) {
            for (BluetoothPhones.Phone phone : phones) if (phone.iphone) return true;
        }
        return false;
    }

    /** Changes every time the head unit starts Android; 0 when unknown. */
    public int bootCount() {
        return Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, 0);
    }

    private boolean[] snapshot() {
        return new boolean[]{mapsInstalled, youtubeMusicInstalled, spotifyInstalled, androidAutoInstalled,
                openHeadunitInstalled, diplayInstalled, tpmsAppInstalled, camera360Installed, vietmapInstalled, youtubeInstalled,
                hasGeoIntent, hasMusicCategoryIntent, hasDialerIntent, hasBluetoothFeature,
                hasBluetoothSettingsIntent, hasPipFeature, isSystemPipSupported};
    }

    /** Open Headunit receives Android Auto; the official app is only a fallback. */
    public boolean canOpenAndroidAuto() {
        return openHeadunitInstalled || androidAutoInstalled;
    }

    public boolean isPackageAvailableForSlot(String slotId) {
        switch (slotId) {
            case "maps":
                return mapsInstalled || hasGeoIntent;
            case "youtube_music":
                return youtubeMusicInstalled;
            case "spotify":
                return spotifyInstalled;
            case "android_auto":
                return canOpenAndroidAuto();
            case "phone":
                return hasDialerIntent;
            case "bluetooth":
                return hasBluetoothSettingsIntent;
            default:
                return false;
        }
    }

    public boolean isMusicActive() {
        return audioManager != null && audioManager.isMusicActive();
    }

    public void watchPlayback(AudioManager.AudioPlaybackCallback callback, Handler handler) {
        if (audioManager != null) audioManager.registerAudioPlaybackCallback(callback, handler);
    }

    public void unwatchPlayback(AudioManager.AudioPlaybackCallback callback) {
        if (audioManager != null) audioManager.unregisterAudioPlaybackCallback(callback);
    }

    public void sendMediaKey(int keyCode) {
        if (audioManager == null) {
            toast("Xe này chưa điều khiển nhạc được.");
            return;
        }
        long now = SystemClock.uptimeMillis();
        try {
            audioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
            audioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
        } catch (RuntimeException ex) {
            toast("Chưa điều khiển được nhạc. Hãy mở ứng dụng nghe nhạc.");
        }
    }

    public boolean launchMaps() {
        if (launchAllowlistedPackage(CapabilityPolicy.PKG_MAPS)) {
            return true;
        }
        return launchSafe(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")),
                "Chưa cài ứng dụng bản đồ.");
    }

    public boolean launchAllowlistedPackage(String pkg) {
        if (!CapabilityPolicy.isAllowlistedPackage(pkg)) {
            return false;
        }
        Intent intent = pm.getLaunchIntentForPackage(pkg);
        if (intent == null) {
            return false;
        }
        return launchSafe(intent, "Không thể mở ứng dụng.");
    }

    /** Direct app button: always tells the user why nothing opened. */
    public void launchOrExplain(String pkg, String notInstalledMsg) {
        if (canLaunchPackage(pkg)) {
            launchAllowlistedPackage(pkg);
        } else {
            toast(notInstalledMsg);
        }
    }

    public boolean launchPreferredAudioApp(String audioId) {
        if ("spotify".equals(audioId)) {
            if (launchAllowlistedPackage(CapabilityPolicy.PKG_SPOTIFY)) return true;
        } else if ("youtube_music".equals(audioId)) {
            if (launchAllowlistedPackage(CapabilityPolicy.PKG_YOUTUBE_MUSIC)) return true;
        }
        return launchSafe(makeMusicAppIntent(), "Chưa cài ứng dụng nghe nhạc.");
    }

    public boolean launchMusicCategory() {
        return launchSafe(makeMusicAppIntent(), "Chưa có ứng dụng nghe nhạc trong máy.");
    }

    public boolean launchDialer() {
        return launchSafe(new Intent(Intent.ACTION_DIAL), "Không tìm thấy ứng dụng Điện thoại.");
    }

    public boolean launchBluetoothSettings() {
        return launchSafe(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "Không mở được cài đặt Bluetooth.");
    }

    /** False when this is not a head unit with that screen. */
    public boolean openCarBluetoothMusic() {
        return openCarBluetoothMusic(context);
    }

    static boolean openCarBluetoothMusic(Context context) {
        try {
            context.startActivity(new Intent(Intent.ACTION_MAIN)
                    .setClassName(CapabilityPolicy.PKG_CAR_APP, CapabilityPolicy.CAR_BLUETOOTH_MUSIC)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException ex) {
            return false;
        }
    }

    public boolean isPhoneConnected() {
        return phones != null && !phones.isEmpty();
    }

    public boolean launchWifiSettings() {
        return launchSafe(new Intent(Settings.ACTION_WIFI_SETTINGS), "Không mở được cài đặt Wi-Fi.");
    }

    private static Intent homeIntent() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    }

    public boolean isDefaultHome() {
        ResolveInfo home = pm.resolveActivity(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY);
        return home != null && context.getPackageName().equals(home.activityInfo.packageName);
    }

    /** Opens the head unit's own launcher, which still lists every installed app. */
    public boolean launchStockLauncher() {
        for (ResolveInfo info : pm.queryIntentActivities(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY)) {
            String pkg = info.activityInfo.packageName;
            if (context.getPackageName().equals(pkg) || "com.android.settings".equals(pkg)) continue;
            Intent intent = homeIntent().setClassName(pkg, info.activityInfo.name);
            return launchSafe(intent, "Không thể mở màn hình gốc.");
        }
        toast("Không tìm thấy màn hình gốc của máy.");
        return false;
    }

    private Intent makeMusicAppIntent() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_APP_MUSIC);
        return intent;
    }

    private boolean canLaunchPackage(String pkg) {
        if (!CapabilityPolicy.isAllowlistedPackage(pkg)) return false;
        try {
            return pm.getLaunchIntentForPackage(pkg) != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private boolean canResolve(Intent intent) {
        try {
            ResolveInfo info = pm.resolveActivity(intent, 0);
            return info != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private boolean launchSafe(Intent intent, String fallbackMsg) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException ex) {
            toast(fallbackMsg);
            return false;
        }
    }

    public void toast(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
