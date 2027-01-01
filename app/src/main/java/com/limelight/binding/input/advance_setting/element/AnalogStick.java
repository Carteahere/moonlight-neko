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
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper;
import com.limelight.binding.input.advance_setting.superpage.ElementEditText;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public class AnalogStick extends Element {

    private static final String COLUMN_INT_ELEMENT_DEAD_ZONE_RADIUS = COLUMN_INT_ELEMENT_SENSE;
    private static final int MIN_RADIUS = 10;
    private static final int MAX_THICK = 15;
    private static final float MIN_MOVEMENT_RANGE = 1f;

    public static final int SIZE_RADIUS_COMPLETE = 90;
    public static final int SIZE_RADIUS_ANALOG_STICK = 90;
    public static final int SIZE_RADIUS_DEADZONE = 90;
    public final static long timeoutDoubleClick = 350;

    public final static long timeoutDeadzone = 150;

    public interface AnalogStickListener {

        void onMovement(float x, float y);

        void onClick();

        void onDoubleClick();

        void onRevoke();
    }

    private enum STICK_STATE {
        NO_MOVEMENT,
        MOVED_IN_DEAD_ZONE,
        MOVED_ACTIVE
    }

    private enum CLICK_STATE {
        SINGLE,
        DOUBLE
    }

    private boolean circle_stick = true;

    private float radius_complete = 0;
    private float radius_analog_stick = 0;
    private float radius_dead_zone = 0;

    private float relative_x = 0;
    private float relative_y = 0;

    private double movement_radius = 0;
    private double movement_angle = 0;

    private float position_stick_x = 0;
    private float position_stick_y = 0;

    private SuperConfigDatabaseHelper superConfigDatabaseHelper;
    private PageDeviceController pageDeviceController;
    private AnalogStick analogStick;

    private ElementController.SendEventHandler middleValueSendHandler;
    private ElementController.SendEventHandler valueSendHandler;
    private String middleValue;
    private String value;
    private int radius;
    private int deadZoneRadius;
    private int thick;
    private int normalColor;
    private int pressedColor;
    private int backgroundColor;

    private SuperPageLayout analogStickPage;
    private NumberSeekbar centralXNumberSeekbar;
    private NumberSeekbar centralYNumberSeekbar;
    private NumberSeekbar thickNumberSeekbar;

    private final Paint paintStick = new Paint();
    private final Paint paintBackground = new Paint();
    private final Paint paintEdit = new Paint();
    private final RectF rect = new RectF();
    private AnalogStick.STICK_STATE stick_state = AnalogStick.STICK_STATE.NO_MOVEMENT;
    private AnalogStick.CLICK_STATE click_state = AnalogStick.CLICK_STATE.SINGLE;

    private AnalogStickListener listener;
    private long timeLastClick = 0;

    private static double getMovementRadius(float x, float y) {
        return Math.sqrt(x * x + y * y);
    }

    private static double getAngle(float way_x, float way_y) {
        if (way_x == 0) {
            return way_y < 0 ? 0 : Math.PI;
        } else if (way_y == 0) {
            if (way_x > 0) {
                return Math.PI * 3 / 2;
            } else if (way_x < 0) {
                return Math.PI * 1 / 2;
            }
        }
        if (way_x > 0) {
            if (way_y < 0) {
                return 3 * Math.PI / 2 + Math.atan((double) (-way_y / way_x));
            } else {
                return Math.PI + Math.atan((double) (way_x / way_y));
            }
        } else {
            if (way_y > 0) {
                return Math.PI / 2 + Math.atan((double) (way_y / -way_x));
            } else {
                return 0 + Math.atan((double) (-way_x / -way_y));
            }
        }
    }

    public AnalogStick(Map<String,Object> attributesMap,
                       ElementController controller,
                       PageDeviceController pageDeviceController, Context context) {
        super(attributesMap,controller,context);
        position_stick_x = getWidth() / 2;
        position_stick_y = getHeight() / 2;

        this.pageDeviceController = pageDeviceController;
        this.analogStick = this;

        DisplayMetrics displayMetrics = new DisplayMetrics();
        ((Game)context).getWindowManager().getDefaultDisplay().getRealMetrics(displayMetrics);
        super.centralXMax = displayMetrics.widthPixels;
        super.centralXMin = 0;
        super.centralYMax = displayMetrics.heightPixels;
        super.centralYMin = 0;
        super.widthMax = displayMetrics.widthPixels;
        super.widthMin = 100;
        super.heightMax = displayMetrics.heightPixels;
        super.heightMin = 100;

        paintBackground.setStyle(Paint.Style.FILL);
        paintStick.setStyle(Paint.Style.STROKE);
        paintEdit.setStyle(Paint.Style.STROKE);
        paintEdit.setStrokeWidth(4);
        paintEdit.setPathEffect(new DashPathEffect(new float[]{10, 20}, 0));

        radius = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_RADIUS)).intValue();
        deadZoneRadius = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_DEAD_ZONE_RADIUS)).intValue();
        thick = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_THICK)).intValue();
        normalColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_NORMAL_COLOR)).intValue();
        pressedColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_PRESSED_COLOR)).intValue();
        backgroundColor = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_BACKGROUND_COLOR)).intValue();
        middleValue = (String) attributesMap.get(COLUMN_STRING_ELEMENT_MIDDLE_VALUE);
        value = (String) attributesMap.get(COLUMN_STRING_ELEMENT_VALUE);
        middleValueSendHandler = controller.getSendEventHandler(middleValue);
        valueSendHandler = controller.getSendEventHandler(value);

        radius = Math.max(MIN_RADIUS, radius);
        thick = Math.max(0, Math.min(thick, getMaxAllowedThick()));
        updateRadiusMetrics();

        listener = new AnalogStickListener() {
            @Override
            public void onMovement(float x, float y) {
                valueSendHandler.sendEvent((int) (x * 0x7FFE),(int) (y * 0x7FFE));
            }

            @Override
            public void onClick() {
                elementController.buttonVibrator();
            }

            @Override
            public void onDoubleClick() {
                middleValueSendHandler.sendEvent(true);
            }

            @Override
            public void onRevoke() {
                middleValueSendHandler.sendEvent(false);
            }
        };
    }

    private int getMaxAllowedThick() {
        float maxByRange = (getPercent(radius, 80) - MIN_MOVEMENT_RANGE) / 2f;
        return Math.max(0, Math.min(MAX_THICK, (int) Math.floor(maxByRange)));
    }

    private void updateRadiusMetrics() {
        radius_analog_stick = getPercent(radius, 20);
        float rawComplete = getPercent(radius, 100) - 2 * thick;
        radius_complete = Math.max(rawComplete, radius_analog_stick + MIN_MOVEMENT_RANGE);
        radius_dead_zone = getPercent(radius, deadZoneRadius);
    }

    private void notifyOnMovement(float x, float y) {
        listener.onMovement(x, y);
    }

    private void notifyOnClick() {
        listener.onClick();
    }

    private void notifyOnDoubleClick() {
        listener.onDoubleClick();
    }

    private void notifyOnRevoke() {
        listener.onRevoke();
    }

    @Override
    protected void onElementDraw(Canvas canvas) {
        paintBackground.setColor(backgroundColor);
        canvas.drawCircle(radius, radius, radius_complete, paintBackground);

        paintStick.setStrokeWidth(thick);
        if (!isPressed() || click_state == AnalogStick.CLICK_STATE.SINGLE) {
            paintStick.setColor(normalColor);
        } else {
            paintStick.setColor(pressedColor);
        }
        canvas.drawCircle(radius, radius, radius_complete, paintStick);

        paintStick.setColor(normalColor);
        canvas.drawCircle(radius, radius, radius_dead_zone, paintStick);

        switch (stick_state) {
            case NO_MOVEMENT: {
                paintStick.setColor(normalColor);
                canvas.drawCircle(radius, radius, radius_analog_stick, paintStick);
                break;
            }
            case MOVED_IN_DEAD_ZONE:
            case MOVED_ACTIVE: {
                paintStick.setColor(pressedColor);
                canvas.drawCircle(position_stick_x, position_stick_y, radius_analog_stick, paintStick);
                break;
            }
        }

        ElementController.Mode mode = elementController.getMode();
        if (mode == ElementController.Mode.Edit || mode == ElementController.Mode.Select){
            rect.left = rect.top = 2;
            rect.right = getWidth() - 2;
            rect.bottom = getHeight() - 2;
            paintEdit.setColor(editColor);
            canvas.drawRect(rect,paintEdit);

        }
    }

    private void updatePosition(long eventTime) {
        float complete = Math.max(radius_complete - radius_analog_stick, MIN_MOVEMENT_RANGE);

        float correlated_y = (float) (Math.sin(Math.PI / 2 - movement_angle) * (movement_radius));
        float correlated_x = (float) (Math.cos(Math.PI / 2 - movement_angle) * (movement_radius));

        position_stick_x = radius - correlated_x;
        position_stick_y = radius - correlated_y;

        stick_state = (stick_state == AnalogStick.STICK_STATE.MOVED_ACTIVE ||
                movement_radius > radius_dead_zone) ?
                AnalogStick.STICK_STATE.MOVED_ACTIVE : AnalogStick.STICK_STATE.MOVED_IN_DEAD_ZONE;

        if (stick_state == AnalogStick.STICK_STATE.MOVED_ACTIVE) {
            float x = Math.max(-1f, Math.min(1f, (float) (-correlated_x / complete)));
            float y = Math.max(-1f, Math.min(1f, (float) (correlated_y / complete)));
            notifyOnMovement(x, y);
        }
    }

    @Override
    public boolean onElementTouchEvent(MotionEvent event) {
        AnalogStick.CLICK_STATE lastClickState = click_state;

        relative_x = -(radius - event.getX());
        relative_y = -(radius - event.getY());

        movement_radius = getMovementRadius(relative_x, relative_y);
        movement_angle = getAngle(relative_x, relative_y);

        if (movement_radius > radius_complete && !isPressed())
            return false;

        float maxMovementRadius = Math.max(radius_complete - radius_analog_stick, MIN_MOVEMENT_RANGE);
        if (movement_radius > maxMovementRadius) {
            movement_radius = maxMovementRadius;
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                stick_state = AnalogStick.STICK_STATE.MOVED_IN_DEAD_ZONE;
                if (lastClickState == AnalogStick.CLICK_STATE.SINGLE &&
                        event.getEventTime() - timeLastClick <= timeoutDoubleClick) {
                    click_state = AnalogStick.CLICK_STATE.DOUBLE;
                    notifyOnDoubleClick();
                } else {
                    click_state = AnalogStick.CLICK_STATE.SINGLE;
                    notifyOnClick();
                }
                timeLastClick = event.getEventTime();
                setPressed(true);
                break;
            }
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP: {
                setPressed(false);
                break;
            }
        }

        if (isPressed()) {
            updatePosition(event.getEventTime());
        } else {
            stick_state = AnalogStick.STICK_STATE.NO_MOVEMENT;
            notifyOnRevoke();

            notifyOnMovement(0, 0);
        }
        invalidate();
        return true;
    }

    @Override
    protected SuperPageLayout getInfoPage() {
        if (analogStickPage == null){
            analogStickPage = (SuperPageLayout) LayoutInflater.from(getContext()).inflate(R.layout.page_analog_stick,null);
            centralXNumberSeekbar = analogStickPage.findViewById(R.id.page_analog_stick_central_x);
            centralYNumberSeekbar = analogStickPage.findViewById(R.id.page_analog_stick_central_y);

        }

        NumberSeekbar radiusNumberSeekbar = analogStickPage.findViewById(R.id.page_analog_stick_radius);
        TextView middleValueTextView = analogStickPage.findViewById(R.id.page_analog_stick_middle_value);
        RadioGroup modeRadioGroup = analogStickPage.findViewById(R.id.page_analog_stick_value);
        NumberSeekbar deadZoneRadiusNumberSeekbar = analogStickPage.findViewById(R.id.page_analog_stick_sense);
        thickNumberSeekbar = analogStickPage.findViewById(R.id.page_analog_stick_thick);
        NumberSeekbar layerNumberSeekbar = analogStickPage.findViewById(R.id.page_analog_stick_layer);
        ElementEditText normalColorEditText = analogStickPage.findViewById(R.id.page_analog_stick_normal_color);
        ElementEditText pressedColorEditText = analogStickPage.findViewById(R.id.page_analog_stick_pressed_color);
        ElementEditText backgroundColorEditText = analogStickPage.findViewById(R.id.page_analog_stick_background_color);
        Button copyButton = analogStickPage.findViewById(R.id.page_analog_stick_copy);
        Button deleteButton = analogStickPage.findViewById(R.id.page_analog_stick_delete);

        View lsrsSection = analogStickPage.findViewById(R.id.page_analog_stick_lsrs_section);

        bindFunctionRadios(analogStickPage, R.id.page_analog_stick_function_group,
                new int[]{R.id.fn_stick_gamepad, R.id.fn_stick_keyboard,
                        R.id.fn_stick_hidden_gamepad, R.id.fn_stick_hidden_keyboard},
                new int[]{ELEMENT_TYPE_ANALOG_STICK, ELEMENT_TYPE_DIGITAL_STICK,
                        ELEMENT_TYPE_INVISIBLE_ANALOG_STICK, ELEMENT_TYPE_INVISIBLE_DIGITAL_STICK},
                new OnFunctionChanged() {
                    @Override
                    public void onFunctionChanged(int newType, ContentValues defaults) {
                        updateLsrsSection(lsrsSection, newType);
                        Object v = defaults.get(COLUMN_STRING_ELEMENT_MIDDLE_VALUE);
                        if (v instanceof String) {
                            setElementMiddleValue((String) v);
                            middleValueTextView.setText(pageDeviceController.getKeyNameByValue(middleValue));
                        }
                    }
                });

        updateLsrsSection(lsrsSection, elementType);

        RadioButton radioButton = modeRadioGroup.findViewWithTag(value);
        if (radioButton != null) {
            radioButton.setChecked(true);
        }
        modeRadioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                String newValue = group.findViewById(checkedId).getTag().toString();
                setElementValue(newValue);
                setElementMiddleValue(newValue.equals("LS") ? "g64" : "g128");
                middleValueTextView.setText(pageDeviceController.getKeyNameByValue(middleValue));
                save();
            }
        });

        middleValueTextView.setText(pageDeviceController.getKeyNameByValue(middleValue));
        middleValueTextView.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                PageDeviceController.DeviceCallBack deviceCallBack = new PageDeviceController.DeviceCallBack() {
                    @Override
                    public void OnKeyClick(TextView key) {
                        ((TextView) v).setText(key.getText());
                        setElementMiddleValue(key.getTag().toString());
                        save();
                    }
                };
                pageDeviceController.open(deviceCallBack,View.VISIBLE,View.VISIBLE,View.VISIBLE);
            }
        });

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

        deadZoneRadiusNumberSeekbar.setValueWithNoCallBack(deadZoneRadius);
        deadZoneRadiusNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementDeadZoneRadius(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                save();
            }
        });

        radiusNumberSeekbar.setProgressMax(widthMax < heightMax ? widthMax / 2 : heightMax / 2);
        radiusNumberSeekbar.setProgressMin(widthMin/2);
        radiusNumberSeekbar.setValueWithNoCallBack(radius);
        radius = radiusNumberSeekbar.getValue();
        updateRadiusMetrics();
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

        thickNumberSeekbar.setProgressMax(getMaxAllowedThick());
        thickNumberSeekbar.setValueWithNoCallBack(thick);
        thickNumberSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setElementThick(progress);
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

        normalColorEditText.setTextWithNoTextChangedCallBack(String.format("%08X",normalColor));
        normalColorEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        normalColorEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")){
                    setElementNormalColor((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });

        pressedColorEditText.setTextWithNoTextChangedCallBack(String.format("%08X",pressedColor));
        pressedColorEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        pressedColorEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
            @Override
            public void textChanged(String text) {
                if (text.matches("^[A-F0-9]{8}$")){
                    setElementPressedColor((int) Long.parseLong(text, 16));
                    save();
                }
            }
        });

        backgroundColorEditText.setTextWithNoTextChangedCallBack(String.format("%08X",backgroundColor));
        backgroundColorEditText.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new HexInputFilter()});
        backgroundColorEditText.setOnTextChangedListener(new ElementEditText.OnTextChangedListener() {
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
                contentValues.put(COLUMN_INT_ELEMENT_TYPE,ELEMENT_TYPE_ANALOG_STICK);
                contentValues.put(COLUMN_STRING_ELEMENT_VALUE,value);
                contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE,middleValue);
                contentValues.put(COLUMN_INT_ELEMENT_DEAD_ZONE_RADIUS, deadZoneRadius);
                contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
                contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
                contentValues.put(COLUMN_INT_ELEMENT_LAYER,layer);
                contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X,Math.max(Math.min(getElementCentralX() + getElementWidth(),centralXMax),centralXMin));
                contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
                contentValues.put(COLUMN_INT_ELEMENT_RADIUS,radius);
                contentValues.put(COLUMN_INT_ELEMENT_THICK,thick);
                contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR,normalColor);
                contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR,pressedColor);
                contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR,backgroundColor);
                elementController.addElement(contentValues);
            }
        });

        deleteButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                elementController.toggleInfoPage(analogStickPage);
                elementController.deleteElement(analogStick);
            }
        });

        return analogStickPage;
    }

    private void updateLsrsSection(View lsrsSection, int stickType) {
        if (lsrsSection == null) {
            return;
        }
        boolean gamepad = stickType == ELEMENT_TYPE_ANALOG_STICK
                || stickType == ELEMENT_TYPE_INVISIBLE_ANALOG_STICK;
        android.widget.RadioGroup group = lsrsSection.findViewById(R.id.page_analog_stick_value);
        if (group != null) {
            setSectionEnabled(group, gamepad);
        }
    }

    @Override
    public void syncFunctionPageState() {
        if (analogStickPage != null) {
            updateLsrsSection(analogStickPage.findViewById(R.id.page_analog_stick_lsrs_section), elementType);
        }
    }

    @Override
    public void save() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE,value);
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE,middleValue);
        contentValues.put(COLUMN_INT_ELEMENT_DEAD_ZONE_RADIUS, deadZoneRadius);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH, getElementWidth());
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT, getElementHeight());
        contentValues.put(COLUMN_INT_ELEMENT_LAYER,layer);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X, getElementCentralX());
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y, getElementCentralY());
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS,radius);
        contentValues.put(COLUMN_INT_ELEMENT_THICK,thick);
        contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR,normalColor);
        contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR,pressedColor);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR,backgroundColor);
        elementController.updateElement(elementId,contentValues);

    }

    @Override
    protected void updatePage() {
        if (analogStickPage != null){
            centralXNumberSeekbar.setValueWithNoCallBack(getElementCentralX());
            centralYNumberSeekbar.setValueWithNoCallBack(getElementCentralY());
        }

    }

    public void setElementValue(String value) {
        this.value = value;
        valueSendHandler = elementController.getSendEventHandler(value);
    }

    public void setElementMiddleValue(String middleValue) {
        this.middleValue = middleValue;
        middleValueSendHandler = elementController.getSendEventHandler(middleValue);
    }

    public void setElementRadius(int radius) {
        this.radius = Math.max(MIN_RADIUS, radius);
        int maxAllowedThick = getMaxAllowedThick();
        if (this.thick > maxAllowedThick) {
            this.thick = maxAllowedThick;
        }
        if (thickNumberSeekbar != null) {
            thickNumberSeekbar.setProgressMax(maxAllowedThick);
            thickNumberSeekbar.setValueWithNoCallBack(this.thick);
        }
        updateRadiusMetrics();
        setElementWidth(this.radius*2);
        setElementHeight(this.radius*2);
        invalidate();
    }

    public void setElementDeadZoneRadius(int deadZoneRadius) {
        this.deadZoneRadius = deadZoneRadius;
        radius_dead_zone = getPercent(radius, deadZoneRadius);
        invalidate();
    }

    public void setElementThick(int thick) {
        this.thick = Math.max(0, Math.min(thick, getMaxAllowedThick()));
        if (thickNumberSeekbar != null) {
            thickNumberSeekbar.setValueWithNoCallBack(this.thick);
        }
        updateRadiusMetrics();
        invalidate();
    }

    public void setElementNormalColor(int normalColor) {
        this.normalColor = normalColor;
        invalidate();
    }

    public void setElementPressedColor(int pressedColor) {
        this.pressedColor = pressedColor;
        invalidate();
    }

    public void setElementBackgroundColor(int backgroundColor) {
        this.backgroundColor = backgroundColor;
        invalidate();
    }

    public static ContentValues getInitialInfo(){
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_INT_ELEMENT_TYPE,ELEMENT_TYPE_ANALOG_STICK);
        contentValues.put(COLUMN_STRING_ELEMENT_VALUE,"LS");
        contentValues.put(COLUMN_STRING_ELEMENT_MIDDLE_VALUE,"g64");
        contentValues.put(COLUMN_INT_ELEMENT_DEAD_ZONE_RADIUS,30);
        contentValues.put(COLUMN_INT_ELEMENT_WIDTH,200);
        contentValues.put(COLUMN_INT_ELEMENT_HEIGHT,200);
        contentValues.put(COLUMN_INT_ELEMENT_LAYER,50);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_X,400);
        contentValues.put(COLUMN_INT_ELEMENT_CENTRAL_Y,400);
        contentValues.put(COLUMN_INT_ELEMENT_RADIUS,100);
        contentValues.put(COLUMN_INT_ELEMENT_THICK,5);
        contentValues.put(COLUMN_INT_ELEMENT_NORMAL_COLOR,0xF0888888);
        contentValues.put(COLUMN_INT_ELEMENT_PRESSED_COLOR,0xF00000FF);
        contentValues.put(COLUMN_INT_ELEMENT_BACKGROUND_COLOR,0x00FFFFFF);
        return contentValues;

    }
}
