package com.limelight.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 电脑封面图标：按设备名存放在内部存储 icons 目录下，
 * 扩展名由导入图片的格式决定（jpg/png/gif）。
 */
public final class ComputerIconHelper {
    public static final String ICONS_DIR = "icons";

    // 保存结果：成功 / 格式不支持 / 其他失败
    public static final int RESULT_OK = 0;
    public static final int RESULT_UNSUPPORTED = 1;
    public static final int RESULT_FAILED = 2;

    // 解码上限，防止超大图片占用过多内存
    private static final int MAX_SIDE = 4096;

    private static final String[] SUPPORTED_EXTENSIONS = {".jpg", ".png", ".gif"};

    private ComputerIconHelper() {
    }

    public static String getSafeName(String deviceName) {
        if (deviceName == null || deviceName.trim().isEmpty()) {
            return "pc";
        }
        return deviceName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    /** 返回该设备当前生效的封面文件，没有则返回 null。 */
    public static File getIconFile(Context context, String deviceName) {
        if (deviceName == null) {
            return null;
        }
        File dir = new File(context.getFilesDir(), ICONS_DIR);
        String base = getSafeName(deviceName);
        for (String ext : SUPPORTED_EXTENSIONS) {
            File file = new File(dir, base + ext);
            if (file.exists()) {
                return file;
            }
        }
        return null;
    }

    /**
     * 从系统图片选择器的 Uri 导入封面。
     * gif 原样保存；jpg/png 按 1:1 居中裁剪出最大分辨率后保存。
     */
    public static int saveIconFromUri(Context context, Uri uri, String deviceName) {
        try {
            String mimeType = context.getContentResolver().getType(uri);
            String pathName = uri.getLastPathSegment() == null ?
                    "" : uri.getLastPathSegment().toLowerCase();

            boolean isGif = (mimeType != null && mimeType.contains("gif")) || pathName.endsWith(".gif");
            boolean isJpg = (mimeType != null && (mimeType.contains("jpeg") || mimeType.contains("jpg")))
                    || pathName.endsWith(".jpg") || pathName.endsWith(".jpeg");
            boolean isPng = (mimeType != null && mimeType.contains("png")) || pathName.endsWith(".png");

            File dir = new File(context.getFilesDir(), ICONS_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                return RESULT_FAILED;
            }

            String base = getSafeName(deviceName);

            // 移除旧封面（不同扩展名的文件）
            for (String ext : SUPPORTED_EXTENSIONS) {
                File old = new File(dir, base + ext);
                if (old.exists() && !old.delete()) {
                    return RESULT_FAILED;
                }
            }

            if (isGif) {
                File target = new File(dir, base + ".gif");
                try (InputStream in = context.getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[8192];
                    int length;
                    while ((length = in.read(buffer)) > 0) {
                        out.write(buffer, 0, length);
                    }
                }
                return RESULT_OK;
            }

            if (!isJpg && !isPng) {
                return RESULT_UNSUPPORTED;
            }

            // 读取图片尺寸
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            InputStream boundsStream = context.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(boundsStream, null, options);
            if (boundsStream != null) {
                boundsStream.close();
            }
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                return RESULT_FAILED;
            }

            // 超大图先降采样，限制最长边
            options.inJustDecodeBounds = false;
            options.inSampleSize = 1;
            int maxSide = Math.max(options.outWidth, options.outHeight);
            while (maxSide / (options.inSampleSize * 2) >= MAX_SIDE) {
                options.inSampleSize *= 2;
            }

            InputStream decodeStream = context.getContentResolver().openInputStream(uri);
            Bitmap decoded = BitmapFactory.decodeStream(decodeStream, null, options);
            if (decodeStream != null) {
                decodeStream.close();
            }
            if (decoded == null) {
                return RESULT_FAILED;
            }

            // 1:1 居中裁剪最大分辨率
            int side = Math.min(decoded.getWidth(), decoded.getHeight());
            int left = (decoded.getWidth() - side) / 2;
            int top = (decoded.getHeight() - side) / 2;
            Bitmap cropped = Bitmap.createBitmap(decoded, left, top, side, side);

            boolean saveAsPng = isPng;
            File target = new File(dir, base + (saveAsPng ? ".png" : ".jpg"));
            try (OutputStream out = new FileOutputStream(target)) {
                cropped.compress(saveAsPng ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG,
                        100, out);
            }
            if (cropped != decoded) {
                decoded.recycle();
            }
            return RESULT_OK;
        }
        catch (Exception e) {
            return RESULT_FAILED;
        }
    }

    /** 按显示大小采样加载封面，gif 取第一帧。没有封面时返回 null。 */
    public static Bitmap loadIconBitmap(File iconFile, int requiredSize) {
        if (iconFile == null) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(iconFile.getAbsolutePath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null;
        }
        options.inSampleSize = 1;
        int maxSide = Math.max(options.outWidth, options.outHeight);
        while (maxSide / (options.inSampleSize * 2) >= requiredSize) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(iconFile.getAbsolutePath(), options);
    }
}
