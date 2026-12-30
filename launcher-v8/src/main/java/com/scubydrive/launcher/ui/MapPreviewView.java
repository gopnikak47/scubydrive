package com.scubydrive.launcher.ui;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.ResponsiveMetrics;

/**
 * Rounded automotive navigation map preview card backdrop:
 * - Layer 1: lightweight procedural MapSchematicView fallback (frame 1)
 * - Layer 2: original generated flat 2D dark/light urban navigation map render (async, cached, RGB_565)
 * - Layer 3: top/bottom contrast scrim for badge and CTA legibility
 * - Layer 4: subtle glass border rim above the map layer.
 * Zero copyrighted Google Maps tiles, zero network access, zero fake GPS data.
 */
public final class MapPreviewView extends FrameLayout {
    public MapPreviewView(Context context, ThemePalette pal, ResponsiveMetrics rm) {
        super(context);
        final float radiusPx = UiFactory.dp(context, rm.cardRadiusDp);

        if (Build.VERSION.SDK_INT >= 21) {
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx);
                }
            });
            setClipToOutline(true);
        }

        // Layer 1: instant schematic fallback matching map base palette
        addView(new MapSchematicView(context, pal.dark, rm.cardRadiusDp),
                new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Layer 2: original high-detail dark/light navigation map illustration
        ImageView mapImg = UiFactory.backdropImage(context);
        mapImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int resId = pal.dark ? R.drawable.map_preview_dark : R.drawable.map_preview_light;
        int maxPx = Math.min(rm.wallpaperMaxPx, 1024);
        WallpaperLoader.loadDrawableAsync(context, mapImg, resId, maxPx);
        addView(mapImg, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Layer 3: soft top + strong bottom gradient scrim for legible overlay text
        View scrim = new View(context);
        int[] colors = pal.dark
                ? new int[]{0x22080D11, 0x08080D11, 0xA8090F13, 0xEB070C0F}
                : new int[]{0x10FFFFFF, 0x00FFFFFF, 0xA8E8EFF0, 0xE6DCE6E8};
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        scrim.setBackground(gd);
        addView(scrim, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Layer 4: subtle glass border rim above the map layer
        View rim = new View(context);
        rim.setBackground(UiFactory.roundRect(context, 0x00000000, pal.cardStroke, 1f, rm.cardRadiusDp));
        addView(rim, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }
}
