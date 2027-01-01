package com.scubydrive.launcher.model;

/** Pure Java responsive layout, typography scale, and RAM-tier budget calculator. */
public final class ResponsiveMetrics {
    /** From this width the header shows the Bluetooth status. */
    public static final int HEADER_STATUS_MIN_DP = 640;

    public final int widthDp;
    public final int heightDp;
    public final boolean landscape;
    public final boolean twoPane;
    public final int appGridColumns;
    public final int minTouchTargetDp;
    public final int outerPaddingDp;
    public final int gapDp;
    public final int cardRadiusDp;
    public final int dockHeightDp;
    public final float textScale;
    public final int wallpaperMaxPx;
    public final boolean compactHeight;

    private ResponsiveMetrics(int widthDp, int heightDp, boolean landscape, boolean twoPane,
                              int appGridColumns, int minTouchTargetDp, int outerPaddingDp,
                              int gapDp, int cardRadiusDp, int dockHeightDp,
                              float textScale, int wallpaperMaxPx, boolean compactHeight) {
        this.widthDp = widthDp;
        this.heightDp = heightDp;
        this.landscape = landscape;
        this.twoPane = twoPane;
        this.appGridColumns = appGridColumns;
        this.minTouchTargetDp = minTouchTargetDp;
        this.outerPaddingDp = outerPaddingDp;
        this.gapDp = gapDp;
        this.cardRadiusDp = cardRadiusDp;
        this.dockHeightDp = dockHeightDp;
        this.textScale = textScale;
        this.wallpaperMaxPx = wallpaperMaxPx;
        this.compactHeight = compactHeight;
    }

    public static ResponsiveMetrics compute(int widthDp, int heightDp, int planMinTouchDp,
                                            String resourceTier, boolean largeFont) {
        int safeW = Math.max(320, widthDp);
        int safeH = Math.max(320, heightDp);
        boolean landscape = safeW >= safeH;
        float aspect = (float) Math.max(safeW, safeH) / (float) Math.min(safeW, safeH);
        boolean twoPane = landscape && safeW >= 680 && aspect >= 1.30f;
        boolean compactHeight = safeH < 520;

        int cols;
        if (landscape && safeW >= 780) {
            cols = 4;
        } else if (landscape && safeW >= 560) {
            cols = 4;
        } else {
            cols = 2;
        }

        int baseTouch = Math.max(48, planMinTouchDp);
        int minTouch = (safeW >= 960 && safeH >= 580) ? Math.max(baseTouch, 56) : baseTouch;

        int pad = safeW >= 1000 ? 14 : (safeW >= 700 ? 12 : 10);
        int gap = safeW >= 1000 ? 14 : (safeW >= 700 ? 10 : 8);
        int radius = safeW >= 1000 ? 24 : 20;
        int dockH = compactHeight ? 54 : (safeH >= 680 ? 72 : 60);

        float bucketScale = (safeW >= 1100 && safeH >= 680) ? 1.06f
                : (safeW >= 820 ? 0.96f : (safeW >= 640 ? 0.88f : 0.84f));
        float textScale = bucketScale * (largeFont ? 1.14f : 1.0f);

        int maxWallPx;
        if ("lite".equals(resourceTier)) {
            maxWallPx = 800;
        } else if ("standard".equals(resourceTier)) {
            maxWallPx = 1600;
        } else {
            maxWallPx = 1280;
        }

        return new ResponsiveMetrics(safeW, safeH, landscape, twoPane, cols, minTouch,
                pad, gap, radius, dockH, textScale, maxWallPx, compactHeight);
    }

    /** Extra type scale for text-only screens on tall displays, where default sizes leave cards mostly empty. */
    public float roomyScale() {
        return twoPane && heightDp >= 680 ? 1.55f : 1f;
    }

    public static int computeSampleSize(int srcW, int srcH, int reqMaxPx) {
        int sample = 1;
        int largest = Math.max(srcW, srcH);
        int target = Math.max(256, reqMaxPx);
        while (largest / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }

    public float sp(float baseSp) {
        return Math.max(11f, baseSp * textScale);
    }
}
