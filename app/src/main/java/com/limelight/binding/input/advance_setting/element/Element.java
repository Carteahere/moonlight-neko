package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputFilter;
import android.text.Spanned;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.Map;

public abstract class Element extends View {

    public static final String COLUMN_LONG_CONFIG_ID = "config_id";
    public static final String COLUMN_LONG_ELEMENT_ID = "element_id";
    public static final String COLUMN_INT_ELEMENT_TYPE = "element_type";
    public static final String COLUMN_STRING_ELEMENT_VALUE = "element_value";
    public static final String COLUMN_STRING_ELEMENT_MIDDLE_VALUE = "element_middle_value";
    public static final String COLUMN_STRING_ELEMENT_UP_VALUE = "element_up_value";
    public static final String COLUMN_STRING_ELEMENT_DOWN_VALUE = "element_down_value";
    public static final String COLUMN_STRING_ELEMENT_LEFT_VALUE = "element_left_value";
    public static final String COLUMN_STRING_ELEMENT_RIGHT_VALUE = "element_right_value";
    public static final String COLUMN_STRING_ELEMENT_TEXT = "element_text";
    public static final String COLUMN_INT_ELEMENT_WIDTH = "element_width";
    public static final String COLUMN_INT_ELEMENT_HEIGHT = "element_height";
    public static final String COLUMN_INT_ELEMENT_LAYER = "element_layer";
    public static final String COLUMN_INT_ELEMENT_MODE = "element_mode";
    public static final String COLUMN_INT_ELEMENT_TURBO = "element_turbo";
    public static final String COLUMN_INT_ELEMENT_LINEAR_TRIGGER = "element_linear_trigger";
    public static final String COLUMN_INT_ELEMENT_TRIGGER_MAX = "element_trigger_max";
    public static final String COLUMN_INT_ELEMENT_TRIGGER_RAMP_TIME = "element_trigger_ramp_time";
    public static final String COLUMN_INT_ELEMENT_FUNCTION = "element_function";
    public static final String COLUMN_INT_ELEMENT_SENSE = "element_sense";
    public static final String COLUMN_INT_ELEMENT_CENTRAL_X = "element_central_x";
    public static final String COLUMN_INT_ELEMENT_CENTRAL_Y = "element_central_y";
    public static final String COLUMN_INT_ELEMENT_RADIUS = "element_radius";
    public static final String COLUMN_INT_ELEMENT_OPACITY = "element_opacity";
    public static final String COLUMN_INT_ELEMENT_THICK = "element_thick";
    public static final String COLUMN_INT_ELEMENT_NORMAL_COLOR = "element_color";
    public static final String COLUMN_INT_ELEMENT_PRESSED_COLOR = "element_pressed_color";
    public static final String COLUMN_INT_ELEMENT_BACKGROUND_COLOR = "element_background_color";
    public static final String COLUMN_INT_ELEMENT_CHILD_POSITION_FOLLOW = "element_child_position_follow";
    public static final String COLUMN_INT_ELEMENT_CHILD_OTHER_FOLLOW = "element_child_other_follow";

    public static final int ELEMENT_TYPE_DIGITAL_COMMON_BUTTON = 0;
    public static final int ELEMENT_TYPE_GAMEPAD_BUTTON = 5;
    public static final int ELEMENT_TYPE_DIGITAL_SWITCH_BUTTON = 1;
    public static final int ELEMENT_TYPE_DIGITAL_MOVABLE_BUTTON = 2;
    public static final int ELEMENT_TYPE_DIGITAL_COMBINE_BUTTON = 3;
    public static final int ELEMENT_TYPE_GROUP_BUTTON = 4;
    public static final int ELEMENT_TYPE_DIGITAL_PAD = 20;
    public static final int ELEMENT_TYPE_GAMEPAD_PAD = 21;
    public static final int ELEMENT_TYPE_UNIVERSAL_PAD = 22;

    public static final int FUNCTION_PAD_KEYBOARD = 0;
    public static final int FUNCTION_PAD_GAMEPAD = 1;
    public static final int ELEMENT_TYPE_ANALOG_STICK = 30;
    public static final int ELEMENT_TYPE_DIGITAL_STICK = 31;
    public static final int ELEMENT_TYPE_INVISIBLE_ANALOG_STICK = 32;
    public static final int ELEMENT_TYPE_INVISIBLE_DIGITAL_STICK = 33;
    public static final int ELEMENT_TYPE_UNIVERSAL_STICK = 34;

    public static final int FUNCTION_STICK_GAMEPAD = 0;
    public static final int FUNCTION_STICK_KEYBOARD = 1;
    public static final int FUNCTION_STICK_HIDDEN_GAMEPAD = 2;
    public static final int FUNCTION_STICK_HIDDEN_KEYBOARD = 3;
    public static final int ELEMENT_TYPE_SIMPLIFY_PERFORMANCE = 50;
    public static final int ELEMENT_TYPE_CONFIG_SWITCH_BUTTON = 60;
    public static final int ELEMENT_TYPE_KEYBOARD_LAUNCH_BUTTON = 61;
    public static final int ELEMENT_TYPE_MOUSE_WHEEL = 62;
    public static final int ELEMENT_TYPE_SCREENSHOT_BUTTON = 63;
    public static final int ELEMENT_TYPE_VOLUME_BUTTON = 64;
    public static final int ELEMENT_TYPE_CLIPBOARD_BUTTON = 65;
    public static final int ELEMENT_TYPE_ACTION_SWITCH_BUTTON = 66;
    public static final int ELEMENT_TYPE_RECORD_BUTTON = 67;
    public static final int ELEMENT_TYPE_OPERATION_RECORD_BUTTON = 68;
    public static final int ELEMENT_TYPE_DEVICE_PARAMS = 69;

    public static final int EDIT_COLOR_EDIT = 0xf0dc143c;
    public static final int EDIT_COLOR_SELECT = 0xfffe9900;
    public static final int EDIT_COLOR_SELECTED = 0xff0112ff;

    public interface ElementSelectedCallBack{
        void elementSelected(Element element);
    }

    protected class HexInputFilter implements InputFilter {
        @Override
        public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
            for (int i = start; i < end; i++) {
                if (!Character.isDigit(source.charAt(i)) && (source.charAt(i) < 'A' || source.charAt(i) > 'F')) {
                    return "";
                }
            }
            return null;
        }
    }

    protected final Long elementId;
    protected final Long configId;
    protected final int elementType;
    protected int layer;
    protected final ElementController elementController;
    private Context context;
    private final Paint paint = new Paint();
    private final RectF rect = new RectF();
    protected int centralXMax;
    protected int centralXMin;
    protected int centralYMax;
    protected int centralYMin;
    protected int widthMax;
    protected int widthMin;
    protected int heightMax;
    protected int heightMin;
    private float lastX;
    private float lastY;
    private boolean isClick = true;
    protected int editColor = EDIT_COLOR_EDIT;
    private ElementSelectedCallBack elementSelectedCallBack;

    public Element(Map<String,Object> attributesMap, ElementController elementController, Context context) {
        super(context);
        this.context = context;
        this.elementId = (Long) attributesMap.get(Element.COLUMN_LONG_ELEMENT_ID);
        this.configId = (Long)attributesMap.get(Element.COLUMN_LONG_CONFIG_ID);
        this.elementType = ((Long) attributesMap.get(Element.COLUMN_INT_ELEMENT_TYPE)).intValue();
        this.layer = ((Long) attributesMap.get(COLUMN_INT_ELEMENT_LAYER)).intValue();
        this.elementController = elementController;

    }

    public boolean isFadeable() {
        return elementType != ELEMENT_TYPE_DEVICE_PARAMS
                && elementType != ELEMENT_TYPE_SIMPLIFY_PERFORMANCE
                && elementType != ELEMENT_TYPE_INVISIBLE_ANALOG_STICK
                && elementType != ELEMENT_TYPE_INVISIBLE_DIGITAL_STICK;
    }

    protected int getElementCentralX(){
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        return layoutParams.leftMargin + layoutParams.width / 2;
    }

    protected int getElementCentralY(){
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        return layoutParams.topMargin + layoutParams.height / 2;
    }

    protected int getElementWidth(){
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        return layoutParams.width;
    }

    protected int getElementHeight(){
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        return layoutParams.height;
    }

    protected void setElementCentralX(int centralX){
        centralX = elementController.editGridHandle(centralX);
        if (centralX > centralXMax){
            centralX = elementController.editGridHandle(centralXMax);
        }
        innerSetElementCentralX(centralX);
    }

    protected void setElementCentralY(int centralY){

        centralY = elementController.editGridHandle(centralY);
        if (centralY > centralYMax){
            centralY = elementController.editGridHandle(centralYMax);
        }

        innerSetElementCentralY(centralY);
    }

    private void innerSetElementCentralX(int centralX){
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        if (centralX > centralXMax){
            layoutParams.leftMargin = centralXMax - layoutParams.width/2;
        } else if (centralX < centralXMin){
            layoutParams.leftMargin = centralXMin - layoutParams.width/2;
        } else {
            layoutParams.leftMargin = centralX - layoutParams.width/2;
        }
        requestLayout();
    }

    private void innerSetElementCentralY(int centralY){
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        if (centralY > centralYMax){
            layoutParams.topMargin = centralYMax - layoutParams.height/2;
        } else if (centralY < centralYMin){
            layoutParams.topMargin = centralYMin - layoutParams.height/2;
        } else {
            layoutParams.topMargin = centralY - layoutParams.height/2;
        }
        requestLayout();
    }

    protected void setElementWidth(int width){
        int centralPosX = getElementCentralX();
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        if (width > widthMax){
            layoutParams.width = widthMax;
        } else if (width < widthMin){
            layoutParams.width = widthMin;
        } else {
            layoutParams.width = width;
        }
        innerSetElementCentralX(centralPosX);
    }

    protected void setElementHeight(int height){
        int centralPosY = getElementCentralY();
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        if (height > heightMax){
            layoutParams.height = heightMax;
        } else if (height < heightMin){
            layoutParams.height = heightMin;
        } else {
            layoutParams.height = height;
        }
        innerSetElementCentralY(centralPosY);
    }

    protected void setElementLayer(int layer) {
        this.layer = layer;
        elementController.adjustLayer(this);
    }

    public void setEditColor(int editColor) {
        this.editColor = editColor;
    }

    public void setElementSelectedCallBack(ElementSelectedCallBack elementSelectedCallBack){
        this.elementSelectedCallBack = elementSelectedCallBack;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (elementController != null
                && elementController.getMode() == ElementController.Mode.Normal) {
            elementController.getOperationRecorder().recordTouchEvent(this, event);
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        onElementDraw(canvas);
        super.onDraw(canvas);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionIndex() != 0) {
            return true;
        }
        switch (elementController.getMode()){
            case Normal:
                return onElementTouchEvent(event);

            case Edit:
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: {
                        lastX = event.getX();
                        lastY = event.getY();
                        isClick = true;
                        editColor = 0xff00f91a;
                        invalidate();
                        return true;
                    }
                    case MotionEvent.ACTION_MOVE: {
                        float x = event.getX();
                        float y = event.getY();
                        float deltaX = x - lastX;
                        float deltaY = y - lastY;
                        if (Math.abs(deltaX) + Math.abs(deltaY) < 0.2){
                            return true;
                        }
                        isClick = false;
                        setElementCentralX((int) getX() + getWidth() / 2 + (int) deltaX);
                        setElementCentralY((int) getY() + getHeight() / 2 + (int) deltaY);
                        updatePage();
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                    case MotionEvent.ACTION_UP: {
                        editColor = 0xffdc143c;
                        invalidate();
                        if (isClick){
                            elementController.toggleInfoPage(getInfoPage());
                        } else {
                            applyAutoSnap();
                            save();
                        }
                        return true;
                    }
                    default: {
                    }
                }
                return true;

            case Select:
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN){
                    elementSelectedCallBack.elementSelected(this);
                }
                return true;
        }
        return true;
    }
    protected void applyAutoSnap() {
        if (!elementController.isAutoSnapEnabled()) {
            return;
        }
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) getLayoutParams();
        if (layoutParams == null || getParent() == null) {
            return;
        }

        View parent = (View) getParent();
        int parentWidth = parent.getWidth();
        int parentHeight = parent.getHeight();
        if (parentWidth == 0 || parentHeight == 0) {
            return;
        }

        int width = layoutParams.width;
        int height = layoutParams.height;
        int left = layoutParams.leftMargin;
        int top = layoutParams.topMargin;
        int right = left + width;
        int bottom = top + height;
        int threshold = Math.round(8 * getResources().getDisplayMetrics().density);

        int bestDx = 0;
        int bestDxAbs = Integer.MAX_VALUE;
        Integer alignY = null;
        int bestDy = 0;
        int bestDyAbs = Integer.MAX_VALUE;
        Integer alignX = null;

        if (left <= threshold) {
            bestDx = -left;
            bestDxAbs = left;
        }
        if (parentWidth - right <= threshold && parentWidth - right < bestDxAbs) {
            bestDx = parentWidth - right;
            bestDxAbs = parentWidth - right;
            alignY = null;
        }
        if (top <= threshold) {
            bestDy = -top;
            bestDyAbs = top;
        }
        if (parentHeight - bottom <= threshold && parentHeight - bottom < bestDyAbs) {
            bestDy = parentHeight - bottom;
            bestDyAbs = parentHeight - bottom;
            alignX = null;
        }

        for (Element other : elementController.getElements()) {
            if (other == this || other.getParent() != parent) {
                continue;
            }
            FrameLayout.LayoutParams otherParams = (FrameLayout.LayoutParams) other.getLayoutParams();
            if (otherParams == null) {
                continue;
            }

            int otherLeft = otherParams.leftMargin;
            int otherTop = otherParams.topMargin;
            int otherRight = otherLeft + otherParams.width;
            int otherBottom = otherTop + otherParams.height;

            int verticalGap = Math.max(0, Math.max(top, otherTop) - Math.min(bottom, otherBottom));
            int horizontalGap = Math.max(0, Math.max(left, otherLeft) - Math.min(right, otherRight));
            boolean verticalNear = verticalGap <= threshold;
            boolean horizontalNear = horizontalGap <= threshold;

            if (verticalNear) {
                int dx = otherLeft - right;
                if (Math.abs(dx) <= threshold && Math.abs(dx) < bestDxAbs) {
                    bestDx = dx;
                    bestDxAbs = Math.abs(dx);
                    alignY = Math.abs(height - otherParams.height) <= 2 ? otherTop + otherParams.height / 2 : null;
                }

                dx = otherRight - left;
                if (Math.abs(dx) <= threshold && Math.abs(dx) < bestDxAbs) {
                    bestDx = dx;
                    bestDxAbs = Math.abs(dx);
                    alignY = Math.abs(height - otherParams.height) <= 2 ? otherTop + otherParams.height / 2 : null;
                }

                dx = otherLeft - left;
                if (Math.abs(dx) <= threshold && Math.abs(dx) < bestDxAbs) {
                    bestDx = dx;
                    bestDxAbs = Math.abs(dx);
                    alignY = null;
                }

                dx = otherRight - right;
                if (Math.abs(dx) <= threshold && Math.abs(dx) < bestDxAbs) {
                    bestDx = dx;
                    bestDxAbs = Math.abs(dx);
                    alignY = null;
                }
            }

            if (horizontalNear) {
                int dy = otherTop - bottom;
                if (Math.abs(dy) <= threshold && Math.abs(dy) < bestDyAbs) {
                    bestDy = dy;
                    bestDyAbs = Math.abs(dy);
                    alignX = Math.abs(width - otherParams.width) <= 2 ? otherLeft + otherParams.width / 2 : null;
                }

                dy = otherBottom - top;
                if (Math.abs(dy) <= threshold && Math.abs(dy) < bestDyAbs) {
                    bestDy = dy;
                    bestDyAbs = Math.abs(dy);
                    alignX = Math.abs(width - otherParams.width) <= 2 ? otherLeft + otherParams.width / 2 : null;
                }

                dy = otherTop - top;
                if (Math.abs(dy) <= threshold && Math.abs(dy) < bestDyAbs) {
                    bestDy = dy;
                    bestDyAbs = Math.abs(dy);
                    alignX = null;
                }

                dy = otherBottom - bottom;
                if (Math.abs(dy) <= threshold && Math.abs(dy) < bestDyAbs) {
                    bestDy = dy;
                    bestDyAbs = Math.abs(dy);
                    alignX = null;
                }
            }
        }

        int newLeft = left + bestDx;
        int newTop = top + bestDy;

        if (alignY != null && bestDy == 0) {
            newTop = alignY - height / 2;
        }
        if (alignX != null && bestDx == 0) {
            newLeft = alignX - width / 2;
        }

        newLeft = Math.max(0, Math.min(parentWidth - width, newLeft));
        newTop = Math.max(0, Math.min(parentHeight - height, newTop));

        layoutParams.leftMargin = newLeft;
        layoutParams.topMargin = newTop;
        requestLayout();
        updatePage();
    }

    abstract protected SuperPageLayout getInfoPage();

    abstract protected void updatePage();

    abstract protected void save();

    abstract protected void onElementDraw(Canvas canvas);

    abstract public boolean onElementTouchEvent(MotionEvent event);

    protected final float getPercent(float value, float percent) {
        return value / 100 * percent;
    }

    protected void drawElementText(Canvas canvas, String text, Paint paintText, float maxTextSize) {
        if (text == null) {
            return;
        }
        String normalizedText = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalizedText.split("\n", -1);
        float textSize = maxTextSize;
        if (lines.length > 1) {
            textSize = Math.min(textSize, getPercent(getElementHeight(), 72) / lines.length);
        }
        paintText.setTextSize(textSize);

        float centerX = getPercent(getElementWidth(), 50);
        if (lines.length == 1) {
            canvas.drawText(lines[0], centerX, getPercent(getElementHeight(), 63), paintText);
            return;
        }

        Paint.FontMetrics fontMetrics = paintText.getFontMetrics();
        float lineHeight = fontMetrics.descent - fontMetrics.ascent;
        float totalHeight = lineHeight * lines.length;
        float baseline = (getElementHeight() - totalHeight) / 2f - fontMetrics.ascent;
        for (String line : lines) {
            canvas.drawText(line, centerX, baseline, paintText);
            baseline += lineHeight;
        }
    }

    protected static int readIntAttribute(Map<String, Object> attributesMap, String key, int defaultValue) {
        Object value = attributesMap.get(key);
        if (value == null) {
            return defaultValue;
        }
        return ((Long) value).intValue();
    }

    protected interface OnFunctionChanged {
        void onFunctionChanged(int newType, ContentValues defaults);
    }

    protected void bindFunctionRadios(com.limelight.binding.input.advance_setting.superpage.SuperPageLayout page,
                                      int radioGroupId, final int[] optionIds, final int[] types) {
        bindFunctionRadios(page, radioGroupId, optionIds, types, null);
    }

    protected void bindFunctionRadios(com.limelight.binding.input.advance_setting.superpage.SuperPageLayout page,
                                      int radioGroupId, final int[] optionIds, final int[] types,
                                      final OnFunctionChanged onFunctionChanged) {
        android.widget.RadioGroup group = page.findViewById(radioGroupId);
        if (group == null) {
            return;
        }
        int selectedIndex = 0;
        for (int i = 0; i < types.length; i++) {
            if (types[i] == elementType) {
                selectedIndex = i;
                break;
            }
        }
        group.setOnCheckedChangeListener(null);
        group.check(optionIds[selectedIndex]);
        group.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.RadioGroup radioGroup, int checkedId) {
                int index = -1;
                for (int i = 0; i < optionIds.length; i++) {
                    if (optionIds[i] == checkedId) {
                        index = i;
                        break;
                    }
                }
                if (index < 0) {
                    return;
                }
                elementController.queueFunctionChange(elementId, types[index], index);
                if (onFunctionChanged != null) {
                    onFunctionChanged.onFunctionChanged(types[index],
                            elementController.getDefaultsForType(types[index]));
                }
                // 摇杆/十字键家族内的类型切换会改变页面结构（LS/RS 可选态、键值选取器），
                // 在不关闭侧滑面板的前提下原地刷新当前设置页
                if (types[index] != elementType) {
                    elementController.refreshElementSettingPage(elementId);
                }
            }
        });
    }

    protected void setViewsEnabled(android.view.View view, boolean enabled) {
        view.setEnabled(enabled);
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                setViewsEnabled(group.getChildAt(i), enabled);
            }
        }
    }

    protected void setSectionEnabled(android.view.View section, boolean enabled) {
        setViewsEnabled(section, enabled);
        section.setAlpha(enabled ? 1f : 0.4f);
    }

    // 类型切换后重新应用页面上依赖类型的控件状态（如摇杆的 LS/RS 可选态）
    public void syncFunctionPageState() {
    }

}
