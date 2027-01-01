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
import android.view.MotionEvent;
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
import com.limelight.binding.input.advance_setting.DefaultElementStyle;
import com.limelight.binding.input.advance_setting.PageDeviceController;
import com.limelight.binding.input.advance_setting.config.PageConfigController;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;
import com.limelight.binding.input.advance_setting.superpage.SuperPagesController;

import android.os.SystemClock;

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
    private static final long UNDO_DELETE_DURATION_MS = 3000;
    private static final long UNDO_DELETE_FADE_DURATION_MS = 200;
    private static final long BUTTON_FADE_OUT_DELAY_MS = 5000;
    private static final long BUTTON_FADE_OUT_DURATION_MS = 250;
    private static final long BUTTON_FADE_IN_DURATION_MS = 200;

    public interface SendEventHandler {
        void sendEvent(boolean down);
        void sendEvent(int analog1, int analog2);
        void setLinearTrigger(boolean enabled, int maxTravel, int rampTimeMs);
    }

    private abstract static class BaseSendEventHandler implements SendEventHandler {
        @Override
        public void sendEvent(int analog1, int analog2) {
        }

        @Override
        public void setLinearTrigger(boolean enabled, int maxTravel, int rampTimeMs) {
        }
    }

    private class TriggerSendEventHandler extends BaseSendEventHandler {
        private final boolean left;
        private boolean linearEnabled;
        private int maxTravel = 100;
        private int rampTimeMs = 1000;
        private long rampStartTime;
        private int rampFrom;
        private int rampTo;
        private final Runnable rampRunnable = new Runnable() {
            @Override
            public void run() {
                float progress = rampTimeMs <= 0 ? 1f
                        : (float) (SystemClock.uptimeMillis() - rampStartTime) / rampTimeMs;
                if (progress >= 1f) {
                    progress = 1f;
                }
                int value = Math.round(rampFrom + (rampTo - rampFrom) * progress);
                setTriggerValue((byte) value);
                sendGamepadEvent();
                if (progress < 1f) {
                    handler.postDelayed(this, 16);
                }
            }
        };

        TriggerSendEventHandler(boolean left) {
            this.left = left;
        }

        @Override
        public void setLinearTrigger(boolean enabled, int maxTravel, int rampTimeMs) {
            this.linearEnabled = enabled;
            this.maxTravel = Math.max(0, Math.min(100, maxTravel));
            this.rampTimeMs = Math.max(0, rampTimeMs);
        }

        @Override
        public void sendEvent(boolean down) {
            handler.removeCallbacks(rampRunnable);
            if (!linearEnabled) {
                setTriggerValue((byte) (down ? 0xFF : 0));
                sendGamepadEvent();
                return;
            }
            int current = (left ? gamepadInputContext.leftTrigger : gamepadInputContext.rightTrigger) & 0xFF;
            rampFrom = current;
            rampTo = down ? Math.round(maxTravel * 255f / 100f) : 0;
            rampStartTime = SystemClock.uptimeMillis();
            rampRunnable.run();
        }

        private void setTriggerValue(byte value) {
            if (left) {
                gamepadInputContext.leftTrigger = value;
            } else {
                gamepadInputContext.rightTrigger = value;
            }
        }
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
    private final java.util.Set<Long> pendingFunctionRebuildIds = new java.util.HashSet<>();
    private OperationRecorder operationRecorder;
    private View undoDeleteButton;
    private Map<String, Object> lastDeletedElementAttributes;
    private int undoDeleteFadeGeneration;
    private View fadeTouchCatcher;
    private boolean buttonFadeOutHidden;
    private boolean fadeGestureConsuming;
    private boolean released;
    private int heldPointerCount;
    private final Runnable buttonFadeOutRunnable = new Runnable() {
        @Override
        public void run() {
            hideButtonsForIdle();
        }
    };
    private final Runnable undoDeleteHideRunnable = new Runnable() {
        @Override
        public void run() {
            hideUndoDelete(true);
        }
    };

    public void showToast(String message) {
        if (currentToast != null) {
            currentToast.cancel();
        }
        currentToast = Toast.makeText(context, message, Toast.LENGTH_SHORT);
        currentToast.show();
    }

    private boolean isButtonFadeOutEnabled() {
        return game.getPrefConfig() != null && game.getPrefConfig().buttonFadeOut;
    }

    private boolean isGameUnavailable() {
        return released || game.isFinishing() || game.isDestroyed();
    }

    private boolean isAnyOverlayOpen() {
        SuperPagesController pagesController = controllerManager.getSuperPagesController();
        if (pagesController.getPageNow() != null && pagesController.getPageNow() != pagesController.getPageNull()) {
            return true;
        }
        View keyboardLayer = game.findViewById(R.id.layer_6_keyboard);
        return keyboardLayer != null && keyboardLayer.getVisibility() == View.VISIBLE;
    }

    private boolean isOperationRecorderActive() {
        return operationRecorder != null
                && (operationRecorder.isRecording() || operationRecorder.isPlaying());
    }

    private boolean hasFadeableElements() {
        for (Element element : elements) {
            if (element.isFadeable()) {
                return true;
            }
        }
        return false;
    }

    private void applyFadeAlphaToElements(float alpha, boolean animate) {
        for (Element element : elements) {
            if (!element.isFadeable()) {
                continue;
            }
            element.animate().cancel();
            if (animate) {
                element.animate()
                        .alpha(alpha)
                        .setDuration(alpha == 0f
                                ? BUTTON_FADE_OUT_DURATION_MS
                                : BUTTON_FADE_IN_DURATION_MS)
                        .start();
            } else {
                element.setAlpha(alpha);
            }
        }
    }

    public void scheduleButtonFadeOut() {
        handler.removeCallbacks(buttonFadeOutRunnable);
        if (isGameUnavailable() || buttonFadeOutHidden || heldPointerCount > 0 || mode != Mode.Normal
                || !isButtonFadeOutEnabled() || !controllerManager.isOverlayVisible()
                || isOperationRecorderActive() || !hasFadeableElements()) {
            return;
        }
        handler.postDelayed(buttonFadeOutRunnable, BUTTON_FADE_OUT_DELAY_MS);
    }

    private void ensureFadeCatcherAttached() {
        if (fadeTouchCatcher == null) {
            fadeTouchCatcher = new View(context);
            fadeTouchCatcher.setClickable(false);
            fadeTouchCatcher.setFocusable(false);
            fadeTouchCatcher.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            fadeTouchCatcher.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    if (!buttonFadeOutHidden && !fadeGestureConsuming) {
                        return false;
                    }
                    int action = event.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                        fadeGestureConsuming = true;
                        if (buttonFadeOutHidden) {
                            revealButtons(true);
                        }
                    }
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        fadeGestureConsuming = false;
                        scheduleButtonFadeOut();
                    }
                    return true;
                }
            });
            elementsLayout.addView(fadeTouchCatcher,
                    new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    private void revealButtons(boolean animate) {
        buttonFadeOutHidden = false;
        applyFadeAlphaToElements(1f, animate);
    }

    private void hideButtonsForIdle() {
        if (isGameUnavailable() || buttonFadeOutHidden || mode != Mode.Normal || !isButtonFadeOutEnabled()
                || !controllerManager.isOverlayVisible() || heldPointerCount > 0
                || isOperationRecorderActive() || !hasFadeableElements()) {
            return;
        }
        if (isAnyOverlayOpen()) {
            scheduleButtonFadeOut();
            return;
        }
        buttonFadeOutHidden = true;
        fadeGestureConsuming = false;
        ensureFadeCatcherAttached();
        applyFadeAlphaToElements(0f, true);
    }

    public void onOperationRecorderStateChanged() {
        if (released) {
            return;
        }
        if (isOperationRecorderActive()) {
            handler.removeCallbacks(buttonFadeOutRunnable);
            heldPointerCount = 0;
            fadeGestureConsuming = false;
            revealButtons(false);
        } else if (mode == Mode.Normal) {
            scheduleButtonFadeOut();
        }
    }

    public void onTouchActivity(MotionEvent event) {
        if (released) {
            return;
        }
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                heldPointerCount = event.getPointerCount();
                break;
            case MotionEvent.ACTION_POINTER_UP:
                heldPointerCount = Math.max(0, event.getPointerCount() - 1);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                heldPointerCount = 0;
                break;
            default:
                break;
        }
        if (buttonFadeOutHidden) {
            return;
        }
        if (mode != Mode.Normal || !isButtonFadeOutEnabled() || !controllerManager.isOverlayVisible()
                || isOperationRecorderActive()) {
            return;
        }
        handler.removeCallbacks(buttonFadeOutRunnable);
        if (heldPointerCount == 0) {
            scheduleButtonFadeOut();
        }
    }

    public void onOverlayVisibilityChanged(boolean visible) {
        if (released) {
            return;
        }
        if (visible) {
            scheduleButtonFadeOut();
            return;
        }
        handler.removeCallbacks(buttonFadeOutRunnable);
        heldPointerCount = 0;
        fadeGestureConsuming = false;
        revealButtons(false);
    }

    public void onButtonFadeOutSettingChanged(boolean enabled) {
        if (released) {
            return;
        }
        handler.removeCallbacks(buttonFadeOutRunnable);
        if (!enabled) {
            heldPointerCount = 0;
            fadeGestureConsuming = false;
            revealButtons(false);
            return;
        }
        scheduleButtonFadeOut();
    }

    private void stopButtonFadeOut() {
        handler.removeCallbacks(buttonFadeOutRunnable);
        heldPointerCount = 0;
        fadeGestureConsuming = false;
        revealButtons(false);
    }

    public void release() {
        released = true;
        handler.removeCallbacksAndMessages(null);
        fadeGestureConsuming = false;
        heldPointerCount = 0;
        buttonFadeOutHidden = false;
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
        ensureFadeCatcherAttached();
        this.deviceVibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        this.undoDeleteButton = game.findViewById(R.id.undo_delete_button);
        if (this.undoDeleteButton != null) {
            this.undoDeleteButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    undoDelete();
                }
            });
        }
        controllerManager.getSuperPagesController().setPagesClosedListener(new SuperPagesController.PagesClosedListener() {
            @Override
            public void onPagesClosed() {
                flushPendingFunctionRebuilds();
            }
        });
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
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_gamepad_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = GamepadButton.getInitialInfo();
                DefaultElementStyle.applyAppearanceTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_switch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalSwitchButton.getInitialInfo();
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_movable_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalMovableButton.getInitialInfo();
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_universal_pad).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalPad.getInitialInfo();
                contentValues.put(Element.COLUMN_INT_ELEMENT_FUNCTION, Element.FUNCTION_PAD_KEYBOARD);
                DefaultElementStyle.applyAppearanceTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_universal_stick).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = AnalogStick.getInitialInfo();
                contentValues.put(Element.COLUMN_INT_ELEMENT_FUNCTION, Element.FUNCTION_STICK_GAMEPAD);
                DefaultElementStyle.applyAppearanceTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_simplify_performance).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
                ContentValues contentValues = SimplifyPerformance.getInitialInfo(context);
                contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_X, displayMetrics.widthPixels / 2);
                contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_Y, displayMetrics.heightPixels / 2);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_device_params).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
                ContentValues contentValues = DeviceParams.getInitialInfo(context);
                contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_X, displayMetrics.widthPixels / 2);
                contentValues.put(Element.COLUMN_INT_ELEMENT_CENTRAL_Y, displayMetrics.heightPixels / 2);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_digital_combine_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = DigitalCombineButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_group_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = GroupButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_config_switch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ConfigSwitchButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_keyboard_launch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = KeyboardLaunchButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_mouse_wheel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = MouseWheel.getInitialInfo();
                DefaultElementStyle.applyAppearanceTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_screenshot_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ScreenshotButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_volume_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = VolumeButton.getInitialInfo();
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_clipboard_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ClipboardButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_action_switch_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = ActionSwitchButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_record_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = RecordButton.getInitialInfo(context);
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
        pageEdit.findViewById(R.id.page_edit_add_operation_record_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentValues contentValues = OperationRecordButton.getInitialInfo();
                DefaultElementStyle.applyTo(contentValues, context);
                addElement(contentValues);
            }
        });
    }

    protected Handler getHandler() {
        return handler;
    }

    public OperationRecorder getOperationRecorder() {
        if (operationRecorder == null) {
            operationRecorder = new OperationRecorder(this, context);
        }
        return operationRecorder;
    }

    public void applyLinearTrigger(SendEventHandler handler, boolean enabled, int maxTravel, int rampTimeMs) {
        if (handler != null) {
            handler.setLinearTrigger(enabled, maxTravel, rampTimeMs);
        }
    }

    public void showFunctionPicker(String title, String description, String[] options,
                                   int selected, com.limelight.binding.input.advance_setting.FunctionPickerController.FunctionCallBack callBack) {
        controllerManager.getFunctionPickerController().open(title, description, options, selected, callBack);
    }

    public void reloadElements() {
        loadAllElement(currentConfigId);
    }

    public ControllerManager getControllerManager() {
        return controllerManager;
    }

    public void loadAllElement(Long configId){
        clearUndoDelete();
        if (operationRecorder != null) {
            operationRecorder.stopAll();
        }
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
                try {
                    loadElement(elementId);
                } catch (RuntimeException e) {
                    e.printStackTrace();
                }
            }

        }
        for (Long elementId : groupButtonElementIdList){
            try {
                loadElement(elementId);
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }
        if (buttonFadeOutHidden && isButtonFadeOutEnabled() && hasFadeableElements()
                && !isOperationRecorderActive()) {
            ensureFadeCatcherAttached();
            applyFadeAlphaToElements(0f, false);
        } else {
            revealButtons(false);
            scheduleButtonFadeOut();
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

    public void queueFunctionChange(long elementId, int newType, int functionIndex){
        ContentValues defaults = getDefaultsForType(newType);
        ContentValues values = new ContentValues();
        for (String key : new String[]{Element.COLUMN_STRING_ELEMENT_VALUE,
                Element.COLUMN_STRING_ELEMENT_MIDDLE_VALUE,
                Element.COLUMN_STRING_ELEMENT_UP_VALUE, Element.COLUMN_STRING_ELEMENT_DOWN_VALUE,
                Element.COLUMN_STRING_ELEMENT_LEFT_VALUE, Element.COLUMN_STRING_ELEMENT_RIGHT_VALUE,
                Element.COLUMN_INT_ELEMENT_SENSE}) {
            if (defaults.containsKey(key)) {
                Object v = defaults.get(key);
                if (v instanceof String) {
                    values.put(key, (String) v);
                } else if (v instanceof Long) {
                    values.put(key, (Long) v);
                } else if (v instanceof Integer) {
                    values.put(key, (Integer) v);
                }
            }
        }
        values.put(Element.COLUMN_INT_ELEMENT_TYPE, newType);
        values.put(Element.COLUMN_INT_ELEMENT_FUNCTION, functionIndex);
        controllerManager.getSuperConfigDatabaseHelper().updateElement(currentConfigId, elementId, values);
        pendingFunctionRebuildIds.add(elementId);
    }

    public void refreshElementSettingPage(final long elementId){
        // 先 flush 掉延迟重建，避免同一个元素被重建两次
        pendingFunctionRebuildIds.remove(elementId);
        final SuperPagesController pagesController = controllerManager.getSuperPagesController();
        final SuperPageLayout openPage = pagesController.getPageNow();
        final boolean pageOpened = openPage != null && openPage != pagesController.getPageNull()
                && openPage == lastElementSettingPage;
        // 延迟到当前触摸事件分发结束后再重建/替换，避免在点击回调中移除视图导致崩溃
        handler.post(new Runnable() {
            @Override
            public void run() {
                Element replacement = rebuildElement(elementId, 0);
                if (replacement == null) {
                    return;
                }
                // 面板已被关闭或切换到其他页面时只重建元素，不重新弹出面板
                if (!pageOpened || pagesController.getPageNow() != openPage) {
                    return;
                }
                SuperPageLayout newPage = replacement.getInfoPage();
                replacement.syncFunctionPageState();
                newPage.setPageReturnListener(new SuperPageLayout.ReturnListener() {
                    @Override
                    public void returnCallBack() {
                        pagesController.openNewPage(pagesController.getPageNull());
                        flushPendingFunctionRebuilds();
                    }
                });
                pagesController.replacePageInPlace(newPage);
                lastElementSettingPage = newPage;
            }
        });
    }

    private void flushPendingFunctionRebuilds(){
        if (pendingFunctionRebuildIds.isEmpty()){
            return;
        }
        final java.util.Set<Long> ids = new java.util.HashSet<>(pendingFunctionRebuildIds);
        pendingFunctionRebuildIds.clear();
        // 延迟到当前触摸事件分发结束后再重建，避免在触摸分发过程中 removeView 导致崩溃
        handler.post(new Runnable() {
            @Override
            public void run() {
                for (Long elementId : ids){
                    try {
                        rebuildElement(elementId, 0);
                    } catch (RuntimeException e) {
                        e.printStackTrace();
                    }
                }
            }
        });
    }

    private void fillMissingAttributes(Map<String, Object> attributesMap, int type){
        ContentValues defaults = getDefaultsForType(type);
        for (Map.Entry<String, Object> entry : defaults.valueSet()){
            if (attributesMap.get(entry.getKey()) == null){
                attributesMap.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public ContentValues getDefaultsForType(int type){
        switch (type){
            case Element.ELEMENT_TYPE_DIGITAL_PAD:
                return DigitalPad.getInitialInfo();
            case Element.ELEMENT_TYPE_GAMEPAD_PAD:
                return GamepadPad.getInitialInfo();
            case Element.ELEMENT_TYPE_ANALOG_STICK:
                return AnalogStick.getInitialInfo();
            case Element.ELEMENT_TYPE_DIGITAL_STICK:
                return DigitalStick.getInitialInfo();
            case Element.ELEMENT_TYPE_INVISIBLE_ANALOG_STICK:
                return InvisibleAnalogStick.getInitialInfo();
            case Element.ELEMENT_TYPE_INVISIBLE_DIGITAL_STICK:
                return InvisibleDigitalStick.getInitialInfo();
            case Element.ELEMENT_TYPE_OPERATION_RECORD_BUTTON:
                return OperationRecordButton.getInitialInfo();
            default:
                return new ContentValues();
        }
    }

    public Element rebuildElement(long elementId, int newType){
        Element old = null;
        for (Element e : elements){
            if (e.elementId == elementId){
                old = e;
                break;
            }
        }
        if (old == null){
            return null;
        }
        elementsLayout.removeView(old);
        elements.remove(old);
        lastElementSettingPage = null;
        Element replacement;
        try {
            replacement = loadElement(elementId);
        } catch (RuntimeException e) {
            e.printStackTrace();
            return null;
        }
        if (mode == Mode.Edit){
            replacement.setEditColor(Element.EDIT_COLOR_EDIT);
        } else if (mode == Mode.Select){
            replacement.setEditColor(Element.EDIT_COLOR_SELECT);
        }
        replacement.invalidate();
        return replacement;
    }

    protected void deleteElement(Element element){
        lastElementSettingPage = null;
        Map<String, Object> deletedAttributes = controllerManager.getSuperConfigDatabaseHelper()
                .queryAllElementAttributes(currentConfigId, element.elementId);
        controllerManager.getSuperConfigDatabaseHelper().deleteElement(currentConfigId,element.elementId);
        if (elements.contains(element)){
            elementsLayout.removeView(element);
            elements.remove(element);
        }
        if (!deletedAttributes.isEmpty()) {
            showUndoDelete(deletedAttributes);
        }
    }

    private void showUndoDelete(Map<String, Object> attributes) {
        handler.removeCallbacks(undoDeleteHideRunnable);
        if (undoDeleteButton == null) {
            lastDeletedElementAttributes = null;
            return;
        }
        lastDeletedElementAttributes = new HashMap<>(attributes);
        undoDeleteFadeGeneration++;
        undoDeleteButton.animate().cancel();
        if (undoDeleteButton.getVisibility() != View.VISIBLE) {
            undoDeleteButton.setAlpha(0f);
            undoDeleteButton.setVisibility(View.VISIBLE);
        }
        undoDeleteButton.animate()
                .alpha(1f)
                .setDuration(UNDO_DELETE_FADE_DURATION_MS)
                .start();
        handler.postDelayed(undoDeleteHideRunnable, UNDO_DELETE_DURATION_MS);
    }

    private void clearUndoDelete() {
        handler.removeCallbacks(undoDeleteHideRunnable);
        lastDeletedElementAttributes = null;
        hideUndoDelete(false);
    }

    private void hideUndoDelete(final boolean clearAttributes) {
        handler.removeCallbacks(undoDeleteHideRunnable);
        if (undoDeleteButton == null) {
            if (clearAttributes) {
                lastDeletedElementAttributes = null;
            }
            return;
        }
        final int generation = ++undoDeleteFadeGeneration;
        undoDeleteButton.animate().cancel();
        if (undoDeleteButton.getVisibility() != View.VISIBLE) {
            undoDeleteButton.setVisibility(View.GONE);
            if (clearAttributes) {
                lastDeletedElementAttributes = null;
            }
            return;
        }
        undoDeleteButton.animate()
                .alpha(0f)
                .setDuration(UNDO_DELETE_FADE_DURATION_MS)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (generation != undoDeleteFadeGeneration || undoDeleteButton.getAlpha() != 0f) {
                            return;
                        }
                        undoDeleteButton.setVisibility(View.GONE);
                        if (clearAttributes) {
                            lastDeletedElementAttributes = null;
                        }
                    }
                })
                .start();
    }

    private void undoDelete() {
        Map<String, Object> attributes = lastDeletedElementAttributes;
        clearUndoDelete();
        if (attributes == null) {
            return;
        }
        ContentValues values = new ContentValues();
        for (Map.Entry<String, Object> entry : attributes.entrySet()) {
            String key = entry.getKey();
            if ("_id".equals(key)) {
                continue;
            }
            Object value = entry.getValue();
            if (value instanceof Long) {
                values.put(key, (Long) value);
            } else if (value instanceof Integer) {
                values.put(key, (Integer) value);
            } else if (value instanceof Double) {
                values.put(key, (Double) value);
            } else if (value instanceof String) {
                values.put(key, (String) value);
            } else if (value instanceof byte[]) {
                values.put(key, (byte[]) value);
            }
        }
        controllerManager.getSuperConfigDatabaseHelper().insertElement(values);
        reloadElements();
        for (Element element : elements) {
            if (mode == Mode.Edit) {
                element.setEditColor(Element.EDIT_COLOR_EDIT);
            } else if (mode == Mode.Select) {
                element.setEditColor(Element.EDIT_COLOR_SELECT);
            }
            element.invalidate();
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
        fillMissingAttributes(attributesMap, type);
        Element element = null;
        switch (type){
            case Element.ELEMENT_TYPE_GAMEPAD_BUTTON:
                element = new GamepadButton(attributesMap,
                        this,
                        pageDeviceController,
                        context);
                break;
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
            case Element.ELEMENT_TYPE_GAMEPAD_PAD:
                element = new GamepadPad(attributesMap,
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
            case Element.ELEMENT_TYPE_DEVICE_PARAMS:
                element = new DeviceParams(attributesMap,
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
            case Element.ELEMENT_TYPE_OPERATION_RECORD_BUTTON:
                element = new OperationRecordButton(attributesMap,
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
            flushPendingFunctionRebuilds();
        } else {
            lastElementSettingPage = elementSettingPage;
            controllerManager.getSuperPagesController().openNewPage(elementSettingPage);
            elementSettingPage.setPageReturnListener(new SuperPageLayout.ReturnListener() {
                @Override
                public void returnCallBack() {
                    controllerManager.getSuperPagesController().openNewPage(controllerManager.getSuperPagesController().getPageNull());
                    flushPendingFunctionRebuilds();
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
                flushPendingFunctionRebuilds();
            }
        });
    }

    public void changeMode(Mode mode){
        if (mode != Mode.Normal && operationRecorder != null) {
            operationRecorder.stopAll();
        }
        switch (mode){
            case Normal:
                controllerManager.getTouchController().enableTouch(true);
                this.mode = Mode.Normal;
                lastElementSettingPage = null;
                flushPendingFunctionRebuilds();
                elementsLayout.removeView(editGridView);
                for (Element element : elements){
                    element.invalidate();
                }
                revealButtons(false);
                fadeGestureConsuming = false;
                scheduleButtonFadeOut();
                break;
            case Edit:
                stopButtonFadeOut();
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
                stopButtonFadeOut();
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
        contentValues.put(PageConfigController.COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(false));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, contentValues);
        controllerManager.getTouchController().setTouchMode(!mouseMode);
        ((Game) context).setMultiTouchEnabled(false);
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
        if (key == null || key.isEmpty()){
            return new BaseSendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                }
            };
        }
        if (key.matches("k\\d+")){

            int keyCode = Integer.parseInt(key.substring(1));
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new TriggerSendEventHandler(true);
        } else if (key.equals(SPECIAL_KEY_GAMEPAD_RIGHT_TRIGGER)){
            return new TriggerSendEventHandler(false);
        } else if (key.equals(SPECIAL_KEY_MOUSE_SCROLL_UP)){
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
                @Override
                public void sendEvent(boolean down) {
                }

                @Override
                public void sendEvent(int analog1, int analog2) {

                }
            };
        } else if (key.equals(SPECIAL_KEY_MOUSE_MODE_SWITCH)){
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
            return new BaseSendEventHandler() {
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
