package com.limelight.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.preference.PreferenceManager;
import android.view.Display;

import com.limelight.nvstream.jni.MoonBridge;

public class PreferenceConfiguration {
    public enum FormatOption {
        AUTO,
        FORCE_AV1,
        FORCE_HEVC,
        FORCE_H264,
    };

    public enum AnalogStickForScrolling {
        NONE,
        RIGHT,
        LEFT
    }

    private static final String LEGACY_RES_FPS_PREF_STRING = "list_resolution_fps";
    private static final String LEGACY_ENABLE_51_SURROUND_PREF_STRING = "checkbox_51_surround";

    static final String RESOLUTION_PREF_STRING = "list_resolution";
    static final String FPS_PREF_STRING = "list_fps";
    static final String BITRATE_PREF_STRING = "seekbar_bitrate_kbps";
    private static final String BITRATE_PREF_OLD_STRING = "seekbar_bitrate";
    private static final String STRETCH_PREF_STRING = "checkbox_stretch_video";
    private static final String DISABLE_TOASTS_PREF_STRING = "checkbox_disable_warnings";
    private static final String HOST_AUDIO_PREF_STRING = "checkbox_host_audio";
    private static final String DEADZONE_PREF_STRING = "seekbar_deadzone";
    private static final String LANGUAGE_PREF_STRING = "list_languages";
    private static final String SMALL_ICONS_PREF_STRING = "checkbox_small_icon_mode";
    private static final String MULTI_CONTROLLER_PREF_STRING = "checkbox_multi_controller";
    static final String AUDIO_CONFIG_PREF_STRING = "list_audio_config";
    private static final String USB_DRIVER_PREF_SRING = "checkbox_usb_driver";
    private static final String VIDEO_FORMAT_PREF_STRING = "video_format";
    private static final String LEGACY_DISABLE_FRAME_DROP_PREF_STRING = "checkbox_disable_frame_drop";
    private static final String ENABLE_HDR_PREF_STRING = "checkbox_enable_hdr";
    private static final String ENABLE_PIP_PREF_STRING = "checkbox_enable_pip";
    private static final String AUTO_ROTATE_PREF_STRING = "checkbox_auto_rotate";
    private static final String TWO_FINGER_ZOOM_PREF_STRING = "checkbox_two_finger_zoom";
    private static final String RENDERER_PREF_STRING = "renderer_type";
    private static final String ENABLE_PERF_OVERLAY_STRING = "checkbox_enable_perf_overlay";
    private static final String BIND_ALL_USB_STRING = "checkbox_usb_bind_all";
    private static final String MOUSE_EMULATION_STRING = "checkbox_mouse_emulation";
    private static final String ANALOG_SCROLLING_PREF_STRING = "analog_scrolling";
    private static final String MOUSE_NAV_BUTTONS_STRING = "checkbox_mouse_nav_buttons";
    private static final String VIBRATE_FALLBACK_PREF_STRING = "checkbox_vibrate_fallback";
    private static final String VIBRATE_FALLBACK_STRENGTH_PREF_STRING = "seekbar_vibrate_fallback_strength";
    private static final String FLIP_FACE_BUTTONS_PREF_STRING = "checkbox_flip_face_buttons";
    private static final String LATENCY_TOAST_PREF_STRING = "checkbox_enable_post_stream_toast";
    private static final String FRAME_PACING_PREF_STRING = "frame_pacing";
    private static final String ABSOLUTE_MOUSE_MODE_PREF_STRING = "checkbox_absolute_mouse_mode";
    private static final String BUTTON_FADE_OUT_PREF_STRING = "checkbox_button_fade_out";
    private static final String VOLUME_SYNC_PREF_STRING = "checkbox_volume_sync";
    private static final String ENABLE_AUDIO_FX_PREF_STRING = "checkbox_enable_audiofx";
    private static final String FLOAT_AUDIO_PREF_STRING = "checkbox_float_audio";
    static final String AUDIO_DELAY_PREF_STRING = "seekbar_audio_delay_ms";
    public static final int AUDIO_DELAY_MIN = 0;
    public static final int AUDIO_DELAY_MAX = 1000;
    public static final int DEFAULT_AUDIO_DELAY = 0;
    private static final String METERED_BITRATE_PREF_STRING = "seekbar_metered_bitrate_kbps";
    private static final String REDUCE_REFRESH_RATE_PREF_STRING = "checkbox_reduce_refresh_rate";
    private static final String FULL_RANGE_PREF_STRING = "checkbox_full_range";
    private static final String GAMEPAD_TOUCHPAD_AS_MOUSE_PREF_STRING = "checkbox_gamepad_touchpad_as_mouse";
    private static final String GAMEPAD_MOTION_SENSORS_PREF_STRING = "checkbox_gamepad_motion_sensors";
    private static final String GAMEPAD_MOTION_FALLBACK_PREF_STRING = "checkbox_gamepad_motion_fallback";
    private static final String GYRO_AIM_PREF_STRING = "checkbox_gyro_aim";
    static final String GYRO_AIM_SENSITIVITY_PREF_STRING = "seekbar_gyro_aim_sensitivity";
    static final String GYRO_AIM_INVERT_VERTICAL_PREF_STRING = "checkbox_gyro_aim_invert_vertical";
    static final String GYRO_AIM_INVERT_HORIZONTAL_PREF_STRING = "checkbox_gyro_aim_invert_horizontal";
    static final int GYRO_AIM_SENSITIVITY_MIN = 10;
    static final int GYRO_AIM_SENSITIVITY_MAX = 500;
    static final int DEFAULT_GYRO_AIM_SENSITIVITY = 100;
    private static final boolean DEFAULT_GYRO_AIM_INVERT_VERTICAL = false;
    private static final boolean DEFAULT_GYRO_AIM_INVERT_HORIZONTAL = false;
    private static final String UI_SCALE_PREF_STRING = "seekbar_ui_scale";
    private static final String BRIGHTNESS_PREF_STRING = "seekbar_brightness";
    private static final String MENU_STYLE_PREF_STRING = "list_menu_style";
    private static final String FLOATING_BALL_SIZE_PREF_STRING = "seekbar_floating_ball_size";
    private static final String FLOATING_BALL_IMAGE_PREF_STRING = "floating_ball_image";
    private static final String SCREEN_OFF_ACTION_PREF_STRING = "list_screen_off_action";
    private static final String ENABLE_SOPS_PREF_STRING = "checkbox_enable_sops";
    private static final String ENABLE_FULL_ENCRYPTION_PREF_STRING = "checkbox_enable_full_encryption";
    private static final String ENABLE_YUV444_PREF_STRING = "checkbox_enable_yuv444";
    private static final String CUSTOM_RESOLUTION_PREF_STRING = "custom_resolution";

    static final String IMPORT_CONFIG_STRING = "import_super_config";
    static final String EXPORT_CONFIG_STRING = "export_super_config";

    static final String DEFAULT_RESOLUTION = "1280x720";
    static final String DEFAULT_FPS = "60";
    private static final boolean DEFAULT_STRETCH = false;
    private static final boolean DEFAULT_DISABLE_TOASTS = true;
    private static final boolean DEFAULT_HOST_AUDIO = false;
    private static final int DEFAULT_DEADZONE = 7;
    public static final String DEFAULT_LANGUAGE = "default";
    private static final boolean DEFAULT_MULTI_CONTROLLER = true;
    private static final boolean DEFAULT_USB_DRIVER = true;
    private static final String DEFAULT_VIDEO_FORMAT = "auto";

    private static final boolean DEFAULT_ENABLE_HDR = false;
    private static final boolean DEFAULT_ENABLE_YUV444 = false;
    private static final boolean DEFAULT_ENABLE_PIP = false;
    private static final boolean DEFAULT_AUTO_ROTATE = false;
    private static final boolean DEFAULT_TWO_FINGER_ZOOM = false;
    private static final boolean DEFAULT_ENABLE_PERF_OVERLAY = false;
    private static final boolean DEFAULT_BIND_ALL_USB = false;
    private static final boolean DEFAULT_MOUSE_EMULATION = true;
    private static final String DEFAULT_ANALOG_STICK_FOR_SCROLLING = "right";
    private static final boolean DEFAULT_MOUSE_NAV_BUTTONS = false;
    private static final boolean DEFAULT_VIBRATE_FALLBACK = false;
    private static final int DEFAULT_VIBRATE_FALLBACK_STRENGTH = 100;
    private static final boolean DEFAULT_FLIP_FACE_BUTTONS = false;
    private static final boolean DEFAULT_TOUCHSCREEN_TRACKPAD = true;
    private static final String DEFAULT_AUDIO_CONFIG = "2";
    private static final boolean DEFAULT_LATENCY_TOAST = false;
    private static final String DEFAULT_FRAME_PACING = "latency";
    private static final boolean DEFAULT_ABSOLUTE_MOUSE_MODE = false;
    private static final boolean DEFAULT_BUTTON_FADE_OUT = false;
    private static final boolean DEFAULT_VOLUME_SYNC = false;
    private static final boolean DEFAULT_ENABLE_AUDIO_FX = false;
    private static final boolean DEFAULT_FLOAT_AUDIO = false;
    private static final boolean DEFAULT_REDUCE_REFRESH_RATE = false;
    private static final boolean DEFAULT_FULL_RANGE = false;
    private static final boolean DEFAULT_GAMEPAD_TOUCHPAD_AS_MOUSE = false;
    private static final boolean DEFAULT_GAMEPAD_MOTION_SENSORS = true;
    static final boolean DEFAULT_GAMEPAD_MOTION_FALLBACK = false;
    private static final boolean DEFAULT_GYRO_AIM = false;
    private static final int DEFAULT_UI_SCALE = 100;
    public static final int BRIGHTNESS_MIN = 10;
    public static final int BRIGHTNESS_MAX = 200;
    public static final int DEFAULT_BRIGHTNESS = 100;
    private static final String DEFAULT_MENU_STYLE = "ball";
    private static final int DEFAULT_FLOATING_BALL_SIZE = 150;
    private static final String DEFAULT_SCREEN_OFF_ACTION = "pause";
    private static final boolean DEFAULT_ENABLE_SOPS = false;
    private static final boolean DEFAULT_ENABLE_FULL_ENCRYPTION = false;
    private static final String DEFAULT_CUSTOM_RESOLUTION = "";

    public static final String MENU_STYLE_SIDE = "side";
    public static final String MENU_STYLE_FLOATING_BALL = "ball";
    public static final String SCREEN_OFF_ACTION_DISCONNECT = "disconnect";
    public static final String SCREEN_OFF_ACTION_PAUSE = "pause";
    public static final String SCREEN_OFF_ACTION_KEEP = "keep";
    public static final String FPS_UNLIMITED = "unlimited";

    public static final int FRAME_PACING_MIN_LATENCY = 0;
    public static final int FRAME_PACING_BALANCED = 1;
    public static final int FRAME_PACING_CAP_FPS = 2;
    public static final int FRAME_PACING_MAX_SMOOTHNESS = 3;

    public static final String RES_360P = "640x360";
    public static final String RES_480P = "854x480";
    public static final String RES_720P = "1280x720";
    public static final String RES_1080P = "1920x1080";
    public static final String RES_1440P = "2560x1440";
    public static final String RES_4K = "3840x2160";
    public static final String RES_NATIVE = "Native";

    public int width, height, fps;
    public int bitrate;
    public FormatOption videoFormat;
    public int deadzonePercentage;
    public boolean stretchVideo, playHostAudio, disableWarnings;
    public String language;
    public boolean smallIconMode, multiController, usbDriver, flipFaceButtons;
    public boolean enableHdr;
    public boolean enableYuv444;
    public boolean enablePip;
    public boolean autoRotate;
    public boolean twoFingerZoom;
    public boolean useTextureView;
    public boolean enablePerfOverlay;
    public boolean enableSimplifyPerfOverlay;
    public boolean enableLatencyToast;
    public boolean bindAllUsb;
    public boolean mouseEmulation;
    public AnalogStickForScrolling analogStickForScrolling;
    public boolean mouseNavButtons;
    public boolean vibrateFallbackToDevice;
    public int vibrateFallbackToDeviceStrength;
    public boolean touchscreenTrackpad;
    public MoonBridge.AudioConfiguration audioConfiguration;
    public int framePacing;
    public boolean absoluteMouseMode;
    public boolean buttonFadeOut;
    public boolean volumeSync;
    public boolean enableAudioFx;
    public boolean floatAudio;
    public int audioDelay;
    public int meteredBitrate;
    public boolean reduceRefreshRate;
    public boolean fullRange;
    public boolean gamepadMotionSensors;
    public boolean gamepadTouchpadAsMouse;
    public boolean gamepadMotionSensorsFallbackToDevice;
    public boolean gyroAim;
    public int gyroAimSensitivity;
    public boolean gyroAimInvertVertical;
    public boolean gyroAimInvertHorizontal;
    public int uiScale;
    public int brightness;
    public String menuStyle;
    public int floatingBallSize;
    public String floatingBallImage;
    public String screenOffAction;
    public boolean enableSops;
    public boolean enableFullEncryption;
    public String customResolution;

    public static boolean isNativeResolution(int width, int height) {
        if (width == 640 && height == 360) {
            return false;
        }
        else if (width == 854 && height == 480) {
            return false;
        }
        else if (width == 1280 && height == 720) {
            return false;
        }
        else if (width == 1920 && height == 1080) {
            return false;
        }
        else if (width == 2560 && height == 1440) {
            return false;
        }
        else if (width == 3840 && height == 2160) {
            return false;
        }

        return true;
    }

    public static boolean isSquarishScreen(int width, int height) {
        float longDim = Math.max(width, height);
        float shortDim = Math.min(width, height);

        return longDim / shortDim < 1.3f;
    }

    public static boolean isSquarishScreen(Display display) {
        int width, height;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            width = display.getMode().getPhysicalWidth();
            height = display.getMode().getPhysicalHeight();
        }
        else {
            width = display.getWidth();
            height = display.getHeight();
        }

        return isSquarishScreen(width, height);
    }

    private static String convertFromLegacyResolutionString(String resString) {
        if (resString.equalsIgnoreCase("360p")) {
            return RES_360P;
        }
        else if (resString.equalsIgnoreCase("480p")) {
            return RES_480P;
        }
        else if (resString.equalsIgnoreCase("720p")) {
            return RES_720P;
        }
        else if (resString.equalsIgnoreCase("1080p")) {
            return RES_1080P;
        }
        else if (resString.equalsIgnoreCase("1440p")) {
            return RES_1440P;
        }
        else if (resString.equalsIgnoreCase("4K")) {
            return RES_4K;
        }
        else {
            return RES_720P;
        }
    }

    private static int getWidthFromResolutionString(String resString) {
        return Integer.parseInt(resString.split("x")[0]);
    }

    private static int getHeightFromResolutionString(String resString) {
        return Integer.parseInt(resString.split("x")[1]);
    }

    private static String getResolutionString(int width, int height) {
        switch (height) {
            case 360:
                return RES_360P;
            case 480:
                return RES_480P;
            default:
            case 720:
                return RES_720P;
            case 1080:
                return RES_1080P;
            case 1440:
                return RES_1440P;
            case 2160:
                return RES_4K;
        }
    }

    public static int getDefaultBitrate(String resString, String fpsString) {
        int width = getWidthFromResolutionString(resString);
        int height = getHeightFromResolutionString(resString);
        int fps;
        try {
            fps = Integer.parseInt(fpsString);
        }
        catch (NumberFormatException e) {
            fps = 60;
        }
        if (fps <= 0) {
            fps = 60;
        }

                        double frameRateFactor = (fps <= 60 ? fps : (Math.sqrt(fps / 60.f) * 60.f)) / 30.f;

                        int[] pixelVals = {
            640 * 360,
            854 * 480,
            1280 * 720,
            1920 * 1080,
            2560 * 1440,
            3840 * 2160,
            -1,
        };
        int[] factorVals = {
            1,
            2,
            5,
            10,
            20,
            40,
            -1
        };

                float resolutionFactor;
        long pixels = (long) width * height;
        for (int i = 0; ; i++) {
            if (pixels == pixelVals[i]) {
                resolutionFactor = factorVals[i];
                break;
            }
            else if (pixels < pixelVals[i]) {
                if (i == 0) {
                    resolutionFactor = factorVals[i];
                }
                else {
                    resolutionFactor = ((float)(pixels - pixelVals[i-1]) / (pixelVals[i] - pixelVals[i-1])) * (factorVals[i] - factorVals[i-1]) + factorVals[i-1];
                }
                break;
            }
            else if (pixelVals[i] == -1) {
                resolutionFactor = factorVals[i-1];
                break;
            }
        }

        return (int)Math.round(resolutionFactor * frameRateFactor) * 1000;
    }

    public static boolean getDefaultSmallMode(Context context) {
        PackageManager manager = context.getPackageManager();
        if (manager != null) {
            if (manager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)) {
                return false;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                if (manager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
                    return false;
                }
            }
        }

        return context.getResources().getConfiguration().smallestScreenWidthDp < 500;
    }

    public static int getDefaultBitrate(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return getDefaultBitrate(
                prefs.getString(RESOLUTION_PREF_STRING, DEFAULT_RESOLUTION),
                prefs.getString(FPS_PREF_STRING, DEFAULT_FPS));
    }

    public static boolean isAutoRotateEnabled(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(AUTO_ROTATE_PREF_STRING, DEFAULT_AUTO_ROTATE);
    }

    public static void setStretchVideo(Context context, boolean stretch) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putBoolean(STRETCH_PREF_STRING, stretch).apply();
    }

    public static void setAutoRotate(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putBoolean(AUTO_ROTATE_PREF_STRING, enabled).apply();
    }

    public static void setTwoFingerZoom(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putBoolean(TWO_FINGER_ZOOM_PREF_STRING, enabled).apply();
    }

    public static void setButtonFadeOut(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putBoolean(BUTTON_FADE_OUT_PREF_STRING, enabled).apply();
    }

    public static void setGyroAim(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putBoolean(GYRO_AIM_PREF_STRING, enabled).apply();
    }

    static void saveGyroAimParameters(Context context, int sensitivity,
                                      boolean invertVertical, boolean invertHorizontal) {
        sensitivity = Math.max(GYRO_AIM_SENSITIVITY_MIN,
                Math.min(GYRO_AIM_SENSITIVITY_MAX, sensitivity));
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putInt(GYRO_AIM_SENSITIVITY_PREF_STRING, sensitivity)
                .putBoolean(GYRO_AIM_INVERT_VERTICAL_PREF_STRING, invertVertical)
                .putBoolean(GYRO_AIM_INVERT_HORIZONTAL_PREF_STRING, invertHorizontal)
                .apply();
    }

    public static void setGamepadMotionSensorsFallbackToDevice(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putBoolean(GAMEPAD_MOTION_FALLBACK_PREF_STRING, enabled).apply();
    }

    public static void setBitrate(Context context, int bitrateKbps) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putInt(BITRATE_PREF_STRING, bitrateKbps).apply();
    }

    public static int getBitrate(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getInt(BITRATE_PREF_STRING, getDefaultBitrate(context));
    }

    public static int readUiScale(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getInt(UI_SCALE_PREF_STRING, DEFAULT_UI_SCALE);
    }

    public static int clampBrightness(int percent) {
        return Math.max(BRIGHTNESS_MIN, Math.min(BRIGHTNESS_MAX, percent));
    }

    public static void setBrightness(Context context, int percent) {
        percent = clampBrightness(percent);
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putInt(BRIGHTNESS_PREF_STRING, percent).apply();
    }

    public static int getBrightness(Context context) {
        return clampBrightness(PreferenceManager.getDefaultSharedPreferences(context)
                .getInt(BRIGHTNESS_PREF_STRING, DEFAULT_BRIGHTNESS));
    }

    public static int clampAudioDelay(int delayMs) {
        return Math.max(AUDIO_DELAY_MIN, Math.min(AUDIO_DELAY_MAX, delayMs));
    }

    public static void setAudioDelay(Context context, int delayMs) {
        delayMs = clampAudioDelay(delayMs);
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putInt(AUDIO_DELAY_PREF_STRING, delayMs).apply();
    }

    public static int getAudioDelay(Context context) {
        return clampAudioDelay(PreferenceManager.getDefaultSharedPreferences(context)
                .getInt(AUDIO_DELAY_PREF_STRING, DEFAULT_AUDIO_DELAY));
    }

    private static FormatOption getVideoFormatValue(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        String str = prefs.getString(VIDEO_FORMAT_PREF_STRING, DEFAULT_VIDEO_FORMAT);
        if (str.equals("auto")) {
            return FormatOption.AUTO;
        }
        else if (str.equals("forceav1")) {
            return FormatOption.FORCE_AV1;
        }
        else if (str.equals("forceh265")) {
            return FormatOption.FORCE_HEVC;
        }
        else if (str.equals("neverh265")) {
            return FormatOption.FORCE_H264;
        }
        else {
            return FormatOption.AUTO;
        }
    }

    private static int getFramePacingValue(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        if (prefs.contains(LEGACY_DISABLE_FRAME_DROP_PREF_STRING)) {
            boolean legacyNeverDropFrames = prefs.getBoolean(LEGACY_DISABLE_FRAME_DROP_PREF_STRING, false);
            prefs.edit()
                    .remove(LEGACY_DISABLE_FRAME_DROP_PREF_STRING)
                    .putString(FRAME_PACING_PREF_STRING, legacyNeverDropFrames ? "balanced" : "latency")
                    .apply();
        }

        String str = prefs.getString(FRAME_PACING_PREF_STRING, DEFAULT_FRAME_PACING);
        if (str.equals("latency")) {
            return FRAME_PACING_MIN_LATENCY;
        }
        else if (str.equals("balanced")) {
            return FRAME_PACING_BALANCED;
        }
        else if (str.equals("cap-fps")) {
            return FRAME_PACING_CAP_FPS;
        }
        else if (str.equals("smoothness")) {
            return FRAME_PACING_MAX_SMOOTHNESS;
        }
        else {
            return FRAME_PACING_MIN_LATENCY;
        }
    }

    private static AnalogStickForScrolling getAnalogStickForScrollingValue(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        String str = prefs.getString(ANALOG_SCROLLING_PREF_STRING, DEFAULT_ANALOG_STICK_FOR_SCROLLING);
        if (str.equals("right")) {
            return AnalogStickForScrolling.RIGHT;
        }
        else if (str.equals("left")) {
            return AnalogStickForScrolling.LEFT;
        }
        else {
            return AnalogStickForScrolling.NONE;
        }
    }

    public static void resetStreamingSettings(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit()
                .remove(BITRATE_PREF_STRING)
                .remove(BITRATE_PREF_OLD_STRING)
                .remove(METERED_BITRATE_PREF_STRING)
                .remove(LEGACY_RES_FPS_PREF_STRING)
                .remove(RESOLUTION_PREF_STRING)
                .remove(FPS_PREF_STRING)
                .remove(VIDEO_FORMAT_PREF_STRING)
                .remove(ENABLE_HDR_PREF_STRING)
                .remove(FULL_RANGE_PREF_STRING)
                .apply();
    }

    public static void completeLanguagePreferenceMigration(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().putString(LANGUAGE_PREF_STRING, DEFAULT_LANGUAGE).apply();
    }

    public static boolean isShieldAtvFirmwareWithBrokenHdr() {
        return Build.MANUFACTURER.equalsIgnoreCase("NVIDIA") &&
                Build.FINGERPRINT.contains("PPR1.180610.011/4079208_2235.1395");
    }

    public static PreferenceConfiguration readPreferences(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        PreferenceConfiguration config = new PreferenceConfiguration();

        if (prefs.contains(LEGACY_ENABLE_51_SURROUND_PREF_STRING)) {
            if (prefs.getBoolean(LEGACY_ENABLE_51_SURROUND_PREF_STRING, false)) {
                prefs.edit()
                        .remove(LEGACY_ENABLE_51_SURROUND_PREF_STRING)
                        .putString(AUDIO_CONFIG_PREF_STRING, "51")
                        .apply();
            }
        }

        String str = prefs.getString(LEGACY_RES_FPS_PREF_STRING, null);
        if (str != null) {
            if (str.equals("360p30")) {
                config.width = 640;
                config.height = 360;
                config.fps = 30;
            }
            else if (str.equals("360p60")) {
                config.width = 640;
                config.height = 360;
                config.fps = 60;
            }
            else if (str.equals("720p30")) {
                config.width = 1280;
                config.height = 720;
                config.fps = 30;
            }
            else if (str.equals("720p60")) {
                config.width = 1280;
                config.height = 720;
                config.fps = 60;
            }
            else if (str.equals("1080p30")) {
                config.width = 1920;
                config.height = 1080;
                config.fps = 30;
            }
            else if (str.equals("1080p60")) {
                config.width = 1920;
                config.height = 1080;
                config.fps = 60;
            }
            else if (str.equals("4K30")) {
                config.width = 3840;
                config.height = 2160;
                config.fps = 30;
            }
            else if (str.equals("4K60")) {
                config.width = 3840;
                config.height = 2160;
                config.fps = 60;
            }
            else {
                config.width = 1280;
                config.height = 720;
                config.fps = 60;
            }

            prefs.edit()
                    .remove(LEGACY_RES_FPS_PREF_STRING)
                    .putString(RESOLUTION_PREF_STRING, getResolutionString(config.width, config.height))
                    .putString(FPS_PREF_STRING, ""+config.fps)
                    .apply();
        }
        else {
            String resStr = prefs.getString(RESOLUTION_PREF_STRING, PreferenceConfiguration.DEFAULT_RESOLUTION);

            if (!resStr.contains("x")) {
                resStr = PreferenceConfiguration.convertFromLegacyResolutionString(resStr);
                prefs.edit().putString(RESOLUTION_PREF_STRING, resStr).apply();
            }

            config.width = PreferenceConfiguration.getWidthFromResolutionString(resStr);
            config.height = PreferenceConfiguration.getHeightFromResolutionString(resStr);
            String fpsString = prefs.getString(FPS_PREF_STRING, PreferenceConfiguration.DEFAULT_FPS);
            if (FPS_UNLIMITED.equals(fpsString)) {
                config.fps = 0;
            }
            else {
                try {
                    config.fps = Integer.parseInt(fpsString);
                }
                catch (NumberFormatException e) {
                    config.fps = Integer.parseInt(PreferenceConfiguration.DEFAULT_FPS);
                }
            }
        }

        if (!prefs.contains(SMALL_ICONS_PREF_STRING)) {
            prefs.edit().putBoolean(SMALL_ICONS_PREF_STRING, getDefaultSmallMode(context)).apply();
        }

        if (!prefs.contains(GAMEPAD_MOTION_SENSORS_PREF_STRING) && Build.VERSION.SDK_INT == Build.VERSION_CODES.S) {
            prefs.edit().putBoolean(GAMEPAD_MOTION_SENSORS_PREF_STRING, false).apply();
        }

        config.bitrate = prefs.getInt(BITRATE_PREF_STRING, prefs.getInt(BITRATE_PREF_OLD_STRING, 0) * 1000);
        if (config.bitrate == 0) {
            config.bitrate = getDefaultBitrate(context);
            prefs.edit().putInt(BITRATE_PREF_STRING, config.bitrate).apply();
        }

        String audioConfig = prefs.getString(AUDIO_CONFIG_PREF_STRING, DEFAULT_AUDIO_CONFIG);
        if (audioConfig.equals("71")) {
            config.audioConfiguration = MoonBridge.AUDIO_CONFIGURATION_71_SURROUND;
        }
        else if (audioConfig.equals("51")) {
            config.audioConfiguration = MoonBridge.AUDIO_CONFIGURATION_51_SURROUND;
        }
        else  {
            config.audioConfiguration = MoonBridge.AUDIO_CONFIGURATION_STEREO;
        }

        config.videoFormat = getVideoFormatValue(context);
        config.framePacing = getFramePacingValue(context);

        if (!prefs.getBoolean("migrated_language_follow_system", false)) {
            String storedLanguage = prefs.getString(LANGUAGE_PREF_STRING, null);
            if (storedLanguage == null || storedLanguage.equals("zh-CN")) {
                prefs.edit().putString(LANGUAGE_PREF_STRING, DEFAULT_LANGUAGE).apply();
            }
            prefs.edit().putBoolean("migrated_language_follow_system", true).apply();
        }

        config.analogStickForScrolling = getAnalogStickForScrollingValue(context);

        config.deadzonePercentage = prefs.getInt(DEADZONE_PREF_STRING, DEFAULT_DEADZONE);

        config.language = prefs.getString(LANGUAGE_PREF_STRING, DEFAULT_LANGUAGE);
        if (!config.language.equals(DEFAULT_LANGUAGE)
                && !config.language.equals("zh-CN") && !config.language.equals("zh-TW")
                && !config.language.equals("en") && !config.language.equals("de")
                && !config.language.equals("es") && !config.language.equals("fr")
                && !config.language.equals("it") && !config.language.equals("ja")
                && !config.language.equals("ko") && !config.language.equals("nl")
                && !config.language.equals("pl") && !config.language.equals("pt")
                && !config.language.equals("pt-BR") && !config.language.equals("ru")
                && !config.language.equals("uk") && !config.language.equals("vi")) {
            config.language = DEFAULT_LANGUAGE;
            prefs.edit().putString(LANGUAGE_PREF_STRING, config.language).apply();
        }

        config.disableWarnings = prefs.getBoolean(DISABLE_TOASTS_PREF_STRING, DEFAULT_DISABLE_TOASTS);
        config.stretchVideo = prefs.getBoolean(STRETCH_PREF_STRING, DEFAULT_STRETCH);
        config.playHostAudio = prefs.getBoolean(HOST_AUDIO_PREF_STRING, DEFAULT_HOST_AUDIO);
        config.smallIconMode = prefs.getBoolean(SMALL_ICONS_PREF_STRING, getDefaultSmallMode(context));
        config.multiController = prefs.getBoolean(MULTI_CONTROLLER_PREF_STRING, DEFAULT_MULTI_CONTROLLER);
        config.usbDriver = prefs.getBoolean(USB_DRIVER_PREF_SRING, DEFAULT_USB_DRIVER);
        config.enableHdr = prefs.getBoolean(ENABLE_HDR_PREF_STRING, DEFAULT_ENABLE_HDR) && !isShieldAtvFirmwareWithBrokenHdr();
        config.enableYuv444 = prefs.getBoolean(ENABLE_YUV444_PREF_STRING, DEFAULT_ENABLE_YUV444);
        config.enablePip = prefs.getBoolean(ENABLE_PIP_PREF_STRING, DEFAULT_ENABLE_PIP);
        config.autoRotate = prefs.getBoolean(AUTO_ROTATE_PREF_STRING, DEFAULT_AUTO_ROTATE);
        config.twoFingerZoom = prefs.getBoolean(TWO_FINGER_ZOOM_PREF_STRING, DEFAULT_TWO_FINGER_ZOOM);
        config.useTextureView = "texture".equals(prefs.getString(RENDERER_PREF_STRING, "surface"));
        config.enablePerfOverlay = prefs.getBoolean(ENABLE_PERF_OVERLAY_STRING, DEFAULT_ENABLE_PERF_OVERLAY);
        config.bindAllUsb = prefs.getBoolean(BIND_ALL_USB_STRING, DEFAULT_BIND_ALL_USB);
        config.mouseEmulation = prefs.getBoolean(MOUSE_EMULATION_STRING, DEFAULT_MOUSE_EMULATION);
        config.mouseNavButtons = prefs.getBoolean(MOUSE_NAV_BUTTONS_STRING, DEFAULT_MOUSE_NAV_BUTTONS);
        config.vibrateFallbackToDevice = prefs.getBoolean(VIBRATE_FALLBACK_PREF_STRING, DEFAULT_VIBRATE_FALLBACK);
        config.vibrateFallbackToDeviceStrength = prefs.getInt(VIBRATE_FALLBACK_STRENGTH_PREF_STRING, DEFAULT_VIBRATE_FALLBACK_STRENGTH);
        config.flipFaceButtons = prefs.getBoolean(FLIP_FACE_BUTTONS_PREF_STRING, DEFAULT_FLIP_FACE_BUTTONS);
        config.touchscreenTrackpad = DEFAULT_TOUCHSCREEN_TRACKPAD;
        config.enableLatencyToast = prefs.getBoolean(LATENCY_TOAST_PREF_STRING, DEFAULT_LATENCY_TOAST);
        config.absoluteMouseMode = prefs.getBoolean(ABSOLUTE_MOUSE_MODE_PREF_STRING, DEFAULT_ABSOLUTE_MOUSE_MODE);
        config.buttonFadeOut = prefs.getBoolean(BUTTON_FADE_OUT_PREF_STRING, DEFAULT_BUTTON_FADE_OUT);
        config.volumeSync = prefs.getBoolean(VOLUME_SYNC_PREF_STRING, DEFAULT_VOLUME_SYNC);
        config.enableAudioFx = prefs.getBoolean(ENABLE_AUDIO_FX_PREF_STRING, DEFAULT_ENABLE_AUDIO_FX);
        config.floatAudio = prefs.getBoolean(FLOAT_AUDIO_PREF_STRING, DEFAULT_FLOAT_AUDIO);
        int audioDelay = prefs.getInt(AUDIO_DELAY_PREF_STRING, DEFAULT_AUDIO_DELAY);
        if (audioDelay < AUDIO_DELAY_MIN || audioDelay > AUDIO_DELAY_MAX) {
            audioDelay = clampAudioDelay(audioDelay);
            prefs.edit().putInt(AUDIO_DELAY_PREF_STRING, audioDelay).apply();
        }
        config.audioDelay = audioDelay;

        config.meteredBitrate = prefs.getInt(METERED_BITRATE_PREF_STRING, 0);
        if (config.meteredBitrate < 0 || config.meteredBitrate > 1000000) {
            config.meteredBitrate = 0;
            prefs.edit().putInt(METERED_BITRATE_PREF_STRING, 0).apply();
        }
        config.reduceRefreshRate = prefs.getBoolean(REDUCE_REFRESH_RATE_PREF_STRING, DEFAULT_REDUCE_REFRESH_RATE);
        config.fullRange = prefs.getBoolean(FULL_RANGE_PREF_STRING, DEFAULT_FULL_RANGE);
        config.gamepadTouchpadAsMouse = prefs.getBoolean(GAMEPAD_TOUCHPAD_AS_MOUSE_PREF_STRING, DEFAULT_GAMEPAD_TOUCHPAD_AS_MOUSE);
        config.gamepadMotionSensors = prefs.getBoolean(GAMEPAD_MOTION_SENSORS_PREF_STRING, DEFAULT_GAMEPAD_MOTION_SENSORS);
        config.gamepadMotionSensorsFallbackToDevice = prefs.getBoolean(GAMEPAD_MOTION_FALLBACK_PREF_STRING, DEFAULT_GAMEPAD_MOTION_FALLBACK);
        config.gyroAim = prefs.getBoolean(GYRO_AIM_PREF_STRING, DEFAULT_GYRO_AIM);

        int gyroAimSensitivity = prefs.getInt(GYRO_AIM_SENSITIVITY_PREF_STRING,
                DEFAULT_GYRO_AIM_SENSITIVITY);
        if (gyroAimSensitivity < GYRO_AIM_SENSITIVITY_MIN
                || gyroAimSensitivity > GYRO_AIM_SENSITIVITY_MAX) {
            gyroAimSensitivity = Math.max(GYRO_AIM_SENSITIVITY_MIN,
                    Math.min(GYRO_AIM_SENSITIVITY_MAX, gyroAimSensitivity));
            prefs.edit().putInt(GYRO_AIM_SENSITIVITY_PREF_STRING, gyroAimSensitivity).apply();
        }
        config.gyroAimSensitivity = gyroAimSensitivity;
        config.gyroAimInvertVertical = prefs.getBoolean(GYRO_AIM_INVERT_VERTICAL_PREF_STRING,
                DEFAULT_GYRO_AIM_INVERT_VERTICAL);
        config.gyroAimInvertHorizontal = prefs.getBoolean(GYRO_AIM_INVERT_HORIZONTAL_PREF_STRING,
                DEFAULT_GYRO_AIM_INVERT_HORIZONTAL);

        // Gyro aim and simulated gamepad motion sensors share the device
        // gyroscope, so they must never be active at the same time. Enforce
        // the exclusion here so every code path observes a consistent state.
        if (config.gyroAim && config.gamepadMotionSensorsFallbackToDevice) {
            config.gamepadMotionSensorsFallbackToDevice = false;
            prefs.edit().putBoolean(GAMEPAD_MOTION_FALLBACK_PREF_STRING, false).apply();
        }

        config.uiScale = prefs.getInt(UI_SCALE_PREF_STRING, DEFAULT_UI_SCALE);
        config.brightness = clampBrightness(prefs.getInt(BRIGHTNESS_PREF_STRING, DEFAULT_BRIGHTNESS));
        config.menuStyle = prefs.getString(MENU_STYLE_PREF_STRING, DEFAULT_MENU_STYLE);
        config.floatingBallSize = prefs.getInt(FLOATING_BALL_SIZE_PREF_STRING, DEFAULT_FLOATING_BALL_SIZE);
        config.floatingBallImage = prefs.getString(FLOATING_BALL_IMAGE_PREF_STRING, "");
        config.screenOffAction = prefs.getString(SCREEN_OFF_ACTION_PREF_STRING, DEFAULT_SCREEN_OFF_ACTION);
        config.enableSops = prefs.getBoolean(ENABLE_SOPS_PREF_STRING, DEFAULT_ENABLE_SOPS);
        config.enableFullEncryption = prefs.getBoolean(ENABLE_FULL_ENCRYPTION_PREF_STRING, DEFAULT_ENABLE_FULL_ENCRYPTION);
        config.customResolution = prefs.getString(CUSTOM_RESOLUTION_PREF_STRING, DEFAULT_CUSTOM_RESOLUTION);

        config.enableSimplifyPerfOverlay = false;

        return config;
    }
}
