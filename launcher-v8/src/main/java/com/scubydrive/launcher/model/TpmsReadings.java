package com.scubydrive.launcher.model;

import java.util.Locale;

/**
 * Latest wheel values decoded from the receiver frames the installed TPMS app logs.
 * Frame: 55 AA 08 wheel pressure temperature flags xor. Values that stop arriving are dropped, never kept.
 */
public final class TpmsReadings {
    public static final String LOG_TAG = "TpmsDataSrcUsb";
    /** The receiver reports every wheel about every 2 seconds. */
    public static final long STALE_MS = 15000L;

    private static final String NO_VALUE = "—";
    private static final int FRAME_BYTES = 8;
    private static final int FLAG_LEAK = 0x08;
    private static final int FLAG_LOW_BATTERY = 0x10;
    private static final int FLAG_NO_SIGNAL = 0x20;
    private static final String[] WHEEL_NAMES = {"Trước trái", "Trước phải", "Sau trái", "Sau phải"};

    private final int[] kpa = new int[4];
    private final int[] flags = new int[4];
    private final long[] receivedAt = new long[4];
    private final boolean[] seen = new boolean[4];

    /** Decodes one log line; returns true when it held a valid frame for one of the four road wheels. */
    public boolean accept(String line, long nowMs) {
        int[] frame = parseFrame(line);
        if (frame == null) return false;
        int wheel = wheelIndex(frame[3]);
        if (wheel < 0) return false;
        kpa[wheel] = (int) (frame[4] * 3.44);
        flags[wheel] = frame[6];
        receivedAt[wheel] = nowMs;
        seen[wheel] = true;
        return true;
    }

    public CapabilityPolicy.TpmsSnapshot snapshot(long nowMs, boolean appInstalled) {
        String[] text = new String[4];
        boolean[] alert = new boolean[4];
        boolean any = false;
        String problem = null;
        int worst = 0;
        for (int i = 0; i < 4; i++) {
            text[i] = NO_VALUE;
            if (!seen[i] || nowMs - receivedAt[i] > STALE_MS) continue;
            any = true;
            boolean noSignal = (flags[i] & FLAG_NO_SIGNAL) != 0;
            if (!noSignal) text[i] = String.format(Locale.ROOT, "%d,%02d", kpa[i] / 100, kpa[i] % 100);
            int severity = (flags[i] & FLAG_LEAK) != 0 ? 3 : noSignal ? 2 : (flags[i] & FLAG_LOW_BATTERY) != 0 ? 1 : 0;
            alert[i] = severity > 0;
            if (severity > worst) {
                worst = severity;
                problem = WHEEL_NAMES[i] + (severity == 3 ? ": xì hơi" : severity == 2 ? ": mất sóng" : ": pin yếu");
            }
        }
        String status = !any ? CapabilityPolicy.tpmsStatusShort(appInstalled) : problem != null ? problem : "bar";
        return new CapabilityPolicy.TpmsSnapshot(any, status, text, alert);
    }

    private static int wheelIndex(int code) {
        switch (code) {
            case 0x00: return 0;
            case 0x01: return 1;
            case 0x10: return 2;
            case 0x11: return 3;
            default: return -1;
        }
    }

    private static int[] parseFrame(String line) {
        if (line == null) return null;
        int start = line.indexOf("55 AA 08 ");
        if (start < 0 || line.length() < start + FRAME_BYTES * 3 - 1) return null;
        int[] frame = new int[FRAME_BYTES];
        int xor = 0;
        for (int i = 0; i < FRAME_BYTES; i++) {
            int hi = Character.digit(line.charAt(start + i * 3), 16);
            int lo = Character.digit(line.charAt(start + i * 3 + 1), 16);
            if (hi < 0 || lo < 0) return null;
            frame[i] = hi * 16 + lo;
            if (i < FRAME_BYTES - 1) xor ^= frame[i];
        }
        return xor == frame[FRAME_BYTES - 1] ? frame : null;
    }
}
