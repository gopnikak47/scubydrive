package com.scubydrive.launcher.platform;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.util.Log;

import com.scubydrive.launcher.model.TpmsReadings;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Follows only the TPMS app's receiver tag in logcat, and only while the launcher is on screen.
 * Needs READ_LOGS, which the owner can grant only over adb. Never opens the USB receiver itself.
 */
public final class TpmsLogReader {
    public interface Listener {
        void onTpmsLine(String line);
    }

    private static final String TAG = "ScubyDriveTpms";
    /** Skips old lines that logcat replays when it starts. */
    private static final long MAX_LINE_AGE_MS = 10000L;

    private final Context context;
    private final Handler handler;
    private final Listener listener;
    private volatile Process process;

    public TpmsLogReader(Context context, Handler handler, Listener listener) {
        this.context = context.getApplicationContext();
        this.handler = handler;
        this.listener = listener;
    }

    public boolean isPermitted() {
        return context.checkSelfPermission(Manifest.permission.READ_LOGS) == PackageManager.PERMISSION_GRANTED;
    }

    /** Safe to call again: does nothing while a reader is already running. */
    public void start() {
        if (process != null || !isPermitted()) return;
        final Process started;
        try {
            started = new ProcessBuilder("logcat", "-v", "epoch", "-T", "1", "-s", TpmsReadings.LOG_TAG + ":E")
                    .redirectErrorStream(true).start();
        } catch (IOException ex) {
            Log.w(TAG, "logcat unavailable", ex);
            return;
        }
        process = started;
        Thread thread = new Thread(new Runnable() {
            @Override public void run() { follow(started); }
        }, "tpms-log");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        Process running = process;
        process = null;
        if (running != null) running.destroy();
    }

    private void follow(Process source) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(source.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (!line.contains("55 AA 08") || !isRecent(line)) continue;
                final String frame = line;
                handler.post(new Runnable() {
                    @Override public void run() { listener.onTpmsLine(frame); }
                });
            }
        } catch (IOException ignored) {
            // stop() closes the stream.
        } finally {
            source.destroy();
            if (process == source) process = null;
        }
    }

    private static boolean isRecent(String line) {
        String trimmed = line.trim();
        int end = trimmed.indexOf(' ');
        if (end <= 0) return false;
        try {
            double seconds = Double.parseDouble(trimmed.substring(0, end));
            return Math.abs(System.currentTimeMillis() - seconds * 1000.0) <= MAX_LINE_AGE_MS;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
