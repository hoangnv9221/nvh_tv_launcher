package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/**
 * A holiday or season theme's light drift behind the tiles: petals (pink peach and yellow apricot blossom ones), snow,
 * leaves (autumn or young green ones), fireflies or golden sparks. It
 * plays for {@link #DURATION_MS} after Home appears, fading in and out, and then stops drawing altogether. Takes no
 * focus and allocates nothing per frame.
 */
final class DriftView extends View {
    static final int PETALS = 0, SNOW = 1, LEAVES = 2, FIREFLIES = 3, SPARKS = 4, YOUNG_LEAVES = 5;

    static final long DURATION_MS = 10_000;
    private static final int COUNT = 26;
    private static final double TAU = 2 * Math.PI;
    private static final int[][] COLORS = {
            // Pink peach and yellow apricot in turn: even ones are peach, odd ones apricot, which picks their shape.
            {0xFFFFC2D4, 0xFFFFD83A, 0xFFFF9DB8, 0xFFFFC91F, 0xFFFFDDE6, 0xFFFFE566},
            {0xFFFFFFFF, 0xFFE4F1FF},
            {0xFFE08A3A, 0xFFC9622B, 0xFFE8B04A},
            {0xFFE9FF9A, 0xFFFFE98A},
            {0xFFFFD66B, 0xFFFFEBB0},
            {0xFFA6E05A, 0xFF7CC644, 0xFFD6F58C},
    };

    private final int kind;
    private final float density;
    private final Path shape = new Path();
    private final Path apricot; // the second petal shape, for PETALS only
    private final Paint[] paints;
    private final float[] x = new float[COUNT], y = new float[COUNT], speed = new float[COUNT], size = new float[COUNT],
            sway = new float[COUNT], phase = new float[COUNT], spin = new float[COUNT];
    private long start;
    private boolean playing;

    DriftView(Context context, int kind) {
        super(context);
        this.kind = kind;
        density = context.getResources().getDisplayMetrics().density;
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paints = new Paint[COLORS[kind].length];
        for (int i = 0; i < paints.length; i++) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            int color = COLORS[kind][i];
            // Round, soft-edged dots in a unit circle; petals and leaves are flat shapes.
            if (glows()) {
                p.setShader(new RadialGradient(0, 0, 1, new int[]{color, color, color & 0xFFFFFF},
                        new float[]{0, kind == SNOW ? 0.45f : 0.2f, 1}, Shader.TileMode.CLAMP));
            } else {
                p.setColor(color);
            }
            paints[i] = p;
        }
        if (kind == PETALS) {
            shape.moveTo(0, 1);
            shape.cubicTo(-0.9f, 0.4f, -0.8f, -0.8f, -0.15f, -0.95f);
            shape.lineTo(0, -0.72f);
            shape.lineTo(0.15f, -0.95f);
            shape.cubicTo(0.8f, -0.8f, 0.9f, 0.4f, 0, 1);
            // Apricot blossom: a round fan on a narrow base, a wavy top edge and no notch.
            apricot = new Path();
            apricot.moveTo(0, 1);
            apricot.cubicTo(-0.2f, 0.65f, -0.85f, 0.25f, -0.82f, -0.35f);
            apricot.cubicTo(-0.8f, -0.8f, -0.55f, -1f, -0.3f, -0.86f);
            apricot.cubicTo(-0.15f, -0.78f, -0.12f, -0.95f, 0, -0.95f);
            apricot.cubicTo(0.12f, -0.95f, 0.15f, -0.78f, 0.3f, -0.86f);
            apricot.cubicTo(0.55f, -1f, 0.8f, -0.8f, 0.82f, -0.35f);
            apricot.cubicTo(0.85f, 0.25f, 0.2f, 0.65f, 0, 1);
            apricot.close();
        } else {
            apricot = null;
            shape.moveTo(0, -1);
            shape.cubicTo(0.75f, -0.45f, 0.6f, 0.45f, 0.05f, 0.8f);
            shape.lineTo(0.08f, 1.15f);
            shape.lineTo(-0.06f, 1.15f);
            shape.lineTo(-0.05f, 0.8f);
            shape.cubicTo(-0.6f, 0.45f, -0.75f, -0.45f, 0, -1);
        }
        shape.close();
    }

    private boolean glows() {
        return kind == SNOW || kind == FIREFLIES || kind == SPARKS;
    }

    void play() {
        Random random = new Random();
        for (int i = 0; i < COUNT; i++) {
            x[i] = (i + random.nextFloat()) / COUNT;
            y[i] = random.nextFloat();
            float depth = random.nextFloat();
            speed[i] = 0.04f + 0.05f * depth;            // screen heights a second
            size[i] = (glows() ? 2f + 3f * depth : 4.5f + 4.5f * depth) * density;
            sway[i] = (8 + random.nextFloat() * 18) * density;
            phase[i] = random.nextFloat() * (float) TAU;
            spin[i] = (random.nextFloat() - 0.5f) * 70;
        }
        start = SystemClock.uptimeMillis();
        playing = true;
        invalidate();
    }

    void stop() {
        playing = false;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!playing) return;
        long elapsed = SystemClock.uptimeMillis() - start;
        if (elapsed >= DURATION_MS) {
            playing = false;
            return;
        }
        float secs = elapsed / 1000f, left = (DURATION_MS - elapsed) / 1000f;
        float fade = Math.min(1, Math.min(secs / 1.2f, left / 2.5f));
        int w = getWidth(), h = getHeight();
        float margin = 16 * density;
        // Fireflies and sparks rise, everything else falls.
        int direction = kind == FIREFLIES || kind == SPARKS ? -1 : 1;
        for (int i = 0; i < COUNT; i++) {
            float progress = y[i] + direction * speed[i] * secs;
            progress -= (float) Math.floor(progress);
            double swing = TAU * 0.16 * secs + phase[i];
            float px = x[i] * w + sway[i] * (float) Math.sin(swing);
            float py = progress * (h + 2 * margin) - margin;
            float alpha = fade * 0.75f;
            if (kind == FIREFLIES || kind == SPARKS) alpha *= 0.55f + 0.45f * (float) Math.sin(3 * swing);
            Paint paint = paints[i % paints.length];
            paint.setAlpha(Math.round(255 * alpha));
            int save = canvas.save();
            canvas.translate(px, py);
            if (glows()) {
                canvas.scale(size[i], size[i]);
                canvas.drawCircle(0, 0, 1, paint);
            } else {
                canvas.rotate(phase[i] * 57 + spin[i] * secs);
                // Turning over as it falls: never quite edge-on, which would flicker.
                canvas.scale(size[i] * (0.45f + 0.55f * Math.abs((float) Math.cos(1.3f * secs + phase[i]))), size[i]);
                canvas.drawPath(kind == PETALS && i % 2 == 1 ? apricot : shape, paint);
            }
            canvas.restoreToCount(save);
        }
        postInvalidateOnAnimation();
    }
}
