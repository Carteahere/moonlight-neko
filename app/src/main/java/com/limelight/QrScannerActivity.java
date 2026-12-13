package com.limelight;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

/**
 * QR scanner locked to portrait with an immersive, edge-to-edge preview.
 * Overrides the library's default landscape CaptureActivity and stretched
 * viewfinder by supplying a custom layout with a fixed square framing rect.
 */
public class QrScannerActivity extends CaptureActivity {

    private static final int REQUEST_PICK_IMAGE = 0x5C13;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Lock portrait before the superclass sets up the content view.
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        super.onCreate(savedInstanceState);

        // Immersive fullscreen: hide system/navigation bars and draw behind cutouts.
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        android.widget.ImageButton galleryButton = findViewById(R.id.qr_scan_from_gallery);
        galleryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_PICK,
                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                startActivityForResult(intent, REQUEST_PICK_IMAGE);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_IMAGE) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            decodeQrFromUri(data.getData());
        }
    }

    private void decodeQrFromUri(final android.net.Uri uri) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text = null;
                try {
                    android.graphics.Bitmap bitmap =
                            android.provider.MediaStore.Images.Media.getBitmap(
                                    getContentResolver(), uri);
                    if (bitmap != null) {
                        text = decodeBitmap(bitmap);
                        bitmap.recycle();
                    }
                } catch (Exception e) {
                    text = null;
                }

                final String result = text;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (result == null) {
                            android.widget.Toast.makeText(QrScannerActivity.this,
                                    getString(R.string.scan_qr_invalid, ""),
                                    android.widget.Toast.LENGTH_LONG).show();
                        } else {
                            finishWithResult(result);
                        }
                    }
                });
            }
        }, "QrGalleryDecode").start();
    }

    private String decodeBitmap(android.graphics.Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        com.google.zxing.RGBLuminanceSource source =
                new com.google.zxing.RGBLuminanceSource(width, height, pixels);
        com.google.zxing.BinaryBitmap binaryBitmap =
                new com.google.zxing.BinaryBitmap(
                        new com.google.zxing.common.HybridBinarizer(source));

        com.google.zxing.MultiFormatReader reader = new com.google.zxing.MultiFormatReader();
        java.util.Map<com.google.zxing.DecodeHintType, Object> hints =
                new java.util.EnumMap<>(com.google.zxing.DecodeHintType.class);
        hints.put(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS,
                java.util.Collections.singletonList(com.google.zxing.BarcodeFormat.QR_CODE));

        try {
            com.google.zxing.Result result = reader.decode(binaryBitmap, hints);
            return result.getText();
        } catch (com.google.zxing.NotFoundException e) {
            // Retry with the image rotated 90°, since gallery saves may strip
            // the EXIF orientation and leave the QR sideways.
            try {
                com.google.zxing.Result result =
                        reader.decode(binaryBitmap.rotateCounterClockwise(), hints);
                return result.getText();
            } catch (com.google.zxing.NotFoundException e2) {
                return null;
            }
        } finally {
            reader.reset();
        }
    }

    private void finishWithResult(String text) {
        android.content.Intent resultIntent = new android.content.Intent();
        resultIntent.putExtra("SCAN_RESULT", text);
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    protected DecoratedBarcodeView initializeContent() {
        setContentView(R.layout.activity_qr_scanner);
        return findViewById(R.id.zxing_barcode_scanner);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }
}
