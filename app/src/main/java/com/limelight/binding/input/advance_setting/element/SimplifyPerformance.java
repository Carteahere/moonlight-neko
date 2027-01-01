package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputFilter;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper;
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SimplifyPerformance extends Element {

    private static final Object[][] SIMPLIFY_PERFORMANCE_PARAMETERS = {
            {R.string.simplify_param_decode_time, "decode_time"},
            {R.string.simplify_param_decoder, "decoder"},
            {R.string.simplify_param_host_latency, "host_latency"},
            {R.string.simplify_param_net_latency, "net_latency"},
            {R.string.simplify_param_host_fps, "fps"},
            {R.string.simplify_param_stream_fps, "stream_fps"},
            {R.string.simplify_param_low_fps, "low_fps"},
            {R.string.simplify_param_bandwidth, "band_width"},
            {R.string.simplify_param_lost_frame, "lost_frame"},
            {R.string.simplify_param_packet_loss, "packet_loss"},
            {R.string.simplify_param_resolution, "resolution"},
            {R.string.simplify_param_line_break, "line"},
    };
    private static final String COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_SIZE = COLUMN_INT_ELEMENT_THICK;
    private static final String COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_COLOR = COLUMN_INT_ELEMENT_NORMAL_COLOR;
    private static final String COLUMN_INT_SIMPLIFY_PERFORMANCE_PRE_PARSE_TEXT = COLUMN_STRING_ELEMENT_TEXT;

    private SuperConfigDatabaseHelper superConfigDatabaseHelper;
    private SimplifyPerformance simplifyPerformance;
    private Pattern pattern = Pattern.compile("##(.*?)##");
    private DisplayMetrics displayMetrics = new DisplayMetrics();;

    private String afterParseText = "null";
    private String[] afterParseLines = new String[]{"null"};
    private int lineHeight;

    private String preParseText;
    private int radius;
    private int textColor;
    private int textSize;
    private int backgroundColor;
    private Map<String, String> lastPerformanceAttrs = new HashMap<>();

    private SuperPageLayout simplifyPerformancePage;
    private NumberSeekbar centralXNumberSeekbar;
    private NumberSeekbar centralYNumberSeekbar;
    private NumberSeekbar radiusNumberSeekbar;

    private boolean displayRegistered = false;
    private final Game.PerformanceInfoDisplay performanceInfoDisplay = new Game.PerformanceInfoDisplay() {
        @Override
        public void display(Map<String, String> performanceAttrs) {
            if (performanceAttrs != null) {
                lastPerformanceAttrs = new HashMap<>(performanceAttrs);
            } else {
                lastPerformanceAttrs = new HashMap<>();
            }
            render();
        }
    };

    private final Paint paintBackground = new Paint();
    private final Paint paintText = new Paint();
    private final Paint paintEdit = new Paint();
    private final RectF rect = new RectF();

    public SimplifyPerformance(Map<String,Object> attributesMap,
                               ElementController controller,
                               Context context) {
        super(attributesMap,controller,context);
        this.simplifyPerformance = this;
        ((Game)context).getWindowManager().getDefaultDisplay().getRealMetrics(displayMetrics);
        super.centralXMax  = displayMetrics.widthPixels;
        super.centralXMin  = 0;
        super.centralYMax  = displayMetrics.heightPixels;
        super.centralYMin  = 0;
        super.widthMax  = 100000;
        super.widthMin  = 0;
        super.heightMax  = 100000;
        super.heightMin  = 0;

        paintEdit.setStyle(Paint.Style.STROKE);
        paintEdit.setStrokeWidth(4);
        paintEdit.setPathEffect(new DashPathEffect(new float[]{10, 20}, 0));
        paintText.setTextAlign(Paint.Align.CENTER);
        paintBackground.setStyle(Paint.Style.FILL);

        preParseText = (String) attributesMap.get(COLUMN_INT_SIMPLIFY_PERFORMANCE_PRE_PARSE_TEXT);
        radius = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_RADIUS)).intValue();
        textSize = ((Long) attributesMap.get(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_SIZE)).intValue();
        textColor = ((Long) attributesMap.get(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_COLOR)).intValue();
        backgroundColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_BACKGROUND_COLOR)).intValue();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Game game = (Game) getContext();
        if (game != null && !displayRegistered) {
            game.addPerformanceInfoDisplay(performanceInfoDisplay);
            displayRegistered = true;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        Game game = (Game) getContext();
        if (game != null && displayRegistered) {
            game.removePerformanceInfoDisplay(performanceInfoDisplay);
            displayRegistered = false;
        }
        super.onDetachedFromWindow();
    }

    private void render() {
        Matcher matcher = pattern.matcher(preParseText == null ? "" : preParseText);
        StringBuffer sb = new StringBuffer();
        try {
            while (matcher.find()) {
                String key = matcher.group(1);
                String replacement = "line".equals(key) ? "\n" : lastPerformanceAttrs.getOrDefault(key, "");
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(sb);
            afterParseText = sb.toString();
        } catch (Exception e) {
            afterParseText = "error";
        }
        changeSize();
    }

    private void changeSize() {
        if (getLayoutParams() == null) {
            return;
        }
        paintText.setTextSize(textSize);
        afterParseLines = afterParseText.split("\n", -1);
        Paint.FontMetrics fontMetrics = paintText.getFontMetrics();
        lineHeight = (int) (fontMetrics.bottom - fontMetrics.top);
        int maxLineWidth = 0;
        for (String line : afterParseLines) {
            maxLineWidth = Math.max(maxLineWidth, (int) paintText.measureText(line));
        }
        int horizontalPadding = Math.max(4, Math.round(textSize * 0.25f));
        int width = maxLineWidth + horizontalPadding * 2;
        int height = lineHeight * afterParseLines.length;
        if (width != getElementWidth() || height != getElementHeight()) {
            setElementWidth(width);
            setElementHeight(height);
        }
        int maxRadius = Math.max(0, Math.min(getElementWidth(), getElementHeight()) / 2);
        if (radius > maxRadius) {
            radius = maxRadius;
        }
        if (radiusNumberSeekbar != null) {
            radiusNumberSeekbar.setProgressMax(maxRadius);
            radiusNumberSeekbar.setValueWithNoCallBack(radius);
        }
        invalidate();
    }

    @Override
    protected void onElementDraw(Canvas canvas) {

        paintText.setColor(textColor);
        paintBackground.setColor(backgroundColor);
        rect.left = rect.top = 0;
        rect.right = getElementWidth();
        rect.bottom = getElementHeight();
        canvas.drawRoundRect(rect, radius, radius, paintBackground);
        float centerX = getElementWidth() / 2f;
        for (int i = 0; i < afterParseLines.length; i++) {
            canvas.drawText(afterParseLines[i], centerX, textSize + i * lineHeight, paintText);
        }

        ElementController.Mode mode = elementController.getMode();
        if (mode == ElementController.Mode.Edit || mode == ElementController.Mode.Select){
            rect.left = rect.top = 2;
            rect.right = getElementWidth() - 2;
            rect.bottom = getElementHeight() - 2;
            paintEdit.setColor(editColor);
            canvas.drawRect(rect,paintEdit);

        }
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        if (simplifyPerformancePage == null){
            simplifyPerformancePage = (SuperPageLayout) LayoutInflater.from(getContext()).inflate(R.layout.page_simplify_performance,null);
            centralXNumberSeekbar = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_central_x);
            centralYNumberSeekbar = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_central_y);

        }

        radiusNumberSeekbar = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_radius);
        EditText textEditText = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_text);
        Button textEnsureButton = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_text_ensure);
        Button textResetButton = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_text_reset);
        NumberSeekbar textSizeNumberSeekbar = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_text_size);
        NumberSeekbar layerNumberSeekbar = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_layer);
        ElementEditText textColorElementEditText = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_text_color);
        ElementEditText backgroundColorElementEditText = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_background_color);
        Button copyButton = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_copy);
        Button deleteButton = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_delete);
        LinearLayout parameterContainer = simplifyPerformancePage.findViewById(R.id.page_simplify_performance_parameters);

        initParameterViews(parameterContainer, textEditText);

        centralXNumberSeekbar.setProgressMin(centralXMin);
        centralXNumberSeekbar.setProgressMax(centralXMax);
        centralXNumberSeekbar.setValueWithNoCallBack(getElementCentralX());
        centralXNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementCentralX(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });
        centralYNumberSeekbar.setProgressMin(centralYMin);
        centralYNumberSeekbar.setProgressMax(centralYMax);
        centralYNumberSeekbar.setValueWithNoCallBack(getElementCentralY());
        centralYNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementCentralY(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });

        radiusNumberSeekbar.setProgressMax(Math.min(getElementWidth(), getElementHeight()) / 2);
        radiusNumberSeekbar.setValueWithNoCallBack(radius);
        radius = radiusNumberSeekbar.getValue();
        radiusNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementRadius(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });

        textEditText.setText(preParseText);
        textEnsureButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setElementPreParseText(textEditText.getText().toString());
                save();
            }
        });

        textResetButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String defaultText = getContext().getString(R.string.simplify_performance_default_text);
                textEditText.setText(defaultText);
                setElementPreParseText(defaultText);
                save();
            }
        });

        textSizeNumberSeekbar.setProgressMin(10);
        textSizeNumberSeekbar.setProgressMax(50);
        textSizeNumberSeekbar.setValueWithNoCallBack(textSize);
        textSizeNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementTextSize(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });

        layerNumberSeekbar.setValueWithNoCallBack(layer);
        layerNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {

            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                setElementLayer(seekBar.getProgress());
                save();
            }
        });

        textColorElementEditText.setTextWithNoTextChangedCallBack(String.format("%08X",textColor));
        textColorElementEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        textColorElementEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")){
                    setElementTextColor((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });

        backgroundColorElementEditText.setTextWithNoTextChangedCallBack(String.format("%08X",backgroundColor));
        backgroundColorElementEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        backgroundColorElementEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")){
                    setElementBackgroundColor((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });

        copyButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_SIMPLIFY_PERFORMANCE);
                contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_PRE_PARSE_TEXT, preParseText);
                contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
                contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
                contentValues.put(COLUMN_INT_ELEMENT_LAYER,layer);
                contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X,Math.max(Math.min(getElementCentralX() + getElementWidth(),centralXMax),centralXMin));
                contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
                contentValues.put(COLUMN_INT_ELEMENT_RADIUS,radius);
                contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_SIZE,textSize);
                contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_COLOR,textColor);
                contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR,backgroundColor);
                elementController.addElement(contentValues);
            }
        });

        deleteButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                elementController.toggleInfoPage(simplifyPerformancePage);
                elementController.deleteElement(simplifyPerformance);
            }
        });

        return simplifyPerformancePage;
    }

    private void initParameterViews(LinearLayout parameterContainer, final EditText textEditText) {
        if (parameterContainer == null || parameterContainer.getChildCount() > 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int horizontalPadding = (int) (6 * density);
        int verticalPaddingPx = (int) (8 * density);
        int cellMargin = (int) (2 * density);
        int rowBottomMargin = (int) (4 * density);
        LinearLayout currentRow = null;
        for (int i = 0; i < SIMPLIFY_PERFORMANCE_PARAMETERS.length; i++) {
            Object[] parameter = SIMPLIFY_PERFORMANCE_PARAMETERS[i];
            final String keyword = "##" + parameter[1] + "##";
            if (i % 2 == 0) {
                currentRow = new LinearLayout(getContext());
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setBaselineAligned(false);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.bottomMargin = rowBottomMargin;
                currentRow.setLayoutParams(rowParams);
                parameterContainer.addView(currentRow);
            }

            LinearLayout parameterView = new LinearLayout(getContext());
            parameterView.setOrientation(LinearLayout.VERTICAL);
            parameterView.setGravity(Gravity.CENTER);
            parameterView.setPadding(horizontalPadding, verticalPaddingPx, horizontalPadding, verticalPaddingPx);
            parameterView.setBackgroundResource(R.drawable.clickable_param_background);
            LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            cellParams.setMarginStart(cellMargin);
            cellParams.setMarginEnd(cellMargin);
            parameterView.setLayoutParams(cellParams);

            TextView labelView = new TextView(getContext());
            labelView.setText((Integer) parameter[0]);
            labelView.setTextSize(13);
            labelView.setGravity(Gravity.CENTER);
            parameterView.addView(labelView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView keywordView = new TextView(getContext());
            keywordView.setText(keyword);
            keywordView.setTextSize(12);
            keywordView.setGravity(Gravity.CENTER);
            parameterView.addView(keywordView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            parameterView.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    insertText(textEditText, keyword);
                }
            });
            currentRow.addView(parameterView);
        }
    }

    private void insertText(EditText editText, String text) {
        CharSequence content = editText.getText();
        int selectionStart = editText.getSelectionStart();
        int selectionEnd = editText.getSelectionEnd();
        if (selectionStart < 0 || selectionEnd < 0) {
            selectionStart = content.length();
            selectionEnd = selectionStart;
        }
        int start = Math.min(selectionStart, selectionEnd);
        int end = Math.max(selectionStart, selectionEnd);

        StringBuilder insertion = new StringBuilder();
        if (start == 0 || !Character.isWhitespace(content.charAt(start - 1))) {
            insertion.append(' ');
        }
        insertion.append(text);
        if (end >= content.length() || !Character.isWhitespace(content.charAt(end))) {
            insertion.append(' ');
        }

        editText.getText().replace(start, end, insertion);
        editText.setSelection(start + insertion.length());
        editText.requestFocus();
    }

    @Override
    public void save() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_PRE_PARSE_TEXT, preParseText);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
        contentValues.put(COLUMN_INT_ELEMENT_LAYER,layer);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X,getElementCentralX());
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS,radius);
        contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_SIZE,textSize);
        contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_COLOR,textColor);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR,backgroundColor);
        elementController.updateElement(elementId,contentValues);

    }

    @Override
    protected void updatePage() {
        if (simplifyPerformancePage != null){
            centralXNumberSeekbar.setValueWithNoCallBack(getElementCentralX());
            centralYNumberSeekbar.setValueWithNoCallBack(getElementCentralY());
        }

    }

    public void setElementPreParseText(String preParseText) {
        if (preParseText.equals("")){
            this.preParseText = "   ";
        } else {
            this.preParseText = preParseText;
        }
        render();
    }

    public void setElementRadius(int radius) {
        this.radius = radius;
        invalidate();
    }

    public void setElementTextColor(int textColor) {
        this.textColor = textColor;
        invalidate();
    }

    public void setElementTextSize(int textSize) {
        this.textSize = textSize;
        changeSize();
    }

    public void setElementBackgroundColor(int backgroundColor) {
        this.backgroundColor = backgroundColor;
        invalidate();
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        return true;
    }

    public static ContentValues getInitialInfo(Context context){
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE,ELEMENT_TYPE_SIMPLIFY_PERFORMANCE);
        contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_PRE_PARSE_TEXT,context.getString(R.string.simplify_performance_default_text));
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, 100);
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT,20);
        contentValues.put(COLUMN_INT_ELEMENT_LAYER,50);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X,100);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y,100);
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS,19);
        contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_SIZE,30);
        contentValues.put(COLUMN_INT_SIMPLIFY_PERFORMANCE_TEXT_COLOR,0xB3FFFFFF);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR,0xF0555555);
        return contentValues;

    }
}

