package com.gathin.tvhome;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

/** The rows of a dropdown menu: Down on the last row goes to the first one, and Up on the first to the last. */
final class MenuRows extends LinearLayout {
    public MenuRows(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        int from = direction == FOCUS_UP || direction == FOCUS_DOWN ? indexOfChild(focused) : -1;
        if (from < 0) return super.focusSearch(focused, direction);
        boolean[] usable = new boolean[getChildCount()];
        for (int i = 0; i < usable.length; i++) {
            View child = getChildAt(i);
            usable[i] = child.getVisibility() == VISIBLE && child.isFocusable();
        }
        return getChildAt(next(usable, from, direction == FOCUS_DOWN ? 1 : -1));
    }

    /**
     * The nearest usable row after {@code from} in the direction of {@code step} (1 or -1), going round the ends.
     * Separators and hidden rows are not usable. Returns {@code from} when there is no other one.
     */
    static int next(boolean[] usable, int from, int step) {
        for (int i = 1; i <= usable.length; i++) {
            int index = Math.floorMod(from + step * i, usable.length);
            if (usable[index]) return index;
        }
        return from;
    }
}
