package com.scubydrive.launcher.platform;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** Song, artist and cover from the player in use. Android allows this only with notification access. */
public final class NowPlaying {
    private static final String TAG = "ScubyDriveMusic";

    public interface Listener {
        void onTrackChanged();
    }

    public static final class Track {
        public final String title;
        public final String artist;
        /** Null when the player gives no cover. */
        public final Bitmap cover;
        public final boolean playing;

        Track(String title, String artist, Bitmap cover, boolean playing) {
            this.title = title;
            this.artist = artist;
            this.cover = cover;
            this.playing = playing;
        }
    }

    private final MediaSessionManager manager;
    private final ComponentName access;
    private final Handler handler;
    private final Listener listener;
    private final List<MediaController> watched = new ArrayList<>();
    private boolean started;
    private MediaController current;
    private Track track;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override public void onActiveSessionsChanged(List<MediaController> controllers) {
                    watch(controllers);
                }
            };

    private final MediaController.Callback playerCallback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata metadata) {
            update(true);
        }

        @Override public void onPlaybackStateChanged(PlaybackState state) {
            update(false);
        }
    };

    public NowPlaying(Context context, Handler handler, Listener listener) {
        this.manager = (MediaSessionManager) context.getSystemService(Context.MEDIA_SESSION_SERVICE);
        this.access = new ComponentName(context, ProjectionSwitch.class);
        this.handler = handler;
        this.listener = listener;
    }

    /** Null when nothing is loaded or access was not granted. */
    public Track track() {
        return track;
    }

    public void start() {
        if (started || manager == null) return;
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, access, handler);
            started = true;
            watch(manager.getActiveSessions(access));
        } catch (SecurityException ex) {
            Log.i(TAG, "Song details need notification access");
        }
    }

    public void stop() {
        if (!started) return;
        started = false;
        manager.removeOnActiveSessionsChangedListener(sessionsListener);
        unwatch();
    }

    /** Sends the key to the player on screen; false when there is none. */
    public boolean sendKey(int keyCode) {
        if (current == null) return false;
        long now = SystemClock.uptimeMillis();
        return current.dispatchMediaButtonEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
                && current.dispatchMediaButtonEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
    }

    /** True when the song plays on a phone connected by Bluetooth. */
    public boolean isBluetooth() {
        return current != null && "com.android.bluetooth".equals(current.getPackageName());
    }

    /** Opens the player on screen; false when it offers no screen of its own. */
    public boolean open() {
        PendingIntent screen = current == null ? null : current.getSessionActivity();
        if (screen == null) return false;
        try {
            screen.send();
            return true;
        } catch (PendingIntent.CanceledException ex) {
            return false;
        }
    }

    private void watch(List<MediaController> controllers) {
        unwatch();
        if (controllers != null) {
            for (MediaController controller : controllers) {
                controller.registerCallback(playerCallback, handler);
                watched.add(controller);
            }
        }
        update(true);
    }

    private void unwatch() {
        for (MediaController controller : watched) controller.unregisterCallback(playerCallback);
        watched.clear();
    }

    private void update(boolean songMayDiffer) {
        MediaController best = null;
        for (MediaController controller : watched) {
            if (title(controller.getMetadata()) == null) continue;
            if (isPlaying(controller)) {
                best = controller;
                break;
            }
            if (best == null) best = controller;
        }
        boolean samePlayer = best == null ? current == null
                : current != null && best.getSessionToken().equals(current.getSessionToken());
        boolean playing = best != null && isPlaying(best);
        if (samePlayer && !songMayDiffer && (track == null || track.playing == playing)) return;
        Track before = track;
        current = best;
        track = best == null ? null : read(best.getMetadata(), playing);
        if (before != null || track != null) listener.onTrackChanged();
    }

    private static Track read(MediaMetadata data, boolean playing) {
        String title = title(data);
        if (title == null) return null;
        String artist = text(data, MediaMetadata.METADATA_KEY_ARTIST);
        if (artist == null) artist = text(data, MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        if (artist == null) artist = text(data, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        Bitmap cover = data.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (cover == null) cover = data.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (cover == null) cover = data.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        return new Track(title, artist == null ? "" : artist, cover, playing);
    }

    private static String title(MediaMetadata data) {
        if (data == null) return null;
        String title = text(data, MediaMetadata.METADATA_KEY_TITLE);
        return title != null ? title : text(data, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
    }

    private static String text(MediaMetadata data, String key) {
        CharSequence value = data.getText(key);
        return TextUtils.isEmpty(value) || value.toString().trim().isEmpty() ? null : value.toString().trim();
    }

    private static boolean isPlaying(MediaController controller) {
        PlaybackState state = controller.getPlaybackState();
        return state != null && (state.getState() == PlaybackState.STATE_PLAYING
                || state.getState() == PlaybackState.STATE_BUFFERING);
    }
}
