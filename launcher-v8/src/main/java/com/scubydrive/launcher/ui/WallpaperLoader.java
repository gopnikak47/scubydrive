package com.scubydrive.launcher.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Memory-safe, asynchronous static wallpaper loader honoring launcher-plan.json RAM tiers.
 * Never blocks the first rendered frame.
 */
public final class WallpaperLoader {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int DRAWABLE_TAG_KEY = 0x5C0B1001;
    private static final Map<String, Bitmap> CACHE = new LinkedHashMap<String, Bitmap>(4, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Bitmap> eldest) {
            return size() > 8;
        }
    };

    private int currentResId = 0;
    private int generation = 0;

    public static int resIdFor(LauncherState.WallpaperId id) {
        if (id == LauncherState.WallpaperId.MOUNTAIN) return R.drawable.wallpaper_mountain;
        if (id == LauncherState.WallpaperId.ABSTRACT) return R.drawable.wallpaper_abstract;
        return R.drawable.wallpaper_coast;
    }

    public static String labelFor(LauncherState.WallpaperId id) {
        if (id == LauncherState.WallpaperId.MOUNTAIN) return "Đường núi hoàng hôn";
        if (id == LauncherState.WallpaperId.ABSTRACT) return "Tối giản trừu tượng";
        return "Bờ biển xanh";
    }

    public void loadInto(final Context context, final ImageView target,
                         LauncherState.WallpaperId id, final int maxDimPx) {
        final int resId = resIdFor(id);
        if (resId == currentResId) {
            return; // Already shown or already being decoded.
        }
        currentResId = resId;
        final int token = ++generation;
        final Context appCtx = context.getApplicationContext();

        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap bmp = decodeSampled(appCtx, resId, maxDimPx);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (bmp == null) {
                            if (token == generation) currentResId = 0; // Allow a later retry.
                            return;
                        }
                        if (token != generation) {
                            bmp.recycle();
                            return;
                        }
                        target.setImageBitmap(bmp);
                        target.setAlpha(0f);
                        target.animate().alpha(1f).setDuration(220L).start();
                    }
                });
            }
        }, "scuby-wall-loader");
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    public static void loadDrawableAsync(final Context context, final ImageView target,
                                         final int resId, final int maxDimPx) {
        final String key = resId + "@" + maxDimPx;
        target.setTag(DRAWABLE_TAG_KEY, key);

        Bitmap cached;
        synchronized (CACHE) {
            cached = CACHE.get(key);
        }
        if (cached != null && !cached.isRecycled()) {
            target.setImageBitmap(cached);
            target.setAlpha(1f);
            return;
        }

        final Context appCtx = context.getApplicationContext();
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap bmp = decodeSampled(appCtx, resId, maxDimPx);
                if (bmp == null) return;
                synchronized (CACHE) {
                    CACHE.put(key, bmp);
                }
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!key.equals(target.getTag(DRAWABLE_TAG_KEY)) || bmp.isRecycled()) {
                            return;
                        }
                        target.setImageBitmap(bmp);
                        target.setAlpha(0f);
                        target.animate().alpha(1f).setDuration(140L).start();
                    }
                });
            }
        }, "scuby-map-loader");
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    public static Bitmap decodeSampled(Context context, int resId, int maxDimPx) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(context.getResources(), resId, opts);
            opts.inSampleSize = ResponsiveMetrics.computeSampleSize(opts.outWidth, opts.outHeight, maxDimPx);
            opts.inJustDecodeBounds = false;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeResource(context.getResources(), resId, opts);
        } catch (OutOfMemoryError | RuntimeException err) {
            return null;
        }
    }
}
