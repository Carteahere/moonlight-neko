package com.limelight;

import com.limelight.binding.PlatformBinding;
import com.limelight.binding.audio.AndroidAudioRenderer;
import com.limelight.binding.input.ControllerHandler;
import com.limelight.binding.input.GameInputDevice;
import com.limelight.binding.input.KeyboardTranslator;
import com.limelight.binding.input.advance_setting.ControllerManager;
import com.limelight.binding.input.advance_setting.config.AppKeySchemeManager;
import com.limelight.binding.input.advance_setting.element.ElementController;
import com.limelight.binding.input.capture.InputCaptureManager;
import com.limelight.binding.input.capture.InputCaptureProvider;
import com.limelight.binding.input.touch.AbsoluteTouchContext;
import com.limelight.binding.input.touch.RelativeTouchContext;
import com.limelight.binding.input.driver.UsbDriverService;
import com.limelight.binding.input.evdev.EvdevListener;
import com.limelight.binding.input.touch.TouchContext;
import com.limelight.binding.video.CrashListener;
import com.limelight.binding.video.MediaCodecDecoderRenderer;
import com.limelight.binding.video.StreamRecorder;
import com.limelight.binding.video.MediaCodecHelper;
import com.limelight.binding.video.PerfOverlayListener;
import com.limelight.binding.video.PerformanceInfo;
import com.limelight.nvstream.NvConnection;
import com.limelight.nvstream.NvConnectionListener;
import com.limelight.nvstream.StreamConfiguration;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;
import com.limelight.nvstream.http.NvHTTP;
import com.limelight.nvstream.input.KeyboardPacket;
import com.limelight.nvstream.input.MouseButtonPacket;
import com.limelight.nvstream.jni.MoonBridge;
import com.limelight.preferences.GlPreferences;
import com.limelight.preferences.PreferenceConfiguration;
import com.limelight.preferences.StreamConfigManager;
import com.limelight.ui.FloatingBallView;
import com.limelight.ui.GameGestures;
import com.limelight.ui.StreamView;
import com.limelight.binding.input.advance_setting.superpage.SuperPagesController;
import com.limelight.utils.Dialog;
import com.limelight.utils.ServerHelper;
import com.limelight.utils.ShortcutHelper;
import com.limelight.utils.SpinnerDialog;
import com.limelight.utils.UiHelper;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.app.Service;
import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.hardware.input.InputManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.TrafficStats;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Rational;
import android.view.Display;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.View.OnGenericMotionListener;
import android.view.View.OnSystemUiVisibilityChangeListener;
import android.view.View.OnTouchListener;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Game extends Activity implements StreamView.SurfaceListener,
        OnGenericMotionListener, OnTouchListener, NvConnectionListener, EvdevListener,
        OnSystemUiVisibilityChangeListener, GameGestures, StreamView.InputCallbacks,
        PerfOverlayListener, UsbDriverService.UsbDriverStateListener, View.OnKeyListener {
    private int lastButtonState = 0;
    private static final int TOUCH_CONTEXT_LENGTH = 2;

    private static final int REQUEST_SCREENSHOT_PERMISSION = 0x5C01;
    private static final int REQUEST_RECORD_PERMISSION = 0x5C02;
    private boolean pendingScreenshot = false;
    private boolean pendingRecordStart = false;

    private TextView zoomRestoreButton;
    private float zoomScale = 1f;
    private float zoomRotation = 0f;
    private boolean zoomGestureActive = false;
    private boolean zoomConsumeUntilUp = false;
    private float zoomLastSpan = 0f;
    private float zoomLastAngle = 0f;

    private TouchContext[] touchContextMap = new TouchContext[TOUCH_CONTEXT_LENGTH];
    private final TouchContext[] absoluteTouchContextMap = new TouchContext[TOUCH_CONTEXT_LENGTH];
    private final TouchContext[] relativeTouchContextMap = new TouchContext[TOUCH_CONTEXT_LENGTH];
    private long threeFingerDownTime = 0;
    private boolean multiTouchEnabled = false;
    private boolean hostSupportsTouch = false;
    private boolean multiTouchGestureActive = false;
    private boolean nativeTouchRebuilt = false;

    public static final int REFERENCE_HORIZ_RES = 1280;
    public static final int REFERENCE_VERT_RES = 720;

    private static final int STYLUS_DOWN_DEAD_ZONE_DELAY = 100;
    private static final int STYLUS_DOWN_DEAD_ZONE_RADIUS = 20;

    private static final int STYLUS_UP_DEAD_ZONE_DELAY = 150;
    private static final int STYLUS_UP_DEAD_ZONE_RADIUS = 50;

    private static final int THREE_FINGER_TAP_THRESHOLD = 300;

    private ControllerHandler controllerHandler;
    private KeyboardTranslator keyboardTranslator;

    public interface PerformanceInfoDisplay{
        void display(Map<String,String> performanceAttrs);
    }
    private ControllerManager controllerManager;
    private List<PerformanceInfoDisplay> performanceInfoDisplays = new ArrayList<>();

    private PreferenceConfiguration prefConfig;
    private SharedPreferences tombstonePrefs;

    private NvConnection conn;
    private SpinnerDialog spinner;
    private boolean displayedFailureDialog = false;
    private long streamStartElapsedRealtime = 0;
    private boolean connecting = false;
    private boolean connected = false;

            private static final int MAX_RECONNECT_ATTEMPTS = 10;
    private static final long RECONNECT_COUNTDOWN_MS = 10000;
    private int reconnectAttempts = 0;
    private CountDownTimer reconnectTimer = null;
    private AlertDialog reconnectDialog = null;
    private android.widget.Button reconnectButton = null;
    private boolean autoEnterPip = false;
    private boolean surfaceCreated = false;
    private boolean attemptedConnection = false;
    private int suppressPipRefCount = 0;
    private String pcName;
    private String appName;
    private NvApp app;
    private float desiredRefreshRate;
    private float hostFrameRate;

    private InputCaptureProvider inputCaptureProvider;
    private int modifierFlags = 0;
    private boolean grabbedInput = true;
    private boolean cursorVisible = false;
    private boolean waitingForAllModifiersUp = false;
    private int specialKeyCode = KeyEvent.KEYCODE_UNKNOWN;
    private StreamView streamView;
    private com.limelight.ui.LocalCursorView localCursorView;
    private long lastAbsTouchUpTime = 0;
    private long lastAbsTouchDownTime = 0;
    private float lastAbsTouchUpX, lastAbsTouchUpY;
    private float lastAbsTouchDownX, lastAbsTouchDownY;
    private long previousTimeMillis = 0;
    private long previousRxBytes = 0;
        private final List<Float> recentRenderedFpsSamples = new ArrayList<>();
    private static final int MAX_RENDERED_FPS_SAMPLES = 20;

    private boolean isHidingOverlays;
    private TextView notificationOverlayView;
    private int requestedNotificationOverlayVisibility = View.GONE;
    private TextView performanceOverlayView;
    private View brightnessOverlay;

    private MediaCodecDecoderRenderer decoderRenderer;
    private volatile AndroidAudioRenderer audioRenderer;
    private boolean reportedCrash;

    private WifiManager.WifiLock highPerfWifiLock;
    private WifiManager.WifiLock lowLatencyWifiLock;
    private PowerManager.WakeLock partialWakeLock;

    private boolean connectedToUsbDriverService = false;
    private ServiceConnection usbDriverServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName componentName, IBinder iBinder) {
            UsbDriverService.UsbDriverBinder binder = (UsbDriverService.UsbDriverBinder) iBinder;
            binder.setListener(controllerHandler);
            binder.setStateListener(Game.this);
            binder.start();
            connectedToUsbDriverService = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName componentName) {
            connectedToUsbDriverService = false;
        }
    };

    public static final String EXTRA_HOST = "Host";
    public static final String EXTRA_PORT = "Port";
    public static final String EXTRA_HTTPS_PORT = "HttpsPort";
    public static final String EXTRA_APP_NAME = "AppName";
    public static final String EXTRA_APP_ID = "AppId";
    public static final String EXTRA_UNIQUEID = "UniqueId";
    public static final String EXTRA_PC_UUID = "UUID";
    public static final String EXTRA_PC_NAME = "PcName";
    public static final String EXTRA_APP_HDR = "HDR";
    public static final String EXTRA_SERVER_CERT = "ServerCert";
    public static final String EXTRA_EDIT_SHORTCUTS = "EditShortcuts";

    private boolean editingShortcuts = false;
    private FloatingBallView floatingBallView;
    private boolean screenOffReceiverRegistered = false;
    private boolean streamPausedForScreenOff = false;
    private boolean screenOff = false;
    private boolean surfaceLostWhileScreenOff = false;
    private boolean recreatingForSurface = false;
    private boolean recreatingForScreenOffPause = false;
    private boolean activityResumed = false;
    private long lastBackPressedTime = 0;
    private static final long BACK_EXIT_INTERVAL = 2000;
    private boolean edgeSwipeActive = false;
    private boolean edgeSwipeFromLeft = false;
    private float edgeSwipeStartX;
    private float edgeSwipeStartY;

    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                if (prefConfig == null) {
                    return;
                }
                screenOff = true;
                if (PreferenceConfiguration.SCREEN_OFF_ACTION_DISCONNECT.equals(prefConfig.screenOffAction)) {
                    finish();
                }
                else if (PreferenceConfiguration.SCREEN_OFF_ACTION_PAUSE.equals(prefConfig.screenOffAction)) {
                    streamPausedForScreenOff = true;
                    if (decoderRenderer != null) {
                        decoderRenderer.notifyVideoBackground();
                    }
                    if (conn != null) {
                        displayedFailureDialog = true;
                        stopConnection();
                    }
                }
            }
            else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                screenOff = false;
                if (streamPausedForScreenOff && activityResumed) {
                    reconnectAfterScreenOffPause();
                }
            }
        }
    };

    private void reconnectAfterScreenOffPause() {
        if (!streamPausedForScreenOff) {
            return;
        }
        streamPausedForScreenOff = false;
        if (!isFinishing()) {
            recreatingForScreenOffPause = true;
            recreate();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        reconnectAfterScreenOffPause();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (controllerManager != null) {
            controllerManager.notifyTouchActivity(ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            reconnectAttempts = savedInstanceState.getInt("reconnectAttempts", 0);
        }

        StreamConfigManager.ensureInitialized(this);
        String configUuid = getIntent().getStringExtra(EXTRA_PC_UUID);
        int configAppId = getIntent().getIntExtra(EXTRA_APP_ID, StreamConfiguration.INVALID_APP_ID);
        StreamConfigManager.applyForApp(this, configUuid, configAppId);
        AppKeySchemeManager.applyForApp(this, configUuid, configAppId);

        UiHelper.setLocale(this);

        requestWindowFeature(Window.FEATURE_NO_TITLE);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

            getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        }

        getWindow().getDecorView().setOnSystemUiVisibilityChangeListener(this);

        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        setContentView(R.layout.activity_game);

        editingShortcuts = getIntent().getBooleanExtra(EXTRA_EDIT_SHORTCUTS, false);
        if (editingShortcuts) {
            prefConfig = PreferenceConfiguration.readPreferences(this);
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

            streamView = findViewById(R.id.surfaceView);
            streamView.setUseTextureView(prefConfig.useTextureView);
            streamView.setVisibility(View.INVISIBLE);
            localCursorView = findViewById(R.id.localCursorView);
        localCursorView.setStreamView(streamView);
            brightnessOverlay = findViewById(R.id.brightnessOverlay);
            updateBrightnessView();
            View editBackgroundTouchView = findViewById(R.id.backgroundTouchView);
            editBackgroundTouchView.setBackgroundColor(Color.rgb(68, 68, 68));
            ((View) streamView.getParent()).setBackgroundColor(Color.rgb(68, 68, 68));

            for (int i = 0; i < TOUCH_CONTEXT_LENGTH; i++) {
                absoluteTouchContextMap[i] = new AbsoluteTouchContext(null, i, streamView, this);
                relativeTouchContextMap[i] = new RelativeTouchContext(null, i, streamView, prefConfig, this);
            }
            touchContextMap = prefConfig.touchscreenTrackpad ? relativeTouchContextMap : absoluteTouchContextMap;

            controllerManager = new ControllerManager((FrameLayout) streamView.getParent(), this);
            controllerManager.refreshLayout();

            setupFloatingBall();
            if (PreferenceConfiguration.MENU_STYLE_FLOATING_BALL.equals(prefConfig.menuStyle)) {
                showFloatingBall();
            }
            else {
                getWindow().getDecorView().post(new Runnable() {
                    @Override
                    public void run() {
                        showGameMenu(null);
                    }
                });
            }

            hideSystemUi(0);
            return;
        }

        spinner = SpinnerDialog.displayDialog(this, getResources().getString(R.string.conn_establishing_title),
                getResources().getString(R.string.conn_establishing_msg), true);

        prefConfig = PreferenceConfiguration.readPreferences(this);
        if (prefConfig.fps <= 0) {
            prefConfig.fps = Math.max(30,
                    Math.round(getWindowManager().getDefaultDisplay().getRefreshRate()));
        }
        tombstonePrefs = Game.this.getSharedPreferences("DecoderTombstone", 0);
        registerScreenOffReceiver();

        setPreferredOrientationForCurrentDisplay();

        if (prefConfig.stretchVideo || shouldIgnoreInsetsForResolution(prefConfig.width, prefConfig.height)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                getWindow().getAttributes().layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            }
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                getWindow().getAttributes().layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
        }

        streamView = findViewById(R.id.surfaceView);
        streamView.setUseTextureView(prefConfig.useTextureView);
        streamView.setOnGenericMotionListener(this);
        streamView.setOnKeyListener(this);
        streamView.setInputCallbacks(this);
        localCursorView = findViewById(R.id.localCursorView);
        localCursorView.setStreamView(streamView);
        brightnessOverlay = findViewById(R.id.brightnessOverlay);
        updateBrightnessView();

        View backgroundTouchView = findViewById(R.id.backgroundTouchView);
        backgroundTouchView.setOnTouchListener(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            streamView.requestUnbufferedDispatch(
                    InputDevice.SOURCE_CLASS_BUTTON |
                    InputDevice.SOURCE_CLASS_JOYSTICK |
                    InputDevice.SOURCE_CLASS_POINTER |
                    InputDevice.SOURCE_CLASS_POSITION |
                    InputDevice.SOURCE_CLASS_TRACKBALL
            );
            backgroundTouchView.requestUnbufferedDispatch(
                    InputDevice.SOURCE_CLASS_BUTTON |
                    InputDevice.SOURCE_CLASS_JOYSTICK |
                    InputDevice.SOURCE_CLASS_POINTER |
                    InputDevice.SOURCE_CLASS_POSITION |
                    InputDevice.SOURCE_CLASS_TRACKBALL
            );
        }

        notificationOverlayView = findViewById(R.id.notificationOverlay);

        performanceOverlayView = findViewById(R.id.performanceOverlay);

        inputCaptureProvider = InputCaptureManager.getInputCaptureProvider(this, this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            streamView.setOnCapturedPointerListener(new View.OnCapturedPointerListener() {
                @Override
                public boolean onCapturedPointer(View view, MotionEvent motionEvent) {
                    return handleMotionEvent(view, motionEvent);
                }
            });
        }

        ConnectivityManager connMgr = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        boolean isMeteredConnection = connMgr.isActiveNetworkMetered();
        if (isMeteredConnection) {
            displayTransientMessage(getResources().getString(R.string.conn_metered));
        }
        if (isMeteredConnection && prefConfig.meteredBitrate > 0) {
            prefConfig.bitrate = prefConfig.meteredBitrate;
            LimeLog.info("Using metered connection bitrate: " + prefConfig.meteredBitrate);
        }

        WifiManager wifiMgr = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        try {
            highPerfWifiLock = wifiMgr.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Moonlight High Perf Lock");
            highPerfWifiLock.setReferenceCounted(false);
            highPerfWifiLock.acquire();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                lowLatencyWifiLock = wifiMgr.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "Moonlight Low Latency Lock");
                lowLatencyWifiLock.setReferenceCounted(false);
                lowLatencyWifiLock.acquire();
            }
        } catch (SecurityException e) {
            e.printStackTrace();
        }

        PowerManager powerMgr = (PowerManager) getSystemService(Context.POWER_SERVICE);
        partialWakeLock = powerMgr.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Moonlight:Stream");
        partialWakeLock.setReferenceCounted(false);
        partialWakeLock.acquire();

        appName = Game.this.getIntent().getStringExtra(EXTRA_APP_NAME);
        pcName = Game.this.getIntent().getStringExtra(EXTRA_PC_NAME);

        String host = Game.this.getIntent().getStringExtra(EXTRA_HOST);
        int port = Game.this.getIntent().getIntExtra(EXTRA_PORT, NvHTTP.DEFAULT_HTTP_PORT);
        int httpsPort = Game.this.getIntent().getIntExtra(EXTRA_HTTPS_PORT, 0);
        int appId = Game.this.getIntent().getIntExtra(EXTRA_APP_ID, StreamConfiguration.INVALID_APP_ID);
        String uniqueId = Game.this.getIntent().getStringExtra(EXTRA_UNIQUEID);
        boolean appSupportsHdr = Game.this.getIntent().getBooleanExtra(EXTRA_APP_HDR, false);
        byte[] derCertData = Game.this.getIntent().getByteArrayExtra(EXTRA_SERVER_CERT);

        app = new NvApp(appName != null ? appName : "app", appId, appSupportsHdr);

        X509Certificate serverCert = null;
        try {
            if (derCertData != null) {
                serverCert = (X509Certificate) CertificateFactory.getInstance("X.509")
                        .generateCertificate(new ByteArrayInputStream(derCertData));
            }
        } catch (CertificateException e) {
            e.printStackTrace();
        }

        if (appId == StreamConfiguration.INVALID_APP_ID
                && (appName == null || !appName.equalsIgnoreCase("Desktop"))) {
            finish();
            return;
        }

        GlPreferences glPrefs = GlPreferences.readPreferences(this);
        MediaCodecHelper.initialize(this, glPrefs.glRenderer);

        boolean willStreamHdr = false;
        if (prefConfig.enableHdr) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Display display = getWindowManager().getDefaultDisplay();
                Display.HdrCapabilities hdrCaps = display.getHdrCapabilities();

                if (hdrCaps != null) {
                    for (int hdrType : hdrCaps.getSupportedHdrTypes()) {
                        if (hdrType == Display.HdrCapabilities.HDR_TYPE_HDR10) {
                            willStreamHdr = true;
                            break;
                        }
                    }
                }

                if (!willStreamHdr) {
                    Toast.makeText(this, "Display does not support HDR10", Toast.LENGTH_LONG).show();
                }
            }
            else {
                Toast.makeText(this, "HDR requires Android 7.0 or later", Toast.LENGTH_LONG).show();
            }
        }

        if (prefConfig.enablePerfOverlay) {
            performanceOverlayView.setVisibility(View.VISIBLE);
        }

        decoderRenderer = new MediaCodecDecoderRenderer(
                this,
                prefConfig,
                new CrashListener() {
                    @Override
                    public void notifyCrash(Exception e) {

                        tombstonePrefs.edit().putInt("CrashCount", tombstonePrefs.getInt("CrashCount", 0) + 1).commit();
                        reportedCrash = true;
                    }
                },
                tombstonePrefs.getInt("CrashCount", 0),
                connMgr.isActiveNetworkMetered(),
                willStreamHdr,
                glPrefs.glRenderer,
                this);

        if (willStreamHdr && !decoderRenderer.isHevcMain10Hdr10Supported() && !decoderRenderer.isAv1Main10Supported()) {
            willStreamHdr = false;
            Toast.makeText(this, "Decoder does not support HDR10 profile", Toast.LENGTH_LONG).show();
        }

        if (prefConfig.videoFormat == PreferenceConfiguration.FormatOption.FORCE_HEVC && !decoderRenderer.isHevcSupported()) {
            Toast.makeText(this, "No HEVC decoder found", Toast.LENGTH_LONG).show();
        }

        if (prefConfig.videoFormat == PreferenceConfiguration.FormatOption.FORCE_AV1 && !decoderRenderer.isAv1Supported()) {
            Toast.makeText(this, "No AV1 decoder found", Toast.LENGTH_LONG).show();
        }

        int supportedVideoFormats = MoonBridge.VIDEO_FORMAT_H264;
        if (decoderRenderer.isHevcSupported()) {
            supportedVideoFormats |= MoonBridge.VIDEO_FORMAT_H265;
            if (willStreamHdr && decoderRenderer.isHevcMain10Hdr10Supported()) {
                supportedVideoFormats |= MoonBridge.VIDEO_FORMAT_H265_MAIN10;
            }
        }
        if (decoderRenderer.isAv1Supported()) {
            supportedVideoFormats |= MoonBridge.VIDEO_FORMAT_AV1_MAIN8;
            if (willStreamHdr && decoderRenderer.isAv1Main10Supported()) {
                supportedVideoFormats |= MoonBridge.VIDEO_FORMAT_AV1_MAIN10;
            }
        }
        if (prefConfig.enableYuv444) {
            boolean avc444 = decoderRenderer.isAvcHigh444Supported();
            boolean hevc444 = decoderRenderer.isHevcSupported() && decoderRenderer.isHevcMain444Supported();
            if (avc444) {
                supportedVideoFormats |= MoonBridge.VIDEO_FORMAT_H264_HIGH8_444;
            }
            if (hevc444) {
                supportedVideoFormats |= MoonBridge.VIDEO_FORMAT_H265_REXT8_444;
            }
            LimeLog.info("YUV 4:4:4 requested; AVC 444: "+avc444+", HEVC 444: "+hevc444
                    +", supported video formats: 0x"+Integer.toHexString(supportedVideoFormats));
        }

        int gamepadMask = ControllerHandler.getAttachedControllerMask(this);
        if (!prefConfig.multiController) {
            gamepadMask = 1;
        }
        float displayRefreshRate = prepareDisplayForRendering();
        LimeLog.info("Display refresh rate: "+displayRefreshRate);

        int roundedRefreshRate = Math.round(displayRefreshRate);
        int chosenFrameRate = prefConfig.fps;
        if (prefConfig.framePacing == PreferenceConfiguration.FRAME_PACING_CAP_FPS) {
            if (prefConfig.fps >= roundedRefreshRate) {
                if (prefConfig.fps > roundedRefreshRate + 3) {
                    prefConfig.framePacing = PreferenceConfiguration.FRAME_PACING_BALANCED;
                    LimeLog.info("Using drop mode for FPS > Hz");
                } else if (roundedRefreshRate <= 49) {
                    prefConfig.framePacing = PreferenceConfiguration.FRAME_PACING_BALANCED;
                    LimeLog.info("Bogus refresh rate: " + roundedRefreshRate);
                }
                else {
                    chosenFrameRate = roundedRefreshRate - 1;
                    LimeLog.info("Adjusting FPS target for screen to " + chosenFrameRate);
                }
            }
        }

        StreamConfiguration config = new StreamConfiguration.Builder()
                .setResolution(prefConfig.width, prefConfig.height)
                .setLaunchRefreshRate(prefConfig.fps)
                .setRefreshRate(chosenFrameRate)
                .setApp(app)
                .setBitrate(prefConfig.bitrate)
                .enableLocalAudioPlayback(prefConfig.playHostAudio)
                .setMaxPacketSize(1392)
                .setRemoteConfiguration(StreamConfiguration.STREAM_CFG_AUTO)
                .setSupportedVideoFormats(supportedVideoFormats)
                .setAttachedGamepadMask(gamepadMask)
                .setClientRefreshRateX100((int)(displayRefreshRate * 100))
                .setAudioConfiguration(prefConfig.audioConfiguration)
                .setColorSpace(decoderRenderer.getPreferredColorSpace())
                .setColorRange(decoderRenderer.getPreferredColorRange())
                .setPersistGamepadsAfterDisconnect(!prefConfig.multiController)
                .enableSops(prefConfig.enableSops)
                .setEncryptionFlags(prefConfig.enableFullEncryption ? StreamConfiguration.ENCFLG_ALL : StreamConfiguration.ENCFLG_AUDIO)
                .build();

        conn = new NvConnection(getApplicationContext(),
                new ComputerDetails.AddressTuple(host, port),
                httpsPort, uniqueId, config,
                PlatformBinding.getCryptoProvider(this), serverCert);
                        streamView.setNvConnection(conn);
        controllerHandler = new ControllerHandler(this, conn, this, prefConfig);
        keyboardTranslator = new KeyboardTranslator();

        InputManager inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
        inputManager.registerInputDeviceListener(keyboardTranslator, null);

        for (int i = 0; i < TOUCH_CONTEXT_LENGTH; i++) {
            absoluteTouchContextMap[i] = new AbsoluteTouchContext(conn, i, streamView, this);
            relativeTouchContextMap[i] = new RelativeTouchContext(conn, i,
                    streamView, prefConfig, this);
        }
        if (!prefConfig.touchscreenTrackpad) {
            touchContextMap = absoluteTouchContextMap;
        }
        else {
            touchContextMap = relativeTouchContextMap;
        }

        controllerManager = new ControllerManager((FrameLayout)streamView.getParent(), this);
        controllerManager.refreshLayout();
        setupFloatingBall();

        zoomRestoreButton = findViewById(R.id.zoom_restore_button);
        if (zoomRestoreButton != null) {
            zoomRestoreButton.setVisibility(View.GONE);
            zoomRestoreButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    resetZoom();
                }
            });
        }

        if (prefConfig.usbDriver) {
            bindService(new Intent(this, UsbDriverService.class),
                    usbDriverServiceConnection, Service.BIND_AUTO_CREATE);
        }

        if (!decoderRenderer.isAvcSupported()) {
            if (spinner != null) {
                spinner.dismiss();
                spinner = null;
            }

            Dialog.displayDialog(this, getResources().getString(R.string.conn_error_title),
                    "This device or ROM doesn't support hardware accelerated H.264 playback.", true);
            return;
        }

        streamView.setSurfaceListener(this);
    }

    private boolean isScreenCurrentlyOff() {
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (powerManager == null) {
            return screenOff;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            return !powerManager.isInteractive();
        }
        return !powerManager.isScreenOn();
    }

    private boolean shouldStayConnectedWhileScreenOff() {
        return (screenOff || isScreenCurrentlyOff())
                && !PreferenceConfiguration.SCREEN_OFF_ACTION_DISCONNECT.equals(prefConfig.screenOffAction);
    }

    private void registerScreenOffReceiver() {
        if (screenOffReceiverRegistered) {
            return;
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        }
        else {
            registerReceiver(screenOffReceiver, filter);
        }
        screenOffReceiverRegistered = true;
    }

    private void unregisterScreenOffReceiver() {
        if (screenOffReceiverRegistered) {
            unregisterReceiver(screenOffReceiver);
            screenOffReceiverRegistered = false;
        }
    }

    private void setPreferredOrientationForCurrentDisplay() {
        Display display = getWindowManager().getDefaultDisplay();

        if (PreferenceConfiguration.isSquarishScreen(display)) {
            int desiredOrientation = Configuration.ORIENTATION_LANDSCAPE;

            if (PreferenceConfiguration.isNativeResolution(prefConfig.width, prefConfig.height)) {
                if (prefConfig.width > prefConfig.height) {
                    desiredOrientation = Configuration.ORIENTATION_LANDSCAPE;
                }
                else {
                    desiredOrientation = Configuration.ORIENTATION_PORTRAIT;
                }
            }

            if (desiredOrientation == Configuration.ORIENTATION_LANDSCAPE) {
                if (prefConfig.autoRotate) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                }
                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE);
                }
                else {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                }
            }
            else if (desiredOrientation == Configuration.ORIENTATION_PORTRAIT) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT);
                }
                else {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
                }
            }
            else {
                if (prefConfig.autoRotate) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
                }
                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_USER);
                }
                else {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
                }
            }
        }
        else {
            if (prefConfig.autoRotate) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE);
            }
            else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        setPreferredOrientationForCurrentDisplay();

        if (controllerManager != null) {
            controllerManager.refreshLayout();
        }

        if (floatingBallView != null) {
            setupFloatingBall();
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (isInPictureInPictureMode()) {
                isHidingOverlays = true;

                if (performanceOverlayView != null) {
                    performanceOverlayView.setVisibility(View.GONE);
                }
                if (notificationOverlayView != null) {
                    notificationOverlayView.setVisibility(View.GONE);
                }
                if (floatingBallView != null) {
                    floatingBallView.setVisibility(View.GONE);
                }
                if (controllerManager != null) {
                    controllerManager.setOverlayVisible(false);
                }

                if (controllerHandler != null) {
                    controllerHandler.disableSensors();
                }

                UiHelper.notifyStreamEnteringPiP(this);
            }
            else {
                isHidingOverlays = false;

                if (prefConfig.enablePerfOverlay && performanceOverlayView != null) {
                    performanceOverlayView.setVisibility(View.VISIBLE);
                }

                if (notificationOverlayView != null) {
                    notificationOverlayView.setVisibility(requestedNotificationOverlayVisibility);
                }
                if (floatingBallView != null) {
                    showFloatingBall();
                }
                if (controllerManager != null) {
                    controllerManager.setOverlayVisible(true);
                }

                if (controllerHandler != null) {
                    controllerHandler.enableSensors();
                }

                UiHelper.notifyStreamExitingPiP(this);
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.O)
    private PictureInPictureParams getPictureInPictureParams(boolean autoEnter) {
        PictureInPictureParams.Builder builder =
                new PictureInPictureParams.Builder()
                        .setAspectRatio(new Rational(prefConfig.width, prefConfig.height))
                        .setSourceRectHint(new Rect(
                                streamView.getLeft(), streamView.getTop(),
                                streamView.getRight(), streamView.getBottom()));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnter);
            builder.setSeamlessResizeEnabled(true);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (appName != null) {
                builder.setTitle(appName);
                if (pcName != null) {
                    builder.setSubtitle(pcName);
                }
            }
            else if (pcName != null) {
                builder.setTitle(pcName);
            }
        }

        return builder.build();
    }

    private void updatePipAutoEnter() {
        if (!prefConfig.enablePip) {
            return;
        }

        boolean autoEnter = connected && suppressPipRefCount == 0;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setPictureInPictureParams(getPictureInPictureParams(autoEnter));
        }
        else {
            autoEnterPip = autoEnter;
        }
    }

    public void setMetaKeyCaptureState(boolean enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
                Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) {
            WindowManager.LayoutParams windowLayoutParams = getWindow().getAttributes();
            windowLayoutParams.setKeyboardCaptureEnabled(enabled);
            getWindow().setAttributes(windowLayoutParams);
            return;
        }

        try {
            Class<?> semWindowManager = Class.forName("com.samsung.android.view.SemWindowManager");
            Method getInstanceMethod = semWindowManager.getMethod("getInstance");
            Object manager = getInstanceMethod.invoke(null);

            if (manager != null) {
                Class<?>[] parameterTypes = new Class<?>[2];
                parameterTypes[0] = ComponentName.class;
                parameterTypes[1] = boolean.class;
                Method requestMetaKeyEventMethod = semWindowManager.getDeclaredMethod("requestMetaKeyEvent", parameterTypes);
                requestMetaKeyEventMethod.invoke(manager, this.getComponentName(), enabled);
            }
            else {
                LimeLog.warning("SemWindowManager.getInstance() returned null");
            }
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        } catch (InvocationTargetException e) {
            e.printStackTrace();
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onUserLeaveHint() {
        super.onUserLeaveHint();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (autoEnterPip) {
                try {
                    enterPictureInPictureMode(getPictureInPictureParams(false));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    @Override
    @TargetApi(Build.VERSION_CODES.R)
    public boolean onPictureInPictureRequested() {
        if (autoEnterPip && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            enterPictureInPictureMode(getPictureInPictureParams(false));
        }
        return true;
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        this.modifierFlags = 0;

        if (inputCaptureProvider != null) {
            inputCaptureProvider.onWindowFocusChanged(hasFocus);
        }
    }

    private boolean isRefreshRateEqualMatch(float refreshRate) {
        return refreshRate >= prefConfig.fps &&
                refreshRate <= prefConfig.fps + 3;
    }

    private boolean isRefreshRateGoodMatch(float refreshRate) {
        return refreshRate >= prefConfig.fps &&
                Math.round(refreshRate) % prefConfig.fps <= 3;
    }

    private boolean shouldIgnoreInsetsForResolution(int width, int height) {
        if (!PreferenceConfiguration.isNativeResolution(width, height)) {
            return false;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Display display = getWindowManager().getDefaultDisplay();
            for (Display.Mode candidate : display.getSupportedModes()) {
                if ((width == candidate.getPhysicalWidth() && height == candidate.getPhysicalHeight()) ||
                        (height == candidate.getPhysicalWidth() && width == candidate.getPhysicalHeight())) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean mayReduceRefreshRate() {
        return prefConfig.framePacing == PreferenceConfiguration.FRAME_PACING_CAP_FPS ||
                prefConfig.framePacing == PreferenceConfiguration.FRAME_PACING_MAX_SMOOTHNESS ||
                (prefConfig.framePacing == PreferenceConfiguration.FRAME_PACING_BALANCED && prefConfig.reduceRefreshRate);
    }

    private float prepareDisplayForRendering() {
        Display display = getWindowManager().getDefaultDisplay();
        WindowManager.LayoutParams windowLayoutParams = getWindow().getAttributes();
        float displayRefreshRate;

        // 记录串流开始前屏幕的当前显示刷新率（即日志中的 Current display mode），
        // 用作“主机帧率”显示值，不受串流过程中降低屏幕刷新率的影响
        hostFrameRate = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? display.getMode().getRefreshRate()
                : display.getRefreshRate();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Display.Mode bestMode = display.getMode();
            boolean isNativeResolutionStream = PreferenceConfiguration.isNativeResolution(prefConfig.width, prefConfig.height);
            boolean refreshRateIsGood = isRefreshRateGoodMatch(bestMode.getRefreshRate());
            boolean refreshRateIsEqual = isRefreshRateEqualMatch(bestMode.getRefreshRate());

            LimeLog.info("Current display mode: "+bestMode.getPhysicalWidth()+"x"+
                    bestMode.getPhysicalHeight()+"x"+bestMode.getRefreshRate());

            for (Display.Mode candidate : display.getSupportedModes()) {
                boolean refreshRateReduced = candidate.getRefreshRate() < bestMode.getRefreshRate();
                boolean resolutionReduced = candidate.getPhysicalWidth() < bestMode.getPhysicalWidth() ||
                        candidate.getPhysicalHeight() < bestMode.getPhysicalHeight();
                boolean resolutionFitsStream = candidate.getPhysicalWidth() >= prefConfig.width &&
                        candidate.getPhysicalHeight() >= prefConfig.height;

                LimeLog.info("Examining display mode: "+candidate.getPhysicalWidth()+"x"+
                        candidate.getPhysicalHeight()+"x"+candidate.getRefreshRate());

                if (candidate.getPhysicalWidth() > 4096 && prefConfig.width <= 4096) {
                    continue;
                }

                if (prefConfig.width < 3840 && prefConfig.fps <= 60 && !isNativeResolutionStream) {
                    if (display.getMode().getPhysicalWidth() != candidate.getPhysicalWidth() ||
                            display.getMode().getPhysicalHeight() != candidate.getPhysicalHeight()) {
                        continue;
                    }
                }

                if (resolutionReduced && !(prefConfig.fps > 60 && resolutionFitsStream)) {
                    continue;
                }

                if (mayReduceRefreshRate() && refreshRateIsEqual && !isRefreshRateEqualMatch(candidate.getRefreshRate())) {
                    continue;
                }
                else if (refreshRateIsGood) {
                    if (!isRefreshRateGoodMatch(candidate.getRefreshRate())) {
                        continue;
                    }

                    if (mayReduceRefreshRate()) {
                        if (candidate.getRefreshRate() > bestMode.getRefreshRate()) {
                            continue;
                        }
                    }
                    else {
                        if (refreshRateReduced) {
                            continue;
                        }
                    }
                }
                else if (!isRefreshRateGoodMatch(candidate.getRefreshRate())) {
                    if (refreshRateReduced) {
                        continue;
                    }
                } else {
                }

                bestMode = candidate;
                refreshRateIsGood = isRefreshRateGoodMatch(candidate.getRefreshRate());
                refreshRateIsEqual = isRefreshRateEqualMatch(candidate.getRefreshRate());
            }

            LimeLog.info("Best display mode: "+bestMode.getPhysicalWidth()+"x"+
                    bestMode.getPhysicalHeight()+"x"+bestMode.getRefreshRate());

            if (display.getMode().getModeId() != bestMode.getModeId()) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        display.getMode().getPhysicalWidth() != bestMode.getPhysicalWidth() ||
                        display.getMode().getPhysicalHeight() != bestMode.getPhysicalHeight()) {
                    windowLayoutParams.preferredDisplayModeId = bestMode.getModeId();
                    getWindow().setAttributes(windowLayoutParams);
                }
                else {
                    LimeLog.info("Using setFrameRate() instead of preferredDisplayModeId due to matching resolution");
                }
            }
            else {
                LimeLog.info("Current display mode is already the best display mode");
            }

            displayRefreshRate = bestMode.getRefreshRate();
        }
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            float bestRefreshRate = display.getRefreshRate();
            for (float candidate : display.getSupportedRefreshRates()) {
                LimeLog.info("Examining refresh rate: "+candidate);

                if (candidate > bestRefreshRate) {
                    if (prefConfig.fps <= 60) {
                        if (candidate >= 63) {
                            continue;
                        }
                    }

                    bestRefreshRate = candidate;
                }
            }

            LimeLog.info("Selected refresh rate: "+bestRefreshRate);
            windowLayoutParams.preferredRefreshRate = bestRefreshRate;
            displayRefreshRate = bestRefreshRate;

            getWindow().setAttributes(windowLayoutParams);
        }
        else {
            displayRefreshRate = display.getRefreshRate();
        }

        boolean aspectRatioMatch = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
                Build.VERSION.SDK_INT <= Build.VERSION_CODES.LOLLIPOP_MR1) {
            Point screenSize = new Point(0, 0);
            display.getSize(screenSize);

            double screenAspectRatio = ((double)screenSize.y) / screenSize.x;
            double streamAspectRatio = ((double)prefConfig.height) / prefConfig.width;
            if (Math.abs(screenAspectRatio - streamAspectRatio) < 0.001) {
                LimeLog.info("Stream has compatible aspect ratio with output display");
                aspectRatioMatch = true;
            }
        }

        if (prefConfig.stretchVideo || aspectRatioMatch) {
            streamView.setDesiredAspectRatio(0);
        }
        else {
            streamView.setDesiredAspectRatio((double)prefConfig.width / (double)prefConfig.height);
        }

        desiredRefreshRate = displayRefreshRate;

        if (getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEVISION) ||
                getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
            return displayRefreshRate;
        }
        else {
            return Math.min(getWindowManager().getDefaultDisplay().getRefreshRate(), displayRefreshRate);
        }
    }

    @SuppressLint("InlinedApi")
    private final Runnable hideSystemUi = new Runnable() {
            @Override
            public void run() {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode()) {
                    Game.this.getWindow().getDecorView().setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                }
                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    Game.this.getWindow().getDecorView().setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                            View.SYSTEM_UI_FLAG_FULLSCREEN |
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
                }
                else {
                    Game.this.getWindow().getDecorView().setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_FULLSCREEN |
                            View.SYSTEM_UI_FLAG_LOW_PROFILE);
                }
            }
    };

    private void hideSystemUi(int delay) {
        Handler h = getWindow().getDecorView().getHandler();
        if (h != null) {
            h.removeCallbacks(hideSystemUi);
            h.postDelayed(hideSystemUi, delay);
        }
    }

    @Override
    @TargetApi(Build.VERSION_CODES.N)
    public void onMultiWindowModeChanged(boolean isInMultiWindowMode) {
        super.onMultiWindowModeChanged(isInMultiWindowMode);

        if (isInMultiWindowMode) {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (decoderRenderer != null) {
                decoderRenderer.notifyVideoBackground();
            }
        }
        else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (decoderRenderer != null) {
                decoderRenderer.notifyVideoForeground();
            }
        }

        hideSystemUi(50);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("reconnectAttempts", reconnectAttempts);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelReconnectTimer();
        if (reconnectDialog != null && reconnectDialog.isShowing()) {
            reconnectDialog.dismiss();
        }

        unregisterScreenOffReceiver();

        if (controllerManager != null) {
            controllerManager.stopOperationRecorder();
            controllerManager.release();
        }

        if (controllerHandler != null) {
            controllerHandler.destroy();
        }
        if (keyboardTranslator != null) {
            InputManager inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
            inputManager.unregisterInputDeviceListener(keyboardTranslator);
        }

        if (lowLatencyWifiLock != null) {
            lowLatencyWifiLock.release();
        }
        if (highPerfWifiLock != null) {
            highPerfWifiLock.release();
        }
        if (partialWakeLock != null && partialWakeLock.isHeld()) {
            partialWakeLock.release();
        }

        if (connectedToUsbDriverService) {
            unbindService(usbDriverServiceConnection);
        }

        if (!editingShortcuts && conn != null && connected) {
            stopConnection();
        }

        if (inputCaptureProvider != null) {
            inputCaptureProvider.destroy();
        }
    }

    @Override
    protected void onPause() {
        activityResumed = false;

        if (!editingShortcuts && isFinishing()) {
            if (controllerHandler != null) {
                controllerHandler.stop();
            }

            setInputGrabState(false);
        }

        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();

        SpinnerDialog.closeDialogs(this);
        Dialog.closeDialogs();

        if (editingShortcuts) {
            return;
        }

        if (recreatingForScreenOffPause) {
            return;
        }

        if (conn != null) {
            if (!recreatingForSurface && shouldStayConnectedWhileScreenOff()) {
                return;
            }
            int videoFormat = decoderRenderer.getActiveVideoFormat();

            displayedFailureDialog = true;
            stopConnection();

            if (prefConfig.enableLatencyToast) {
                int averageEndToEndLat = decoderRenderer.getAverageEndToEndLatency();
                int averageDecoderLat = decoderRenderer.getAverageDecoderLatency();
                String message = null;
                if (averageEndToEndLat > 0) {
                    message = getResources().getString(R.string.conn_client_latency)+" "+averageEndToEndLat+" ms";
                    if (averageDecoderLat > 0) {
                        message += " ("+getResources().getString(R.string.conn_client_latency_hw)+" "+averageDecoderLat+" ms)";
                    }
                }
                else if (averageDecoderLat > 0) {
                    message = getResources().getString(R.string.conn_hardware_latency)+" "+averageDecoderLat+" ms";
                }

                if (message != null) {
                    message += " [";

                    if ((videoFormat & MoonBridge.VIDEO_FORMAT_MASK_H264) != 0) {
                        message += "H.264";
                    }
                    else if ((videoFormat & MoonBridge.VIDEO_FORMAT_MASK_H265) != 0) {
                        message += "HEVC";
                    }
                    else if ((videoFormat & MoonBridge.VIDEO_FORMAT_MASK_AV1) != 0) {
                        message += "AV1";
                    }
                    else {
                        message += "UNKNOWN";
                    }

                    if ((videoFormat & MoonBridge.VIDEO_FORMAT_MASK_10BIT) != 0) {
                        message += " HDR";
                    }

                    message += "]";
                }

                if (message != null) {
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                }
            }

            if (!reportedCrash && tombstonePrefs.getInt("CrashCount", 0) != 0) {
                tombstonePrefs.edit()
                        .putInt("CrashCount", 0)
                        .putInt("LastNotifiedCrashCount", 0)
                        .apply();
            }
        }

        if (!isChangingConfigurations() && !recreatingForSurface) {
            finish();
        }
    }

    private void setInputGrabState(boolean grab) {
        if (grab) {
            inputCaptureProvider.enableCapture();

            if (cursorVisible) {
                inputCaptureProvider.showCursor();
            }
        }
        else {
            inputCaptureProvider.disableCapture();
        }

        setMetaKeyCaptureState(grab);

        grabbedInput = grab;
    }

    private final Runnable toggleGrab = new Runnable() {
        @Override
        public void run() {
            setInputGrabState(!grabbedInput);
        }
    };

    private boolean handleSpecialKeys(int androidKeyCode, boolean down) {
        int modifierMask = 0;
        int nonModifierKeyCode = KeyEvent.KEYCODE_UNKNOWN;

        if (androidKeyCode == KeyEvent.KEYCODE_CTRL_LEFT ||
            androidKeyCode == KeyEvent.KEYCODE_CTRL_RIGHT) {
            modifierMask = KeyboardPacket.MODIFIER_CTRL;
        }
        else if (androidKeyCode == KeyEvent.KEYCODE_SHIFT_LEFT ||
                 androidKeyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            modifierMask = KeyboardPacket.MODIFIER_SHIFT;
        }
        else if (androidKeyCode == KeyEvent.KEYCODE_ALT_LEFT ||
                 androidKeyCode == KeyEvent.KEYCODE_ALT_RIGHT) {
            modifierMask = KeyboardPacket.MODIFIER_ALT;
        }
        else if (androidKeyCode == KeyEvent.KEYCODE_META_LEFT ||
                androidKeyCode == KeyEvent.KEYCODE_META_RIGHT) {
            modifierMask = KeyboardPacket.MODIFIER_META;
        }
        else {
            nonModifierKeyCode = androidKeyCode;
        }

        if (down) {
            this.modifierFlags |= modifierMask;
        }
        else {
            this.modifierFlags &= ~modifierMask;
        }

        if (waitingForAllModifiersUp || specialKeyCode != KeyEvent.KEYCODE_UNKNOWN) {
            if (specialKeyCode == androidKeyCode) {
                return true;
            }
            else if (modifierFlags != 0) {
                return down;
            }
            else {
                switch (specialKeyCode) {
                    case KeyEvent.KEYCODE_Z:
                        Handler h = getWindow().getDecorView().getHandler();
                        if (h != null) {
                            h.postDelayed(toggleGrab, 250);
                        }
                        break;

                    case KeyEvent.KEYCODE_Q:
                        finish();
                        break;

                    case KeyEvent.KEYCODE_C:
                        if (!grabbedInput) {
                            inputCaptureProvider.enableCapture();
                            grabbedInput = true;
                        }
                        cursorVisible = !cursorVisible;
                        if (cursorVisible) {
                            inputCaptureProvider.showCursor();
                        } else {
                            inputCaptureProvider.hideCursor();
                        }
                        break;

                    default:
                        break;
                }

                specialKeyCode = KeyEvent.KEYCODE_UNKNOWN;
                waitingForAllModifiersUp = false;
            }
        }
        else if ((modifierFlags & (KeyboardPacket.MODIFIER_CTRL | KeyboardPacket.MODIFIER_ALT | KeyboardPacket.MODIFIER_SHIFT)) ==
                (KeyboardPacket.MODIFIER_CTRL | KeyboardPacket.MODIFIER_ALT | KeyboardPacket.MODIFIER_SHIFT) &&
                (down && nonModifierKeyCode != KeyEvent.KEYCODE_UNKNOWN)) {
            switch (androidKeyCode) {
                case KeyEvent.KEYCODE_Z:
                case KeyEvent.KEYCODE_Q:
                case KeyEvent.KEYCODE_C:
                    specialKeyCode = androidKeyCode;
                    waitingForAllModifiersUp = true;
                    return true;

                default:
                    return false;
            }
        }

        return false;
    }

    private byte getModifierState(KeyEvent event) {
                        byte modifier = getModifierState();
        if (event.isShiftPressed()) {
            modifier |= KeyboardPacket.MODIFIER_SHIFT;
        }
        if (event.isCtrlPressed()) {
            modifier |= KeyboardPacket.MODIFIER_CTRL;
        }
        if (event.isAltPressed()) {
            modifier |= KeyboardPacket.MODIFIER_ALT;
        }
        if (event.isMetaPressed()) {
            modifier |= KeyboardPacket.MODIFIER_META;
        }
        return applyKeySpecificModifiers(event.getKeyCode(), modifier);
    }

    private byte getModifierState(int keyCode) {
        return applyKeySpecificModifiers(keyCode, getModifierState());
    }

    private byte applyKeySpecificModifiers(int keyCode, byte modifier) {
        if (keyCode == KeyEvent.KEYCODE_PLUS) {
                        modifier |= KeyboardPacket.MODIFIER_SHIFT;
        }
        return modifier;
    }

    private byte getModifierState() {
        return (byte) modifierFlags;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (isVolumeKey(keyCode)) {
            if (connected && prefConfig != null && prefConfig.volumeSync) {
                sendVolumeKeyToHost(keyCode);
            }
            return super.onKeyDown(keyCode, event);
        }

        return handleKeyDown(event) || super.onKeyDown(keyCode, event);
    }

    private static boolean isVolumeKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
                keyCode == KeyEvent.KEYCODE_VOLUME_MUTE;
    }

    public void sendVolumeKeyToHost(int keyCode) {
        if (conn == null) {
            return;
        }

        short vk;
        switch (keyCode) {
            case KeyEvent.KEYCODE_VOLUME_UP:
                vk = KeyboardTranslator.VK_VOLUME_UP;
                break;
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                vk = KeyboardTranslator.VK_VOLUME_DOWN;
                break;
            case KeyEvent.KEYCODE_VOLUME_MUTE:
                vk = KeyboardTranslator.VK_VOLUME_MUTE;
                break;
            default:
                return;
        }

        short keyMap = (short) (0x8000 | vk);
        conn.sendKeyboardInput(keyMap, KeyboardPacket.KEY_DOWN, (byte) 0, MoonBridge.SS_KBE_FLAG_NON_NORMALIZED);
        conn.sendKeyboardInput(keyMap, KeyboardPacket.KEY_UP, (byte) 0, MoonBridge.SS_KBE_FLAG_NON_NORMALIZED);
    }

    @Override
    public boolean handleKeyDown(KeyEvent event) {
        if (editingShortcuts) {
            return false;
        }

        if ((event.getFlags() & KeyEvent.FLAG_VIRTUAL_HARD_KEY) != 0) {
            return false;
        }

        int eventSource = event.getSource();
        if ((eventSource == InputDevice.SOURCE_MOUSE ||
                eventSource == InputDevice.SOURCE_MOUSE_RELATIVE) &&
                event.getKeyCode() == KeyEvent.KEYCODE_BACK) {

            if (!prefConfig.mouseNavButtons) {
                conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_RIGHT);
            }

            return true;
        }

        boolean handled = false;

        if (ControllerHandler.isGameControllerDevice(event.getDevice())) {
            handled = controllerHandler.handleButtonDown(event);
        }

        if (!handled) {
            if (handleSpecialKeys(event.getKeyCode(), true)) {
                return true;
            }

            if (!grabbedInput) {
                return false;
            }

            short translated = keyboardTranslator.translate(event.getKeyCode(), event.getDeviceId());
            if (translated == 0) {
                int unicodeChar = event.getUnicodeChar();
                if ((unicodeChar & KeyCharacterMap.COMBINING_ACCENT) == 0 && (unicodeChar & KeyCharacterMap.COMBINING_ACCENT_MASK) != 0) {
                    conn.sendUtf8Text(""+(char)unicodeChar);
                    return true;
                }

                return false;
            }

            if (event.getRepeatCount() > 0) {
                return true;
            }

            conn.sendKeyboardInput(translated, KeyboardPacket.KEY_DOWN, getModifierState(event),
                    keyboardTranslator.hasNormalizedMapping(event.getKeyCode(), event.getDeviceId()) ? 0 : MoonBridge.SS_KBE_FLAG_NON_NORMALIZED);
        }

        return true;
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        return handleKeyUp(event) || super.onKeyUp(keyCode, event);
    }

    @Override
    public boolean handleKeyUp(KeyEvent event) {
        if (editingShortcuts) {
            return false;
        }

        if ((event.getFlags() & KeyEvent.FLAG_VIRTUAL_HARD_KEY) != 0) {
            return false;
        }

        int eventSource = event.getSource();
        if ((eventSource == InputDevice.SOURCE_MOUSE ||
                eventSource == InputDevice.SOURCE_MOUSE_RELATIVE) &&
                event.getKeyCode() == KeyEvent.KEYCODE_BACK) {

            if (!prefConfig.mouseNavButtons) {
                conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_RIGHT);
            }

            return true;
        }

        boolean handled = false;
        if (ControllerHandler.isGameControllerDevice(event.getDevice())) {
            handled = controllerHandler.handleButtonUp(event);
        }

        if (!handled) {
            if (handleSpecialKeys(event.getKeyCode(), false)) {
                return true;
            }

            if (!grabbedInput) {
                return false;
            }

            short translated = keyboardTranslator.translate(event.getKeyCode(), event.getDeviceId());
            if (translated == 0) {
                int unicodeChar = event.getUnicodeChar();
                return (unicodeChar & KeyCharacterMap.COMBINING_ACCENT) == 0 && (unicodeChar & KeyCharacterMap.COMBINING_ACCENT_MASK) != 0;
            }

            conn.sendKeyboardInput(translated, KeyboardPacket.KEY_UP, getModifierState(event),
                    keyboardTranslator.hasNormalizedMapping(event.getKeyCode(), event.getDeviceId()) ? 0 : MoonBridge.SS_KBE_FLAG_NON_NORMALIZED);
        }

        return true;
    }

    @Override
    public boolean onKeyMultiple(int keyCode, int repeatCount, KeyEvent event) {
        return handleKeyMultiple(event) || super.onKeyMultiple(keyCode, repeatCount, event);
    }

    private boolean handleKeyMultiple(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_UNKNOWN || event.getCharacters() == null) {
            return false;
        }

        conn.sendUtf8Text(event.getCharacters());
        return true;
    }

    private TouchContext getTouchContext(int actionIndex)
    {
        if (actionIndex < touchContextMap.length) {
            return touchContextMap[actionIndex];
        }
        else {
            return null;
        }
    }

    public TouchContext[] getTouchContextMap() {
        return touchContextMap;
    }

    public TouchContext[] getRelativeTouchContextMap(){
        return  relativeTouchContextMap;
    }

    public void setTouchMode(boolean enableRelativeTouch){
                                for (int i = 0; i < touchContextMap.length; i++) {
            if (enableRelativeTouch) {
                prefConfig.touchscreenTrackpad = true;
                touchContextMap = relativeTouchContextMap;
            }
            else {
                prefConfig.touchscreenTrackpad = false;
                touchContextMap = absoluteTouchContextMap;
            }
        }
        updateLocalCursorVisibility();
    }

    @Override
    public void toggleKeyboard() {
        LimeLog.info("Toggling keyboard overlay");
        InputMethodManager inputManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        inputManager.toggleSoftInput(0, 0);
    }

    private boolean localCursorConfigEnabled = false;

    public void setLocalCursorEnabled(boolean enabled) {
        localCursorConfigEnabled = enabled;
        updateLocalCursorVisibility();
    }

    private void updateLocalCursorVisibility() {
        if (localCursorView == null) {
            return;
        }
        boolean usableMode = prefConfig.touchscreenTrackpad;
        localCursorView.setCursorEnabled(localCursorConfigEnabled && usableMode);
    }

    public void setMultiTouchEnabled(boolean enabled) {
        if (this.multiTouchEnabled == enabled) {
            return;
        }
        this.multiTouchEnabled = enabled;

                        if (conn != null && hostSupportsTouch) {
            conn.sendTouchEvent(MoonBridge.LI_TOUCH_EVENT_CANCEL_ALL, 0,
                    0, 0, 0, 0, 0, MoonBridge.LI_ROT_UNKNOWN);
        }
        for (TouchContext touchContext : touchContextMap) {
            touchContext.cancelTouch();
            touchContext.setPointerCount(0);
        }
    }

    public boolean isMultiTouchEnabled() {
        return multiTouchEnabled;
    }

    public void sendClipboardText() {
        if (conn == null) {
            return;
        }

        ClipboardManager clipboardManager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboardManager == null || !clipboardManager.hasPrimaryClip()) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        ClipData clipData = clipboardManager.getPrimaryClip();
        if (clipData == null || clipData.getItemCount() == 0) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        CharSequence clipText = clipData.getItemAt(0).getText();
        if (clipText == null) {
            clipText = clipData.getItemAt(0).coerceToText(this);
        }
        if (clipText == null) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        String text = clipText.toString().replace("\u0000", "");
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        conn.sendUtf8Text(text);
    }

    private byte getLiTouchTypeFromEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                return MoonBridge.LI_TOUCH_EVENT_DOWN;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if ((event.getFlags() & MotionEvent.FLAG_CANCELED) != 0) {
                    return MoonBridge.LI_TOUCH_EVENT_CANCEL;
                }
                else {
                    return MoonBridge.LI_TOUCH_EVENT_UP;
                }

            case MotionEvent.ACTION_MOVE:
                return MoonBridge.LI_TOUCH_EVENT_MOVE;

            case MotionEvent.ACTION_CANCEL:
                return MoonBridge.LI_TOUCH_EVENT_CANCEL_ALL;

            case MotionEvent.ACTION_HOVER_ENTER:
            case MotionEvent.ACTION_HOVER_MOVE:
                return MoonBridge.LI_TOUCH_EVENT_HOVER;

            case MotionEvent.ACTION_HOVER_EXIT:
                return MoonBridge.LI_TOUCH_EVENT_HOVER_LEAVE;

            case MotionEvent.ACTION_BUTTON_PRESS:
            case MotionEvent.ACTION_BUTTON_RELEASE:
                return MoonBridge.LI_TOUCH_EVENT_BUTTON_ONLY;

            default:
               return -1;
        }
    }

    private float[] getStreamViewRelativeNormalizedXY(View view, MotionEvent event, int pointerIndex) {
        float normalizedX = event.getX(pointerIndex);
        float normalizedY = event.getY(pointerIndex);

        if (view != streamView) {
            normalizedX -= streamView.getX();
            normalizedY -= streamView.getY();
        }

        normalizedX = Math.max(normalizedX, 0.0f);
        normalizedY = Math.max(normalizedY, 0.0f);

        normalizedX = Math.min(normalizedX, streamView.getWidth());
        normalizedY = Math.min(normalizedY, streamView.getHeight());

        normalizedX /= streamView.getWidth();
        normalizedY /= streamView.getHeight();

        return new float[] { normalizedX, normalizedY };
    }

    private static float normalizeValueInRange(float value, InputDevice.MotionRange range) {
        return (value - range.getMin()) / range.getRange();
    }

    private static float getPressureOrDistance(MotionEvent event, int pointerIndex) {
        InputDevice dev = event.getDevice();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_HOVER_ENTER:
            case MotionEvent.ACTION_HOVER_MOVE:
            case MotionEvent.ACTION_HOVER_EXIT:
                if (dev != null) {
                    InputDevice.MotionRange distanceRange = dev.getMotionRange(MotionEvent.AXIS_DISTANCE, event.getSource());
                    if (distanceRange != null) {
                        return normalizeValueInRange(event.getAxisValue(MotionEvent.AXIS_DISTANCE, pointerIndex), distanceRange);
                    }
                }
                return 0.0f;

            default:
                return event.getPressure(pointerIndex);
        }
    }

    private static short getRotationDegrees(MotionEvent event, int pointerIndex) {
        InputDevice dev = event.getDevice();
        if (dev != null) {
            if (dev.getMotionRange(MotionEvent.AXIS_ORIENTATION, event.getSource()) != null) {
                short rotationDegrees = (short) Math.toDegrees(event.getOrientation(pointerIndex));
                if (rotationDegrees < 0) {
                    rotationDegrees += 360;
                }
                return rotationDegrees;
            }
        }
        return MoonBridge.LI_ROT_UNKNOWN;
    }

    private static float[] polarToCartesian(float r, float theta) {
        return new float[] { (float)(r * Math.cos(theta)), (float)(r * Math.sin(theta)) };
    }

    private static float cartesianToR(float[] point) {
        return (float)Math.sqrt(Math.pow(point[0], 2) + Math.pow(point[1], 2));
    }

    private float[] getStreamViewNormalizedContactArea(MotionEvent event, int pointerIndex) {
        float orientation;

        if (event.getDevice() == null || event.getDevice().getMotionRange(MotionEvent.AXIS_ORIENTATION, event.getSource()) == null) {
            orientation = (float)(Math.PI / 4);
        }
        else {
            orientation = event.getOrientation(pointerIndex);
        }

        float contactAreaMajor, contactAreaMinor;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_HOVER_ENTER:
            case MotionEvent.ACTION_HOVER_MOVE:
            case MotionEvent.ACTION_HOVER_EXIT:
                contactAreaMajor = event.getToolMajor(pointerIndex);
                contactAreaMinor = event.getToolMinor(pointerIndex);
                break;

            default:
                contactAreaMajor = event.getTouchMajor(pointerIndex);
                contactAreaMinor = event.getTouchMinor(pointerIndex);
                break;
        }

        float[] contactAreaMajorCartesian = polarToCartesian(contactAreaMajor, orientation);

        float[] contactAreaMinorCartesian = polarToCartesian(contactAreaMinor, (float)(orientation + (Math.PI / 2)));

        contactAreaMajorCartesian[0] = Math.min(Math.abs(contactAreaMajorCartesian[0]), streamView.getWidth()) / streamView.getWidth();
        contactAreaMinorCartesian[0] = Math.min(Math.abs(contactAreaMinorCartesian[0]), streamView.getWidth()) / streamView.getWidth();
        contactAreaMajorCartesian[1] = Math.min(Math.abs(contactAreaMajorCartesian[1]), streamView.getHeight()) / streamView.getHeight();
        contactAreaMinorCartesian[1] = Math.min(Math.abs(contactAreaMinorCartesian[1]), streamView.getHeight()) / streamView.getHeight();

        return new float[] { cartesianToR(contactAreaMajorCartesian), cartesianToR(contactAreaMinorCartesian) };
    }

    private boolean sendPenEventForPointer(View view, MotionEvent event, byte eventType, byte toolType, int pointerIndex) {
        byte penButtons = 0;
        if ((event.getButtonState() & MotionEvent.BUTTON_STYLUS_PRIMARY) != 0) {
            penButtons |= MoonBridge.LI_PEN_BUTTON_PRIMARY;
        }
        if ((event.getButtonState() & MotionEvent.BUTTON_STYLUS_SECONDARY) != 0) {
            penButtons |= MoonBridge.LI_PEN_BUTTON_SECONDARY;
        }

        byte tiltDegrees = MoonBridge.LI_TILT_UNKNOWN;
        InputDevice dev = event.getDevice();
        if (dev != null) {
            if (dev.getMotionRange(MotionEvent.AXIS_TILT, event.getSource()) != null) {
                tiltDegrees = (byte)Math.toDegrees(event.getAxisValue(MotionEvent.AXIS_TILT, pointerIndex));
            }
        }

        float[] normalizedCoords = getStreamViewRelativeNormalizedXY(view, event, pointerIndex);
        float[] normalizedContactArea = getStreamViewNormalizedContactArea(event, pointerIndex);
        return conn.sendPenEvent(eventType, toolType, penButtons,
                normalizedCoords[0], normalizedCoords[1],
                getPressureOrDistance(event, pointerIndex),
                normalizedContactArea[0], normalizedContactArea[1],
                getRotationDegrees(event, pointerIndex), tiltDegrees) != MoonBridge.LI_ERR_UNSUPPORTED;
    }

    private static byte convertToolTypeToStylusToolType(MotionEvent event, int pointerIndex) {
        switch (event.getToolType(pointerIndex)) {
            case MotionEvent.TOOL_TYPE_ERASER:
                return MoonBridge.LI_TOOL_TYPE_ERASER;
            case MotionEvent.TOOL_TYPE_STYLUS:
                return MoonBridge.LI_TOOL_TYPE_PEN;
            default:
                return MoonBridge.LI_TOOL_TYPE_UNKNOWN;
        }
    }

    private boolean trySendPenEvent(View view, MotionEvent event) {
        byte eventType = getLiTouchTypeFromEvent(event);
        if (eventType < 0) {
            return false;
        }

        if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            boolean handledStylusEvent = false;
            for (int i = 0; i < event.getPointerCount(); i++) {
                byte toolType = convertToolTypeToStylusToolType(event, i);
                if (toolType == MoonBridge.LI_TOOL_TYPE_UNKNOWN) {
                    continue;
                }
                else {
                    handledStylusEvent = true;
                }

                if (!sendPenEventForPointer(view, event, eventType, toolType, i)) {
                    return false;
                }
            }
            return handledStylusEvent;
        }
        else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            return conn.sendPenEvent(MoonBridge.LI_TOUCH_EVENT_CANCEL_ALL, MoonBridge.LI_TOOL_TYPE_UNKNOWN, (byte)0,
                    0, 0, 0, 0, 0,
                    MoonBridge.LI_ROT_UNKNOWN, MoonBridge.LI_TILT_UNKNOWN) != MoonBridge.LI_ERR_UNSUPPORTED;
        }
        else {
            byte toolType = convertToolTypeToStylusToolType(event, event.getActionIndex());
            if (toolType == MoonBridge.LI_TOOL_TYPE_UNKNOWN) {
                return false;
            }
            return sendPenEventForPointer(view, event, eventType, toolType, event.getActionIndex());
        }
    }

    private boolean sendTouchEventForPointer(View view, MotionEvent event, byte eventType, int pointerIndex) {
        float[] normalizedCoords = getStreamViewRelativeNormalizedXY(view, event, pointerIndex);
        float[] normalizedContactArea = getStreamViewNormalizedContactArea(event, pointerIndex);
        return conn.sendTouchEvent(eventType, event.getPointerId(pointerIndex),
                normalizedCoords[0], normalizedCoords[1],
                getPressureOrDistance(event, pointerIndex),
                normalizedContactArea[0], normalizedContactArea[1],
                getRotationDegrees(event, pointerIndex)) != MoonBridge.LI_ERR_UNSUPPORTED;
    }

    private boolean trySendTouchEvent(View view, MotionEvent event) {
        byte eventType = getLiTouchTypeFromEvent(event);
        if (eventType < 0) {
            return false;
        }

        if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < event.getPointerCount(); i++) {
                if (!sendTouchEventForPointer(view, event, eventType, i)) {
                    return false;
                }
            }
            return true;
        }
        else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            return conn.sendTouchEvent(MoonBridge.LI_TOUCH_EVENT_CANCEL_ALL, 0,
                    0, 0, 0, 0, 0,
                    MoonBridge.LI_ROT_UNKNOWN) != MoonBridge.LI_ERR_UNSUPPORTED;
        }
        else {
            return sendTouchEventForPointer(view, event, eventType, event.getActionIndex());
        }
    }

    private boolean handleMotionEvent(View view, MotionEvent event) {
        if (editingShortcuts) {
            return true;
        }

        if (!grabbedInput) {
            return false;
        }

        int eventSource = event.getSource();
        int deviceSources = event.getDevice() != null ? event.getDevice().getSources() : 0;
        if ((eventSource & InputDevice.SOURCE_CLASS_JOYSTICK) != 0) {
            if (controllerHandler.handleMotionEvent(event)) {
                return true;
            }
        }
        else if ((deviceSources & InputDevice.SOURCE_CLASS_JOYSTICK) != 0 && controllerHandler.tryHandleTouchpadEvent(event)) {
            return true;
        }
        else if ((eventSource & InputDevice.SOURCE_CLASS_POINTER) != 0 ||
                 (eventSource & InputDevice.SOURCE_CLASS_POSITION) != 0 ||
                 eventSource == InputDevice.SOURCE_MOUSE_RELATIVE)
        {
                                                                                    boolean isFingerTouch = event.getPointerCount() >= 1 &&
                    event.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER;

            if (!isFingerTouch && (
                    eventSource == InputDevice.SOURCE_MOUSE ||
                    (eventSource & InputDevice.SOURCE_CLASS_POSITION) != 0 ||
                    eventSource == InputDevice.SOURCE_MOUSE_RELATIVE ||
                    (event.getPointerCount() >= 1 &&
                            (event.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE ||
                                    event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS ||
                                    event.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER)) ||
                    eventSource == 12290))
            {
                int buttonState = event.getButtonState();
                int changedButtons = buttonState ^ lastButtonState;

                if (eventSource == 12290) {
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        buttonState |= MotionEvent.BUTTON_PRIMARY;
                    }
                    else if (event.getAction() == MotionEvent.ACTION_UP) {
                        buttonState &= ~MotionEvent.BUTTON_PRIMARY;
                    }
                    else {
                        buttonState |= (lastButtonState & MotionEvent.BUTTON_PRIMARY);
                    }

                    changedButtons = buttonState ^ lastButtonState;
                }

                if (!inputCaptureProvider.isCapturingActive()) {
                    return true;
                }

                if (inputCaptureProvider.eventHasRelativeMouseAxes(event)) {
                    short deltaX = (short)inputCaptureProvider.getRelativeAxisX(event);
                    short deltaY = (short)inputCaptureProvider.getRelativeAxisY(event);

                    if (deltaX != 0 || deltaY != 0) {
                        if (localCursorView != null) {
                            localCursorView.moveByRelative(deltaX, deltaY);
                        }
                        if (prefConfig.absoluteMouseMode) {
                            conn.sendMouseMoveAsMousePosition(deltaX, deltaY, (short)streamView.getWidth(), (short)streamView.getHeight());
                        }
                        else {
                            conn.sendMouseMove(deltaX, deltaY);
                        }
                    }
                }
                else if ((eventSource & InputDevice.SOURCE_CLASS_POSITION) != 0) {
                    InputDevice device = event.getDevice();
                    if (device != null) {
                        InputDevice.MotionRange xRange = device.getMotionRange(MotionEvent.AXIS_X, eventSource);
                        InputDevice.MotionRange yRange = device.getMotionRange(MotionEvent.AXIS_Y, eventSource);

                        if (xRange != null && yRange != null && xRange.getMin() == 0 && yRange.getMin() == 0) {
                            int xMax = (int)xRange.getMax();
                            int yMax = (int)yRange.getMax();

                            if (xMax <= Short.MAX_VALUE && yMax <= Short.MAX_VALUE) {
                                conn.sendMousePosition((short)event.getX(), (short)event.getY(),
                                                       (short)xMax, (short)yMax);
                            }
                        }
                    }
                }
                else if (view != null && trySendPenEvent(view, event)) {
                    return true;
                }
                else if (view != null) {
                    updateMousePosition(view, event);
                }

                if (event.getActionMasked() == MotionEvent.ACTION_SCROLL) {
                    conn.sendMouseHighResScroll((short)(event.getAxisValue(MotionEvent.AXIS_VSCROLL) * 120));
                    conn.sendMouseHighResHScroll((short)(event.getAxisValue(MotionEvent.AXIS_HSCROLL) * 120));
                }

                if ((changedButtons & MotionEvent.BUTTON_PRIMARY) != 0) {
                    if ((buttonState & MotionEvent.BUTTON_PRIMARY) != 0) {
                        conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_LEFT);
                    }
                    else {
                        conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_LEFT);
                    }
                }

                if ((changedButtons & (MotionEvent.BUTTON_SECONDARY | MotionEvent.BUTTON_STYLUS_PRIMARY)) != 0) {
                    if ((buttonState & (MotionEvent.BUTTON_SECONDARY | MotionEvent.BUTTON_STYLUS_PRIMARY)) != 0) {
                        conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_RIGHT);
                    }
                    else {
                        conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_RIGHT);
                    }
                }

                if ((changedButtons & (MotionEvent.BUTTON_TERTIARY | MotionEvent.BUTTON_STYLUS_SECONDARY)) != 0) {
                    if ((buttonState & (MotionEvent.BUTTON_TERTIARY | MotionEvent.BUTTON_STYLUS_SECONDARY)) != 0) {
                        conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_MIDDLE);
                    }
                    else {
                        conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_MIDDLE);
                    }
                }

                if (prefConfig.mouseNavButtons) {
                    if ((changedButtons & MotionEvent.BUTTON_BACK) != 0) {
                        if ((buttonState & MotionEvent.BUTTON_BACK) != 0) {
                            conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_X1);
                        }
                        else {
                            conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_X1);
                        }
                    }

                    if ((changedButtons & MotionEvent.BUTTON_FORWARD) != 0) {
                        if ((buttonState & MotionEvent.BUTTON_FORWARD) != 0) {
                            conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_X2);
                        }
                        else {
                            conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_X2);
                        }
                    }
                }

                if (event.getPointerCount() == 1 && event.getActionIndex() == 0) {
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        if (event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) {
                            lastAbsTouchDownTime = event.getEventTime();
                            lastAbsTouchDownX = event.getX(0);
                            lastAbsTouchDownY = event.getY(0);

                            conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_LEFT);
                        } else if (event.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER) {
                            lastAbsTouchDownTime = event.getEventTime();
                            lastAbsTouchDownX = event.getX(0);
                            lastAbsTouchDownY = event.getY(0);

                            conn.sendMouseButtonDown(MouseButtonPacket.BUTTON_RIGHT);
                        }
                    }
                    else if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                        if (event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) {
                            lastAbsTouchUpTime = event.getEventTime();
                            lastAbsTouchUpX = event.getX(0);
                            lastAbsTouchUpY = event.getY(0);

                            conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_LEFT);
                        } else if (event.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER) {
                            lastAbsTouchUpTime = event.getEventTime();
                            lastAbsTouchUpX = event.getX(0);
                            lastAbsTouchUpY = event.getY(0);

                            conn.sendMouseButtonUp(MouseButtonPacket.BUTTON_RIGHT);
                        }
                    }
                }

                lastButtonState = buttonState;
            }
            else
            {
                                                                                                                                int pointerCount = event.getPointerCount();
                int masked = event.getActionMasked();

                                if (masked == MotionEvent.ACTION_DOWN) {
                    multiTouchGestureActive = false;
                    nativeTouchRebuilt = false;
                }

                boolean gestureIsMulti = multiTouchGestureActive || pointerCount >= 2;
                if (hostSupportsTouch && multiTouchEnabled && gestureIsMulti) {
                                                                                boolean backToSingle = masked == MotionEvent.ACTION_POINTER_UP
                            && pointerCount <= 2;
                    if (backToSingle) {
                        conn.sendTouchEvent(MoonBridge.LI_TOUCH_EVENT_CANCEL_ALL, 0,
                                0, 0, 0, 0, 0, MoonBridge.LI_ROT_UNKNOWN);
                        multiTouchGestureActive = false;
                        nativeTouchRebuilt = false;
                        return true;
                    }

                    if (trySendTouchEvent(view, event)) {
                                                                        if (masked == MotionEvent.ACTION_POINTER_DOWN &&
                                pointerCount == 2 && !nativeTouchRebuilt) {
                            sendTouchEventForPointer(view, event,
                                    MoonBridge.LI_TOUCH_EVENT_DOWN, 0);
                            nativeTouchRebuilt = true;
                        }
                        multiTouchGestureActive = true;
                        if (masked == MotionEvent.ACTION_UP ||
                                masked == MotionEvent.ACTION_CANCEL) {
                            multiTouchGestureActive = false;
                            nativeTouchRebuilt = false;
                        }
                        return true;
                    }
                }

                if (prefConfig != null && prefConfig.twoFingerZoom && handleZoomGesture(event)) {
                    return true;
                }

                float xOffset, yOffset;
                if (view != streamView && !prefConfig.touchscreenTrackpad) {
                    xOffset = -streamView.getX();
                    yOffset = -streamView.getY();
                }
                else {
                    xOffset = 0.f;
                    yOffset = 0.f;
                }

                int actionIndex = event.getActionIndex();

                int eventX = (int)(event.getX(actionIndex) + xOffset);
                int eventY = (int)(event.getY(actionIndex) + yOffset);

                if (!multiTouchEnabled &&
                        event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN &&
                        event.getPointerCount() == 3) {
                    threeFingerDownTime = event.getEventTime();

                    for (TouchContext aTouchContext : touchContextMap) {
                        aTouchContext.cancelTouch();
                    }

                    return true;
                }

                TouchContext context = getTouchContext(actionIndex);
                if (context == null) {
                    return false;
                }

                switch (event.getActionMasked())
                {
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_DOWN:
                    for (TouchContext touchContext : touchContextMap) {
                        touchContext.setPointerCount(event.getPointerCount());
                    }
                    context.touchDownEvent(eventX, eventY, event.getEventTime(), true);
                    break;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                    if (event.getPointerCount() == 1 &&
                            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || (event.getFlags() & MotionEvent.FLAG_CANCELED) == 0)) {
                        if (!multiTouchEnabled &&
                                event.getEventTime() - threeFingerDownTime < THREE_FINGER_TAP_THRESHOLD) {
                            toggleKeyboard();
                            return true;
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && (event.getFlags() & MotionEvent.FLAG_CANCELED) != 0) {
                        context.cancelTouch();
                    }
                    else {
                        context.touchUpEvent(eventX, eventY, event.getEventTime());
                    }

                    for (TouchContext touchContext : touchContextMap) {
                        touchContext.setPointerCount(event.getPointerCount() - 1);
                    }
                    if (actionIndex == 0 && event.getPointerCount() > 1 && !context.isCancelled()) {
                        context.touchDownEvent(
                                (int)(event.getX(1) + xOffset),
                                (int)(event.getY(1) + yOffset),
                                event.getEventTime(), false);
                    }
                    break;
                case MotionEvent.ACTION_MOVE:

                    for (int i = 0; i < event.getHistorySize(); i++) {
                        for (TouchContext aTouchContextMap : touchContextMap) {
                            if (aTouchContextMap.getActionIndex() < event.getPointerCount())
                            {
                                aTouchContextMap.touchMoveEvent(
                                        (int)(event.getHistoricalX(aTouchContextMap.getActionIndex(), i) + xOffset),
                                        (int)(event.getHistoricalY(aTouchContextMap.getActionIndex(), i) + yOffset),
                                        event.getHistoricalEventTime(i));
                            }
                        }
                    }

                    for (TouchContext aTouchContextMap : touchContextMap) {
                        if (aTouchContextMap.getActionIndex() < event.getPointerCount())
                        {
                            aTouchContextMap.touchMoveEvent(
                                    (int)(event.getX(aTouchContextMap.getActionIndex()) + xOffset),
                                    (int)(event.getY(aTouchContextMap.getActionIndex()) + yOffset),
                                    event.getEventTime());
                        }
                    }
                    break;
                case MotionEvent.ACTION_CANCEL:
                    for (TouchContext aTouchContext : touchContextMap) {
                        aTouchContext.cancelTouch();
                        aTouchContext.setPointerCount(0);
                    }
                    break;
                default:
                    return false;
                }
            }

            return true;
        }

        return false;
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        return handleMotionEvent(null, event) || super.onGenericMotionEvent(event);

    }

    private void updateMousePosition(View touchedView, MotionEvent event) {
        float eventX, eventY;

        if (touchedView == streamView) {
            eventX = event.getX(0);
            eventY = event.getY(0);
        }
        else {
            eventX = event.getX(0) - streamView.getX();
            eventY = event.getY(0) - streamView.getY();
        }

        if (event.getPointerCount() == 1 && event.getActionIndex() == 0 &&
                (event.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER ||
                event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS))
        {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_HOVER_ENTER:
                case MotionEvent.ACTION_HOVER_EXIT:
                case MotionEvent.ACTION_HOVER_MOVE:
                    if (event.getEventTime() - lastAbsTouchUpTime <= STYLUS_UP_DEAD_ZONE_DELAY &&
                            Math.sqrt(Math.pow(eventX - lastAbsTouchUpX, 2) + Math.pow(eventY - lastAbsTouchUpY, 2)) <= STYLUS_UP_DEAD_ZONE_RADIUS) {
                        return;
                    }
                    break;

                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_UP:
                    if (event.getEventTime() - lastAbsTouchDownTime <= STYLUS_DOWN_DEAD_ZONE_DELAY &&
                            Math.sqrt(Math.pow(eventX - lastAbsTouchDownX, 2) + Math.pow(eventY - lastAbsTouchDownY, 2)) <= STYLUS_DOWN_DEAD_ZONE_RADIUS) {
                        return;
                    }
                    break;
            }
        }

        eventX = Math.min(Math.max(eventX, 0), streamView.getWidth());
        eventY = Math.min(Math.max(eventY, 0), streamView.getHeight());

        if (localCursorView != null) {
            localCursorView.moveToAbsolute(eventX, eventY);
        }
        conn.sendMousePosition((short)eventX, (short)eventY, (short)streamView.getWidth(), (short)streamView.getHeight());
    }

    @Override
    public boolean onGenericMotion(View view, MotionEvent event) {
        return handleMotionEvent(view, event);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                view.requestUnbufferedDispatch(event);
            }
        }

        if (handleEdgeSwipeForMenu(view, event)) {
            return true;
        }

        return handleMotionEvent(view, event);
    }

    private boolean handleEdgeSwipeForMenu(View view, MotionEvent event) {
        if (editingShortcuts || controllerManager == null || prefConfig == null) {
            return false;
        }
        SuperPagesController pagesController = controllerManager.getSuperPagesController();
        if (pagesController.getPageNow() != pagesController.getPageNull()) {
            return false;
        }

        float edgeWidth = 24 * getResources().getDisplayMetrics().density;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (event.getX() <= edgeWidth || event.getX() >= view.getWidth() - edgeWidth) {
                    edgeSwipeActive = true;
                    edgeSwipeFromLeft = event.getX() <= edgeWidth;
                    edgeSwipeStartX = event.getX();
                    edgeSwipeStartY = event.getY();
                    return true;
                }
                return false;

            case MotionEvent.ACTION_MOVE:
                if (!edgeSwipeActive) {
                    return false;
                }
                float deltaX = event.getX() - edgeSwipeStartX;
                float deltaY = event.getY() - edgeSwipeStartY;
                float threshold = 48 * getResources().getDisplayMetrics().density;
                if (Math.abs(deltaY) > threshold * 2) {
                    edgeSwipeActive = false;
                    return true;
                }
                if ((edgeSwipeFromLeft && deltaX > threshold)
                        || (!edgeSwipeFromLeft && deltaX < -threshold)) {
                    edgeSwipeActive = false;
                    toggleGameMenu(edgeSwipeFromLeft);
                    return true;
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (edgeSwipeActive) {
                    edgeSwipeActive = false;
                    return true;
                }
                return false;
        }
        return false;
    }

    @Override
    public void stageStarting(final String stage) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (spinner != null) {
                    spinner.setMessage(getResources().getString(R.string.conn_starting) + " " + stage);
                }
            }
        });
    }

    @Override
    public void stageComplete(String stage) {
    }

    private void stopConnection() {
        if (connecting || connected) {
            connecting = connected = false;
            audioRenderer = null;
            updatePipAutoEnter();

            if (controllerHandler != null) {
                controllerHandler.stop();
            }

            UiHelper.notifyStreamEnded(this);

            new Thread() {
                public void run() {
                    conn.stop();
                }
            }.start();
        }
    }

    @Override
    public void stageFailed(final String stage, final int portFlags, final int errorCode) {
        final int portTestResult = MoonBridge.testClientConnectivity(ServerHelper.CONNECTION_TEST_SERVER, 443, portFlags);

        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (spinner != null) {
                    spinner.dismiss();
                    spinner = null;
                }

                if (!displayedFailureDialog) {
                    displayedFailureDialog = true;
                    LimeLog.severe(stage + " failed: " + errorCode);

                    if (stage.contains("video") && streamView.isSurfaceValid()) {
                        Toast.makeText(Game.this, getResources().getText(R.string.video_decoder_init_failed), Toast.LENGTH_LONG).show();
                    }

                    String dialogText = getResources().getString(R.string.conn_error_msg) + " " + stage +" (error "+errorCode+")";

                    if (portFlags != 0) {
                        dialogText += "\n\n" + getResources().getString(R.string.check_ports_msg) + "\n" +
                                MoonBridge.stringifyPortFlags(portFlags, "\n");
                    }

                    if (portTestResult != MoonBridge.ML_TEST_RESULT_INCONCLUSIVE && portTestResult != 0)  {
                        dialogText += "\n\n" + getResources().getString(R.string.nettest_text_blocked);
                    }

                    Dialog.displayDialog(Game.this, getResources().getString(R.string.conn_error_title), dialogText, true);
                }
            }
        });
    }

    @Override
    public void connectionTerminated(final int errorCode) {
        final int portFlags = MoonBridge.getPortFlagsFromTerminationErrorCode(errorCode);
        final int portTestResult = MoonBridge.testClientConnectivity(ServerHelper.CONNECTION_TEST_SERVER,443, portFlags);

        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

                controllerHandler.stop();

                setInputGrabState(false);

                if (!displayedFailureDialog) {
                    displayedFailureDialog = true;
                    LimeLog.severe("Connection terminated: " + errorCode);
                    stopConnection();

                    if (errorCode != MoonBridge.ML_ERROR_GRACEFUL_TERMINATION) {
                        String message;

                        if (portTestResult != MoonBridge.ML_TEST_RESULT_INCONCLUSIVE && portTestResult != 0) {
                            message = getResources().getString(R.string.nettest_text_blocked);
                        }
                        else {
                            switch (errorCode) {
                                case MoonBridge.ML_ERROR_NO_VIDEO_TRAFFIC:
                                    message = getResources().getString(R.string.no_video_received_error);
                                    break;

                                case MoonBridge.ML_ERROR_NO_VIDEO_FRAME:
                                    message = getResources().getString(R.string.no_frame_received_error);
                                    break;

                                case MoonBridge.ML_ERROR_UNEXPECTED_EARLY_TERMINATION:
                                case MoonBridge.ML_ERROR_PROTECTED_CONTENT:
                                    message = getResources().getString(R.string.early_termination_error);
                                    break;

                                case MoonBridge.ML_ERROR_FRAME_CONVERSION:
                                    message = getResources().getString(R.string.frame_conversion_error);
                                    break;

                                default:
                                    String errorCodeString;
                                    if (Math.abs(errorCode) > 1000) {
                                        errorCodeString = Integer.toHexString(errorCode);
                                    }
                                    else {
                                        errorCodeString = Integer.toString(errorCode);
                                    }
                                    message = getResources().getString(R.string.conn_terminated_msg) + "\n\n" +
                                            getResources().getString(R.string.error_code_prefix) + " " + errorCodeString;
                                    break;
                            }
                        }

                        if (portFlags != 0) {
                            message += "\n\n" + getResources().getString(R.string.check_ports_msg) + "\n" +
                                    MoonBridge.stringifyPortFlags(portFlags, "\n");
                        }

                        showReconnectDialog(message);
                    }
                    else {
                        finish();
                    }
                }
            }
        });
    }

    private void showReconnectDialog(String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(Game.this)
                .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(
                        Game.this, getResources().getString(R.string.conn_terminated_title)))
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cancelReconnectTimer();
                        finish();
                    }
                });

        final boolean canReconnect = reconnectAttempts < MAX_RECONNECT_ATTEMPTS;
        if (canReconnect) {
            builder.setNeutralButton(
                    getResources().getString(R.string.reconnect_countdown, 10),
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            cancelReconnectTimer();
                            attemptReconnect();
                        }
                    });
        }

        reconnectDialog = builder.create();
        reconnectDialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface dialog) {
                if (canReconnect) {
                    reconnectButton = reconnectDialog.getButton(AlertDialog.BUTTON_NEUTRAL);
                    startReconnectCountdown();
                }
                android.widget.Button okButton = reconnectDialog.getButton(AlertDialog.BUTTON_POSITIVE);
                if (okButton != null) {
                    okButton.setFocusable(true);
                    okButton.setFocusableInTouchMode(true);
                    okButton.requestFocus();
                }
            }
        });
        reconnectDialog.show();
    }

    private void startReconnectCountdown() {
        cancelReconnectTimer();
        reconnectTimer = new CountDownTimer(RECONNECT_COUNTDOWN_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (reconnectButton != null) {
                    reconnectButton.setText(getResources().getString(
                            R.string.reconnect_countdown,
                            (int) Math.ceil(millisUntilFinished / 1000.0)));
                }
            }

            @Override
            public void onFinish() {
                if (reconnectDialog != null && reconnectDialog.isShowing()) {
                    reconnectDialog.dismiss();
                }
                attemptReconnect();
            }
        };
        reconnectTimer.start();
    }

    private void cancelReconnectTimer() {
        if (reconnectTimer != null) {
            reconnectTimer.cancel();
            reconnectTimer = null;
        }
    }

    private void attemptReconnect() {
        reconnectAttempts++;
        displayedFailureDialog = false;
        attemptedConnection = false;
        connected = false;
        connecting = false;
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Toast.makeText(this, R.string.reconnecting, Toast.LENGTH_SHORT).show();
        recreate();
    }

    @Override
    public void connectionStatusUpdate(final int connectionStatus) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (prefConfig.disableWarnings) {
                    return;
                }

                if (connectionStatus == MoonBridge.CONN_STATUS_POOR) {
                    if (prefConfig.bitrate > 5000) {
                        notificationOverlayView.setText(getResources().getString(R.string.slow_connection_msg));
                    }
                    else {
                        notificationOverlayView.setText(getResources().getString(R.string.poor_connection_msg));
                    }

                    requestedNotificationOverlayVisibility = View.VISIBLE;
                }
                else if (connectionStatus == MoonBridge.CONN_STATUS_OKAY) {
                    requestedNotificationOverlayVisibility = View.GONE;
                }

                if (!isHidingOverlays) {
                    notificationOverlayView.setVisibility(requestedNotificationOverlayVisibility);
                }
            }
        });
    }

    @Override
    public void connectionStarted() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (spinner != null) {
                    spinner.dismiss();
                    spinner = null;
                }

                connected = true;
                connecting = false;
                reconnectAttempts = 0;
                streamStartElapsedRealtime = android.os.SystemClock.elapsedRealtime();

                                                                                int flags = 0;
                try {
                    flags = MoonBridge.getHostFeatureFlags();
                    hostSupportsTouch = (flags & MoonBridge.LI_FF_PEN_TOUCH_EVENTS) != 0;
                } catch (Throwable ignored) {
                    hostSupportsTouch = false;
                }
                LimeLog.info("Host feature flags: " + flags + "; native touch: " +
                        hostSupportsTouch + "; input mode: " +
                        (prefConfig.touchscreenTrackpad ? "relative" : "absolute"));

                updatePipAutoEnter();
                showFloatingBall();

                Handler h = new Handler();
                h.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        setInputGrabState(true);
                    }
                }, 500);

                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

                UiHelper.notifyStreamConnected(Game.this);

                hideSystemUi(1000);
            }
        });

        ComputerDetails computer = new ComputerDetails();
        computer.name = pcName;
        computer.uuid = Game.this.getIntent().getStringExtra(EXTRA_PC_UUID);
        ShortcutHelper shortcutHelper = new ShortcutHelper(this);
        shortcutHelper.reportComputerShortcutUsed(computer);
        if (appName != null) {
            shortcutHelper.reportGameLaunched(computer, app);
        }
    }

    @Override
    public void displayMessage(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(Game.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void displayTransientMessage(final String message) {
        if (!prefConfig.disableWarnings) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(Game.this, message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    @Override
    public void rumble(short controllerNumber, short lowFreqMotor, short highFreqMotor) {
        LimeLog.info(String.format((Locale)null, "Rumble on gamepad %d: %04x %04x", controllerNumber, lowFreqMotor, highFreqMotor));
        if (controllerManager != null){
            controllerManager.getElementController().gameVibrator(lowFreqMotor,highFreqMotor);
        }
        controllerHandler.handleRumble(controllerNumber, lowFreqMotor, highFreqMotor);
    }

    @Override
    public void rumbleTriggers(short controllerNumber, short leftTrigger, short rightTrigger) {
        LimeLog.info(String.format((Locale)null, "Rumble on gamepad triggers %d: %04x %04x", controllerNumber, leftTrigger, rightTrigger));

        controllerHandler.handleRumbleTriggers(controllerNumber, leftTrigger, rightTrigger);
    }

    @Override
    public void setHdrMode(boolean enabled, byte[] hdrMetadata) {
        LimeLog.info("Display HDR mode: " + (enabled ? "enabled" : "disabled"));
        decoderRenderer.setHdrMode(enabled, hdrMetadata);
    }

    @Override
    public void setMotionEventState(short controllerNumber, byte motionType, short reportRateHz) {
        controllerHandler.handleSetMotionEventState(controllerNumber, motionType, reportRateHz);
    }

    @Override
    public void setControllerLED(short controllerNumber, byte r, byte g, byte b) {
        controllerHandler.handleSetControllerLED(controllerNumber, r, g, b);
    }

    private float getPointerSpan(MotionEvent event) {
        if (event.getPointerCount() < 2) {
            return 0f;
        }
        float dx = event.getX(0) - event.getX(1);
        float dy = event.getY(0) - event.getY(1);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private float getPointerAngle(MotionEvent event) {
        if (event.getPointerCount() < 2) {
            return 0f;
        }
        return (float) Math.toDegrees(Math.atan2(
                event.getY(1) - event.getY(0), event.getX(1) - event.getX(0)));
    }

    private boolean handleZoomGesture(MotionEvent event) {
        if (zoomConsumeUntilUp) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP ||
                    event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                zoomConsumeUntilUp = false;
            }
            return true;
        }

        if (!zoomGestureActive) {
            if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN &&
                    event.getPointerCount() == 2) {
                zoomGestureActive = true;
                zoomLastSpan = getPointerSpan(event);
                zoomLastAngle = getPointerAngle(event);
                for (TouchContext touchContext : touchContextMap) {
                    touchContext.cancelTouch();
                    touchContext.setPointerCount(0);
                }
                return true;
            }
            return false;
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE: {
                if (event.getPointerCount() >= 2) {
                    float span = getPointerSpan(event);
                    if (zoomLastSpan > 1f && span > 1f) {
                        zoomScale = Math.max(0.5f, Math.min(4f, zoomScale * (span / zoomLastSpan)));
                        applyZoom();
                    }
                    zoomLastSpan = span;

                    float angle = getPointerAngle(event);
                    float delta = angle - zoomLastAngle;
                    if (delta > 180f) {
                        delta -= 360f;
                    }
                    else if (delta < -180f) {
                        delta += 360f;
                    }
                    zoomRotation += delta;
                    zoomLastAngle = angle;
                    applyZoom();
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                if (event.getPointerCount() <= 2) {
                    zoomGestureActive = false;
                    zoomConsumeUntilUp = true;
                    snapRotationOnRelease();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                zoomGestureActive = false;
                zoomLastSpan = 0f;
                zoomLastAngle = 0f;
                snapRotationOnRelease();
                return true;
            }
            default:
                return true;
        }
    }

    private void snapRotationOnRelease() {
        float nearest = Math.round(zoomRotation / 90f) * 90f;
        if (Math.abs(zoomRotation - nearest) <= 5f) {
            zoomRotation = nearest;
            applyZoom();
        }
    }

    private void applyZoom() {
        if (streamView == null) {
            return;
        }
        streamView.setVideoTransform(zoomScale, zoomRotation);

        boolean changed = zoomScale > 1.01f || zoomScale < 0.99f ||
                (prefConfig.useTextureView && Math.abs(zoomRotation) > 0.5f);
        if (zoomRestoreButton != null) {
            zoomRestoreButton.setVisibility(changed ? View.VISIBLE : View.GONE);
        }
    }

    private void resetZoom() {
        zoomScale = 1f;
        zoomRotation = 0f;
        zoomGestureActive = false;
        zoomConsumeUntilUp = false;
        zoomLastSpan = 0f;
        zoomLastAngle = 0f;
        if (streamView != null) {
            streamView.setVideoTransform(1f, 0f);
        }
        if (zoomRestoreButton != null) {
            zoomRestoreButton.setVisibility(View.GONE);
        }
    }

    public void takeScreenshot() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(this, R.string.screenshot_unsupported, Toast.LENGTH_SHORT).show();
            return;
        }
        if (streamView == null || streamView.getWidth() <= 0 || streamView.getHeight() <= 0) {
            Toast.makeText(this, R.string.screenshot_not_ready, Toast.LENGTH_SHORT).show();
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            != PackageManager.PERMISSION_GRANTED) {
                pendingScreenshot = true;
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        REQUEST_SCREENSHOT_PERMISSION);
                return;
            }
        }

        captureScreenshot();
    }

    public void toggleStreamRecording() {
        if (decoderRenderer == null) {
            Toast.makeText(this, R.string.record_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        StreamRecorder recorder = decoderRenderer.getStreamRecorder();
        if (recorder.isRecording()) {
            recorder.stop();
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            != PackageManager.PERMISSION_GRANTED) {
                pendingRecordStart = true;
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        REQUEST_RECORD_PERMISSION);
                return;
            }
        }
        startStreamRecording();
    }

    private void startStreamRecording() {
        StreamRecorder recorder = decoderRenderer.getStreamRecorder();
        if (!recorder.start()) {
            return;
        }
        Toast.makeText(this, R.string.record_started_toast, Toast.LENGTH_SHORT).show();
    }

    public boolean isStreamRecording() {
        return decoderRenderer != null && decoderRenderer.getStreamRecorder().isRecording();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_SCREENSHOT_PERMISSION) {
            boolean granted = grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted && pendingScreenshot) {
                pendingScreenshot = false;
                captureScreenshot();
            } else {
                pendingScreenshot = false;
                Toast.makeText(this, R.string.screenshot_permission_required, Toast.LENGTH_LONG).show();
            }
        }
        else if (requestCode == REQUEST_RECORD_PERMISSION) {
            boolean granted = grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted && pendingRecordStart) {
                pendingRecordStart = false;
                startStreamRecording();
            } else {
                pendingRecordStart = false;
                Toast.makeText(this, R.string.record_permission_denied, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void captureScreenshot() {
        View renderView = streamView.getRenderView();
        int viewWidth = renderView.getWidth();
        int viewHeight = renderView.getHeight();
        if (viewWidth <= 0 || viewHeight <= 0) {
            Toast.makeText(this, R.string.screenshot_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        int targetWidth = viewWidth;
        int targetHeight = viewHeight;
        if (decoderRenderer != null) {
            int streamWidth = decoderRenderer.getStreamWidth();
            int streamHeight = decoderRenderer.getStreamHeight();
            if (streamWidth > 0 && streamHeight > 0) {
                targetWidth = streamWidth;
                targetHeight = streamHeight;
            }
        }

        if (streamView.isUsingTextureView()) {
            Bitmap bitmap;
            try {
                bitmap = ((android.view.TextureView) renderView).getBitmap(targetWidth, targetHeight);
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.screenshot_failed_reason, e.getMessage()), Toast.LENGTH_SHORT).show();
                return;
            }
            if (bitmap == null) {
                Toast.makeText(this, R.string.screenshot_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            saveScreenshotAsync(bitmap);
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            Toast.makeText(this, R.string.screenshot_unsupported, Toast.LENGTH_SHORT).show();
            return;
        }

        requestSurfaceScreenshot((android.view.SurfaceView) renderView,
                targetWidth, targetHeight, viewWidth, viewHeight);
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.N)
    private void requestSurfaceScreenshot(final android.view.SurfaceView surfaceView,
                                          final int width, final int height,
                                          final int fallbackWidth, final int fallbackHeight) {
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try {
            android.view.PixelCopy.request(surfaceView, bitmap,
                    new android.view.PixelCopy.OnPixelCopyFinishedListener() {
                        @Override
                        public void onPixelCopyFinished(int copyResult) {
                            if (copyResult == android.view.PixelCopy.SUCCESS) {
                                saveScreenshotAsync(bitmap);
                            } else if (width != fallbackWidth || height != fallbackHeight) {
                                bitmap.recycle();
                                requestSurfaceScreenshot(surfaceView, fallbackWidth, fallbackHeight,
                                        fallbackWidth, fallbackHeight);
                            } else {
                                bitmap.recycle();
                                Toast.makeText(Game.this, R.string.screenshot_failed, Toast.LENGTH_SHORT).show();
                            }
                        }
                    }, new Handler(android.os.Looper.getMainLooper()));
        } catch (RuntimeException e) {
            bitmap.recycle();
            if (width != fallbackWidth || height != fallbackHeight) {
                requestSurfaceScreenshot(surfaceView, fallbackWidth, fallbackHeight,
                        fallbackWidth, fallbackHeight);
            } else {
                Toast.makeText(this, getString(R.string.screenshot_failed_reason, e.getMessage()), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveScreenshotAsync(final Bitmap bitmap) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String error = saveScreenshot(bitmap);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (error == null) {
                            Toast.makeText(Game.this, R.string.saved_to_pictures, Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(Game.this, getString(R.string.screenshot_save_failed, error), Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }, "ScreenshotSave").start();
    }

    private String buildScreenshotName() {
        return "Moonlight_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date()) + ".png";
    }

    private String saveScreenshot(Bitmap bitmap) {
        String fileName = buildScreenshotName();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + File.separator + "MoonlightPhotos");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);

                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values);
                if (uri == null) {
                    throw new IllegalStateException("无法创建图片记录");
                }

                OutputStream outputStream = getContentResolver().openOutputStream(uri);
                if (outputStream == null) {
                    throw new IllegalStateException("无法写入图片");
                }
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
                outputStream.close();

                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
            } else {
                File directory = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES), "MoonlightPhotos");
                if (!directory.exists() && !directory.mkdirs()) {
                    throw new IllegalStateException("无法创建截图目录");
                }
                FileOutputStream outputStream = new FileOutputStream(new File(directory, fileName));
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
                outputStream.close();
            }
            return null;
        } catch (Exception e) {
            return e.getMessage() != null ? e.getMessage() : e.toString();
        } finally {
            bitmap.recycle();
        }
    }

    public void applyStretchVideo(boolean stretch) {
        prefConfig.stretchVideo = stretch;
        PreferenceConfiguration.setStretchVideo(this, stretch);
        if (streamView == null) {
            return;
        }
        if (stretch) {
            streamView.setDesiredAspectRatio(0);
            streamView.requestLayout();
        } else {
            streamView.requestLayout();
            streamView.setDesiredAspectRatio((double) prefConfig.width / (double) prefConfig.height);
        }
        streamView.requestLayout();
    }

    public void applyAutoRotate(boolean enabled) {
        prefConfig.autoRotate = enabled;
        PreferenceConfiguration.setAutoRotate(this, enabled);
        setPreferredOrientationForCurrentDisplay();
    }

    public void applyTwoFingerZoom(boolean enabled) {
        prefConfig.twoFingerZoom = enabled;
        PreferenceConfiguration.setTwoFingerZoom(this, enabled);
    }

    public void applyButtonFadeOut(boolean enabled) {
        prefConfig.buttonFadeOut = enabled;
        PreferenceConfiguration.setButtonFadeOut(this, enabled);
        if (controllerManager != null) {
            controllerManager.onButtonFadeOutSettingChanged(enabled);
        }
    }

    public void applyGyroAim(boolean enabled) {
        prefConfig.gyroAim = enabled;
        PreferenceConfiguration.setGyroAim(this, enabled);
        if (enabled) {
            // Gyro aim owns the device gyroscope; the simulated motion sensor
            // fallback must be switched off at the same time, including its
            // stored state so the settings page reflects it after the stream.
            prefConfig.gamepadMotionSensorsFallbackToDevice = false;
            PreferenceConfiguration.setGamepadMotionSensorsFallbackToDevice(this, false);
        }
        if (controllerHandler != null) {
            controllerHandler.setGyroAimEnabled(enabled);
        }
    }

    public void applyBitrate(int bitrateKbps) {
        prefConfig.bitrate = bitrateKbps;
        PreferenceConfiguration.setBitrate(this, bitrateKbps);
    }

    public void previewBrightness(int percent) {
        if (prefConfig == null) {
            return;
        }
        prefConfig.brightness = PreferenceConfiguration.clampBrightness(percent);
        updateBrightnessView();
    }

    public void applyBrightness(int percent) {
        percent = PreferenceConfiguration.clampBrightness(percent);
        if (prefConfig != null) {
            prefConfig.brightness = percent;
        }
        PreferenceConfiguration.setBrightness(this, percent);
        updateBrightnessView();
    }

    public void previewAudioDelay(int delayMs) {
        if (prefConfig == null) {
            return;
        }
        delayMs = PreferenceConfiguration.clampAudioDelay(delayMs);
        prefConfig.audioDelay = delayMs;
        if (audioRenderer != null) {
            audioRenderer.setAudioDelayMs(delayMs);
        }
    }

    public void applyAudioDelay(int delayMs) {
        delayMs = PreferenceConfiguration.clampAudioDelay(delayMs);
        if (prefConfig != null) {
            prefConfig.audioDelay = delayMs;
        }
        if (audioRenderer != null) {
            audioRenderer.setAudioDelayMs(delayMs);
        }
        PreferenceConfiguration.setAudioDelay(this, delayMs);
    }

    private void updateBrightnessView() {
        if (brightnessOverlay == null || prefConfig == null) {
            return;
        }
        int percent = PreferenceConfiguration.clampBrightness(prefConfig.brightness);
        boolean useTextureEffect = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && streamView != null && streamView.isUsingTextureView()) {
            if (percent > 100) {
                applyTextureBrightnessEffect(percent / 100f);
                useTextureEffect = true;
            }
            else {
                applyTextureBrightnessEffect(1f);
            }
        }
        if (percent == 100 || useTextureEffect) {
            brightnessOverlay.setVisibility(View.GONE);
            return;
        }
        brightnessOverlay.setVisibility(View.VISIBLE);
        if (percent < 100) {
            int alpha = Math.round((100 - percent) * 255f / 100f);
            brightnessOverlay.setBackgroundColor(Color.argb(alpha, 0, 0, 0));
        }
        else {
            float factor = percent / 100f;
            int alpha = Math.round((1f - 1f / factor) * 255f);
            brightnessOverlay.setBackgroundColor(Color.argb(alpha, 255, 255, 255));
        }
    }

    @TargetApi(Build.VERSION_CODES.S)
    private void applyTextureBrightnessEffect(float factor) {
        View renderView = streamView.getRenderView();
        if (Math.abs(factor - 1f) < 0.001f) {
            renderView.setRenderEffect(null);
        }
        else {
            ColorMatrix matrix = new ColorMatrix();
            matrix.setScale(factor, factor, factor, 1f);
            renderView.setRenderEffect(RenderEffect.createColorFilterEffect(
                    new ColorMatrixColorFilter(matrix)));
        }
    }

    @Override
    public void onStreamSurfaceAvailable(Surface surface, int width, int height) {
        float desiredFrameRate;

        surfaceCreated = true;

        if (attemptedConnection && surfaceLostWhileScreenOff) {
            surfaceLostWhileScreenOff = false;
            streamPausedForScreenOff = false;
            recreatingForSurface = true;
            recreate();
            return;
        }

        if (mayReduceRefreshRate() || desiredRefreshRate < prefConfig.fps) {
            desiredFrameRate = prefConfig.fps;
        }
        else {
            desiredFrameRate = desiredRefreshRate;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            surface.setFrameRate(desiredFrameRate,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                    Surface.CHANGE_FRAME_RATE_ALWAYS);
        }
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            surface.setFrameRate(desiredFrameRate,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE);
        }

        decoderRenderer.setRenderTarget(surface);

        if (!attemptedConnection) {
            attemptedConnection = true;

            UiHelper.notifyStreamConnecting(Game.this);

            audioRenderer = new AndroidAudioRenderer(Game.this, prefConfig.enableAudioFx,
                    prefConfig.floatAudio, decoderRenderer.getStreamRecorder());
            audioRenderer.setAudioDelayMs(prefConfig.audioDelay);
            conn.start(audioRenderer, decoderRenderer, Game.this);
        }
    }

    @Override
    public void onStreamSurfaceSizeChanged(Surface surface, int width, int height) {
    }

    @Override
    public void onStreamSurfaceDestroyed(Surface surface) {
        if (!surfaceCreated) {
            throw new IllegalStateException("Surface destroyed before creation!");
        }

        if (attemptedConnection) {
            decoderRenderer.prepareForStop();

            if (shouldStayConnectedWhileScreenOff()) {
                surfaceLostWhileScreenOff = true;
            }
            else if (connected) {
                stopConnection();
            }
        }
    }

    public boolean isLocalCursorActive() {
        return localCursorView != null && localCursorView.isCursorEnabled() && prefConfig.touchscreenTrackpad;
    }

    @Override
    public void onLocalMouseMoved(int deltaX, int deltaY) {
        if (localCursorView != null) {
            localCursorView.moveByRelative(deltaX, deltaY);
        }
    }

    public void onLocalMouseMovedForTrackpad(int deltaX, int deltaY) {
        if (localCursorView == null || !localCursorView.isCursorEnabled() || !prefConfig.touchscreenTrackpad) {
            conn.sendMouseMove((short) deltaX, (short) deltaY);
            return;
        }
        localCursorView.moveByRelative(deltaX, deltaY);
        float px = localCursorView.getVirtualX();
        float py = localCursorView.getVirtualY();
        int w = streamView.getWidth();
        int h = streamView.getHeight();
        conn.sendMousePosition((short) px, (short) py, (short) w, (short) h);
    }

    public void onLocalMouseMovedTo(float x, float y) {
        if (localCursorView != null) {
            localCursorView.moveToAbsolute(x, y);
        }
    }

    @Override
    public void mouseMove(int deltaX, int deltaY) {
        if (conn == null) {
            return;
        }
        onLocalMouseMoved(deltaX, deltaY);
        conn.sendMouseMove((short) deltaX, (short) deltaY);
    }

    @Override
    public void mouseButtonEvent(int buttonId, boolean down) {
        if (conn == null) {
            return;
        }
        byte buttonIndex;

        switch (buttonId)
        {
        case EvdevListener.BUTTON_LEFT:
            buttonIndex = MouseButtonPacket.BUTTON_LEFT;
            break;
        case EvdevListener.BUTTON_MIDDLE:
            buttonIndex = MouseButtonPacket.BUTTON_MIDDLE;
            break;
        case EvdevListener.BUTTON_RIGHT:
            buttonIndex = MouseButtonPacket.BUTTON_RIGHT;
            break;
        case EvdevListener.BUTTON_X1:
            buttonIndex = MouseButtonPacket.BUTTON_X1;
            break;
        case EvdevListener.BUTTON_X2:
            buttonIndex = MouseButtonPacket.BUTTON_X2;
            break;
        default:
            LimeLog.warning("Unhandled button: "+buttonId);
            return;
        }

        if (down) {
            conn.sendMouseButtonDown(buttonIndex);
        }
        else {
            conn.sendMouseButtonUp(buttonIndex);
        }
    }

    @Override
    public void mouseVScroll(byte amount) {
        if (conn == null) {
            return;
        }
        conn.sendMouseScroll(amount);
    }

    public void mouseHighResVScroll(short amount) {
        if (conn == null) {
            return;
        }
        conn.sendMouseHighResScroll(amount);
    }

    @Override
    public void mouseHScroll(byte amount) {
        if (conn == null) {
            return;
        }
        conn.sendMouseHScroll(amount);
    }

    @Override
    public void keyboardEvent(boolean buttonDown, short keyCode) {
        if (conn == null) {
            return;
        }
        short keyMap = keyboardTranslator.translate(keyCode, -1);
        if (keyMap != 0) {
            if (handleSpecialKeys(keyCode, buttonDown)) {
                return;
            }

            if (buttonDown) {
                conn.sendKeyboardInput(keyMap, KeyboardPacket.KEY_DOWN, getModifierState(keyCode), (byte)0);
            }
            else {
                conn.sendKeyboardInput(keyMap, KeyboardPacket.KEY_UP, getModifierState(keyCode), (byte)0);
            }
        }
    }

    @Override
    public void onSystemUiVisibilityChange(int visibility) {
        if (!connected) {
            return;
        }

        if ((visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) {
            hideSystemUi(2000);
        }
        else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT &&
                 (visibility & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0) {
            hideSystemUi(2000);
        }
        else if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.KITKAT &&
                 (visibility & View.SYSTEM_UI_FLAG_LOW_PROFILE) == 0) {
            hideSystemUi(2000);
        }
    }

    @Override
    public void onPerfUpdate(final PerformanceInfo performanceInfo) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                long currentRxBytes = TrafficStats.getTotalRxBytes();
                long timeMillis = System.currentTimeMillis();
                long timeMillisInterval = timeMillis - previousTimeMillis;
                if (timeMillisInterval < 3000){
                    long rxBytesPerDifference = (currentRxBytes - previousRxBytes) / 1024;
                    double speedKBps = rxBytesPerDifference / ((double)timeMillisInterval / 1000);
                    if (speedKBps < 1024) {
                        performanceInfo.bandWidth = String.format("%.0f KB/s", speedKBps);
                    } else {
                        double speedMBps = speedKBps / 1024;
                        performanceInfo.bandWidth = String.format("%.2f MB/s", speedMBps);
                    }
                }
                previousTimeMillis = timeMillis;
                previousRxBytes = currentRxBytes;

                                if (performanceInfo.renderedFps > 0) {
                    recentRenderedFpsSamples.add(performanceInfo.renderedFps);
                    if (recentRenderedFpsSamples.size() > MAX_RENDERED_FPS_SAMPLES) {
                        recentRenderedFpsSamples.remove(0);
                    }
                }
                float lowFps = calculateOnePercentLow(recentRenderedFpsSamples);

                if (controllerManager != null && !performanceInfoDisplays.isEmpty()){
                    Map<String, String> perfAttrs = new HashMap<>();
                    perfAttrs.put("decoder", performanceInfo.decoder);
                    perfAttrs.put("resolution", performanceInfo.initialWidth + "x" + performanceInfo.initialHeight);
                    perfAttrs.put("fps", performanceInfo.receivedFps > 0
                            ? String.format("%.0f", performanceInfo.receivedFps)
                            : String.format("%.0f", hostFrameRate));
                    perfAttrs.put("stream_fps", String.format("%.0f",performanceInfo.renderedFps));
                    perfAttrs.put("low_fps", String.format("%.0f",lowFps));
                    perfAttrs.put("lost_frame", String.format("%.1f",performanceInfo.lostFrameRate));
                    perfAttrs.put("packet_loss", String.format("%.1f",performanceInfo.lostFrameRate));
                    perfAttrs.put("net_latency", String.format("%d",(int)(performanceInfo.rttInfo >> 32)));
                    perfAttrs.put("host_latency", String.format("%.1f", performanceInfo.aveHostProcessingLatency));
                    perfAttrs.put("decode_time", String.format("%.1f",performanceInfo.decodeTimeMs));
                    perfAttrs.put("band_width", performanceInfo.bandWidth);
                    for (PerformanceInfoDisplay performanceInfoDisplay : new ArrayList<>(performanceInfoDisplays)){
                        performanceInfoDisplay.display(perfAttrs);
                    }
                }

            }
        });
    }

    private static float calculateOnePercentLow(List<Float> samples) {
        if (samples == null || samples.isEmpty()) {
            return 0f;
        }
        int lowCount = Math.max(1, (int) Math.ceil(samples.size() * 0.01));
        List<Float> sorted = new ArrayList<>(samples);
        java.util.Collections.sort(sorted);
        float sum = 0f;
        for (int i = 0; i < lowCount; i++) {
            sum += sorted.get(i);
        }
        return sum / lowCount;
    }

    @Override
    public void onUsbPermissionPromptStarting() {
        suppressPipRefCount++;
        updatePipAutoEnter();
    }

    @Override
    public void onUsbPermissionPromptCompleted() {
        suppressPipRefCount--;
        updatePipAutoEnter();
    }

    private void setupFloatingBall() {
        if (streamView == null) {
            return;
        }
        if (floatingBallView == null) {
            floatingBallView = findViewById(R.id.floatingBall);
            if (floatingBallView == null) {
                return;
            }
            floatingBallView.setOnBallClickListener(new FloatingBallView.OnBallClickListener() {
                @Override
                public void onClick(FloatingBallView view) {
                    toggleGameMenu(view.isOnLeftHalf());
                }
            });
        }

        if (prefConfig != null) {
            floatingBallView.setBallSize(prefConfig.floatingBallSize);
            floatingBallView.setBallImage(prefConfig.floatingBallImage);
            if (!PreferenceConfiguration.MENU_STYLE_FLOATING_BALL.equals(prefConfig.menuStyle)) {
                floatingBallView.setVisibility(View.GONE);
            }
        }
    }

    private void showFloatingBall() {
        if (floatingBallView != null && prefConfig != null
                && PreferenceConfiguration.MENU_STYLE_FLOATING_BALL.equals(prefConfig.menuStyle)) {
            floatingBallView.setVisibility(View.VISIBLE);
        }
    }

    private void openInStreamMenu() {
        if (controllerManager == null) {
            return;
        }
        ElementController elementController = controllerManager.getElementController();
        if (elementController.getMode() == ElementController.Mode.Edit
                || elementController.getMode() == ElementController.Mode.Select) {
            if (!elementController.openLastEditInfoPage()) {
                elementController.open();
            }
        }
        else {
            controllerManager.getPageSuperMenuController().open();
            showGameMenu(null);
        }
    }

    private void toggleGameMenu(boolean leftSide) {
        if (controllerManager == null) {
            return;
        }
        SuperPagesController pagesController = controllerManager.getSuperPagesController();
        if (pagesController.getPageNow() != pagesController.getPageNull()) {
            pagesController.openNewPage(pagesController.getPageNull());
        }
        else {
            pagesController.setPosition(leftSide
                    ? SuperPagesController.BoxPosition.Left
                    : SuperPagesController.BoxPosition.Right);
            openInStreamMenu();
        }
    }

    @Override
    public void showGameMenu(GameInputDevice device) {
        if (controllerManager != null){
            controllerManager.getSuperPagesController().returnOperation();
        } else {
            new GameMenu(this, conn, device,controllerManager);
        }

    }

    @Override
    public boolean onKey(View view, int keyCode, KeyEvent keyEvent) {
        switch (keyEvent.getAction()) {
            case KeyEvent.ACTION_DOWN:
                return handleKeyDown(keyEvent);
            case KeyEvent.ACTION_UP:
                return handleKeyUp(keyEvent);
            case KeyEvent.ACTION_MULTIPLE:
                return handleKeyMultiple(keyEvent);
            default:
                return false;
        }
    }

    public ControllerHandler getControllerHandler() {
        return controllerHandler;
    }

    public void disconnect() {
        finish();
    }

    public void reconnect() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        cancelReconnectTimer();
        if (reconnectDialog != null && reconnectDialog.isShowing()) {
            reconnectDialog.dismiss();
        }
        stopConnection();
        reconnectAttempts = 0;
        displayedFailureDialog = false;
        attemptedConnection = false;
        connected = false;
        connecting = false;
        Toast.makeText(this, R.string.reconnecting, Toast.LENGTH_SHORT).show();
        recreate();
    }

    @Override
    public void onBackPressed() {
        if (controllerManager != null) {
            SuperPagesController pagesController = controllerManager.getSuperPagesController();
            ElementController elementController = controllerManager.getElementController();
            if (elementController.getMode() == ElementController.Mode.Select) {
                pagesController.returnOperation();
                return;
            }
            if (pagesController.getPageNow() != pagesController.getPageNull()) {
                pagesController.openNewPage(pagesController.getPageNull());

                if (elementController.getMode() != ElementController.Mode.Normal) {
                    elementController.changeMode(ElementController.Mode.Normal);
                    controllerManager.getPageSuperMenuController().updateEditModeText();
                }
                return;
            }

            boolean ballMode = prefConfig != null
                    && PreferenceConfiguration.MENU_STYLE_FLOATING_BALL.equals(prefConfig.menuStyle);
            if (!ballMode) {
                openInStreamMenu();
                return;
            }
        }

        long now = System.currentTimeMillis();
        if (now - lastBackPressedTime <= BACK_EXIT_INTERVAL) {
            lastBackPressedTime = 0;
            finish();
            return;
        }

        lastBackPressedTime = now;
        Toast.makeText(this, R.string.press_back_again_to_exit, Toast.LENGTH_SHORT).show();
    }

    public void togglePerformanceOverlay() {
        if (prefConfig.enablePerfOverlay) {
            prefConfig.enablePerfOverlay = false;
            performanceOverlayView.setVisibility(View.GONE);
        } else {
            prefConfig.enablePerfOverlay = true;
            performanceOverlayView.setVisibility(View.VISIBLE);
        }
    }

    public PreferenceConfiguration getPrefConfig() {
        return prefConfig;
    }

    public long getStreamStartElapsedRealtime() {
        return streamStartElapsedRealtime;
    }

    public void addPerformanceInfoDisplay(PerformanceInfoDisplay performanceInfoDisplay){
        if (performanceInfoDisplay != null && !performanceInfoDisplays.contains(performanceInfoDisplay)) {
            performanceInfoDisplays.add(performanceInfoDisplay);
        }
    }

    public void removePerformanceInfoDisplay(PerformanceInfoDisplay performanceInfoDisplay){
        performanceInfoDisplays.remove(performanceInfoDisplay);
    }
}
