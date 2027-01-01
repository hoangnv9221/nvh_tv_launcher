package com.gathin.tvhome;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** The drop shadow under the text that sits straight on the wallpaper, so it reads over a bright picture. */
final class TextShadow {
    private TextShadow() { }

    /** Every text in {@code view}. Its groups stop clipping, or the shadow would end at each text's own edge. */
    static void apply(View view) {
        if (view instanceof TextView) {
            float dp = view.getResources().getDisplayMetrics().density;
            TextView text = (TextView) view;
            text.setShadowLayer(3 * dp, dp, 1.5f * dp, 0xD9000000);
            // A dimmed white lets the picture and its own shadow show through the letters: at least 90% opaque.
            int color = text.getCurrentTextColor();
            if (color >>> 24 < 0xE6) text.setTextColor(0xE6000000 | color & 0xFFFFFF);
            // A text with a shadow fades through an offscreen buffer the size of the view, which cuts the shadow off.
            view.forceHasOverlappingRendering(false);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            group.setClipChildren(false);
            group.setClipToPadding(false);
            for (int i = 0; i < group.getChildCount(); i++) apply(group.getChildAt(i));
        }
    }
}
