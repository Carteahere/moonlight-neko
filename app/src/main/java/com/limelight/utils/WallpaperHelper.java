package com.limelight.utils;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;

import java.io.File;

public class WallpaperHelper {
    private static final String WALLPAPER_PREF_KEY = "custom_wallpaper";

    private static Bitmap cachedBitmap;
    private static String cachedPath;
    private static long cachedLastModified;
    private static int cachedWidth;
    private static int cachedHeight;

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
     * The image keeps its aspect ratio and is center-cropped to the current
     * window aspect ratio instead of being stretched.
     */
    public static void applyWallpaper(final Activity activity) {
        File file = getWallpaperFile(activity);
        if (file == null) {
            return;
        }

        View decor = activity.getWindow().getDecorView();
        int targetWidth = decor.getWidth();
        int targetHeight = decor.getHeight();
        if (targetWidth <= 0 || targetHeight <= 0) {
            DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            targetWidth = metrics.widthPixels;
            targetHeight = metrics.heightPixels;
        }
        if (targetWidth <= 0 || targetHeight <= 0) {
            return;
        }

        String path = file.getAbsolutePath();
        long lastModified = file.lastModified();
        if (cachedBitmap != null && path.equals(cachedPath)
                && lastModified == cachedLastModified
                && targetWidth == cachedWidth && targetHeight == cachedHeight) {
            setWindowBackground(activity, cachedBitmap);
            return;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return;
        }

        // Sample the image to roughly screen size to limit memory usage
        options.inSampleSize = calculateInSampleSize(options, targetWidth, targetHeight);
        options.inJustDecodeBounds = false;
        Bitmap decoded = BitmapFactory.decodeFile(path, options);
        if (decoded == null) {
            return;
        }

        Bitmap wallpaper = centerCropAndScale(decoded, targetWidth, targetHeight);
        if (wallpaper != decoded) {
            decoded.recycle();
        }

        cachedBitmap = wallpaper;
        cachedPath = path;
        cachedLastModified = lastModified;
        cachedWidth = targetWidth;
        cachedHeight = targetHeight;
        setWindowBackground(activity, wallpaper);
    }

    private static Bitmap centerCropAndScale(Bitmap source, int targetWidth, int targetHeight) {
        int sourceWidth = source.getWidth();
        int sourceHeight = source.getHeight();
        if (sourceWidth <= 0 || sourceHeight <= 0) {
            return source;
        }

        // Crop the largest centered rectangle that matches the target aspect ratio
        float targetRatio = (float) targetWidth / (float) targetHeight;
        float sourceRatio = (float) sourceWidth / (float) sourceHeight;

        int cropWidth;
        int cropHeight;
        if (sourceRatio > targetRatio) {
            cropHeight = sourceHeight;
            cropWidth = Math.round(sourceHeight * targetRatio);
        }
        else {
            cropWidth = sourceWidth;
            cropHeight = Math.round(sourceWidth / targetRatio);
        }
        cropWidth = Math.max(1, Math.min(cropWidth, sourceWidth));
        cropHeight = Math.max(1, Math.min(cropHeight, sourceHeight));

        int cropX = (sourceWidth - cropWidth) / 2;
        int cropY = (sourceHeight - cropHeight) / 2;

        Bitmap cropped = source;
        if (cropWidth != sourceWidth || cropHeight != sourceHeight) {
            cropped = Bitmap.createBitmap(source, cropX, cropY, cropWidth, cropHeight);
        }

        if (cropped.getWidth() == targetWidth && cropped.getHeight() == targetHeight) {
            return cropped;
        }

        Bitmap scaled = Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true);
        if (cropped != source && cropped != scaled) {
            cropped.recycle();
        }
        return scaled;
    }

    private static void setWindowBackground(Activity activity, Bitmap bitmap) {
        // The window background fills the whole screen at the screen's aspect
        // ratio, including the areas behind the status and navigation bars.
        BitmapDrawable drawable = new BitmapDrawable(activity.getResources(), bitmap);
        drawable.setGravity(Gravity.FILL);
        activity.getWindow().setBackgroundDrawable(drawable);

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
}
