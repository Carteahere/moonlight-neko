package com.limelight;
import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
public class GamepadTestActivity extends Activity implements InputManager.InputDeviceListener {
    private static final long BACK_EXIT_INTERVAL = 2000;
    private static final long LONG_PRESS_B_EXIT_TIMEOUT = 800;

    private Spinner deviceSpinner;
    private GamepadDiagramView diagram;
    private JoystickIndicatorView leftStickIndicator;
    private JoystickIndicatorView rightStickIndicator;
    private TextView infoText;
    private TextView axesText;
    private TextView rumbleLabel;
    private TextView gyroText;
    private SeekBar rumbleSeekBar;
    private Switch gyroSwitch;
    private final List<InputDevice> deviceList = new ArrayList<>();
    private InputDevice currentDevice;
    private SensorManager deviceSensorManager;
    private final GyroListener gyroListener = new GyroListener();
    private final float[] lastGyro = new float[3];
    private boolean gyroEnabled;
    private long lastGyroUiUpdate;
    private long lastBackPressedTime;
    private boolean refreshScheduled;
    private int deviceScanGeneration;
    private final Handler longPressHandler = new Handler(Looper.getMainLooper());
    private final Runnable longPressExitRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isFinishing() && !isDestroyed()) {
                lastBackPressedTime = 0;
                finish();
            }
        }
    };
    private final Runnable refreshDevicesRunnable = new Runnable() {
        @Override
        public void run() {
            refreshScheduled = false;
            if (!isFinishing() && !isDestroyed()) {
                refreshDeviceListAsync();
            }
        }
    };
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        hideSystemUi();
        setContentView(R.layout.activity_gamepad_test);
        deviceSpinner = findViewById(R.id.gamepad_test_device_spinner);
        diagram = findViewById(R.id.gamepad_test_diagram);
        leftStickIndicator = findViewById(R.id.gamepad_test_left_stick);
        rightStickIndicator = findViewById(R.id.gamepad_test_right_stick);
        infoText = findViewById(R.id.gamepad_test_info);
        axesText = findViewById(R.id.gamepad_test_axes);
        gyroText = findViewById(R.id.gamepad_test_gyro_text);
        rumbleLabel = findViewById(R.id.gamepad_test_rumble_label);
        rumbleSeekBar = findViewById(R.id.gamepad_test_rumble_seekbar);
        gyroSwitch = findViewById(R.id.gamepad_test_gyro_switch);
        Button rumbleButton = findViewById(R.id.gamepad_test_rumble_button);
        deviceSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectDevice(position);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        rumbleLabel.setText(getString(R.string.gamepad_debug_rumble_strength) + "  80%");
        rumbleSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                rumbleLabel.setText(getString(R.string.gamepad_debug_rumble_strength)
                        + "  " + progress + "%");
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        rumbleButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testRumble();
            }
        });
        gyroSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                gyroEnabled = isChecked;
                updateGyroListener();
            }
        });
    }
    @Override
    public void onBackPressed() {
        long now = System.currentTimeMillis();
        if (now - lastBackPressedTime <= BACK_EXIT_INTERVAL) {
            lastBackPressedTime = 0;
            finish();
            return;
        }

        lastBackPressedTime = now;
        Toast.makeText(this, R.string.press_back_again_to_exit, Toast.LENGTH_SHORT).show();
    }

    private void hideSystemUi() {
        View decorView = getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } else {
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LOW_PROFILE);
        }
    }
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
    }
    @Override
    protected void onResume() {
        super.onResume();
        InputManager inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
        inputManager.registerInputDeviceListener(this, null);
        scheduleDeviceRefresh();
    }
    @Override
    protected void onPause() {
        super.onPause();
        InputManager inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
        inputManager.unregisterInputDeviceListener(this);
        deviceSpinner.removeCallbacks(refreshDevicesRunnable);
        refreshScheduled = false;
        deviceScanGeneration++;
        longPressHandler.removeCallbacks(longPressExitRunnable);
        stopGyro();
        resetInputState();
    }
    @Override
    public void onInputDeviceAdded(int deviceId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                deviceSpinner.removeCallbacks(refreshDevicesRunnable);
                refreshScheduled = false;
                if (!isFinishing() && !isDestroyed()) {
                    refreshDeviceListAsync();
                }
            }
        });
    }
    @Override
    public void onInputDeviceRemoved(int deviceId) {
        onInputDeviceAdded(deviceId);
    }
    @Override
    public void onInputDeviceChanged(int deviceId) {
        onInputDeviceAdded(deviceId);
    }
    private static final int VENDOR_XBOX = 0x045E;
    private static final int VENDOR_SONY = 0x054C;
    private static boolean isRealGamepad(InputDevice device) {
        int vendorId = device.getVendorId();
        if (vendorId != VENDOR_XBOX && vendorId != VENDOR_SONY) {
            return false;
        }
        int sources = device.getSources();
        boolean hasJoystick = (sources & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
        boolean hasGamepad = (sources & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD;
        if (!hasJoystick && !hasGamepad) {
            return false;
        }
        if (device.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) {
            return false;
        }
        boolean hasStick = device.getMotionRange(MotionEvent.AXIS_X) != null
                && device.getMotionRange(MotionEvent.AXIS_Y) != null;
        boolean[] keys = device.hasKeys(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y,
                KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1);
        boolean hasButton = false;
        for (boolean key : keys) {
            if (key) {
                hasButton = true;
                break;
            }
        }
        return hasStick || hasButton;
    }
    private void scheduleDeviceRefresh() {
        if (refreshScheduled) {
            return;
        }
        refreshScheduled = true;
        deviceSpinner.postDelayed(refreshDevicesRunnable, 50);
    }
    private void refreshDeviceListAsync() {
        final int generation = ++deviceScanGeneration;
        Thread scanThread = new Thread(new Runnable() {
            @Override
            public void run() {
                final List<InputDevice> found = scanDevices();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (generation != deviceScanGeneration
                                || isFinishing() || isDestroyed()) {
                            return;
                        }
                        applyDeviceList(found);
                    }
                });
            }
        }, "GamepadDeviceScan");
        scanThread.setDaemon(true);
        scanThread.start();
    }
    private static List<InputDevice> scanDevices() {
        List<InputDevice> found = new ArrayList<>();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device != null && isRealGamepad(device)) {
                found.add(device);
            }
        }
        return found;
    }
    private void applyDeviceList(List<InputDevice> found) {
        deviceList.clear();
        deviceList.addAll(found);
        List<String> labels = new ArrayList<>();
        if (deviceList.isEmpty()) {
            labels.add(getString(R.string.gamepad_debug_no_device));
        } else {
            for (InputDevice device : deviceList) {
                labels.add(device.getName() + " (id " + device.getId() + ")");
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        deviceSpinner.setAdapter(adapter);
        deviceSpinner.setEnabled(!deviceList.isEmpty());
        if (deviceList.isEmpty()) {
            currentDevice = null;
        } else if (currentDevice == null || !containsDevice(currentDevice)) {
            currentDevice = deviceList.get(0);
            deviceSpinner.setSelection(0);
        } else {
            deviceSpinner.setSelection(deviceList.indexOf(currentDevice));
        }
        gyroSwitch.setEnabled(currentDevice != null);
        resetInputState();
        updateGyroListener();
        refreshStaticInfo();
    }
    private boolean containsDevice(InputDevice device) {
        for (InputDevice item : deviceList) {
            if (item.getId() == device.getId()) {
                return true;
            }
        }
        return false;
    }
    private void selectDevice(int position) {
        currentDevice = position >= 0 && position < deviceList.size()
                ? deviceList.get(position) : null;
        gyroSwitch.setEnabled(currentDevice != null);
        resetInputState();
        updateGyroListener();
        refreshStaticInfo();
    }
    private void resetInputState() {
        if (diagram != null) {
            diagram.reset();
        }
        if (leftStickIndicator != null) {
            leftStickIndicator.reset();
        }
        if (rightStickIndicator != null) {
            rightStickIndicator.reset();
        }
        if (axesText != null) {
            axesText.setText("LX+0.00 RX+0.00\nLY+0.00 RY+0.00\nLT 0.00 RT 0.00");
        }
        if (gyroText != null && !gyroEnabled) {
            gyroText.setText("");
        }
    }
    private void updateGyroListener() {
        stopGyro();
        if (gyroText != null) {
            gyroText.setText("");
        }
        if (!gyroEnabled || currentDevice == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Toast.makeText(this, R.string.gamepad_debug_no_gyro, Toast.LENGTH_SHORT).show();
            return;
        }
        deviceSensorManager = currentDevice.getSensorManager();
        Sensor gyro = deviceSensorManager == null
                ? null : deviceSensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        if (gyro == null) {
            deviceSensorManager = null;
            Toast.makeText(this, R.string.gamepad_debug_no_gyro, Toast.LENGTH_SHORT).show();
            return;
        }
        deviceSensorManager.registerListener(gyroListener, gyro,
                SensorManager.SENSOR_DELAY_GAME);
    }
    private void stopGyro() {
        if (deviceSensorManager != null) {
            deviceSensorManager.unregisterListener(gyroListener);
            deviceSensorManager = null;
        }
        lastGyro[0] = 0f;
        lastGyro[1] = 0f;
        lastGyro[2] = 0f;
    }
    private void refreshStaticInfo() {
        if (currentDevice == null) {
            infoText.setText("");
            return;
        }
        infoText.setText(getString(R.string.gamepad_debug_device_id) + currentDevice.getId());
        if (diagram != null) {
            diagram.setBrand(currentDevice.getVendorId() == VENDOR_SONY);
        }
    }
    private void testRumble() {
        if (currentDevice == null) {
            Toast.makeText(this, R.string.gamepad_debug_no_device, Toast.LENGTH_SHORT).show();
            return;
        }
        Vibrator vibrator = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager = currentDevice.getVibratorManager();
            if (manager != null) {
                vibrator = manager.getDefaultVibrator();
            }
        } else {
            vibrator = currentDevice.getVibrator();
        }
        if (vibrator == null || !vibrator.hasVibrator()) {
            Toast.makeText(this, R.string.gamepad_debug_no_vibrator, Toast.LENGTH_SHORT).show();
            return;
        }
        int strength = rumbleSeekBar.getProgress();
        long durationMs = 600;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()) {
            int amplitude = Math.max(1, (int) (strength / 100f * 255f));
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude));
        } else {
            vibrator.vibrate(durationMs);
        }
    }
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return super.dispatchKeyEvent(event);
        }
        if (!isGamepadKey(keyCode)) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0) {
                onGamepadKey(keyCode, true);
                if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                    longPressHandler.removeCallbacks(longPressExitRunnable);
                    longPressHandler.postDelayed(longPressExitRunnable,
                            LONG_PRESS_B_EXIT_TIMEOUT);
                }
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                longPressHandler.removeCallbacks(longPressExitRunnable);
            }
            onGamepadKey(keyCode, false);
            return true;
        }
        return true;
    }
    private void onGamepadKey(int keyCode, boolean down) {
        if (diagram != null) {
            diagram.setKey(keyCode, down);
        }
    }
    private static boolean isGamepadButtonKey(int keyCode) {
        return (keyCode >= KeyEvent.KEYCODE_BUTTON_A && keyCode <= KeyEvent.KEYCODE_BUTTON_16)
                || keyCode == KeyEvent.KEYCODE_BUTTON_START
                || keyCode == KeyEvent.KEYCODE_BUTTON_SELECT
                || keyCode == KeyEvent.KEYCODE_BUTTON_MODE;
    }
    private static boolean isGamepadKey(int keyCode) {
        return isGamepadButtonKey(keyCode)
                || (keyCode >= KeyEvent.KEYCODE_DPAD_UP && keyCode <= KeyEvent.KEYCODE_DPAD_CENTER);
    }
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        int source = event.getSource();
        if ((source & (InputDevice.SOURCE_JOYSTICK | InputDevice.SOURCE_GAMEPAD)) == 0) {
            return super.dispatchGenericMotionEvent(event);
        }
        if (currentDevice != null && event.getDeviceId() != currentDevice.getId()
                && event.getDeviceId() != -1) {
            return super.dispatchGenericMotionEvent(event);
        }
        if (event.getDevice() == null) {
            return super.dispatchGenericMotionEvent(event);
        }
        InputDevice device = event.getDevice();
        float leftX = centeredAxis(event, device, MotionEvent.AXIS_X);
        float leftY = centeredAxis(event, device, MotionEvent.AXIS_Y);
        float rightX = centeredAxis(event, device, rightStickAxis(device, MotionEvent.AXIS_Z,
                MotionEvent.AXIS_RX));
        float rightY = centeredAxis(event, device, rightStickAxis(device, MotionEvent.AXIS_RZ,
                MotionEvent.AXIS_RY));
        float leftTrigger = triggerAxis(event, device, MotionEvent.AXIS_BRAKE,
                MotionEvent.AXIS_LTRIGGER);
        float rightTrigger = triggerAxis(event, device, MotionEvent.AXIS_GAS,
                MotionEvent.AXIS_RTRIGGER);
        float hatX = clampHat(event.getAxisValue(MotionEvent.AXIS_HAT_X));
        float hatY = clampHat(event.getAxisValue(MotionEvent.AXIS_HAT_Y));
        if (diagram != null) {
            diagram.setMotion(leftX, leftY, rightX, rightY,
                    leftTrigger, rightTrigger, hatX, hatY);
        }
        if (leftStickIndicator != null) {
            leftStickIndicator.setAxes(
                    rawAxis(event, device, MotionEvent.AXIS_X),
                    rawAxis(event, device, MotionEvent.AXIS_Y));
        }
        if (rightStickIndicator != null) {
            int rx = rightStickAxis(device, MotionEvent.AXIS_Z, MotionEvent.AXIS_RX);
            int ry = rightStickAxis(device, MotionEvent.AXIS_RZ, MotionEvent.AXIS_RY);
            rightStickIndicator.setAxes(rawAxis(event, device, rx), rawAxis(event, device, ry));
        }
        if (axesText != null) {
            axesText.setText(String.format(Locale.US,
                    "LX%+.2f RX%+.2f%nLY%+.2f RY%+.2f%nLT %.2f RT %.2f",
                    leftX, rightX, leftY, rightY, leftTrigger, rightTrigger));
        }
        return true;
    }
    private static int rightStickAxis(InputDevice device, int primary, int fallback) {
        InputDevice.MotionRange primaryRange = device.getMotionRange(primary);
        InputDevice.MotionRange fallbackRange = device.getMotionRange(fallback);
        if (fallbackRange != null && fallbackRange.getMin() < 0f
                && (primaryRange == null || primaryRange.getMin() >= 0f)) {
            return fallback;
        }
        if (primaryRange != null) {
            return primary;
        }
        return fallback;
    }
    private static float rawAxis(MotionEvent event, InputDevice device, int axis) {
        InputDevice.MotionRange range = device.getMotionRange(axis, event.getSource());
        if (range == null) {
            return 0f;
        }
        float value = event.getAxisValue(axis);
        float max = Math.max(Math.abs(range.getMin()), Math.abs(range.getMax()));
        if (max <= 0f) {
            return 0f;
        }
        return clampHat(value / max);
    }
    private static float centeredAxis(MotionEvent event, InputDevice device, int axis) {
        InputDevice.MotionRange range = device.getMotionRange(axis, event.getSource());
        if (range == null) {
            return 0f;
        }
        float value = event.getAxisValue(axis);
        float flat = range.getFlat();
        float max = Math.max(Math.abs(range.getMin()), Math.abs(range.getMax()));
        if (max <= 0f) {
            return 0f;
        }
        float magnitude = Math.abs(value);
        if (magnitude <= flat) {
            return 0f;
        }
        float normalized = (magnitude - flat) / (max - flat);
        normalized = Math.max(0f, Math.min(1f, normalized));
        return value < 0f ? -normalized : normalized;
    }
    private static float triggerAxis(MotionEvent event, InputDevice device,
                                     int primary, int fallback) {
        float value = normalizedTrigger(event, device, primary);
        if (value < 0.01f) {
            value = normalizedTrigger(event, device, fallback);
        }
        return value;
    }
    private static float normalizedTrigger(MotionEvent event, InputDevice device, int axis) {
        InputDevice.MotionRange range = device.getMotionRange(axis, event.getSource());
        if (range == null) {
            return 0f;
        }
        float min = range.getMin();
        float max = range.getMax();
        if (max <= min) {
            return 0f;
        }
        float value = (event.getAxisValue(axis) - min) / (max - min);
        return Math.max(0f, Math.min(1f, value));
    }
    private static float clampHat(float value) {
        return Math.max(-1f, Math.min(1f, value));
    }
    private class GyroListener implements SensorEventListener {
        @Override
        public void onSensorChanged(SensorEvent event) {
            lastGyro[0] = event.values[0];
            lastGyro[1] = event.values[1];
            lastGyro[2] = event.values[2];
            long now = System.currentTimeMillis();
            if (gyroText != null && now - lastGyroUiUpdate >= 50) {
                lastGyroUiUpdate = now;
                gyroText.setText(getString(R.string.gamepad_debug_gyro_value)
                        + String.format(Locale.US, "%+.2f %+.2f %+.2f",
                        lastGyro[0], lastGyro[1], lastGyro[2]));
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    }
}
