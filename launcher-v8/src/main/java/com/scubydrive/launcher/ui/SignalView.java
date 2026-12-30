package com.scubydrive.launcher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.scubydrive.launcher.platform.NetworkStatus;

/** Wi-Fi fan or mobile bars. Faint when weak, amber without Internet, crossed out without a network. */
public final class SignalView extends View {
    private static final int FAINT = 0x4D;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private final NetworkStatus status;
    private final ThemePalette pal;

    public SignalView(Context context, NetworkStatus status, ThemePalette pal) {
        super(context);
        this.status = status;
        this.pal = pal;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float s = Math.min(getWidth(), getHeight());
        boolean none = status.kind == NetworkStatus.Kind.NONE;
        paint.setColor(none || status.online ? pal.textPrimary : pal.amberText);
        int level = none ? 0 : status.level;
        if (status.kind == NetworkStatus.Kind.MOBILE) {
            paint.setStyle(Paint.Style.FILL);
            float w = s * 0.15f;
            for (int i = 0; i < 4; i++) {
                float x = s * 0.11f + i * s * 0.21f;
                canvas.drawRoundRect(x, s * (0.68f - i * 0.17f), x + w, s * 0.88f, w / 3, w / 3, paint);
            }
            return;
        }
        float cx = s / 2f;
        float cy = s * 0.80f;
        float stroke = s * 0.105f;
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(level >= 1 ? 0xFF : FAINT);
        canvas.drawCircle(cx, cy, s * 0.085f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 1; i <= 3; i++) {
            float r = s * 0.20f * i;
            arc.set(cx - r, cy - r, cx + r, cy + r);
            paint.setAlpha(level > i ? 0xFF : FAINT);
            canvas.drawArc(arc, 228, 84, false, paint);
        }
        if (none) {
            paint.setAlpha(0xFF);
            canvas.drawLine(s * 0.20f, s * 0.16f, s * 0.80f, s * 0.86f, paint);
        }
    }
}
