package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.BatteryManager;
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
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DeviceParams extends Element {

    private static final Object[][] DEVICE_PARAMS_PARAMETERS = {
            {R.string.device_param_power, "power"},
            {R.string.device_param_temperature, "temp"},
            {R.string.device_param_time, "time"},
            {R.string.device_param_stream_time, "stream_time"},
            {R.string.device_param_cpu_speed, "CPU_speed"},
            {R.string.device_param_battery_power, "battery_power"},
            {R.string.device_param_memory, "memory"},
            {R.string.simplify_param_line_break, "line"},
    };
    private static final String COLUMN_INT_DEVICE_PARAMS_TEXT_SIZE = COLUMN_INT_ELEMENT_THICK;
    private static final String COLUMN_INT_DEVICE_PARAMS_TEXT_COLOR = COLUMN_INT_ELEMENT_NORMAL_COLOR;
    private static final String COLUMN_STRING_DEVICE_PARAMS_PRE_PARSE_TEXT = COLUMN_STRING_ELEMENT_TEXT;

    private static final long REFRESH_INTERVAL_MS = 1000;

    private DeviceParams deviceParams;
    private final Pattern pattern = Pattern.compile("##(.*?)##");
    private final DisplayMetrics displayMetrics = new DisplayMetrics();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    private String afterParseText = "null";
    private String[] afterParseLines = new String[]{"null"};
    private int lineHeight;

    private String preParseText;
    private int radius;
    private int verticalPadding;
    private int textColor;
    private int textSize;
    private int layer;
    private int backgroundColor;

    private SuperPageLayout deviceParamsPage;
    private NumberSeekbar centralXNumberSeekbar;
    private NumberSeekbar centralYNumberSeekbar;
    private NumberSeekbar radiusNumberSeekbar;

    private final Paint paintBackground = new Paint();
    private final Paint paintText = new Paint();
    private final Paint paintEdit = new Paint();
    private final RectF rect = new RectF();

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            display();
            postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    public DeviceParams(Map<String, Object> attributesMap,
                        ElementController controller,
                        Context context) {
        super(attributesMap, controller, context);
        this.deviceParams = this;
        ((Game) context).getWindowManager().getDefaultDisplay().getRealMetrics(displayMetrics);
        super.centralXMax = displayMetrics.widthPixels;
        super.centralXMin = 0;
        super.centralYMax = displayMetrics.heightPixels;
        super.centralYMin = 0;
        super.widthMax = 100000;
        super.widthMin = 0;
        super.heightMax = 100000;
        super.heightMin = 0;

        paintEdit.setStyle(Paint.Style.STROKE);
        paintEdit.setStrokeWidth(4);
        paintEdit.setPathEffect(new DashPathEffect(new float[]{10, 20}, 0));
        paintText.setTextAlign(Paint.Align.CENTER);
        paintBackground.setStyle(Paint.Style.FILL);

        preParseText = (String) attributesMap.get(COLUMN_STRING_DEVICE_PARAMS_PRE_PARSE_TEXT);
        radius = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_RADIUS)).intValue();
        layer = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_LAYER)).intValue();
        textSize = ((Long) attributesMap.get(COLUMN_INT_DEVICE_PARAMS_TEXT_SIZE)).intValue();
        textColor = ((Long) attributesMap.get(COLUMN_INT_DEVICE_PARAMS_TEXT_COLOR)).intValue();
        backgroundColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_BACKGROUND_COLOR)).intValue();

        // 构造时尚未挂到布局上，getLayoutParams() 为 null，此时不能测量或调整尺寸，
        // 具体内容在 onAttachedToWindow 之后通过 display() 生成。
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(refreshRunnable);
        // 挂到布局之后再生成内容并调整尺寸，此时 getLayoutParams() 才可用
        post(new Runnable() {
            @Override
            public void run() {
                display();
            }
        });
        postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(refreshRunnable);
        super.onDetachedFromWindow();
    }

    private void display() {
        Matcher matcher = pattern.matcher(preParseText == null ? "" : preParseText);
        StringBuffer sb = new StringBuffer();
        try {
            while (matcher.find()) {
                String key = matcher.group(1);
                String replacement;
                if ("line".equals(key)) {
                    replacement = "\n";
                } else if ("power".equals(key)) {
                    replacement = getBatteryPower();
                } else if ("temp".equals(key) || "temperature".equals(key)) {
                    replacement = getBatteryTemperature();
                } else if ("time".equals(key)) {
                    replacement = timeFormat.format(new Date());
                } else if ("stream_time".equals(key) || "streamtime".equals(key)) {
                    replacement = getStreamTime();
                } else if ("CPU_speed".equals(key) || "cpu_speed".equals(key) || "cpu".equals(key)) {
                    replacement = getCpuSpeed();
                } else if ("battery_power".equals(key) || "batteryPower".equals(key)) {
                    replacement = getBatteryPowerWatt();
                } else if ("memory".equals(key)) {
                    replacement = getMemoryUsage();
                } else {
                    replacement = "";
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(sb);
            afterParseText = sb.toString();
        } catch (Exception e) {
            afterParseText = "error";
        }
        changeSize();
    }

    private String getBatteryPower() {
        Intent intent = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) {
            return "";
        }
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            return "";
        }
        int percent = Math.round(level * 100f / scale);
        return percent + "%";
    }

    private String getBatteryTemperature() {
        Intent intent = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) {
            return "";
        }
        int temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        if (temperature == Integer.MIN_VALUE) {
            return "";
        }
        return String.format(Locale.US, "%.1f°C", temperature / 10f);
    }

    private String getStreamTime() {
        Game game = (Game) getContext();
        long start = game.getStreamStartElapsedRealtime();
        if (start <= 0) {
            return "00:00:00";
        }
        long elapsedSeconds = Math.max(0, (android.os.SystemClock.elapsedRealtime() - start) / 1000);
        long hours = elapsedSeconds / 3600;
        long minutes = (elapsedSeconds % 3600) / 60;
        long seconds = elapsedSeconds % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private String getCpuSpeed() {
        // 取各核心当前频率的平均值（kHz），随负载动态变化，而不是固定的最大频率
        long totalKhz = 0;
        int count = 0;
        for (int i = 0; i < 32; i++) {
            String value = readFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq");
            if (value == null) {
                if (i == 0) {
                    continue;
                } else {
                    break;
                }
            }
            Long khz = parseLongOrNull(value);
            if (khz != null && khz > 0) {
                totalKhz += khz;
                count++;
            }
        }
        if (count == 0) {
            // 部分设备不允许读取当前频率，退回最大频率
            for (int i = 0; i < 32; i++) {
                String value = readFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_max_freq");
                if (value == null) {
                    if (i == 0) {
                        continue;
                    } else {
                        break;
                    }
                }
                Long khz = parseLongOrNull(value);
                if (khz != null && khz > 0) {
                    totalKhz += khz;
                    count++;
                }
            }
        }
        if (count == 0) {
            return "";
        }
        float mhz = totalKhz / (float) count / 1000f;
        if (mhz >= 1000f) {
            return String.format(Locale.US, "%.2f GHz", mhz / 1000f);
        }
        return String.format(Locale.US, "%.0f MHz", mhz);
    }

    private String getBatteryPowerWatt() {
        // 通过 BatteryManager 读取电池电流(µA)与电压(µV)计算功率，普通应用无需权限即可读取。
        // 电流符号约定：充电为负、耗电为正，因此取反后使 充电为正、耗电为负。
        try {
            android.os.BatteryManager batteryManager =
                    (android.os.BatteryManager) getContext().getSystemService(Context.BATTERY_SERVICE);
            if (batteryManager == null) {
                return "";
            }
            long currentUa = batteryManager.getLongProperty(
                    android.os.BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (currentUa == Long.MIN_VALUE || currentUa == 0) {
                // 部分设备不提供电流值（返回 MIN_VALUE 或恒为 0）
                return "";
            }
            long voltageUv = readBatteryVoltageMicroVolts();
            if (voltageUv <= 0) {
                return "";
            }
            float watt = currentUa * voltageUv / 1e12f;
            return String.format(Locale.US, "%.2f W", -watt);
        } catch (Exception e) {
            return "";
        }
    }

    private long readBatteryVoltageMicroVolts() {
        Intent intent = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) {
            return -1;
        }
        int voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
        if (voltageMv <= 0) {
            return -1;
        }
        return voltageMv * 1000L;
    }

    private Long parseLongOrNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String getMemoryUsage() {
        android.app.ActivityManager activityManager =
                (android.app.ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager == null) {
            return "";
        }
        android.app.ActivityManager.MemoryInfo memoryInfo = new android.app.ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(memoryInfo);
        long total = memoryInfo.totalMem;
        long used = total - memoryInfo.availMem;
        if (total <= 0) {
            return "";
        }
        int percent = Math.round(used * 100f / total);
        return percent + "%";
    }

    private String readFile(String path) {
        java.io.BufferedReader reader = null;
        try {
            reader = new java.io.BufferedReader(new java.io.FileReader(path));
            return reader.readLine();
        } catch (Exception e) {
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void changeSize() {
        if (getLayoutParams() == null) {
            // 尚未加入布局，等挂载后再计算尺寸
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
        int width = maxLineWidth;
        int height = lineHeight * afterParseLines.length + verticalPadding + verticalPadding;
        if (width != getElementWidth() || height != getElementHeight()) {
            setElementWidth(width);
            setElementHeight(height);
        }
        if (radiusNumberSeekbar != null) {
            radiusNumberSeekbar.setProgressMax(Math.min(getElementWidth(), getElementHeight()) / 2);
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
            canvas.drawText(afterParseLines[i], centerX, verticalPadding + textSize + i * lineHeight, paintText);
        }

        ElementController.Mode mode = elementController.getMode();
        if (mode == ElementController.Mode.Edit || mode == ElementController.Mode.Select) {
            rect.left = rect.top = 2;
            rect.right = getElementWidth() - 2;
            rect.bottom = getElementHeight() - 2;
            paintEdit.setColor(editColor);
            canvas.drawRect(rect, paintEdit);
        }
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        if (deviceParamsPage == null) {
            deviceParamsPage = (SuperPageLayout) LayoutInflater.from(getContext()).inflate(R.layout.page_device_params, null);
            centralXNumberSeekbar = deviceParamsPage.findViewById(R.id.page_device_params_central_x);
            centralYNumberSeekbar = deviceParamsPage.findViewById(R.id.page_device_params_central_y);
        }

        radiusNumberSeekbar = deviceParamsPage.findViewById(R.id.page_device_params_radius);
        EditText textEditText = deviceParamsPage.findViewById(R.id.page_device_params_text);
        Button textEnsureButton = deviceParamsPage.findViewById(R.id.page_device_params_text_ensure);
        Button textResetButton = deviceParamsPage.findViewById(R.id.page_device_params_text_reset);
        NumberSeekbar textSizeNumberSeekbar = deviceParamsPage.findViewById(R.id.page_device_params_text_size);
        NumberSeekbar layerNumberSeekbar = deviceParamsPage.findViewById(R.id.page_device_params_layer);
        ElementEditText textColorElementEditText = deviceParamsPage.findViewById(R.id.page_device_params_text_color);
        ElementEditText backgroundColorElementEditText = deviceParamsPage.findViewById(R.id.page_device_params_background_color);
        Button copyButton = deviceParamsPage.findViewById(R.id.page_device_params_copy);
        Button deleteButton = deviceParamsPage.findViewById(R.id.page_device_params_delete);
        LinearLayout parameterContainer = deviceParamsPage.findViewById(R.id.page_device_params_parameters);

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
                String defaultText = getContext().getString(R.string.device_params_default_text);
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

        textColorElementEditText.setTextWithNoTextChangedCallBack(String.format("%08X", textColor));
        textColorElementEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        textColorElementEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")) {
                    setElementTextColor((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });

        backgroundColorElementEditText.setTextWithNoTextChangedCallBack(String.format("%08X", backgroundColor));
        backgroundColorElementEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        backgroundColorElementEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")) {
                    setElementBackgroundColor((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });

        copyButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_DEVICE_PARAMS);
                contentValues.put(COLUMN_STRING_DEVICE_PARAMS_PRE_PARSE_TEXT, preParseText);
                contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
                contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
                contentValues.put(COLUMN_INT_ELEMENT_LAYER, layer);
                contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, Math.max(Math.min(getElementCentralX() + getElementWidth(), centralXMax), centralXMin));
                contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
                contentValues.put(COLUMN_INT_ELEMENT_RADIUS, radius);
                contentValues.put(COLUMN_INT_DEVICE_PARAMS_TEXT_SIZE, textSize);
                contentValues.put(COLUMN_INT_DEVICE_PARAMS_TEXT_COLOR, textColor);
                contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, backgroundColor);
                elementController.addElement(contentValues);
            }
        });

        deleteButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                elementController.toggleInfoPage(deviceParamsPage);
                elementController.deleteElement(deviceParams);
            }
        });

        return deviceParamsPage;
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
        for (int i = 0; i < DEVICE_PARAMS_PARAMETERS.length; i++) {
            Object[] parameter = DEVICE_PARAMS_PARAMETERS[i];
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
        contentValues.put(COLUMN_STRING_DEVICE_PARAMS_PRE_PARSE_TEXT, preParseText);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
        contentValues.put(COLUMN_INT_ELEMENT_LAYER, layer);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, getElementCentralX());
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS, radius);
        contentValues.put(COLUMN_INT_DEVICE_PARAMS_TEXT_SIZE, textSize);
        contentValues.put(COLUMN_INT_DEVICE_PARAMS_TEXT_COLOR, textColor);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, backgroundColor);
        elementController.updateElement(elementId, contentValues);
    }

    @Override
    protected void updatePage() {
        if (deviceParamsPage != null) {
            centralXNumberSeekbar.setValueWithNoCallBack(getElementCentralX());
            centralYNumberSeekbar.setValueWithNoCallBack(getElementCentralY());
        }
    }

    public void setElementPreParseText(String preParseText) {
        if (preParseText.equals("")) {
            this.preParseText = "   ";
        } else {
            this.preParseText = preParseText;
        }
        display();
    }

    public void setElementRadius(int radius) {
        this.radius = radius;
        invalidate();
    }

    public void setElementVerticalPadding(int verticalPadding) {
        this.verticalPadding = verticalPadding;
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

    public static ContentValues getInitialInfo(Context context) {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE, ELEMENT_TYPE_DEVICE_PARAMS);
        contentValues.put(COLUMN_STRING_DEVICE_PARAMS_PRE_PARSE_TEXT, context.getString(R.string.device_params_default_text));
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, 100);
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, 20);
        contentValues.put(COLUMN_INT_ELEMENT_LAYER, 50);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, 100);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, 100);
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS, 19);
        contentValues.put(COLUMN_INT_DEVICE_PARAMS_TEXT_SIZE, 30);
        contentValues.put(COLUMN_INT_DEVICE_PARAMS_TEXT_COLOR, 0xB3FFFFFF);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR, 0xF0555555);
        return contentValues;
    }
}
