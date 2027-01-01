package com.gathin.tvhome;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.ExifInterface;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Launcher settings > Wallpaper > Choose from the TV's storage: every picture Android's media index knows, USB
 * drives included, newest first, as a grid for the remote. OK copies the picture, cropped to 1080p, into the
 * launcher's own files, so it stays when the original is deleted or the drive is unplugged. With
 * {@link #EXTRA_BANNER_FOR} the picture becomes that package's tile banner instead (AppBanners).
 */
public final class WallpaperBrowserActivity extends Activity {
    /** Package whose tile banner is being chosen; absent for the wallpaper. */
    static final String EXTRA_BANNER_FOR = "banner_for";

    private static final int COLUMNS = 5;
    private static final int MAX_PICTURES = 500;
    private static final int WIDTH = 1920, HEIGHT = 1080;
    private static final String[] FOLDERS = {
            Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_DCIM};

    private static final class Picture {
        final Uri uri;
        final String name;

        Picture(Uri uri, String name) {
            this.uri = uri;
            this.name = name;
        }
    }

    private final List<Picture> pictures = new ArrayList<>();
    private final ExecutorService work = Executors.newFixedThreadPool(2);
    private final LruCache<Uri, Bitmap> thumbnails = new LruCache<Uri, Bitmap>(12 * 1024 * 1024) {
        @Override
        protected int sizeOf(Uri key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private RecyclerView grid;
    private TextView message;
    private View allow;
    private boolean asked;
    private boolean saving;
    private String bannerFor;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_wallpaper_browser);
        bannerFor = getIntent().getStringExtra(EXTRA_BANNER_FOR);
        if (bannerFor != null) {
            ((TextView) findViewById(R.id.browserTitle)).setText(R.string.tile_change_banner);
            View ownBanner = findViewById(R.id.browserDefaultBanner);
            if (AppBanners.has(this, bannerFor)) ownBanner.setVisibility(View.VISIBLE);
            ownBanner.setOnClickListener(v -> {
                if (saving) return;
                if (AppBanners.remove(this, bannerFor)) AppBanners.changed = true;
                finish();
            });
        }
        message = findViewById(R.id.browserMessage);
        allow = findViewById(R.id.browserAllow);
        allow.setOnClickListener(v -> ask());
        grid = findViewById(R.id.browserGrid);
        grid.setLayoutManager(new GridLayoutManager(this, COLUMNS));
        grid.setAdapter(new Pictures());
        asked = state != null;
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (checkSelfPermission(permission()) == PackageManager.PERMISSION_GRANTED) {
            allow.setVisibility(View.GONE);
            load(true);
        } else if (!asked) {
            ask();
        } else {
            showDenied();
        }
    }

    private static String permission() {
        return Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private void ask() {
        // After a second refusal Android stops showing its prompt: only the app's settings page can allow it then.
        if (asked && !shouldShowRequestPermissionRationale(permission())) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
                return;
            } catch (RuntimeException ignored) {
                // no such page on this TV: ask again
            }
        }
        asked = true;
        requestPermissions(new String[]{permission()}, 1);
    }

    @Override
    public void onRequestPermissionsResult(int request, @NonNull String[] permissions, @NonNull int[] results) {
        if (results.length == 0) return;
        if (results[0] == PackageManager.PERMISSION_GRANTED) {
            allow.setVisibility(View.GONE);
            load(true);
        } else {
            showDenied();
        }
    }

    private void showDenied() {
        message.setText(R.string.wallpaper_browse_denied);
        message.setVisibility(View.VISIBLE);
        allow.setVisibility(View.VISIBLE);
        allow.requestFocus();
    }

    /** Lists the index, then has Android index the usual folders and lists again: a file pushed over ADB may be new to it. */
    private void load(boolean scan) {
        work.execute(() -> {
            List<Picture> found = query();
            runOnUiThread(() -> show(found, !scan));
            if (scan) scan();
        });
    }

    private void scan() {
        List<String> paths = new ArrayList<>();
        for (String folder : FOLDERS) {
            File dir = Environment.getExternalStoragePublicDirectory(folder);
            paths.add(dir.getPath());
            // Before Android 10 a folder is not scanned recursively, so its files are named one by one.
            File[] files = dir.listFiles();
            if (files != null) for (File file : files) if (file.isFile() && paths.size() < MAX_PICTURES) paths.add(file.getPath());
        }
        int[] left = {paths.size()};
        MediaScannerConnection.scanFile(getApplicationContext(), paths.toArray(new String[0]), null, (path, uri) -> {
            synchronized (left) {
                if (--left[0] > 0) return;
            }
            runOnUiThread(() -> {
                if (!isDestroyed()) load(false);
            });
        });
    }

    private List<Picture> query() {
        List<Picture> found = new ArrayList<>();
        Uri images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] columns = {MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME};
        try (Cursor c = getContentResolver().query(images, columns, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext() && found.size() < MAX_PICTURES) {
                String name = c.getString(1);
                found.add(new Picture(ContentUris.withAppendedId(images, c.getLong(0)), name == null ? "" : name));
            }
        } catch (RuntimeException ignored) {
            // the index is not ready (storage still mounting): show what there is
        }
        return found;
    }

    private void show(List<Picture> found, boolean complete) {
        if (isDestroyed()) return;
        boolean same = found.size() == pictures.size();
        for (int i = 0; same && i < found.size(); i++) same = found.get(i).uri.equals(pictures.get(i).uri);
        if (!same) {
            pictures.clear();
            pictures.addAll(found);
            grid.getAdapter().notifyDataSetChanged();
            grid.scrollToPosition(0);
            grid.post(() -> {
                View first = grid.getChildAt(0);
                if (first != null) first.requestFocus();
            });
        }
        boolean empty = pictures.isEmpty() && complete;
        message.setText(R.string.wallpaper_browse_empty);
        message.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void choose(Picture picture) {
        if (saving) return;
        saving = true;
        work.execute(() -> {
            boolean saved = bannerFor == null
                    ? save(picture.uri, Config.myWallpaper(this), WIDTH, HEIGHT, false)
                    : save(picture.uri, AppBanners.file(this, bannerFor), AppBanners.WIDTH, AppBanners.HEIGHT, true);
            if (saved && bannerFor != null) AppBanners.changed = true;
            runOnUiThread(() -> {
                saving = false;
                if (isDestroyed()) return;
                if (saved) {
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(this, R.string.wallpaper_browse_failed, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /**
     * Writes the picture, upright and cropped to width x height, over the previous one; false leaves that untouched.
     * A banner keeps its transparent parts, where the tile's card shows through; a wallpaper gets black there.
     */
    private boolean save(Uri uri, File target, int width, int height, boolean banner) {
        File temp = new File(target.getPath() + ".tmp");
        try {
            File dir = target.getParentFile();
            if (dir != null && !dir.isDirectory() && !dir.mkdirs()) return false;
            Bitmap source = decode(uri, width, height);
            if (source == null) return false;
            Matrix turn = orientation(uri);
            Matrix place = place(source.getWidth(), source.getHeight(), turn, width, height, banner && source.hasAlpha());
            Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            if (!banner) canvas.drawColor(0xFF000000);   // under a transparent PNG
            else out.setHasAlpha(source.hasAlpha());
            canvas.drawBitmap(source, place, new Paint(Paint.FILTER_BITMAP_FLAG));
            source.recycle();
            try (FileOutputStream stream = new FileOutputStream(temp)) {
                if (!out.compress(banner ? Bitmap.CompressFormat.WEBP : Bitmap.CompressFormat.JPEG, 90, stream)) return false;
            }
            out.recycle();
            return temp.renameTo(target);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return false;
        } finally {
            temp.delete();
        }
    }

    /** The picture turned upright, then scaled and centred so it covers toWidth x toHeight, or fits inside (a cut-out logo). */
    private static Matrix place(int width, int height, Matrix turn, int toWidth, int toHeight, boolean fit) {
        android.graphics.RectF box = new android.graphics.RectF(0, 0, width, height);
        Matrix m = new Matrix(turn);
        m.mapRect(box);
        float across = toWidth / box.width(), down = toHeight / box.height();
        float scale = fit ? Math.min(across, down) : Math.max(across, down);
        m.postTranslate(-box.centerX(), -box.centerY());
        m.postScale(scale, scale);
        m.postTranslate(toWidth / 2f, toHeight / 2f);
        return m;
    }

    /** Phones store a photo as the sensor saw it and note how to turn it. */
    private Matrix orientation(Uri uri) {
        Matrix m = new Matrix();
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return m;
            switch (new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.setScale(-1, 1); break;
                case ExifInterface.ORIENTATION_ROTATE_180: m.setRotate(180); break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.setScale(1, -1); break;
                case ExifInterface.ORIENTATION_TRANSPOSE: m.setRotate(90); m.postScale(-1, 1); break;
                case ExifInterface.ORIENTATION_ROTATE_90: m.setRotate(90); break;
                case ExifInterface.ORIENTATION_TRANSVERSE: m.setRotate(-90); m.postScale(-1, 1); break;
                case ExifInterface.ORIENTATION_ROTATE_270: m.setRotate(270); break;
                default: break;
            }
        } catch (IOException | RuntimeException ignored) {
            // no EXIF: upright as stored
        }
        return m;
    }

    /** Sampled down in powers of two while it still covers width x height either way up. */
    private Bitmap decode(Uri uri, int width, int height) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;
        int shortSide = Math.min(options.outWidth, options.outHeight), longSide = Math.max(options.outWidth, options.outHeight);
        // Whichever way EXIF turns it, both sides stay large enough for a sharp crop; a panorama is kept in bounds.
        options.inSampleSize = Math.max(
                Math.min(WallpaperSize.sampleSize(options.outWidth, options.outHeight, width, height),
                        WallpaperSize.sampleSize(options.outHeight, options.outWidth, width, height)),
                WallpaperSize.accepted(longSide, shortSide) ? 1 : 2);
        while (!WallpaperSize.accepted(longSide / options.inSampleSize, shortSide / options.inSampleSize)) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        options.inPreferredColorSpace = android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB);
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    private Bitmap thumbnail(Uri uri) {
        try {
            if (Build.VERSION.SDK_INT >= 29) return getContentResolver().loadThumbnail(uri, new android.util.Size(320, 180), null);
            return decode(uri, 320, 180);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        work.shutdown();
    }

    private final class Pictures extends RecyclerView.Adapter<Pictures.Holder> {
        final class Holder extends RecyclerView.ViewHolder {
            final ImageView image = itemView.findViewById(R.id.picture);
            final TextView name = itemView.findViewById(R.id.pictureName);
            volatile Uri shown;

            Holder(View view) {
                super(view);
                view.setOnClickListener(v -> {
                    int at = getBindingAdapterPosition();
                    if (at >= 0) choose(pictures.get(at));
                });
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wallpaper, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Picture picture = pictures.get(position);
            holder.name.setText(picture.name);
            holder.shown = picture.uri;
            Bitmap ready = thumbnails.get(picture.uri);
            holder.image.setImageBitmap(ready);
            if (ready != null) return;
            work.execute(() -> {
                if (!picture.uri.equals(holder.shown)) return;   // scrolled past before its turn
                Bitmap bitmap = thumbnail(picture.uri);
                if (bitmap == null) return;
                thumbnails.put(picture.uri, bitmap);
                runOnUiThread(() -> {
                    if (picture.uri.equals(holder.shown)) holder.image.setImageBitmap(bitmap);
                });
            });
        }

        @Override
        public int getItemCount() {
            return pictures.size();
        }
    }
}
