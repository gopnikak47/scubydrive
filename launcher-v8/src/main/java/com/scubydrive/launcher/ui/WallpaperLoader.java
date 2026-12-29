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

/**
 * Memory-safe, asynchronous static wallpaper loader honoring launcher-plan.json RAM tiers.
 * Never blocks the first rendered frame.
 */
public final class WallpaperLoader {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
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
        if (resId == currentResId && target.getDrawable() != null) {
            return;
        }
        currentResId = resId;
        final int token = ++generation;
        final Context appCtx = context.getApplicationContext();

        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap bmp = decodeSampled(appCtx, resId, maxDimPx);
                if (bmp == null) return;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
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
