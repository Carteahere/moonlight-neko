package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.preference.Preference;
import android.preference.PreferenceManager;
import android.text.InputFilter;
import android.text.Spanned;
import android.util.AttributeSet;
import android.view.View;
import android.widget.SeekBar;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.DefaultElementStyle;
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.utils.UiHelper;

public class DefaultElementStylePreference extends Preference {

    public DefaultElementStylePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onClick() {
        showStyleDialog();
    }

    private static InputFilter createHexInputFilter() {
        return new InputFilter() {
            @Override
            public CharSequence filter(CharSequence source, int start, int end,
                                       Spanned dest, int dstart, int dend) {
                for (int i = start; i < end; i++) {
                    char c = source.charAt(i);
                    if ((c < '0' || c > '9') && (c < 'A' || c > 'F')) {
                        return "";
                    }
                }
                return null;
            }
        };
    }

    private static void updateRadiusRange(NumberSeekbar widthSeekbar, NumberSeekbar heightSeekbar,
                                          NumberSeekbar radiusSeekbar) {
        int maxRadius = Math.max(DefaultElementStyle.MIN_RADIUS + 1,
                Math.min(widthSeekbar.getValue(), heightSeekbar.getValue()) / 2);
        radiusSeekbar.setProgressMax(maxRadius);
        if (radiusSeekbar.getValue() > maxRadius) {
            radiusSeekbar.setValueWithNoCallBack(maxRadius);
        }
    }

    private void showStyleDialog() {
        final Context context = getContext();
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        View contentView = View.inflate(context, R.layout.dialog_default_element_style, null);
        final NumberSeekbar widthSeekbar = contentView.findViewById(R.id.dialog_default_style_width);
        final NumberSeekbar heightSeekbar = contentView.findViewById(R.id.dialog_default_style_height);
        final NumberSeekbar radiusSeekbar = contentView.findViewById(R.id.dialog_default_style_radius);
        final NumberSeekbar layerSeekbar = contentView.findViewById(R.id.dialog_default_style_layer);
        final NumberSeekbar thickSeekbar = contentView.findViewById(R.id.dialog_default_style_thick);
        final ElementEditText normalColorEdit = contentView.findViewById(
                R.id.dialog_default_style_normal_color);
        final ElementEditText pressedColorEdit = contentView.findViewById(
                R.id.dialog_default_style_pressed_color);
        final ElementEditText backgroundColorEdit = contentView.findViewById(
                R.id.dialog_default_style_background_color);

        final int maxWidth = DefaultElementStyle.getMaxWidth(context);
        final int maxHeight = DefaultElementStyle.getMaxHeight(context);

        int width = Math.max(DefaultElementStyle.MIN_WIDTH,
                Math.min(maxWidth, DefaultElementStyle.getWidth(context)));
        int height = Math.max(DefaultElementStyle.MIN_HEIGHT,
                Math.min(maxHeight, DefaultElementStyle.getHeight(context)));

        widthSeekbar.setProgressMax(maxWidth);
        widthSeekbar.setProgressMin(DefaultElementStyle.MIN_WIDTH);
        widthSeekbar.setValueWithNoCallBack(width);

        heightSeekbar.setProgressMax(maxHeight);
        heightSeekbar.setProgressMin(DefaultElementStyle.MIN_HEIGHT);
        heightSeekbar.setValueWithNoCallBack(height);

        radiusSeekbar.setProgressMin(DefaultElementStyle.MIN_RADIUS);
        updateRadiusRange(widthSeekbar, heightSeekbar, radiusSeekbar);
        int maxRadius = Math.max(DefaultElementStyle.MIN_RADIUS + 1,
                Math.min(widthSeekbar.getValue(), heightSeekbar.getValue()) / 2);
        int radius = Math.max(DefaultElementStyle.MIN_RADIUS,
                Math.min(maxRadius, DefaultElementStyle.getRadius(context)));
        radiusSeekbar.setValueWithNoCallBack(radius);

        layerSeekbar.setProgressMax(DefaultElementStyle.MAX_LAYER);
        layerSeekbar.setProgressMin(DefaultElementStyle.MIN_LAYER);
        int layer = Math.max(DefaultElementStyle.MIN_LAYER,
                Math.min(DefaultElementStyle.MAX_LAYER, DefaultElementStyle.getLayer(context)));
        layerSeekbar.setValueWithNoCallBack(layer);

        thickSeekbar.setProgressMax(DefaultElementStyle.MAX_THICK);
        thickSeekbar.setProgressMin(DefaultElementStyle.MIN_THICK);
        int thick = Math.max(DefaultElementStyle.MIN_THICK,
                Math.min(DefaultElementStyle.MAX_THICK, DefaultElementStyle.getThick(context)));
        thickSeekbar.setValueWithNoCallBack(thick);

        final int[] colors = new int[] {
                DefaultElementStyle.getNormalColor(context),
                DefaultElementStyle.getPressedColor(context),
                DefaultElementStyle.getBackgroundColor(context)
        };
        bindColorEdit(normalColorEdit, colors, 0);
        bindColorEdit(pressedColorEdit, colors, 1);
        bindColorEdit(backgroundColorEdit, colors, 2);

        NumberSeekbar.OnNumberSeekbarChangeListener sizeListener =
                new NumberSeekbar.OnNumberSeekbarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        updateRadiusRange(widthSeekbar, heightSeekbar, radiusSeekbar);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                    }
                };
        widthSeekbar.setOnNumberSeekbarChangeListener(sizeListener);
        heightSeekbar.setOnNumberSeekbarChangeListener(sizeListener);

        final AlertDialog dialog = new AlertDialog.Builder(context)
                .setCustomTitle(UiHelper.createDialogTitle(context, getTitle()))
                .setView(contentView)
                .setNeutralButton(R.string.element_button_reset, null)
                .setNegativeButton(R.string.default_element_style_cancel, null)
                .setPositiveButton(R.string.element_button_confirm,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                widthSeekbar.commitNumberInput();
                                heightSeekbar.commitNumberInput();
                                radiusSeekbar.commitNumberInput();
                                layerSeekbar.commitNumberInput();
                                thickSeekbar.commitNumberInput();
                                prefs.edit()
                                        .putInt(DefaultElementStyle.PREF_WIDTH,
                                                widthSeekbar.getValue())
                                        .putInt(DefaultElementStyle.PREF_HEIGHT,
                                                heightSeekbar.getValue())
                                        .putInt(DefaultElementStyle.PREF_RADIUS,
                                                radiusSeekbar.getValue())
                                        .putInt(DefaultElementStyle.PREF_LAYER,
                                                layerSeekbar.getValue())
                                        .putInt(DefaultElementStyle.PREF_THICK,
                                                thickSeekbar.getValue())
                                        .putInt(DefaultElementStyle.PREF_NORMAL_COLOR,
                                                colors[0])
                                        .putInt(DefaultElementStyle.PREF_PRESSED_COLOR,
                                                colors[1])
                                        .putInt(DefaultElementStyle.PREF_BACKGROUND_COLOR,
                                                colors[2])
                                        .apply();
                            }
                        })
                .create();

        dialog.setCanceledOnTouchOutside(true);

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                new AlertDialog.Builder(context)
                                        .setMessage(R.string.default_element_style_reset_confirm)
                                        .setNegativeButton(R.string.default_element_style_cancel, null)
                                        .setPositiveButton(R.string.element_button_confirm,
                                                new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface confirmDialog,
                                                                        int which) {
                                                        int defaultWidth = Math.max(
                                                                DefaultElementStyle.MIN_WIDTH,
                                                                Math.min(maxWidth,
                                                                        DefaultElementStyle.DEFAULT_WIDTH));
                                                        int defaultHeight = Math.max(
                                                                DefaultElementStyle.MIN_HEIGHT,
                                                                Math.min(maxHeight,
                                                                        DefaultElementStyle.DEFAULT_HEIGHT));
                                                        widthSeekbar.setValueWithNoCallBack(
                                                                defaultWidth);
                                                        heightSeekbar.setValueWithNoCallBack(
                                                                defaultHeight);
                                                        updateRadiusRange(widthSeekbar,
                                                                heightSeekbar, radiusSeekbar);
                                                        radiusSeekbar.setValueWithNoCallBack(
                                                                DefaultElementStyle.DEFAULT_RADIUS);
                                                        layerSeekbar.setValueWithNoCallBack(
                                                                DefaultElementStyle.DEFAULT_LAYER);
                                                        thickSeekbar.setValueWithNoCallBack(
                                                                DefaultElementStyle.DEFAULT_THICK);
                                                        colors[0] = DefaultElementStyle.DEFAULT_NORMAL_COLOR;
                                                        colors[1] = DefaultElementStyle.DEFAULT_PRESSED_COLOR;
                                                        colors[2] = DefaultElementStyle.DEFAULT_BACKGROUND_COLOR;
                                                        normalColorEdit.setTextWithNoTextChangedCallBack(
                                                                String.format("%08X", colors[0]));
                                                        pressedColorEdit.setTextWithNoTextChangedCallBack(
                                                                String.format("%08X", colors[1]));
                                                        backgroundColorEdit.setTextWithNoTextChangedCallBack(
                                                                String.format("%08X", colors[2]));
                                                    }
                                                })
                                        .show();
                            }
                        });
            }
        });

        dialog.show();
    }

    private static void bindColorEdit(final ElementEditText editText, final int[] colors,
                                      final int index) {
        editText.setTextWithNoTextChangedCallBack(String.format("%08X", colors[index]));
        editText.setFilters(new InputFilter[] {
                new InputFilter.AllCaps(), createHexInputFilter()
        });
        editText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")) {
                    colors[index] = (int) Long.parseLong(text, 16);
                }
            }
        });
    }
}
