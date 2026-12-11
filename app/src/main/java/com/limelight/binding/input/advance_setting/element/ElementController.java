package com.limelight.binding.input.advance_setting.element;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.Toast;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.ControllerHandler;
import com.limelight.binding.input.advance_setting.ControllerManager;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.config.PageConfigController;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;
import com.limelight.binding.input.advance_setting.superpage.SuperPagesController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ElementController {

    private static final String SPECIAL_KEY_NULL = "null";
    private static final String SPECIAL_KEY_GAMEPAD_LEFT_STICK = "LS";
    private static final String SPECIAL_KEY_GAMEPAD_RIGHT_STICK = "RS";
    private static final String SPECIAL_KEY_GAMEPAD_LEFT_TRIGGER = "lt";
    private static final String SPECIAL_KEY_GAMEPAD_RIGHT_TRIGGER = "rt";
    private static final String SPECIAL_KEY_MOUSE_SCROLL_UP = "SU";
    private static final String SPECIAL_KEY_MOUSE_SCROLL_DOWN = "SD";
    private static final String SPECIAL_KEY_MOUSE_MODE_SWITCH = "MMS";
    private static final String SPECIAL_KEY_MOUSE_ENABLE_SWITCH = "MES";
    private static final String SPECIAL_KEY_PC_KEYBOARD_SWITCH = "PKS";
    private static final String SPECIAL_KEY_ANDROID_KEYBOARD_SWITCH = "AKS";






    public interface SendEventHandler {
        void sendEvent(boolean down);
        void sendEvent(int analog1, int analog2);
    }


    public enum Mode{
        Normal,
        Edit,
        Select
    }

    public static class GamepadInputContext {
        public short inputMap = 0x0000;
        public byte leftTrigger = 0x00;
        public byte rightTrigger = 0x00;
        public short rightStickX = 0x0000;
        public short rightStickY = 0x0000;
        public short leftStickX = 0x0000;
        public short leftStickY = 0x0000;
    }


    private final Context context;
    private final Game game;
    private final Handler handler;
    private Toast currentToast;
    private Vibrator deviceVibrator;

    private final ControllerManager controllerManager;
    private final ControllerHandler controllerHandler;
    private final PageDeviceController pageDeviceController;

    private GamepadInputContext gamepadInputContext = new GamepadInputContext();


    private final List<Element> elements = new ArrayList<>();
    private List<Long> elementIds;
    private Map<Short, Runnable> keyEventRunnableMap = new HashMap<>();
    private Map<Integer, Runnable> mouseEventRunnableMap = new HashMap<>();
    private FrameLayout elementsLayout;
    private Mode mode = Mode.Normal;
    private SuperPageLayout pageEdit;
    private SuperPageLayout lastElementSettingPage;
    private final int bottomViewAmount;
    private EditGridView editGridView;
    private int editGridWidth = 1;
    private long currentConfigId;
    private boolean gameVibrator = false;
    private boolean buttonVibrator = false;
    private boolean autoSnapEnabled = true;


    public void showToast(String message) {
        if (currentToast != null) {
            currentToast.cancel();
        }
        currentToast = Toast.makeText(context, message, Toast.LENGTH_SHORT);
        currentToast.show();
    }



    public ElementController(ControllerManager controllerManager, FrameLayout layout, final Context context) {
        this.elementsLayout = layout;
        this.context = context;
        this.game = (Game) context;
        this.controllerManager = controllerManager;
        this.controllerHandler = game.getControllerHandler();
        this.pageDeviceController = controllerManager.getPageDeviceController();
        this.handler = new Handler(Looper.getMainLooper());
        this.pageEdit = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_edit,null);
        this.editGridView = new EditGridView(context);
        this.bottomViewAmount = elementsLayout.getChildCount();
        this.deviceVibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        initEditPage();
    }

    private void initEditPage(){
        pageEdit.findViewById(R.id.page_edit_exit_edit_mode).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changeMode(Mode.Normal);
                controllerManager.getPageSuperMenuController().open();
                controllerManager.getSuperPagesController().returnOperation();
                controllerManager.getPageSuperMenuController().updateEditModeText();
            }
        });
        ((NumberSeekbar)pageEdit.findViewById(R.id.page_edit_edit_grid_width)).setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                editGridWidth = progress;
                editGridView.setEditGridWidth(editGridWidth);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });

        Switch autoSnapSwitch = pageEdit.findViewById(R.id.page_edit_auto_snap);
        autoSnapEnabled = PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean("element_auto_snap", true);
        autoSnapSwitch.setChecked(autoSnapEnabled);
        autoSnapSwitch.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                autoSnapEnabled = isChecked;
                PreferenceManager.getDefaultSharedPreferences(context)
                        .edit().putBoolean("element_auto_snap", isChecked).apply();
            }
        });

        pageEdit.findViewById(R.id.page_edit_add_digital_common_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalCommonButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_switch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalSwitchButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_movable_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalMovableButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_pad).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalPad.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_analog_stick).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = AnalogStick.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_stick).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalStick.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_invisible_analog_stick).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = InvisibleAnalogStick.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_invisible_digital_stick).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = InvisibleDigitalStick.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_simplify_performance).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
                ContentValues contentValues = SimplifyPerformance.getInitialInfo();
                contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_X, displayMetrics.widthPixels / 2);
                contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_Y, displayMetrics.heightPixels / 2);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_combine_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalCombineButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_group_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = GroupButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_config_switch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ConfigSwitchButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_keyboard_launch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = KeyboardLaunchButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_mouse_wheel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = MouseWheel.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_screenshot_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ScreenshotButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_volume_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = VolumeButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_clipboard_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ClipboardButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_action_switch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ActionSwitchButton.getInitialInfo();
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_record_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = RecordButton.getInitialInfo();
                addElement(contentValues);
            }
        });
    }


    protected Handler getHandler() {
        return handler;
    }

    public ControllerManager getControllerManager() {
        return controllerManager;
    }


    public void loadAllElement(Long configId){
        currentConfigId = configId;
        lastElementSettingPage = null;
        removeAllElementsOnScreen();
        elementIds = controllerManager.getSuperConfigDatabaseHelper().queryAllElementIds(configId);
        List<Long> groupButtonElementIdList = new ArrayList<>();
        for (Long elementId : elementIds){
            long elementType = (long) controllerManager.getSuperConfigDatabaseHelper().queryElementAttribute(currentConfigId,elementId,Element.COLUMN_INT_ELEMENT_TYPE);
            if (elementType == Element.ELEMENT_TYPE_GROUP_BUTTON){
                groupButtonElementIdList.add(elementId);
            } else {
                loadElement(elementId);
            }

        }
        for (Long elementId : groupButtonElementIdList){
            loadElement(elementId);
        }
    }

    protected Element addElement(ContentValues contentValues){
        Long configId = controllerManager.getPageConfigController().getCurrentConfigId();
        Long elementId = System.currentTimeMillis();
        contentValues.put(Element.COLUMN_LONG_CONFIG_ID,configId);
        contentValues.put(Element.COLUMN_LONG_ELEMENT_ID,elementId);

        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_X, displayMetrics.widthPixels / 2);
        contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_Y, displayMetrics.heightPixels / 2);

        controllerManager.getSuperConfigDatabaseHelper().insertElement(contentValues);

        return loadElement(elementId);
    }

    protected void updateElement(long elementId,ContentValues contentValues){
        controllerManager.getSuperConfigDatabaseHelper().updateElement(currentConfigId,elementId,contentValues);
    }

    protected void deleteElement(Element element){
        lastElementSettingPage = null;
        controllerManager.getSuperConfigDatabaseHelper().deleteElement(currentConfigId,element.elementId);
        if (elements.contains(element)){
            elementsLayout.removeView(element);
            elements.remove(element);
        }
    }

    private void removeAllElementsOnScreen() {
        for (Element element : elements) {
            elementsLayout.removeView(element);
        }
        elements.clear();
    }

    private Element loadElement(Long elementId){
        Map<String, Object> attributesMap =  controllerManager.getSuperConfigDatabaseHelper().queryAllElementAttributes(currentConfigId,elementId);
        int type = ((Long) attributesMap.get(Element.COLUMN_INT_ELEMENT_TYPE)).intValue();
        Element element = null;
        switch (type){
            case Element.ELEMENT_TYPE_DIGITAL_COMMON_BUTTON:
                element = new DigitalCommonButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_DIGITAL_SWITCH_BUTTON:
                element = new DigitalSwitchButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_DIGITAL_MOVABLE_BUTTON:
                element = new DigitalMovableButton(attributesMap,
                        this,
                        controllerManager.getTouchController(),
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_GROUP_BUTTON:
                element = new GroupButton(attributesMap,
                        this,
                        pageDeviceController,
                        controllerManager.getSuperPagesController(),
                        context);
                break;
            case Element.ELEMENT_TYPE_CONFIG_SWITCH_BUTTON:
                element = new ConfigSwitchButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_KEYBOARD_LAUNCH_BUTTON:
                element = new KeyboardLaunchButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_DIGITAL_PAD:
                element = new DigitalPad(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_ANALOG_STICK:
                element = new AnalogStick(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_DIGITAL_STICK:
                element = new DigitalStick(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_INVISIBLE_ANALOG_STICK:
                element = new InvisibleAnalogStick(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_INVISIBLE_DIGITAL_STICK:
                element = new InvisibleDigitalStick(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_SIMPLIFY_PERFORMANCE:
                element = new SimplifyPerformance(attributesMap,
                        this,
                        context);
                break;
            case Element.ELEMENT_TYPE_MOUSE_WHEEL:
                element = new MouseWheel(attributesMap,
                        this,
                        context);
                break;
            case Element.ELEMENT_TYPE_SCREENSHOT_BUTTON:
                element = new ScreenshotButton(attributesMap,
                        this,
                        context);
                break;
            case Element.ELEMENT_TYPE_VOLUME_BUTTON:
                element = new VolumeButton(attributesMap,
                        this,
                        context);
                break;
            case Element.ELEMENT_TYPE_CLIPBOARD_BUTTON:
                element = new ClipboardButton(attributesMap,
                        this,
                        context);
                break;
            case Element.ELEMENT_TYPE_ACTION_SWITCH_BUTTON:
                element = new ActionSwitchButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            case Element.ELEMENT_TYPE_RECORD_BUTTON:
                element = new RecordButton(attributesMap,
                        this,
                        context);
                break;
            case Element.ELEMENT_TYPE_DIGITAL_COMBINE_BUTTON:
                element = new DigitalCombineButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
            default:
                element = new DigitalCommonButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
        }
        int elementWidth = ((Long) attributesMap.get(Element.COLUMN_INT_ELEMENT_WIDTH)).intValue();
        int elementHeight = ((Long) attributesMap.get(Element.COLUMN_INT_ELEMENT_HEIGHT)).intValue();
        int elementCentralX = ((Long) attributesMap.get( Element.COLUMN_INT_ELEMENT_CENTRAL_X)).intValue();
        int elementCentralY = ((Long) attributesMap.get( Element.COLUMN_INT_ELEMENT_CENTRAL_Y)).intValue();
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(elementWidth, elementHeight);
        layoutParams.leftMargin = elementCentralX - elementWidth / 2;
        layoutParams.topMargin = elementCentralY - elementHeight / 2;

        for (int i = 0;i <= elements.size();i ++){
            if (i == elements.size()){
                elements.add(i,element);
                elementsLayout.addView(element,i + bottomViewAmount,layoutParams);
                break;
            }
            Element elementExist = elements.get(i);
            if (elementExist.elementId  + ((long) elementExist.layer << 48 ) > element.elementId + ((long) element.layer << 48 )){
                elements.add(i,element);
                elementsLayout.addView(element,i + bottomViewAmount,layoutParams);
                break;
            }
        }

        element.setElementHeight(element.getElementHeight());
        element.setElementWidth(element.getElementWidth());

        return element;
    }

    protected void adjustLayer(Element element){

        int elementWidth = element.getElementWidth();
        int elementHeight = element.getElementHeight();
        int elementCentralX = element.getElementCentralX();
        int elementCentralY = element.getElementCentralY();


        elementsLayout.removeView(element);
        elements.remove(element);

        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(elementWidth, elementHeight);
        layoutParams.leftMargin = elementCentralX - elementWidth / 2;
        layoutParams.topMargin = elementCentralY - elementHeight / 2;
        for (int i = 0;i <= elements.size();i ++){
            if (i == elements.size()){
                elements.add(i,element);
                elementsLayout.addView(element,i + bottomViewAmount,layoutParams);
                break;
            }
            Element elementExist = elements.get(i);
            if (elementExist.elementId  + ((long) elementExist.layer << 48 ) > element.elementId + ((long) element.layer << 48 )){
                elements.add(i,element);
                elementsLayout.addView(element,i + bottomViewAmount,layoutParams);
                break;
            }
        }



    }

    protected int editGridHandle(int position){
        return position - position%editGridWidth;
    }


    public void toggleInfoPage(SuperPageLayout elementSettingPage){
        if (elementSettingPage == controllerManager.getSuperPagesController().getPageNow()){
            controllerManager.getSuperPagesController().openNewPage(
                    controllerManager.getSuperPagesController().getPageNull());
        } else {
            lastElementSettingPage = elementSettingPage;
            controllerManager.getSuperPagesController().openNewPage(elementSettingPage);
            elementSettingPage.setPageReturnListener(new SuperPageLayout.ReturnListener() {
                @Override
                public void returnCallBack() {
                    controllerManager.getSuperPagesController().openNewPage(controllerManager.getSuperPagesController().getPageNull());
                }
            });
        }
    }


    public void open(){
        SuperPagesController superPagesController = controllerManager.getSuperPagesController();
        superPagesController.openNewPage(pageEdit);
        pageEdit.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                superPagesController.openNewPage(superPagesController.getPageNull());
            }
        });
    }

    public void changeMode(Mode mode){
        switch (mode){
            case Normal:
                controllerManager.getTouchController().enableTouch(true);
                this.mode = Mode.Normal;
                lastElementSettingPage = null;
                elementsLayout.removeView(editGridView);
                for (Element element : elements){
                    element.invalidate();
                }
                break;
            case Edit:
                controllerManager.getTouchController().enableTouch(false);
                this.mode = Mode.Edit;
                if (editGridView.getParent() != null) {
                    ((ViewGroup) editGridView.getParent()).removeView(editGridView);
                }
                FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                layoutParams.leftMargin = 0;
                layoutParams.topMargin = 0;
                elementsLayout.addView(editGridView,bottomViewAmount,layoutParams);
                for (Element element : elements){
                    element.setEditColor(Element.EDIT_COLOR_EDIT);
                    element.invalidate();
                }
                break;
            case Select:
                elementsLayout.removeView(editGridView);
                this.mode = Mode.Select;
                for (Element element : elements){
                    element.setEditColor(Element.EDIT_COLOR_SELECT);
                    element.invalidate();
                }
                break;
        }
    }

    public Mode getMode() {
        return mode;
    }

    public boolean isAutoSnapEnabled() {
        return autoSnapEnabled;
    }

    public void clearLastEditInfoPage() {
        lastElementSettingPage = null;
    }

    public void exitEditModeAndOpenMenu() {
        changeMode(Mode.Normal);
        clearLastEditInfoPage();
        controllerManager.getPageSuperMenuController().open();
        controllerManager.getSuperPagesController().returnOperation();
        controllerManager.getPageSuperMenuController().updateEditModeText();
    }

    public boolean openLastEditInfoPage() {
        if (lastElementSettingPage == null || !lastElementSettingPage.isGroupEditPage()) {
            return false;
        }
        controllerManager.getSuperPagesController().openNewPage(lastElementSettingPage);
        return true;
    }

    public List<Long> getConfigIds() {
        return controllerManager.getSuperConfigDatabaseHelper().queryAllConfigIds();
    }

    public String getConfigName(long configId) {
        return (String) controllerManager.getSuperConfigDatabaseHelper()
                .queryConfigAttribute(configId, PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
    }

    public boolean switchConfig(long configId) {
        if (!getConfigIds().contains(configId)) {
            return false;
        }
        return controllerManager.getPageConfigController().switchConfig(configId);
    }


    public boolean applyTouchTrackpad() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(true));
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(false));
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(true));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, contentValues);
        controllerManager.getTouchController().setTouchMode(true);
        ((Game) context).setMultiTouchEnabled(false);
        controllerManager.getTouchController().enableTouch(true);
        showToast(context.getString(R.string.toast_touch_mode_trackpad));
        return true;
    }

    public boolean applyTouchMulti() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(false));
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(true));
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(true));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, contentValues);
        controllerManager.getTouchController().setTouchMode(false);
        ((Game) context).setMultiTouchEnabled(true);
        controllerManager.getTouchController().enableTouch(true);
        showToast(context.getString(R.string.toast_multi_touch_on));
        return true;
    }

    public boolean applyTouchSingle() {
        ContentValues contentValues = new ContentValues();
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(false));
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(false));
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(true));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, contentValues);
        controllerManager.getTouchController().setTouchMode(false);
        ((Game) context).setMultiTouchEnabled(false);
        controllerManager.getTouchController().enableTouch(true);
        showToast(context.getString(R.string.toast_single_touch_mode));
        return true;
    }


    public boolean toggleTouchMode() {
        boolean mouseMode = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(true)));
        ContentValues contentValues = new ContentValues();
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(!mouseMode));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, contentValues);
        controllerManager.getTouchController().setTouchMode(!mouseMode);
        showToast(context.getString(!mouseMode ? R.string.toast_touch_mode_direct : R.string.toast_touch_mode_trackpad));
        return true;
    }

    public boolean toggleTouchEnable() {
        boolean mouseEnable = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(true)));
        ContentValues contentValues = new ContentValues();
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(!mouseEnable));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, contentValues);
        controllerManager.getTouchController().enableTouch(!mouseEnable);
        showToast(context.getString(mouseEnable ? R.string.toast_touch_disabled : R.string.toast_touch_enabled));
        return true;
    }

    public List<Element> getElements() {
        return elements;
    }



    public SendEventHandler getSendEventHandler(String key){
        if (key.matches("k\\d+")){

            int keyCode = Integer.parseInt(key.substring(1));
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    sendKeyEvent(down,(short) keyCode);
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };

        } else if (key.matches("m\\d+")){
            int mouseCode = Integer.parseInt(key.substring(1));
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    sendMouseEvent(mouseCode,down);
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };

        } else if (key.matches("g\\d+")){
            int padCode = Integer.parseInt(key.substring(1));
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down) {
                        gamepadInputContext.inputMap |= padCode;
                    } else {
                        gamepadInputContext.inputMap &= ~padCode;
                    }
                    sendGamepadEvent();
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };

        } else if (key.equals(SPECIAL_KEY_GAMEPAD_LEFT_STICK)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {

                }

                @Override
                public void sendEvent(int analog1, int analog2) {
                    gamepadInputContext.leftStickX = (short) analog1;
                    gamepadInputContext.leftStickY = (short) analog2;
                    sendGamepadEvent();
                }
            };
        } else if (key.equals(SPECIAL_KEY_GAMEPAD_RIGHT_STICK)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {

                }

                @Override
                public void sendEvent(int analog1, int analog2) {
                    gamepadInputContext.rightStickX = (short) analog1;
                    gamepadInputContext.rightStickY = (short) analog2;
                    sendGamepadEvent();
                }
            };
        } else if (key.equals(SPECIAL_KEY_GAMEPAD_LEFT_TRIGGER)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down) {
                        gamepadInputContext.leftTrigger = (byte) 0xFF;
                    } else {
                        gamepadInputContext.leftTrigger = (byte) 0;
                    }
                    sendGamepadEvent();
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_GAMEPAD_RIGHT_TRIGGER)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down) {
                        gamepadInputContext.rightTrigger = (byte) 0xFF;
                    } else {
                        gamepadInputContext.rightTrigger = (byte) 0;
                    }
                    sendGamepadEvent();
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_MOUSE_SCROLL_UP)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down){
                        sendMouseScroll(1);
                    }
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_MOUSE_SCROLL_DOWN)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down){
                        sendMouseScroll(-1);
                    }
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_NULL)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_MOUSE_MODE_SWITCH)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down){
                        toggleTouchMode();
                    }

                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_PC_KEYBOARD_SWITCH)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down){
                        controllerManager.getKeyboardUIController().toggle();
                    }
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_ANDROID_KEYBOARD_SWITCH)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down){
                        game.toggleKeyboard();
                    }
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_MOUSE_ENABLE_SWITCH)){
            return new SendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                    if (down){
                        toggleTouchEnable();
                    }
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        }
        return null;
    }



    public void sendKeyEvent(boolean buttonDown, short keyCode) {
        game.keyboardEvent(buttonDown,keyCode);
        if (keyEventRunnableMap.containsKey(keyCode)){
            handler.removeCallbacks(keyEventRunnableMap.get(keyCode));
        }
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                game.keyboardEvent(buttonDown,keyCode);
            }
        };
        keyEventRunnableMap.put(keyCode,runnable);


        handler.postDelayed(runnable, 50);
        handler.postDelayed(runnable, 75);
    }
    public void sendMouseEvent(int mouseId, boolean down){
        game.mouseButtonEvent(mouseId, down);
        if (mouseEventRunnableMap.containsKey(mouseId)){
            handler.removeCallbacks(mouseEventRunnableMap.get(mouseId));
        }
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                game.mouseButtonEvent(mouseId, down);
            }
        };
        mouseEventRunnableMap.put(mouseId,runnable);

        handler.postDelayed(runnable, 50);
        handler.postDelayed(runnable, 75);
    }

    public void sendMouseScroll(int scrollDirection){
        game.mouseVScroll((byte) scrollDirection);
    }

    public void sendMouseScrollLines(int scrollDirection, int lines){
        int amount = scrollDirection * Math.max(1, lines) * 40;
        game.mouseHighResVScroll((short) amount);
    }

    public void sendGamepadEvent(){
        if (controllerHandler == null) {
            return;
        }
        controllerHandler.reportOscState(
                gamepadInputContext.inputMap,
                gamepadInputContext.leftStickX,
                gamepadInputContext.leftStickY,
                gamepadInputContext.rightStickX,
                gamepadInputContext.rightStickY,
                gamepadInputContext.leftTrigger,
                gamepadInputContext.rightTrigger
        );

        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                controllerHandler.reportOscState(
                        gamepadInputContext.inputMap,
                        gamepadInputContext.leftStickX,
                        gamepadInputContext.leftStickY,
                        gamepadInputContext.rightStickX,
                        gamepadInputContext.rightStickY,
                        gamepadInputContext.leftTrigger,
                        gamepadInputContext.rightTrigger
                );
            }
        };
        handler.postDelayed(runnable, 50);
        handler.postDelayed(runnable, 75);


    }

    public void setButtonVibrator(boolean buttonVibrator) {
        this.buttonVibrator = buttonVibrator;
    }

    public void setGameVibrator(boolean gameVibrator) {
        this.gameVibrator = gameVibrator;
    }

    public void buttonVibrator(){
        if (buttonVibrator){
            rumbleSingleVibrator((short) 1000, (short) 1000,50);
        }
    }

    public void gameVibrator(short lowFreqMotor, short highFreqMotor){
        if (gameVibrator){
            rumbleSingleVibrator(lowFreqMotor,highFreqMotor,60000);
        }
    }


    private void rumbleSingleVibrator(short lowFreqMotor, short highFreqMotor, int vibratorTime) {
        short lowFreqMotorMSB = (short)((lowFreqMotor >> 8) & 0xFF);
        short highFreqMotorMSB = (short)((highFreqMotor >> 8) & 0xFF);
        int simulatedAmplitude = Math.min(255, (int)((lowFreqMotorMSB * 0.80) + (highFreqMotorMSB * 0.33)));

        if (simulatedAmplitude == 0) {
            deviceVibrator.cancel();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (deviceVibrator.hasAmplitudeControl()) {
                VibrationEffect effect = VibrationEffect.createOneShot(vibratorTime, simulatedAmplitude);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    VibrationAttributes vibrationAttributes = new VibrationAttributes.Builder()
                            .setUsage(VibrationAttributes.USAGE_MEDIA)
                            .build();
                    deviceVibrator.vibrate(effect, vibrationAttributes);
                }
                else {
                    AudioAttributes audioAttributes = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .build();
                    deviceVibrator.vibrate(effect, audioAttributes);
                }
                return;
            }
        }

        long pwmPeriod = 20;
        long onTime = (long)((simulatedAmplitude / 255.0) * pwmPeriod);
        long offTime = pwmPeriod - onTime;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes vibrationAttributes = new VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build();
            deviceVibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, onTime, offTime}, 0), vibrationAttributes);
        }
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .build();
            deviceVibrator.vibrate(new long[]{0, onTime, offTime}, 0, audioAttributes);
        }
        else {
            deviceVibrator.vibrate(new long[]{0, onTime, offTime}, 0);
        }
    }
}
