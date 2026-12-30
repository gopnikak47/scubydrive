package com.scubydrive.launcher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Original stylized schematic cartography canvas (zero third-party map imagery or tiles).
 * Serves strictly as a calm visual shortcut backdrop for launching an installed maps app.
 */
public final class MapSchematicView extends View {
    private final boolean dark;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF bounds = new RectF();
    private final float cornerRadiusPx;
    private Shader bottomScrim;

    public MapSchematicView(Context context, boolean dark, float cornerRadiusDp) {
        super(context);
        this.dark = dark;
        this.cornerRadiusPx = UiFactory.dp(context, cornerRadiusDp);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bounds.set(0, 0, w, h);
        clipPath.reset();
        clipPath.addRoundRect(bounds, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW);
        int scrimColor = dark ? 0xE60E1517 : 0xD8E8EFF0;
        bottomScrim = new LinearGradient(0, h * 0.55f, 0, h, 0x00000000, scrimColor, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int saved = canvas.save();
        canvas.clipPath(clipPath);

        // Base land surface
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(dark ? 0xFF15202B : 0xFFEDF1F2);
        canvas.drawRect(0, 0, w, h, paint);

        // Park polygon
        paint.setColor(dark ? 0xFF1A3D3B : 0xFFBDD8D0);
        Path park = new Path();
        park.moveTo(w * 0.62f, h * 0.24f);
        park.lineTo(w * 0.90f, h * 0.20f);
        park.lineTo(w * 0.96f, h * 0.72f);
        park.lineTo(w * 0.69f, h * 0.78f);
        park.close();
        canvas.drawPath(park, paint);

        // Water/lake accent
        paint.setColor(dark ? 0xFF153B54 : 0xFFA5C9DC);
        canvas.drawRoundRect(new RectF(w * 0.73f, h * 0.34f, w * 0.89f, h * 0.64f),
                w * 0.04f, w * 0.04f, paint);

        // Minor urban blocks grid
        paint.setColor(dark ? 0xFF233443 : 0xFFCDE0E3);
        float blockGap = Math.max(24f, w * 0.075f);
        for (float x = w * 0.06f; x < w * 0.62f; x += blockGap) {
            for (float y = h * 0.08f; y < h * 0.78f; y += blockGap * 0.78f) {
                canvas.drawRoundRect(new RectF(x, y, x + blockGap * 0.72f, y + blockGap * 0.50f),
                        6f, 6f, paint);
            }
        }

        // Secondary street network
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(Math.max(2f, w * 0.008f));
        paint.setColor(dark ? 0xFF344B5E : 0xFFFFFFFF);
        canvas.drawLine(0, h * 0.37f, w, h * 0.52f, paint);
        canvas.drawLine(w * 0.30f, 0, w * 0.42f, h, paint);
        canvas.drawLine(w * 0.52f, 0, w * 0.47f, h, paint);
        canvas.drawLine(w * 0.04f, h * 0.72f, w * 0.68f, h * 0.60f, paint);

        // Arterial highway corridor
        paint.setStrokeWidth(Math.max(5f, w * 0.022f));
        paint.setColor(dark ? 0xFF2B4852 : 0xFFB8CFD3);
        Path hwy = new Path();
        hwy.moveTo(w * 0.16f, 0);
        hwy.lineTo(w * 0.12f, h * 0.58f);
        hwy.lineTo(w * 0.09f, h);
        canvas.drawPath(hwy, paint);

        paint.setStrokeWidth(Math.max(2.5f, w * 0.009f));
        paint.setColor(dark ? 0xFF49BE92 : 0xFF1D6D5C);
        canvas.drawPath(hwy, paint);

        // Subtle roundabout ring
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(3f, w * 0.012f));
        paint.setColor(dark ? 0xFF3D586B : 0xFFFFFFFF);
        canvas.drawCircle(w * 0.56f, h * 0.45f, Math.min(w, h) * 0.07f, paint);

        // Planned schematic route chevron accent
        paint.setColor(dark ? 0xCC7DC8B4 : 0xB31D6D5C);
        paint.setStrokeWidth(Math.max(3.5f, w * 0.012f));
        Path route = new Path();
        route.moveTo(w * 0.41f, h * 0.76f);
        route.lineTo(w * 0.48f, h * 0.56f);
        route.lineTo(w * 0.56f, h * 0.45f);
        route.lineTo(w * 0.70f, h * 0.28f);
        canvas.drawPath(route, paint);

        // Subtle position dot
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dark ? 0x557DC8B4 : 0x451D6D5C);
        canvas.drawCircle(w * 0.48f, h * 0.56f, Math.min(w, h) * 0.068f, paint);
        paint.setColor(dark ? 0xFF7DC8B4 : 0xFF1D6D5C);
        canvas.drawCircle(w * 0.48f, h * 0.56f, Math.min(w, h) * 0.026f, paint);

        // Bottom contrast scrim for text legibility
        if (bottomScrim != null) {
            paint.setShader(bottomScrim);
            canvas.drawRect(0, h * 0.52f, w, h, paint);
            paint.setShader(null);
        }

        // Subtle outer border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(dark ? 0x26FFFFFF : 0x220E1B18);
        canvas.drawRoundRect(bounds, cornerRadiusPx, cornerRadiusPx, paint);

        canvas.restoreToCount(saved);
    }
}
