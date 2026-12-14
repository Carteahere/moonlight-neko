package com.limelight.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.Base64;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class QrShareHelper {

    public static final String CONFIG_PREFIX = "moonlight-neko-config:";

    private QrShareHelper() {
    }

    public static String encodeConfig(String configJson) {
        byte[] input = configJson.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(input);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(input.length);
            byte[] buffer = new byte[1024];
            while (!deflater.finished()) {
                int count = deflater.deflate(buffer);
                out.write(buffer, 0, count);
            }
            String encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            return CONFIG_PREFIX + encoded;
        } finally {
            deflater.end();
        }
    }

    public static String decodeConfig(String payload) {
        if (payload == null || !payload.startsWith(CONFIG_PREFIX)) {
            return null;
        }
        String encoded = payload.substring(CONFIG_PREFIX.length());
        try {
            byte[] compressed = Base64.decode(encoded, Base64.NO_WRAP);
            Inflater inflater = new Inflater();
            try {
                inflater.setInput(compressed);
                ByteArrayOutputStream out = new ByteArrayOutputStream(compressed.length * 4);
                byte[] buffer = new byte[1024];
                while (!inflater.finished()) {
                    int count = inflater.inflate(buffer);
                    if (count == 0) {
                        break;
                    }
                    out.write(buffer, 0, count);
                }
                return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            } finally {
                inflater.end();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isConfigShare(String payload) {
        return payload != null && payload.startsWith(CONFIG_PREFIX);
    }

    public static Bitmap generateQrBitmap(String payload, int size) {
        return generateQrBitmap(payload, size, null);
    }

    public static Bitmap generateQrBitmap(String payload, int size, String label) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 1);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L);

            BitMatrix matrix = new MultiFormatWriter().encode(
                    payload, BarcodeFormat.QR_CODE, size, size, hints);
            int w = matrix.getWidth();
            int h = matrix.getHeight();

            int labelHeight = (label == null || label.isEmpty()) ? 0 : Math.round(size * 0.16f);
            Bitmap bitmap = Bitmap.createBitmap(w, h + labelHeight, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(Color.WHITE);

            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) {
                int offset = y * w;
                for (int x = 0; x < w; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            bitmap.setPixels(pixels, 0, w, 0, 0, w, h);

            if (labelHeight > 0) {
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setColor(Color.BLACK);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

                                float maxWidth = w * 0.9f;
                float textSize = size * 0.075f;
                paint.setTextSize(textSize);
                float measured = paint.measureText(label);
                if (measured > maxWidth) {
                    textSize = textSize * (maxWidth / measured);
                    paint.setTextSize(textSize);
                }

                Paint.FontMetrics fm = paint.getFontMetrics();
                float baseline = h + labelHeight / 2f
                        - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(label, w / 2f, baseline, paint);
            }
            return bitmap;
        } catch (Exception e) {
            return null;
        }
    }
}
