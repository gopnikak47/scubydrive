package com.scubydrive.launcher.platform;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import com.scubydrive.launcher.model.CapabilityPolicy;

/**
 * Keeps the head unit from pausing the phone's music. The unit checks every 3 s and pauses it outside its own
 * Bluetooth mode, unless a projection app has told it that the phone's sound is expected; ScubyDrive sends that
 * same notice. Opening the unit's Bluetooth music screen also helps, but the unit then takes the speakers, which
 * silences CarPlay. So that is only the fallback after an early cut, and never during a projection.
 */
public final class CarMusicMode {
    private static final String NOTICE = "com.suding.speedplay";
    private static final long CUT_MS = 5000L;
    private static final long RETRY_MS = 30000L;
    private static long enteredAt = -RETRY_MS;

    private boolean phoneWasPlaying;
    private long phonePlayingSince;
    /** Set when the driver paused in ScubyDrive, so a short listen is not taken for a cut. */
    public boolean pausedHere;

    /** Lasts until the unit's app restarts, so it is repeated; other head units ignore it. */
    public static void expectPhoneSound(Context context) {
        context.sendBroadcast(new Intent(NOTICE).setPackage(CapabilityPolicy.PKG_CAR_APP)
                .putExtra("status", "CONNECTED").putExtra("phoneMode", "auto_wired"));
    }

    public static void entered() {
        enteredAt = SystemClock.elapsedRealtime();
    }

    /** Call on every change; true when music was cut early and the unit's music screen should be opened. */
    public boolean wasCut(Context context, NowPlaying player) {
        NowPlaying.Track track = player.track();
        boolean phonePlaying = track != null && track.playing && player.isBluetooth();
        long now = SystemClock.elapsedRealtime();
        boolean cut = false;
        if (phonePlaying && !phoneWasPlaying) {
            phonePlayingSince = now;
            expectPhoneSound(context);
        } else if (!phonePlaying && phoneWasPlaying && !pausedHere) {
            cut = now - phonePlayingSince < CUT_MS && now - enteredAt > RETRY_MS && !ProjectionSwitch.isProjecting();
        }
        if (phonePlaying) pausedHere = false;
        phoneWasPlaying = phonePlaying;
        return cut;
    }
}
