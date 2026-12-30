package com.scubydrive.launcher.platform;

import android.os.SystemClock;

/**
 * Decides when the head unit's Bluetooth music mode is needed. The unit checks every 3 s and pauses phone music
 * outside that mode, which only its own music screen turns on. Another player ends the mode, and an early cut
 * shows that it was lost. The mode belongs to the unit, so it is shared by everyone who watches the music.
 */
public final class CarMusicMode {
    private static final long CUT_MS = 5000L;
    private static final long RETRY_MS = 30000L;
    private static boolean on;
    private static long enteredAt = -RETRY_MS;

    private boolean phoneWasPlaying;
    private long phonePlayingSince;
    /** Set when the driver paused in ScubyDrive, so a short listen is not taken for a cut. */
    public boolean pausedHere;

    public static void entered() {
        on = true;
        enteredAt = SystemClock.elapsedRealtime();
    }

    /** Call on every change; true when the unit's music screen should be opened now. */
    public boolean needed(NowPlaying player) {
        NowPlaying.Track track = player.track();
        boolean playing = track != null && track.playing;
        boolean phonePlaying = playing && player.isBluetooth();
        long now = SystemClock.elapsedRealtime();
        if (playing && !phonePlaying) on = false;
        boolean needed = false;
        if (phonePlaying && !phoneWasPlaying) {
            phonePlayingSince = now;
            needed = !on;
        } else if (!phonePlaying && phoneWasPlaying && !pausedHere) {
            needed = now - phonePlayingSince < CUT_MS && now - enteredAt > RETRY_MS;
        }
        if (phonePlaying) pausedHere = false;
        phoneWasPlaying = phonePlaying;
        return needed;
    }
}
