package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;

/**
 * The drop shadow under an icon that sits straight on the wallpaper, the counterpart of {@link TextShadow}. It is the
 * icon's own blurred silhouette, baked into a bitmap since a hardware canvas does not blur, and it is not drawn while
 * the icon is focused, on its white circle.
 */
final class IconShadow extends DrawableWrapper {
    private static final int COLOR = 0xD9000000;

    private final float dp;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final int[] offset = new int[2];
    private Bitmap shadow;
    private int width, height;
    private boolean activated;
    private boolean focused;
    private boolean baking;
    private int alpha = 255;

    private IconShadow(Drawable icon, float density) {
        super(icon);
        dp = density;
        paint.setColor(COLOR);
    }

    static Drawable of(Drawable icon, float density) {
        if (icon == null || icon instanceof IconShadow) return icon;
        // Wrapping gives the icon the wrapper's empty bounds, so take its own first.
        Rect bounds = new Rect(icon.getBounds());
        IconShadow result = new IconShadow(icon, density);
        result.setBounds(bounds);
        return result;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (!focused && !bounds.isEmpty()) {
            if (shadow == null || width != bounds.width() || height != bounds.height()) bake(bounds);
            canvas.drawBitmap(shadow, bounds.left + offset[0] + dp, bounds.top + offset[1] + 1.5f * dp, paint);
        }
        super.draw(canvas);
    }

    private void bake(Rect bounds) {
        width = bounds.width();
        height = bounds.height();
        Drawable icon = getDrawable();
        Bitmap source = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(source);
        canvas.translate(-bounds.left, -bounds.top);
        // At full strength: a fade is applied to the shadow when it is drawn.
        baking = true;
        icon.setAlpha(255);
        icon.draw(canvas);
        icon.setAlpha(alpha);
        baking = false;
        Paint blur = new Paint();
        blur.setMaskFilter(new BlurMaskFilter(3 * dp, BlurMaskFilter.Blur.NORMAL));
        shadow = source.extractAlpha(blur, offset);
        source.recycle();
    }

    /** Always, so that focus reaches {@link #onStateChange} even for an icon that does not change with state. */
    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean nowFocused = false, nowActivated = false;
        for (int attr : state) {
            if (attr == android.R.attr.state_focused) nowFocused = true;
            if (attr == android.R.attr.state_activated) nowActivated = true;
        }
        boolean changed = super.onStateChange(state) || nowFocused != focused || nowActivated != activated;
        // An icon may change its shape when switched on (ic_signal), so the shadow is baked again.
        if (nowActivated != activated) shadow = null;
        focused = nowFocused;
        activated = nowActivated;
        return changed;
    }

    @Override
    public void setAlpha(int value) {
        alpha = value;
        paint.setAlpha((COLOR >>> 24) * value / 255);
        super.setAlpha(value);
    }

    @Override
    public void invalidateDrawable(Drawable who) {
        // Changing the alpha while baking must not ask for another frame from inside draw().
        if (!baking) super.invalidateDrawable(who);
    }
}
