package com.limelight.binding.input.advance_setting;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.limelight.R;

import java.util.ArrayList;
import java.util.List;

public class KeyboardUIController {

    private static final float KEYBOARD_HEIGHT_RATIO = 0.52f;
    private static final float MAX_KEYBOARD_WIDTH_RATIO = 0.34f;
    private static final float SEEKBAR_HEIGHT_RATIO = 0.13f;
    private static final float SINGLE_LINE_TEXT_RATIO = 0.44f;
    private static final float MULTI_LINE_TEXT_RATIO = 0.36f;
    private static final float MIN_OPACITY_SLIDER_ALPHA = 0.3f;
    private static final String PREF_KEYBOARD_OPACITY = "float_keyboard_opacity";
    private static final int DEFAULT_KEYBOARD_OPACITY = 100;

    private final FrameLayout keyboardLayout;
    private final ControllerManager controllerManager;
    private final Context context;
    private final SeekBar opacitySeekbar;
    private final View opacityRow;
    private final LinearLayout keyboardContainer;
    private final LinearLayout keyboard;
    private final List<KeyTextInfo> keyTextInfos = new ArrayList<>();
    private float totalRowWeight;
    private int appliedWidth = -1;
    private int appliedHeight = -1;

    private static final class KeyTextInfo {
        final TextView view;
        final float rowWeight;
        final float rowTotalWeight;
        final float keyWeight;
        final String[] lines;
        final boolean multiline;

        KeyTextInfo(TextView view, float rowWeight, float rowTotalWeight, float keyWeight) {
            this.view = view;
            this.rowWeight = rowWeight;
            this.rowTotalWeight = rowTotalWeight;
            this.keyWeight = keyWeight;
            this.lines = view.getText().toString().split("\n", -1);
            this.multiline = lines.length > 1;
        }
    }

    public KeyboardUIController(FrameLayout keyboardLayout, ControllerManager controllerManager, Context context) {
        this.keyboardLayout = keyboardLayout;
        this.controllerManager = controllerManager;
        this.context = context;
        opacitySeekbar = keyboardLayout.findViewById(R.id.float_keyboard_seekbar);
        opacityRow = keyboardLayout.findViewById(R.id.float_keyboard_seekbar_row);
        keyboardContainer = keyboardLayout.findViewById(R.id.float_keyboard);
        keyboard = keyboardLayout.findViewById(R.id.keyboard_drawing);

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        int savedOpacity = preferences.getInt(PREF_KEYBOARD_OPACITY, DEFAULT_KEYBOARD_OPACITY);
        savedOpacity = Math.max(0, Math.min(100, savedOpacity));
        opacitySeekbar.setProgress(savedOpacity);
        applyOpacity(savedOpacity);

        opacitySeekbar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                applyOpacity(progress);
                if (fromUser) {
                    preferences.edit().putInt(PREF_KEYBOARD_OPACITY, progress).apply();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        View.OnTouchListener touchListener = new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                String keyString = (String) v.getTag();
                int keyCode = Integer.parseInt(keyString.substring(1));
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        v.setBackgroundResource(R.drawable.confirm_square_border);
                        controllerManager.getElementController().sendKeyEvent(true, (short) keyCode);
                        return true;
                    case MotionEvent.ACTION_UP:
                        v.setBackgroundResource(R.drawable.square_border);
                        controllerManager.getElementController().sendKeyEvent(false, (short) keyCode);
                        return true;
                }
                return false;
            }
        };

        for (int i = 0; i < keyboard.getChildCount(); i++) {
            View rowView = keyboard.getChildAt(i);
            if (!(rowView instanceof LinearLayout)) {
                continue;
            }
            LinearLayout keyboardRow = (LinearLayout) rowView;
            float rowWeight = getWeight(keyboardRow);
            float rowTotalWeight = 0f;
            for (int j = 0; j < keyboardRow.getChildCount(); j++) {
                rowTotalWeight += getWeight(keyboardRow.getChildAt(j));
            }
            totalRowWeight += rowWeight;
            for (int j = 0; j < keyboardRow.getChildCount(); j++) {
                View keyView = keyboardRow.getChildAt(j);
                keyView.setOnTouchListener(touchListener);
                if (keyView instanceof TextView && rowTotalWeight > 0f) {
                    TextView textView = (TextView) keyView;
                    textView.setIncludeFontPadding(false);
                    textView.setPadding(0, 0, 0, 0);
                    keyTextInfos.add(new KeyTextInfo(textView, rowWeight, rowTotalWeight,
                            getWeight(keyView)));
                }
            }
        }

        keyboardLayout.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                    updateAdaptiveSize();
                }
            }
        });

        updateAdaptiveSize();
    }

    private void applyOpacity(int progress) {
        float alpha = progress / 100f;
        if (keyboardContainer != null) {
            keyboardContainer.setAlpha(alpha);
        }
        if (opacityRow != null) {
            opacityRow.setAlpha(Math.max(alpha, MIN_OPACITY_SLIDER_ALPHA));
        }
    }

    private static float getWeight(View view) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof LinearLayout.LayoutParams) {
            return ((LinearLayout.LayoutParams) params).weight;
        }
        return 0f;
    }

    private int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private void updateAdaptiveSize() {
        View parent = (View) keyboardLayout.getParent();
        int width = keyboardLayout.getWidth();
        int height = keyboardLayout.getHeight();
        if (width <= 0 && parent != null) {
            width = parent.getWidth();
        }
        if (height <= 0 && parent != null) {
            height = parent.getHeight();
        }
        if (width <= 0 || height <= 0) {
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            width = metrics.widthPixels;
            height = metrics.heightPixels;
        }
        if (width <= 0 || height <= 0) {
            return;
        }
        if (width == appliedWidth && height == appliedHeight) {
            return;
        }
        appliedWidth = width;
        appliedHeight = height;

        int totalHeight = Math.min(Math.round(height * KEYBOARD_HEIGHT_RATIO),
                Math.round(width * MAX_KEYBOARD_WIDTH_RATIO));
        int minTotalHeight = Math.min(height - dp(4), dp(120));
        if (minTotalHeight > 0) {
            totalHeight = Math.max(totalHeight, minTotalHeight);
        }
        totalHeight = Math.min(totalHeight, Math.max(1, height - dp(4)));
        if (totalHeight <= 0) {
            return;
        }

        int seekRowHeight = Math.round(totalHeight * SEEKBAR_HEIGHT_RATIO);
        seekRowHeight = Math.max(dp(18), Math.min(dp(40), seekRowHeight));
        seekRowHeight = Math.min(seekRowHeight, totalHeight / 3);
        if (seekRowHeight < 1) {
            seekRowHeight = 1;
        }
        int keyboardHeight = Math.max(1, totalHeight - seekRowHeight);

        if (opacityRow != null) {
            ViewGroup.LayoutParams rowParams = opacityRow.getLayoutParams();
            if (rowParams != null) {
                rowParams.height = seekRowHeight;
                opacityRow.setLayoutParams(rowParams);
            }
        }
        if (keyboardContainer != null) {
            ViewGroup.LayoutParams keyboardParams = keyboardContainer.getLayoutParams();
            if (keyboardParams != null) {
                keyboardParams.height = keyboardHeight;
                keyboardContainer.setLayoutParams(keyboardParams);
            }
        }
        updateKeySizes(width, keyboardHeight);
    }

    private void updateKeySizes(int keyboardWidth, int keyboardHeight) {
        if (totalRowWeight <= 0f) {
            return;
        }
        float minTextSize = dp(6);
        for (KeyTextInfo info : keyTextInfos) {
            float keyHeight = keyboardHeight * info.rowWeight / totalRowWeight;
            float keyWidth = keyboardWidth * info.keyWeight / info.rowTotalWeight;
            float textSize = keyHeight * (info.multiline
                    ? MULTI_LINE_TEXT_RATIO : SINGLE_LINE_TEXT_RATIO);
            Paint paint = info.view.getPaint();
            paint.setTextSize(textSize);
            float widestLine = 0f;
            for (String line : info.lines) {
                float lineWidth = paint.measureText(line);
                if (lineWidth > widestLine) {
                    widestLine = lineWidth;
                }
            }
            float maxTextWidth = keyWidth * 0.88f;
            if (widestLine > maxTextWidth && widestLine > 0f) {
                textSize *= maxTextWidth / widestLine;
            }
            if (textSize < minTextSize) {
                textSize = minTextSize;
            }
            info.view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
        }
    }

    public void toggle() {
        if (keyboardLayout.getVisibility() == View.VISIBLE) {
            keyboardLayout.setVisibility(View.INVISIBLE);
        } else {
            keyboardLayout.setVisibility(View.VISIBLE);
            updateAdaptiveSize();
        }
    }

}
