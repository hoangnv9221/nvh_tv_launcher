package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import java.io.File;

/**
 * Banners the owner chose for app tiles (hold OK on a tile > Change banner): one copy per package in the launcher's
 * own files, so a banner stays when the original picture is deleted or the drive is unplugged.
 */
final class AppBanners {
    /** Saved size: 16:9, sharp on the largest tile with its focus zoom at 1080p. */
    static final int WIDTH = 640, HEIGHT = 360;

    /** A banner was saved since Home last built its tiles; Home reads and clears it when it resumes. */
    static volatile boolean changed;

    private AppBanners() { }

    static File file(Context ctx, String pkg) {
        return new File(new File(ctx.getFilesDir(), "banners"), pkg + ".webp");
    }

    static boolean has(Context ctx, String pkg) {
        return file(ctx, pkg).isFile();
    }

    /** The owner's banner for this package, or null for none or a file that does not decode. */
    static Drawable load(Context ctx, String pkg) {
        File file = file(ctx, pkg);
        if (!file.isFile()) return null;
        Bitmap bitmap = BitmapFactory.decodeFile(file.getPath());
        return bitmap == null ? null : new BitmapDrawable(ctx.getResources(), bitmap);
    }

    /** Back to the app's own banner. */
    static boolean remove(Context ctx, String pkg) {
        return file(ctx, pkg).delete();
    }
}
