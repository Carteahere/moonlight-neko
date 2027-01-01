package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputFilter;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public abstract class SimpleCustomElement extends Element {

    protected static final int MAX_THICK = 15;

    protected int radius;
    protected int thick;
    protected int normalColor;
    protected int pressedColor;
    protected int backgroundColor;
    protected boolean pressed;

    private SuperPageLayout settingPage;
    private NumberSeekbar centralXNumberSeekbar;
    private NumberSeekbar centralYNumberSeekbar;
    private boolean extraInitialized;

    private final Paint paintEdit = new Paint();
    private final RectF editRect = new RectF();

    public SimpleCustomElement(Map<String, Object> attributesMap,
                               ElementController controller,
                               Context context) {
        super(attributesMap, controller, context);

        DisplayMetrics displayMetrics = new DisplayMetrics();
        ((Game) context).getWindowManager().getDefaultDisplay().getRealMetrics(displayMetrics);
        super.centralXMax = displayMetrics.widthPixels;
        super.centralXMin = 0;
        super.centralYMax = displayMetrics.heightPixels;
        super.centralYMin = 0;
        super.widthMax = displayMetrics.widthPixels / 2;
        super.widthMin = 32;
        super.heightMax = displayMetrics.heightPixels / 2;
        super.heightMin = 32;

        paintEdit.setStyle(Paint.Style.STROKE);
        paintEdit.setStrokeWidth(4);
        paintEdit.setPathEffect(new DashPathEffect(new float[]{10, 20}, 0));

        radius = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_RADIUS)).intValue();
        thick = Math.max(0, Math.min(MAX_THICK,
                ((Long) attributesMap.get(COLUMN_INT_ELEMENT_THICK)).intValue()));
        normalColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_NORMAL_COLOR)).intValue();
        pressedColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_PRESSED_COLOR)).intValue();
        backgroundColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_BACKGROUND_COLOR)).intValue();
    }

    protected int getDrawColor() {
        return pressed ? pressedColor : normalColor;
    }

    protected float getDensity() {
        return getResources().getDisplayMetrics().density;
    }

    protected int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    protected void drawFittedCenteredText(Canvas canvas, String text, Paint paintText, float maxTextSize) {
        if (text == null || text.isEmpty()) {
            return;
        }
        String normalizedText = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalizedText.split("\n", -1);
        float width = getElementWidth();
        float height = getElementHeight();
        float maxWidth = width * 0.84f;
        float textSize = Math.max(maxTextSize, 10f);
        paintText.setTextSize(textSize);

        float widestLine = 0f;
        for (String line : lines) {
            widestLine = Math.max(widestLine, paintText.measureText(line));
        }
        if (widestLine > maxWidth && widestLine > 0f) {
            textSize = Math.max(textSize * maxWidth / widestLine, 1f);
            paintText.setTextSize(textSize);
        }

        Paint.FontMetrics fontMetrics = paintText.getFontMetrics();
        float lineHeight = fontMetrics.descent - fontMetrics.ascent;
        float totalHeight = lineHeight * lines.length;
        float maxHeight = height * 0.86f;
        if (totalHeight > maxHeight && totalHeight > 0f) {
            textSize = Math.max(textSize * maxHeight / totalHeight, 1f);
            paintText.setTextSize(textSize);
            fontMetrics = paintText.getFontMetrics();
            lineHeight = fontMetrics.descent - fontMetrics.ascent;
            totalHeight = lineHeight * lines.length;
        }

        float baseline = (height - totalHeight) / 2f - fontMetrics.ascent;
        for (String line : lines) {
            canvas.drawText(line, width / 2f, baseline, paintText);
            baseline += lineHeight;
        }
    }

    protected void initExtraViews(LinearLayout extraContainer) {
    }

    protected void putExtraValues(ContentValues contentValues) {
    }

    protected String getTypeLabel() {
        return getContext().getString(R.string.element_name_custom);
    }

    @Override
    protected void updatePage() {
        if (settingPage != null) {
            centralXNumberSeekbar.setValueWithNoCallBack(getElementCentralX());
            centralYNumberSeekbar.setValueWithNoCallBack(getElementCentralY());
        }
    }

    @Override
    public void save() {
        elementController.updateElement(elementId, buildContentValues());
    }

    protected ContentValues buildContentValues() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, elementType);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
        contentValues.put(COLUMN_INT_ELEMENT_LAYER, layer);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, getElementCentralX());
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS, radius);
        contentValues.put(COLUMN_INT_ELEMENT_THICK, thick);
        contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR, normalColor);
        contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR, pressedColor);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, backgroundColor);
        putExtraValues(contentValues);
        return contentValues;
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        if (settingPage == null) {
            settingPage = (SuperPageLayout) LayoutInflater.from(getContext())
                    .inflate(R.layout.page_simple_element, null);
            centralXNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_central_x);
            centralYNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_central_y);
        }

        ((android.widget.TextView) settingPage.findViewById(R.id.page_simple_element_type))
                .setText(getContext().getString(R.string.element_type_prefix, getTypeLabel()));

        LinearLayout extraContainer = settingPage.findViewById(R.id.page_simple_element_extra);
        if (!extraInitialized) {
            initExtraViews(extraContainer);
            extraInitialized = true;
        }

        NumberSeekbar widthNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_width);
        NumberSeekbar heightNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_height);
        NumberSeekbar radiusNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_radius);
        NumberSeekbar thickNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_thick);
        NumberSeekbar layerNumberSeekbar = settingPage.findViewById(R.id.page_simple_element_layer);
        ElementEditText normalColorEditText = settingPage.findViewById(R.id.page_simple_element_normal_color);
        ElementEditText pressedColorEditText = settingPage.findViewById(R.id.page_simple_element_pressed_color);
        ElementEditText backgroundColorEditText = settingPage.findViewById(R.id.page_simple_element_background_color);
        Button copyButton = settingPage.findViewById(R.id.page_simple_element_copy);
        Button deleteButton = settingPage.findViewById(R.id.page_simple_element_delete);

        bindCentral(centralXNumberSeekbar, true);
        bindCentral(centralYNumberSeekbar, false);

        widthNumberSeekbar.setProgressMin(widthMin);
        widthNumberSeekbar.setProgressMax(widthMax);
        widthNumberSeekbar.setValueWithNoCallBack(getElementWidth());
        widthNumberSeekbar.setOnNumberSeekbarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementWidth(progress);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                radiusNumberSeekbar.setProgressMax(
                        Math.min(getElementWidth(), getElementHeight()) / 2);
                save();
            }
        });

        heightNumberSeekbar.setProgressMin(heightMin);
        heightNumberSeekbar.setProgressMax(heightMax);
        heightNumberSeekbar.setValueWithNoCallBack(getElementHeight());
        heightNumberSeekbar.setOnNumberSeekbarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementHeight(progress);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                radiusNumberSeekbar.setProgressMax(
                        Math.min(getElementWidth(), getElementHeight()) / 2);
                save();
            }
        });

        radiusNumberSeekbar.setProgressMin(0);
        radiusNumberSeekbar.setProgressMax(Math.min(getElementWidth(), getElementHeight()) / 2);
        radiusNumberSeekbar.setValueWithNoCallBack(radius);
        radius = radiusNumberSeekbar.getValue();
        invalidate();
        radiusNumberSeekbar.setOnNumberSeekbarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                radius = progress;
                invalidate();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });

        thickNumberSeekbar.setProgressMin(0);
        thickNumberSeekbar.setProgressMax(MAX_THICK);
        thickNumberSeekbar.setValueWithNoCallBack(thick);
        thickNumberSeekbar.setOnNumberSeekbarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                thick = progress;
                invalidate();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });

        layerNumberSeekbar.setProgressMin(0);
        layerNumberSeekbar.setValueWithNoCallBack(layer);
        layerNumberSeekbar.setOnNumberSeekbarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                setElementLayer(seekBar.getProgress());
                save();
            }
        });

        bindColor(normalColorEditText, normalColor, value -> {
            normalColor = value;
            invalidate();
        });
        bindColor(pressedColorEditText, pressedColor, value -> {
            pressedColor = value;
            invalidate();
        });
        bindColor(backgroundColorEditText, backgroundColor, value -> {
            backgroundColor = value;
            invalidate();
        });

        copyButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                elementController.addElement(buildContentValues());
            }
        });

        deleteButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                elementController.toggleInfoPage(settingPage);
                elementController.deleteElement(SimpleCustomElement.this);
            }
        });

        return settingPage;
    }

    private void bindCentral(NumberSeekbar numberSeekbar, final boolean isX) {
        numberSeekbar.setProgressMin(0);
        numberSeekbar.setProgressMax(isX ? centralXMax : centralYMax);
        numberSeekbar.setValueWithNoCallBack(isX ? getElementCentralX() : getElementCentralY());
        numberSeekbar.setOnNumberSeekbarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (isX) {
                    setElementCentralX(progress);
                } else {
                    setElementCentralY(progress);
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });
    }

    private interface ColorSetter {
        void set(int color);
    }

    private void bindColor(ElementEditText editText, int color, final ColorSetter setter) {
        editText.setTextWithNoTextChangedCallBack(String.format("%08X", color));
        editText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        editText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")) {
                    setter.set((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });
    }

    protected void drawEditBorder(Canvas canvas) {
        ElementController.Mode mode = elementController.getMode();
        if (mode == ElementController.Mode.Edit || mode == ElementController.Mode.Select) {
            editRect.left = editRect.top = 2;
            editRect.right = getWidth() - 2;
            editRect.bottom = getHeight() - 2;
            paintEdit.setColor(editColor);
            canvas.drawRect(editRect, paintEdit);
        }
    }

    private abstract static class SimpleSeekListener
            implements NumberSeekbar.OnNumberSeekbarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }
    }
}
