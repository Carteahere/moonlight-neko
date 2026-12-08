package com.limelight.utils;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.view.View;

import java.io.File;

public class WallpaperHelper {
    private static final String WALLPAPER_PREF_KEY = "custom_wallpaper";

    private static Bitmap cachedBitmap;
    private static String cachedPath;
    private static long cachedLastModified;

    private WallpaperHelper() {
    }

    public static String getWallpaperPath(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getString(WALLPAPER_PREF_KEY, "");
    }

    public static File getWallpaperFile(Context context) {
        String path = getWallpaperPath(context);
        if (path.isEmpty()) {
            return null;
        }
        File file = new File(path);
        return file.exists() ? file : null;
    }

    /**
     * Applies the custom wallpaper as the window background of the activity.
     * A dedicated drawable center-crops the bitmap to the current window bounds,
     * so rotating or resizing the window never stretches the image.
     */
    public static void applyWallpaper(final Activity activity) {
        File file = getWallpaperFile(activity);
        if (file == null) {
            return;
        }

        String path = file.getAbsolutePath();
        long lastModified = file.lastModified();
        if (cachedBitmap != null && !cachedBitmap.isRecycled()
                && path.equals(cachedPath) && lastModified == cachedLastModified) {
            setWindowBackground(activity, cachedBitmap);
            return;
        }

        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        int targetWidth = metrics.widthPixels;
        int targetHeight = metrics.heightPixels;
        if (targetWidth <= 0 || targetHeight <= 0) {
            return;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return;
        }

        // Sample the image to roughly screen size to limit memory usage
        int requiredSize = Math.max(targetWidth, targetHeight);
        options.inSampleSize = calculateInSampleSize(options, requiredSize, requiredSize);
        options.inJustDecodeBounds = false;
        Bitmap decoded = BitmapFactory.decodeFile(path, options);
        if (decoded == null) {
            return;
        }

        cachedBitmap = decoded;
        cachedPath = path;
        cachedLastModified = lastModified;
        setWindowBackground(activity, decoded);
    }

    private static void setWindowBackground(Activity activity, Bitmap bitmap) {
        // The window background fills the whole screen, including the areas
        // behind the status and navigation bars.
        activity.getWindow().setBackgroundDrawable(new CenterCropDrawable(bitmap));

        // Let the window background show through the activity content views
        View content = activity.findViewById(android.R.id.content);
        if (content != null) {
            content.setBackground(null);
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        int height = options.outHeight;
        int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    private static class CenterCropDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        private final Bitmap bitmap;
        private final RectF destination = new RectF();

        CenterCropDrawable(Bitmap bitmap) {
            this.bitmap = bitmap;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            int width = bounds.width();
            int height = bounds.height();
            if (width <= 0 || height <= 0 || bitmap.isRecycled()) {
                return;
            }

            float scale = Math.max(width / (float) bitmap.getWidth(),
                    height / (float) bitmap.getHeight());
            float drawWidth = bitmap.getWidth() * scale;
            float drawHeight = bitmap.getHeight() * scale;
            float left = bounds.left + (width - drawWidth) / 2f;
            float top = bounds.top + (height - drawHeight) / 2f;
            destination.set(left, top, left + drawWidth, top + drawHeight);

            int saveCount = canvas.save();
            canvas.clipRect(bounds);
            canvas.drawBitmap(bitmap, null, destination, paint);
            canvas.restoreToCount(saveCount);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return bitmap.hasAlpha() ? PixelFormat.TRANSLUCENT : PixelFormat.OPAQUE;
        }
    }
}
