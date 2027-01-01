package com.limelight.binding.input.advance_setting;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

import com.limelight.binding.input.advance_setting.element.Element;

public final class DefaultElementStyle {

    public static final String PREF_WIDTH = "default_element_style_width";
    public static final String PREF_HEIGHT = "default_element_style_height";
    public static final String PREF_RADIUS = "default_element_style_radius";
    public static final String PREF_LAYER = "default_element_style_layer";
    public static final String PREF_THICK = "default_element_style_thick";
    public static final String PREF_NORMAL_COLOR = "default_element_style_normal_color";
    public static final String PREF_PRESSED_COLOR = "default_element_style_pressed_color";
    public static final String PREF_BACKGROUND_COLOR = "default_element_style_background_color";

    public static final int DEFAULT_WIDTH = 100;
    public static final int DEFAULT_HEIGHT = 100;
    public static final int DEFAULT_RADIUS = 0;
    public static final int DEFAULT_LAYER = 50;
    public static final int DEFAULT_THICK = 5;
    public static final int DEFAULT_NORMAL_COLOR = 0xF0888888;
    public static final int DEFAULT_PRESSED_COLOR = 0xF00000FF;
    public static final int DEFAULT_BACKGROUND_COLOR = 0x00FFFFFF;

    public static final int MIN_WIDTH = 50;
    public static final int MIN_HEIGHT = 50;
    public static final int MIN_RADIUS = 0;
    public static final int MIN_LAYER = 40;
    public static final int MAX_LAYER = 140;
    public static final int MIN_THICK = 0;
    public static final int MAX_THICK = 15;

    private DefaultElementStyle() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static int getWidth(Context context) {
        return getPrefs(context).getInt(PREF_WIDTH, DEFAULT_WIDTH);
    }

    public static int getHeight(Context context) {
        return getPrefs(context).getInt(PREF_HEIGHT, DEFAULT_HEIGHT);
    }

    public static int getRadius(Context context) {
        return getPrefs(context).getInt(PREF_RADIUS, DEFAULT_RADIUS);
    }

    public static int getLayer(Context context) {
        return getPrefs(context).getInt(PREF_LAYER, DEFAULT_LAYER);
    }

    public static int getThick(Context context) {
        return getPrefs(context).getInt(PREF_THICK, DEFAULT_THICK);
    }

    public static int getNormalColor(Context context) {
        return getPrefs(context).getInt(PREF_NORMAL_COLOR, DEFAULT_NORMAL_COLOR);
    }

    public static int getPressedColor(Context context) {
        return getPrefs(context).getInt(PREF_PRESSED_COLOR, DEFAULT_PRESSED_COLOR);
    }

    public static int getBackgroundColor(Context context) {
        return getPrefs(context).getInt(PREF_BACKGROUND_COLOR, DEFAULT_BACKGROUND_COLOR);
    }

    private static DisplayMetrics getRealDisplayMetrics(Context context) {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager windowManager =
                (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        Display display = windowManager != null ? windowManager.getDefaultDisplay() : null;
        if (display != null) {
            display.getRealMetrics(metrics);
        } else {
            metrics.setTo(context.getResources().getDisplayMetrics());
        }
        return metrics;
    }

    public static int getMaxWidth(Context context) {
        return Math.max(MIN_WIDTH, getRealDisplayMetrics(context).widthPixels / 2);
    }

    public static int getMaxHeight(Context context) {
        return Math.max(MIN_HEIGHT, getRealDisplayMetrics(context).heightPixels / 2);
    }

    public static void applyTo(ContentValues contentValues, Context context) {
        if (contentValues == null) {
            return;
        }
        int width = Math.max(MIN_WIDTH, Math.min(getMaxWidth(context), getWidth(context)));
        int height = Math.max(MIN_HEIGHT, Math.min(getMaxHeight(context), getHeight(context)));
        int maxRadius = Math.min(width, height) / 2;
        int radius = Math.max(MIN_RADIUS, Math.min(maxRadius, getRadius(context)));

        contentValues.put(Element.COLUMN_INT_ELEMENT_WIDTH, width);
        contentValues.put(Element.COLUMN_INT_ELEMENT_HEIGHT, height);
        contentValues.put(Element.COLUMN_INT_ELEMENT_RADIUS, radius);
        applyAppearanceTo(contentValues, context);
    }

    public static void applyAppearanceTo(ContentValues contentValues, Context context) {
        if (contentValues == null) {
            return;
        }
        int layer = Math.max(MIN_LAYER, Math.min(MAX_LAYER, getLayer(context)));
        int thick = Math.max(MIN_THICK, Math.min(MAX_THICK, getThick(context)));

        contentValues.put(Element.COLUMN_INT_ELEMENT_LAYER, layer);
        contentValues.put(Element.COLUMN_INT_ELEMENT_THICK, thick);
        contentValues.put(Element.COLUMN_INT_ELEMENT_NORMAL_COLOR, getNormalColor(context));
        contentValues.put(Element.COLUMN_INT_ELEMENT_PRESSED_COLOR, getPressedColor(context));
        contentValues.put(Element.COLUMN_INT_ELEMENT_BACKGROUND_COLOR, getBackgroundColor(context));
    }
}
