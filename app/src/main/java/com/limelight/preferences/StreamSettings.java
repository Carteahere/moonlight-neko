package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaCodecInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.app.Activity;
import android.os.Handler;
import android.os.Vibrator;
import android.provider.OpenableColumns;
import android.text.Html;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;
import android.preference.CheckBoxPreference;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceFragment;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.util.DisplayMetrics;
import android.util.Range;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.limelight.Game;
import com.limelight.LimeLog;
import com.limelight.PcView;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.config.PageConfigController;
import com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper;
import com.limelight.binding.video.MediaCodecHelper;
import com.limelight.utils.AppIconHelper;
import com.limelight.utils.DebugLogger;
import com.limelight.utils.Dialog;
import com.limelight.utils.QrShareHelper;
import com.limelight.utils.SpinnerDialog;
import com.limelight.utils.UiHelper;
import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class StreamSettings extends Activity implements SettingsCategoriesFragment.OnCategorySelectedListener {

    public static final String EXTRA_LAUNCH_ORIENTATION = "launch_orientation";

    static final String CATEGORY_UI_SETTINGS = "category_ui_settings";
    static final String CATEGORY_VIDEO_SETTINGS = "category_basic_settings";
    static final String CATEGORY_AUDIO_SETTINGS = "category_audio_settings";
    static final String CATEGORY_GAMEPAD_SETTINGS = "category_gamepad_settings";
    static final String CATEGORY_INPUT_SETTINGS = "category_input_settings";
    static final String CATEGORY_ADVANCED_SETTINGS = "category_advanced_settings";
    static final String CATEGORY_BACKUP_SETTINGS = "category_backup_settings";
    static final String CATEGORY_ABOUT_SETTINGS = "category_about_settings";

    static final String[] CATEGORY_KEYS = {
            CATEGORY_UI_SETTINGS,
            CATEGORY_VIDEO_SETTINGS,
            CATEGORY_AUDIO_SETTINGS,
            CATEGORY_GAMEPAD_SETTINGS,
            CATEGORY_INPUT_SETTINGS,
            CATEGORY_ADVANCED_SETTINGS,
            CATEGORY_BACKUP_SETTINGS,
            CATEGORY_ABOUT_SETTINGS
    };

    static int getCategoryTitleRes(String categoryKey) {
        if (CATEGORY_UI_SETTINGS.equals(categoryKey)) {
            return R.string.category_ui_settings;
        }
        else if (CATEGORY_VIDEO_SETTINGS.equals(categoryKey)) {
            return R.string.category_video_settings;
        }
        else if (CATEGORY_AUDIO_SETTINGS.equals(categoryKey)) {
            return R.string.category_audio_settings;
        }
        else if (CATEGORY_GAMEPAD_SETTINGS.equals(categoryKey)) {
            return R.string.category_gamepad_settings;
        }
        else if (CATEGORY_INPUT_SETTINGS.equals(categoryKey)) {
            return R.string.category_input_settings;
        }
        else if (CATEGORY_ADVANCED_SETTINGS.equals(categoryKey)) {
            return R.string.category_advanced_settings;
        }
        else if (CATEGORY_BACKUP_SETTINGS.equals(categoryKey)) {
            return R.string.category_backup_settings;
        }
        else if (CATEGORY_ABOUT_SETTINGS.equals(categoryKey)) {
            return R.string.category_about_settings;
        }
        return R.string.settings_title;
    }

    private static final String STATE_CURRENT_CATEGORY = "current_category";

    private PreferenceConfiguration previousPrefs;
    private int previousDisplayPixelCount;
    private boolean twoPaneMode;
    private String currentCategory;

    static DisplayCutout displayCutoutP;

    boolean isTwoPaneMode() {
        return twoPaneMode;
    }

    @Override
    public void onCategorySelected(String categoryKey) {
        onCategorySelected(categoryKey, null);
    }

    @Override
    public void onCategorySelected(String categoryKey, String preferenceKey) {
        currentCategory = categoryKey;
        if (twoPaneMode) {
            SettingsCategoriesFragment categoriesFragment =
                    (SettingsCategoriesFragment) getFragmentManager().findFragmentById(R.id.stream_settings);
            if (categoriesFragment != null) {
                categoriesFragment.setSelectedCategory(categoryKey);
            }
            getFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.settings_fade_in, R.anim.settings_fade_out)
                    .replace(R.id.settings_detail_container,
                            SettingsFragment.newInstance(categoryKey, preferenceKey))
                    .commitAllowingStateLoss();
        }
        else {
            getFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.settings_slide_in_right, R.anim.settings_slide_out_left)
                    .replace(R.id.stream_settings,
                            SettingsFragment.newInstance(categoryKey, preferenceKey))
                    .commitAllowingStateLoss();
        }
    }

    void navigateBackToCategories() {
        currentCategory = null;
        if (twoPaneMode) {
            reloadSettings();
            return;
        }
        getFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.settings_slide_in_left, R.anim.settings_slide_out_right)
                .replace(R.id.stream_settings, SettingsCategoriesFragment.newInstance(null))
                .commitAllowingStateLoss();
    }

    void reloadSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Display.Mode mode = getWindowManager().getDefaultDisplay().getMode();
            previousDisplayPixelCount = mode.getPhysicalWidth() * mode.getPhysicalHeight();
        }
        android.app.FragmentManager fragmentManager = getFragmentManager();
        android.app.FragmentTransaction transaction = fragmentManager.beginTransaction();
        if (twoPaneMode) {
            android.app.Fragment detailFragment = currentCategory == null
                    ? new SettingsDetailPlaceholderFragment()
                    : SettingsFragment.newInstance(currentCategory);
            transaction.replace(R.id.stream_settings, SettingsCategoriesFragment.newInstance(currentCategory));
            transaction.replace(R.id.settings_detail_container, detailFragment);
        }
        else {
            android.app.Fragment staleDetail = fragmentManager.findFragmentById(R.id.settings_detail_container);
            if (staleDetail != null) {
                transaction.remove(staleDetail);
            }
            android.app.Fragment fragment = currentCategory == null
                    ? SettingsCategoriesFragment.newInstance(null)
                    : SettingsFragment.newInstance(currentCategory);
            transaction.replace(R.id.stream_settings, fragment);
        }
        transaction.commitAllowingStateLoss();
        fragmentManager.executePendingTransactions();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CURRENT_CATEGORY, currentCategory);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (savedInstanceState != null) {
            currentCategory = savedInstanceState.getString(STATE_CURRENT_CATEGORY);
        }

        StreamConfigManager.ensureInitialized(this);
        previousPrefs = PreferenceConfiguration.readPreferences(this);

        UiHelper.setLocale(this);

        // 自动旋转开启时按启动方（主界面）的实际方向先定向，避免首帧闪跳；
        // 窗口附着后切回 SENSOR 跟随传感器（不包含 180° 倒置）
        if (PreferenceConfiguration.isAutoRotateEnabled(this)) {
            int launchOrientation = getIntent().getIntExtra(EXTRA_LAUNCH_ORIENTATION, 0);
            if (launchOrientation == Configuration.ORIENTATION_LANDSCAPE) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
            else if (launchOrientation == Configuration.ORIENTATION_PORTRAIT) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
            }
            else {
                int rotation = getWindowManager().getDefaultDisplay().getRotation();
                if (rotation == android.view.Surface.ROTATION_90
                        || rotation == android.view.Surface.ROTATION_270) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                }
                else {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
                }
            }
        }

        twoPaneMode = getResources().getBoolean(R.bool.settings_two_pane);
        setContentView(twoPaneMode
                ? R.layout.activity_stream_settings_two_pane
                : R.layout.activity_stream_settings);

        UiHelper.notifyNewRootView(this);
        reloadSettings();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override
                        public void onBackInvoked() {
                            handleBackPressed();
                        }
                    });
        }
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();

        // 首帧已按启动方向呈现，切回 SENSOR 跟随传感器（不包含 180° 倒置）；
        // 自动旋转关闭时恢复系统默认，避免被清单中的 behind 固定方向
        if (PreferenceConfiguration.isAutoRotateEnabled(this)) {
            if (getRequestedOrientation() != ActivityInfo.SCREEN_ORIENTATION_SENSOR) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
            }
        }
        else if (getRequestedOrientation() == ActivityInfo.SCREEN_ORIENTATION_BEHIND) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        }

        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
            WindowInsets insets = getWindow().getDecorView().getRootWindowInsets();
            if (insets != null) {
                displayCutoutP = insets.getDisplayCutout();
            }
        }

    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        boolean newTwoPaneMode = getResources().getBoolean(R.bool.settings_two_pane);
        if (newTwoPaneMode != twoPaneMode) {
            recreate();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Display.Mode mode = getWindowManager().getDefaultDisplay().getMode();

            if (mode.getPhysicalWidth() * mode.getPhysicalHeight() != previousDisplayPixelCount) {
                reloadSettings();
            }
        }
    }

    @Override
    public void onBackPressed() {
        handleBackPressed();
    }

    private void handleBackPressed() {
        if (!twoPaneMode && currentCategory != null) {
            navigateBackToCategories();
            return;
        }

        finish();

        PreferenceConfiguration newPrefs = PreferenceConfiguration.readPreferences(this);
        if (!newPrefs.language.equals(previousPrefs.language)
                || newPrefs.uiScale != previousPrefs.uiScale
                || newPrefs.autoRotate != previousPrefs.autoRotate) {
            Intent intent = new Intent(this, PcView.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent, null);
        }
    }

    public static class SettingsFragment extends PreferenceFragment {

        private static final String ARG_CATEGORY = "category_key";
        private static final String ARG_TARGET_PREFERENCE = "target_preference_key";
        private String pendingScrollPreferenceKey;

        public static SettingsFragment newInstance(String categoryKey) {
            return newInstance(categoryKey, null);
        }

        public static SettingsFragment newInstance(String categoryKey, String targetPreferenceKey) {
            SettingsFragment fragment = new SettingsFragment();
            Bundle args = new Bundle();
            args.putString(ARG_CATEGORY, categoryKey);
            if (targetPreferenceKey != null) {
                args.putString(ARG_TARGET_PREFERENCE, targetPreferenceKey);
            }
            fragment.setArguments(args);
            return fragment;
        }

        private String getCategoryKey() {
            Bundle args = getArguments();
            return args != null ? args.getString(ARG_CATEGORY) : null;
        }

        private String getTargetPreferenceKey() {
            Bundle args = getArguments();
            return args != null ? args.getString(ARG_TARGET_PREFERENCE) : null;
        }

        private int countPreferences(PreferenceGroup group) {
            int count = 0;
            for (int i = 0; i < group.getPreferenceCount(); i++) {
                Preference preference = group.getPreference(i);
                count++;
                if (preference instanceof PreferenceGroup) {
                    count += countPreferences((PreferenceGroup) preference);
                }
            }
            return count;
        }

        private int findPreferencePosition(PreferenceGroup group, String key, int offset) {
            for (int i = 0; i < group.getPreferenceCount(); i++) {
                Preference preference = group.getPreference(i);
                if (key.equals(preference.getKey())) {
                    return offset;
                }
                offset++;
                if (preference instanceof PreferenceGroup) {
                    int found = findPreferencePosition((PreferenceGroup) preference, key, offset);
                    if (found >= 0) {
                        return found;
                    }
                    offset += countPreferences((PreferenceGroup) preference);
                }
            }
            return -1;
        }

        private android.widget.ListView findListView(View root) {
            if (root instanceof android.widget.ListView) {
                return (android.widget.ListView) root;
            }
            if (root instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) root;
                for (int i = 0; i < group.getChildCount(); i++) {
                    android.widget.ListView found = findListView(group.getChildAt(i));
                    if (found != null) {
                        return found;
                    }
                }
            }
            return null;
        }

        private void scrollToPendingPreference() {
            if (pendingScrollPreferenceKey == null) {
                return;
            }
            final String targetKey = pendingScrollPreferenceKey;
            pendingScrollPreferenceKey = null;
            final PreferenceScreen screen = getPreferenceScreen();
            final android.widget.ListView listView = findListView(getView());
            if (screen == null || listView == null) {
                return;
            }
            final int position = findPreferencePosition(screen, targetKey, 0);
            if (position >= 0) {
                listView.post(new Runnable() {
                    @Override
                    public void run() {
                        listView.setSelection(position);
                    }
                });
            }
        }

        private void filterToCategory(String categoryKey) {
            PreferenceScreen screen = getPreferenceScreen();
            if (screen == null) {
                return;
            }
            List<Preference> toRemove = new ArrayList<Preference>();
            for (int i = 0; i < screen.getPreferenceCount(); i++) {
                Preference preference = screen.getPreference(i);
                if (preference instanceof PreferenceCategory && categoryKey.equals(preference.getKey())) {
                    preference.setTitle(null);
                    preference.setLayoutResource(R.layout.preference_category_hidden);
                }
                else {
                    toRemove.add(preference);
                }
            }
            for (Preference preference : toRemove) {
                screen.removePreference(preference);
            }
        }

        private int assignOriginalOrder(PreferenceGroup group, int order) {
            int count = group.getPreferenceCount();
            for (int i = 0; i < count; i++) {
                Preference preference = group.getPreference(i);
                preference.setOrder(order++);
                if (preference instanceof PreferenceGroup) {
                    order = assignOriginalOrder((PreferenceGroup) preference, order);
                }
            }
            return order;
        }

        private int nativeResolutionStartIndex = Integer.MAX_VALUE;
        private boolean nativeFramerateShown = false;

        private String pendingExportJson = null;
        private List<String> pendingExportConfigNames = null;
        private List<Long> pendingExportConfigIds = null;
        private boolean pendingExportExtras = false;
        private AlertDialog configManagementDialog;
        private AlertDialog streamConfigManagementDialog;
        private Preference floatingBallImagePreference;
        private Bitmap pendingCustomIcon;
        private static final int REQUEST_EXPORT = 1;
        private static final int REQUEST_IMPORT = 2;
        private static final int REQUEST_BALL_IMAGE = 4;
        private static final int REQUEST_EXPORT_LOG = 5;
        private static final int REQUEST_WALLPAPER_IMAGE = 6;
        private static final int REQUEST_ICON = 7;
        private static final String EXPORT_LAST_SAVED = "backup_export_last_saved";
        private static final String EXPORT_LAST_MOONLIGHT = "backup_export_last_moonlight";
        private static final String EXPORT_LAST_EXTRAS = "backup_export_last_extras";
        private static final String EXPORT_LAST_CONFIG_IDS = "backup_export_last_config_ids";

        private void setValue(String preferenceKey, String value) {
            ListPreference pref = (ListPreference) findPreference(preferenceKey);

            pref.setValue(value);
        }

        // The legacy preference framework ignores check state changes made on
        // other preferences while a preference change callback is still being
        // dispatched, so the mutual exclusion between gyro aim and simulated
        // gamepad motion sensors is applied with a small delay instead.
        private void postUncheckPreference(final String key) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    Preference pref = findPreference(key);
                    if (pref instanceof CheckBoxPreference) {
                        ((CheckBoxPreference) pref).setChecked(false);
                    }
                }
            }, 50);
        }

        private void syncGyroAimExclusionUi() {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
            boolean gyroAim = prefs.getBoolean("checkbox_gyro_aim", false);
            boolean motionFallback = prefs.getBoolean("checkbox_gamepad_motion_fallback",
                    PreferenceConfiguration.DEFAULT_GAMEPAD_MOTION_FALLBACK);

            if (gyroAim == motionFallback) {
                // Persisted state violates the exclusion (can happen with
                // configs imported from backups); fix the stored values and
                // let the caller refresh the checkboxes accordingly.
                if (gyroAim) {
                    motionFallback = false;
                    prefs.edit().putBoolean("checkbox_gamepad_motion_fallback", false).apply();
                }
                else {
                    gyroAim = false;
                    prefs.edit().putBoolean("checkbox_gyro_aim", false).apply();
                }
            }

            Preference gyroAimPref = findPreference("checkbox_gyro_aim");
            if (gyroAimPref instanceof CheckBoxPreference) {
                ((CheckBoxPreference) gyroAimPref).setChecked(gyroAim);
            }
            Preference motionFallbackPref = findPreference("checkbox_gamepad_motion_fallback");
            if (motionFallbackPref instanceof CheckBoxPreference) {
                ((CheckBoxPreference) motionFallbackPref).setChecked(motionFallback);
            }
        }

        @Override
        public void onResume() {
            super.onResume();

            syncGyroAimExclusionUi();
            scrollToPendingPreference();
        }

        private void appendPreferenceEntry(ListPreference pref, String newEntryName, String newEntryValue) {
            CharSequence[] newEntries = Arrays.copyOf(pref.getEntries(), pref.getEntries().length + 1);
            CharSequence[] newValues = Arrays.copyOf(pref.getEntryValues(), pref.getEntryValues().length + 1);

            newEntries[newEntries.length - 1] = newEntryName;
            newValues[newValues.length - 1] = newEntryValue;

            pref.setEntries(newEntries);
            pref.setEntryValues(newValues);
        }

        private void addNativeResolutionEntry(int nativeWidth, int nativeHeight, boolean insetsRemoved, boolean portrait) {
            ListPreference pref = (ListPreference) findPreference(PreferenceConfiguration.RESOLUTION_PREF_STRING);

            String newName;

            if (insetsRemoved) {
                newName = getResources().getString(R.string.resolution_prefix_native_fullscreen);
            }
            else {
                newName = getResources().getString(R.string.resolution_prefix_native);
            }

            if (PreferenceConfiguration.isSquarishScreen(nativeWidth, nativeHeight)) {
                if (portrait) {
                    newName += " " + getResources().getString(R.string.resolution_prefix_native_portrait);
                }
                else {
                    newName += " " + getResources().getString(R.string.resolution_prefix_native_landscape);
                }
            }

            newName += " ("+nativeWidth+"x"+nativeHeight+")";

            String newValue = nativeWidth+"x"+nativeHeight;

            for (CharSequence value : pref.getEntryValues()) {
                if (newValue.equals(value.toString())) {
                    return;
                }
            }

            if (pref.getEntryValues().length < nativeResolutionStartIndex) {
                nativeResolutionStartIndex = pref.getEntryValues().length;
            }
            appendPreferenceEntry(pref, newName, newValue);
        }

        private void addNativeResolutionEntries(int nativeWidth, int nativeHeight, boolean insetsRemoved) {
            if (PreferenceConfiguration.isSquarishScreen(nativeWidth, nativeHeight)) {
                addNativeResolutionEntry(nativeHeight, nativeWidth, insetsRemoved, true);
            }
            addNativeResolutionEntry(nativeWidth, nativeHeight, insetsRemoved, false);
        }

        private void addNativeFrameRateEntry(float framerate) {
            int frameRateRounded = Math.round(framerate);
            if (frameRateRounded == 0) {
                return;
            }

            ListPreference pref = (ListPreference) findPreference(PreferenceConfiguration.FPS_PREF_STRING);
            String fpsValue = Integer.toString(frameRateRounded);
            String fpsName = getResources().getString(R.string.resolution_prefix_native) +
                    " (" + fpsValue + " " + getResources().getString(R.string.fps_suffix_fps) + ")";

            for (CharSequence value : pref.getEntryValues()) {
                if (fpsValue.equals(value.toString())) {
                    nativeFramerateShown = false;
                    return;
                }
            }

            appendPreferenceEntry(pref, fpsName, fpsValue);
            nativeFramerateShown = true;
        }

        private void removeValue(String preferenceKey, String value, Runnable onMatched) {
            int matchingCount = 0;

            ListPreference pref = (ListPreference) findPreference(preferenceKey);

            for (CharSequence seq : pref.getEntryValues()) {
                if (seq.toString().equalsIgnoreCase(value)) {
                    matchingCount++;
                }
            }

            CharSequence[] entries = new CharSequence[pref.getEntries().length-matchingCount];
            CharSequence[] entryValues = new CharSequence[pref.getEntryValues().length-matchingCount];
            int outIndex = 0;
            for (int i = 0; i < pref.getEntryValues().length; i++) {
                if (pref.getEntryValues()[i].toString().equalsIgnoreCase(value)) {
                    continue;
                }

                entries[outIndex] = pref.getEntries()[i];
                entryValues[outIndex] = pref.getEntryValues()[i];
                outIndex++;
            }

            if (pref.getValue().equalsIgnoreCase(value)) {
                onMatched.run();
            }

            pref.setEntries(entries);
            pref.setEntryValues(entryValues);
        }

        @Override
        public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
            View listView = super.onCreateView(inflater, container, savedInstanceState);
            final String categoryKey = getCategoryKey();
            if (categoryKey == null) {
                UiHelper.applyStatusBarPadding(listView);
                return listView;
            }

            LinearLayout root = (LinearLayout) inflater.inflate(
                    R.layout.fragment_settings_detail, container, false);
            ViewGroup headerContainer = (ViewGroup) root.findViewById(R.id.settings_detail_header);
            View header = inflater.inflate(R.layout.preference_header_back, headerContainer, false);
            TextView headerTitle = (TextView) header.findViewById(R.id.settings_header_title);
            headerTitle.setText(getCategoryTitleRes(categoryKey));
            View backButton = header.findViewById(R.id.settings_header_back);
            Activity activity = getActivity();
            if (activity instanceof StreamSettings && ((StreamSettings) activity).isTwoPaneMode()) {
                backButton.setVisibility(View.GONE);
                headerTitle.setPadding(dpToPx(12), 0, 0, 0);
            }
            else {
                backButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Activity currentActivity = getActivity();
                        if (currentActivity instanceof StreamSettings) {
                            ((StreamSettings) currentActivity).navigateBackToCategories();
                        }
                    }
                });
            }
            headerContainer.addView(header);

            ViewGroup parent = (ViewGroup) listView.getParent();
            if (parent != null) {
                parent.removeView(listView);
            }
            root.addView(listView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            UiHelper.applyStatusBarPadding(root);
            return root;
        }

        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            pendingScrollPreferenceKey = getTargetPreferenceKey();

            addPreferencesFromResource(R.xml.preferences);
            floatingBallImagePreference = findPreference("floating_ball_image");

            Preference languagePreference = findPreference("list_languages");
            if (languagePreference != null) {
                languagePreference.setTitle("Language");
                languagePreference.setSummary(R.string.summary_language_list);
            }

            Intent settingsIntent = getActivity().getIntent();
            final int pendingUiScaleOld = settingsIntent.getIntExtra("ui_scale_confirm_old", Integer.MIN_VALUE);
            if (pendingUiScaleOld != Integer.MIN_VALUE) {
                settingsIntent.removeExtra("ui_scale_confirm_old");
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        Preference scalePreference = findPreference("seekbar_ui_scale");
                        if (scalePreference != null) {
                            showUiScaleConfirmDialog(scalePreference, pendingUiScaleOld);
                        }
                    }
                }, 300);
            }

            ListPreference resolutionPreference = (ListPreference) findPreference(PreferenceConfiguration.RESOLUTION_PREF_STRING);
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getActivity());
            String customResolution = preferences.getString("custom_resolution", "");
            if (customResolution.contains("x")) {
                boolean found = false;
                for (CharSequence value : resolutionPreference.getEntryValues()) {
                    if (customResolution.contentEquals(value)) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    String[] parts = customResolution.split("x");
                    if (parts.length == 2) {
                        appendPreferenceEntry(resolutionPreference,
                                getString(R.string.resolution_custom_entry, parts[0], parts[1]),
                                customResolution);
                    }
                }
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    getActivity().getPackageManager().hasSystemFeature("com.nvidia.feature.shield")) {
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_input_settings");
                category.removePreference(findPreference("checkbox_absolute_mouse_mode"));
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_gamepad_settings");
                category.removePreference(findPreference("checkbox_gamepad_motion_sensors"));
            }

            if (!getActivity().getPackageManager().hasSystemFeature(PackageManager.FEATURE_SENSOR_ACCELEROMETER) &&
                    !getActivity().getPackageManager().hasSystemFeature(PackageManager.FEATURE_SENSOR_GYROSCOPE)) {
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_gamepad_settings");
                category.removePreference(findPreference("checkbox_gamepad_motion_fallback"));
            }

            if (!getActivity().getPackageManager().hasSystemFeature(PackageManager.FEATURE_SENSOR_GYROSCOPE)) {
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_gamepad_settings");
                category.removePreference(findPreference("checkbox_gyro_aim"));
                Preference gyroAimParameters = findPreference("gyro_aim_parameters");
                if (gyroAimParameters != null) {
                    category.removePreference(gyroAimParameters);
                }
            }

            if (!getActivity().getPackageManager().hasSystemFeature(PackageManager.FEATURE_USB_HOST)) {
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_gamepad_settings");
                category.removePreference(findPreference("checkbox_usb_bind_all"));
                category.removePreference(findPreference("checkbox_usb_driver"));
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    !getActivity().getPackageManager().hasSystemFeature("android.software.picture_in_picture") ||
                    getActivity().getPackageManager().hasSystemFeature("com.amazon.software.fireos")) {
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_ui_settings");
                category.removePreference(findPreference("checkbox_enable_pip"));
            }

            PreferenceCategory category_gamepad_settings =
                    (PreferenceCategory) findPreference("category_gamepad_settings");
            if (!((Vibrator)getActivity().getSystemService(Context.VIBRATOR_SERVICE)).hasVibrator()) {
                category_gamepad_settings.removePreference(findPreference("checkbox_vibrate_fallback"));
                category_gamepad_settings.removePreference(findPreference("seekbar_vibrate_fallback_strength"));
            }
            else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    !((Vibrator)getActivity().getSystemService(Context.VIBRATOR_SERVICE)).hasAmplitudeControl() ) {
                category_gamepad_settings.removePreference(findPreference("seekbar_vibrate_fallback_strength"));
            }

            Display display = getActivity().getWindowManager().getDefaultDisplay();
            float maxSupportedFps = display.getRefreshRate();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                int maxSupportedResW = 0;

                boolean hasInsets = false;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    DisplayCutout cutout;

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cutout = display.getCutout();
                    }
                    else {
                        cutout = displayCutoutP;
                    }

                    if (cutout != null) {
                        int widthInsets = cutout.getSafeInsetLeft() + cutout.getSafeInsetRight();
                        int heightInsets = cutout.getSafeInsetBottom() + cutout.getSafeInsetTop();

                        if (widthInsets != 0 || heightInsets != 0) {
                            DisplayMetrics metrics = new DisplayMetrics();
                            display.getRealMetrics(metrics);

                            int width = Math.max(metrics.widthPixels - widthInsets, metrics.heightPixels - heightInsets);
                            int height = Math.min(metrics.widthPixels - widthInsets, metrics.heightPixels - heightInsets);

                            addNativeResolutionEntries(width, height, false);
                            hasInsets = true;
                        }
                    }
                }

                for (Display.Mode candidate : display.getSupportedModes()) {

                    int width = Math.max(candidate.getPhysicalWidth(), candidate.getPhysicalHeight());
                    int height = Math.min(candidate.getPhysicalWidth(), candidate.getPhysicalHeight());

                    if (!getActivity().getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEVISION) ||
                            (width > 3840 || height > 2160)) {
                        addNativeResolutionEntries(width, height, hasInsets);
                    }

                    if ((width >= 3840 || height >= 2160) && maxSupportedResW < 3840) {
                        maxSupportedResW = 3840;
                    }
                    else if ((width >= 2560 || height >= 1440) && maxSupportedResW < 2560) {
                        maxSupportedResW = 2560;
                    }
                    else if ((width >= 1920 || height >= 1080) && maxSupportedResW < 1920) {
                        maxSupportedResW = 1920;
                    }

                    if (candidate.getRefreshRate() > maxSupportedFps) {
                        maxSupportedFps = candidate.getRefreshRate();
                    }
                }

                MediaCodecHelper.initialize(getActivity(), GlPreferences.readPreferences(getActivity()).glRenderer);

                MediaCodecInfo avcDecoder = MediaCodecHelper.findProbableSafeDecoder("video/avc", -1);
                MediaCodecInfo hevcDecoder = MediaCodecHelper.findProbableSafeDecoder("video/hevc", -1);

                if (avcDecoder != null) {
                    Range<Integer> avcWidthRange = avcDecoder.getCapabilitiesForType("video/avc").getVideoCapabilities().getSupportedWidths();

                    LimeLog.info("AVC supported width range: "+avcWidthRange.getLower()+" - "+avcWidthRange.getUpper());

                    if (avcWidthRange.contains(1280)) {
                        if (avcWidthRange.contains(3840) && maxSupportedResW < 3840) {
                            maxSupportedResW = 3840;
                        }
                        else if (avcWidthRange.contains(1920) && maxSupportedResW < 1920) {
                            maxSupportedResW = 1920;
                        }
                        else if (maxSupportedResW < 1280) {
                            maxSupportedResW = 1280;
                        }
                    }
                }

                if (hevcDecoder != null) {
                    Range<Integer> hevcWidthRange = hevcDecoder.getCapabilitiesForType("video/hevc").getVideoCapabilities().getSupportedWidths();

                    LimeLog.info("HEVC supported width range: "+hevcWidthRange.getLower()+" - "+hevcWidthRange.getUpper());

                    if (hevcWidthRange.contains(1280)) {
                        if (hevcWidthRange.contains(3840) && maxSupportedResW < 3840) {
                            maxSupportedResW = 3840;
                        }
                        else if (hevcWidthRange.contains(1920) && maxSupportedResW < 1920) {
                            maxSupportedResW = 1920;
                        }
                        else if (maxSupportedResW < 1280) {
                            maxSupportedResW = 1280;
                        }
                    }
                }

                LimeLog.info("Maximum resolution slot: "+maxSupportedResW);

                if (maxSupportedResW != 0) {
                    if (maxSupportedResW < 3840) {
                        removeValue(PreferenceConfiguration.RESOLUTION_PREF_STRING, PreferenceConfiguration.RES_4K, new Runnable() {
                            @Override
                            public void run() {
                                setValue(PreferenceConfiguration.RESOLUTION_PREF_STRING, PreferenceConfiguration.RES_1440P);
                            }
                        });
                    }
                    if (maxSupportedResW < 2560) {
                        removeValue(PreferenceConfiguration.RESOLUTION_PREF_STRING, PreferenceConfiguration.RES_1440P, new Runnable() {
                            @Override
                            public void run() {
                                setValue(PreferenceConfiguration.RESOLUTION_PREF_STRING, PreferenceConfiguration.RES_1080P);
                            }
                        });
                    }
                    if (maxSupportedResW < 1920) {
                        removeValue(PreferenceConfiguration.RESOLUTION_PREF_STRING, PreferenceConfiguration.RES_1080P, new Runnable() {
                            @Override
                            public void run() {
                                setValue(PreferenceConfiguration.RESOLUTION_PREF_STRING, PreferenceConfiguration.RES_720P);
                            }
                        });
                    }
                }
            }
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                DisplayMetrics metrics = new DisplayMetrics();
                display.getRealMetrics(metrics);
                int width = Math.max(metrics.widthPixels, metrics.heightPixels);
                int height = Math.min(metrics.widthPixels, metrics.heightPixels);
                addNativeResolutionEntries(width, height, false);
            }
            else {
                try {
                    Method getRawHeightFunc = Display.class.getMethod("getRawHeight");
                    Method getRawWidthFunc = Display.class.getMethod("getRawWidth");
                    int width = (Integer) getRawWidthFunc.invoke(display);
                    int height = (Integer) getRawHeightFunc.invoke(display);
                    addNativeResolutionEntries(Math.max(width, height), Math.min(width, height), false);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            addNativeFrameRateEntry(maxSupportedFps);

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
                LimeLog.info("Excluding 7.1 surround sound option based on OS");
                removeValue(PreferenceConfiguration.AUDIO_CONFIG_PREF_STRING, "71", new Runnable() {
                    @Override
                    public void run() {
                        setValue(PreferenceConfiguration.AUDIO_CONFIG_PREF_STRING, "51");
                    }
                });
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                LimeLog.info("Excluding HDR toggle based on OS");
                PreferenceCategory category =
                        (PreferenceCategory) findPreference("category_advanced_settings");
                category.removePreference(findPreference("checkbox_enable_hdr"));
            }
            else {
                Display.HdrCapabilities hdrCaps = display.getHdrCapabilities();

                boolean foundHdr10 = false;
                if (hdrCaps != null) {
                    for (int hdrType : hdrCaps.getSupportedHdrTypes()) {
                        if (hdrType == Display.HdrCapabilities.HDR_TYPE_HDR10) {
                            foundHdr10 = true;
                        }
                    }
                }

                if (!foundHdr10) {
                    LimeLog.info("Excluding HDR toggle based on display capabilities");
                    PreferenceCategory category =
                            (PreferenceCategory) findPreference("category_advanced_settings");
                    category.removePreference(findPreference("checkbox_enable_hdr"));
                }
                else if (PreferenceConfiguration.isShieldAtvFirmwareWithBrokenHdr()) {
                    LimeLog.info("Disabling HDR toggle on old broken SHIELD TV firmware");
                    PreferenceCategory category =
                            (PreferenceCategory) findPreference("category_advanced_settings");
                    CheckBoxPreference hdrPref = (CheckBoxPreference) category.findPreference("checkbox_enable_hdr");
                    hdrPref.setEnabled(false);
                    hdrPref.setChecked(false);
                    hdrPref.setSummary("Update the firmware on your NVIDIA SHIELD Android TV to enable HDR");
                }
            }

            findPreference(PreferenceConfiguration.RESOLUTION_PREF_STRING).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    String valueStr = (String) newValue;

                    CharSequence[] values = ((ListPreference)preference).getEntryValues();
                    boolean isNativeRes = true;
                    for (int i = 0; i < values.length; i++) {
                        if (valueStr.equals(values[i].toString()) && i < nativeResolutionStartIndex) {
                            isNativeRes = false;
                            break;
                        }
                    }

                    if (isNativeRes) {
                        Dialog.displayDialog(getActivity(),
                                getResources().getString(R.string.title_native_res_dialog),
                                getResources().getString(R.string.text_native_res_dialog),
                                false);
                    }

                    return true;
                }
            });
            findPreference(PreferenceConfiguration.FPS_PREF_STRING).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    String valueStr = (String) newValue;

                    CharSequence[] values = ((ListPreference)preference).getEntryValues();
                    if (nativeFramerateShown && values[values.length - 1].toString().equals(newValue.toString())) {
                        Dialog.displayDialog(getActivity(),
                                getResources().getString(R.string.title_native_fps_dialog),
                                getResources().getString(R.string.text_native_res_dialog),
                                false);
                    }

                    return true;
                }
            });

            final Preference fpsPreference = findPreference(PreferenceConfiguration.FPS_PREF_STRING);
            final Preference sopsPreference = findPreference("checkbox_enable_sops");
            if (fpsPreference != null && sopsPreference != null) {
                fpsPreference.setEnabled(!((CheckBoxPreference) sopsPreference).isChecked());
                sopsPreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                    @Override
                    public boolean onPreferenceChange(Preference preference, Object newValue) {
                        fpsPreference.setEnabled(!(Boolean) newValue);
                        return true;
                    }
                });
            }
            final int previousUiScale = PreferenceManager.getDefaultSharedPreferences(getActivity())
                    .getInt("seekbar_ui_scale", 100);
            findPreference("seekbar_ui_scale").setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    Activity activity = getActivity();
                    if (activity != null) {
                        activity.getIntent().putExtra("ui_scale_confirm_old", previousUiScale);
                        new Handler().postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                Activity currentActivity = getActivity();
                                if (currentActivity != null && !currentActivity.isFinishing()) {
                                    currentActivity.recreate();
                                }
                            }
                        }, 100);
                    }
                    return true;
                }
            });

            findPreference("list_languages").setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    new Handler().postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            Activity activity = getActivity();
                            if (activity != null && !activity.isFinishing()) {
                                activity.recreate();
                            }
                        }
                    }, 100);
                    return true;
                }
            });

            findPreference("checkbox_auto_rotate").setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    Activity activity = getActivity();
                    if (activity != null) {
                        activity.setRequestedOrientation(Boolean.TRUE.equals(newValue)
                                ? ActivityInfo.SCREEN_ORIENTATION_SENSOR
                                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    }
                    return true;
                }
            });

            // Gyro aim and simulated gamepad motion sensors both consume the
            // device gyroscope, so enabling one unchecks the other. The stored
            // values are updated right away; the checkbox UI is refreshed
            // after the current preference change dispatch completes, since
            // the legacy preference framework does not apply check state
            // changes to other preferences during the callback. The stored
            // state is also enforced in PreferenceConfiguration.readPreferences().
            Preference gyroAimPreference = findPreference("checkbox_gyro_aim");
            if (gyroAimPreference != null) {
                gyroAimPreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                    @Override
                    public boolean onPreferenceChange(Preference preference, Object newValue) {
                        boolean enable = Boolean.TRUE.equals(newValue);
                        SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(getActivity()).edit();
                        editor.putBoolean("checkbox_gyro_aim", enable);
                        if (enable) {
                            editor.putBoolean("checkbox_gamepad_motion_fallback", false);
                        }
                        editor.apply();
                        if (enable) {
                            postUncheckPreference("checkbox_gamepad_motion_fallback");
                        }
                        return true;
                    }
                });
            }

            Preference motionFallbackPreference = findPreference("checkbox_gamepad_motion_fallback");
            if (motionFallbackPreference != null) {
                motionFallbackPreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                    @Override
                    public boolean onPreferenceChange(Preference preference, Object newValue) {
                        boolean enable = Boolean.TRUE.equals(newValue);
                        SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(getActivity()).edit();
                        editor.putBoolean("checkbox_gamepad_motion_fallback", enable);
                        if (enable) {
                            editor.putBoolean("checkbox_gyro_aim", false);
                        }
                        editor.apply();
                        if (enable) {
                            postUncheckPreference("checkbox_gyro_aim");
                        }
                        return true;
                    }
                });
            }

            findPreference("edit_shortcuts").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    Intent intent = new Intent(getActivity(), com.limelight.ShortcutEditActivity.class);
                    startActivity(intent);
                    return true;
                }
            });

            Preference ballImagePreference = floatingBallImagePreference;
            if (ballImagePreference != null) {
                updateBallImageSummary(ballImagePreference);
                ballImagePreference.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                    @Override
                    public boolean onPreferenceClick(Preference preference) {
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("image/*");
                        startActivityForResult(intent, REQUEST_BALL_IMAGE);
                        return true;
                    }
                });
            }

            Preference wallpaperPreference = findPreference("custom_wallpaper");
            if (wallpaperPreference != null) {
                wallpaperPreference.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                    @Override
                    public boolean onPreferenceClick(Preference preference) {
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("image/*");
                        startActivityForResult(intent, REQUEST_WALLPAPER_IMAGE);
                        return true;
                    }
                });
            }

            findPreference(PreferenceConfiguration.IMPORT_CONFIG_STRING).setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    startActivityForResult(intent, REQUEST_IMPORT);
                    return false;
                }
            });

            findPreference(PreferenceConfiguration.EXPORT_CONFIG_STRING).setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    showExportDialog();
                    return true;
                }
            });

            findPreference("manage_configs").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    showConfigManagementDialog();
                    return true;
                }
            });

            findPreference("manage_stream_configs").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    showStreamConfigManagementDialog();
                    return true;
                }
            });

            findPreference("restore_default_settings").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    showRestoreDefaultSettingsDialog();
                    return true;
                }
            });

            setupAboutPreferences();

            assignOriginalOrder(getPreferenceScreen(), 0);
            String categoryKey = getCategoryKey();
            if (categoryKey != null) {
                filterToCategory(categoryKey);
            }
        }

        private void showRestoreDefaultSettingsDialog() {
            new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.restore_default_settings)))
                    .setMessage(R.string.restore_default_settings_confirm)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            showRestoreDefaultSettingsSecondDialog();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }

        private void showRestoreDefaultSettingsSecondDialog() {
            new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.restore_default_settings)))
                    .setMessage(R.string.restore_default_settings_confirm_again)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            final Activity activity = getActivity();
                            if (activity == null) {
                                return;
                            }
                            StreamConfigManager.onRestoreDefaultSettings(activity, new Runnable() {
                                @Override
                                public void run() {
                                    PreferenceManager.getDefaultSharedPreferences(activity)
                                            .edit().clear().commit();
                                    for (String base : new String[]{"wallpaper", "floating_ball_custom"}) {
                                        for (String ext : new String[]{".png", ".jpg", ".jpeg", ".webp", ".gif"}) {
                                            File image = new File(activity.getFilesDir(), base + ext);
                                            if (image.exists()) {
                                                image.delete();
                                            }
                                        }
                                    }
                                    PreferenceManager.setDefaultValues(activity, R.xml.preferences, false);
                                    AppIconHelper.resetToDefault(activity);
                                }
                            });
                            if (!activity.isFinishing()) {
                                activity.recreate();
                            }
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }

        private void showUiScaleConfirmDialog(final Preference preference, final int oldScale) {
            if (getActivity() == null || preference == null) {
                return;
            }
            final Handler handler = new Handler();
            final int[] remaining = {10};

            final AlertDialog dialog = new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.ui_scale_confirm_title)))
                    .setMessage(R.string.ui_scale_confirm_message)
                    .setPositiveButton(R.string.ui_scale_confirm_ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            handler.removeCallbacksAndMessages(null);
                        }
                    })
                    .setNegativeButton(getString(R.string.ui_scale_cancel_countdown, remaining[0]), null)
                    .create();
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);

            dialog.setOnShowListener(new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface dialogInterface) {
                    final Button cancelButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
                    final Runnable countdown = new Runnable() {
                        @Override
                        public void run() {
                            remaining[0]--;
                            if (remaining[0] <= 0) {
                                dialog.dismiss();
                                restoreUiScale(preference, oldScale);
                            }
                            else {
                                cancelButton.setText(getString(R.string.ui_scale_cancel_countdown, remaining[0]));
                                handler.postDelayed(this, 1000);
                            }
                        }
                    };

                    handler.postDelayed(countdown, 1000);

                    cancelButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            handler.removeCallbacksAndMessages(null);
                            restoreUiScale(preference, oldScale);
                            dialog.dismiss();
                        }
                    });

                    dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                        @Override
                        public void onDismiss(DialogInterface d) {
                            handler.removeCallbacksAndMessages(null);
                        }
                    });
                }
            });

            dialog.show();
        }

        private void restoreUiScale(Preference preference, int oldScale) {
            PreferenceManager.getDefaultSharedPreferences(getActivity())
                    .edit().putInt("seekbar_ui_scale", oldScale).apply();
            if (preference instanceof SeekBarPreference) {
                ((SeekBarPreference) preference).setProgress(oldScale);
            }
            Activity activity = getActivity();
            if (activity != null && !activity.isFinishing()) {
                activity.recreate();
            }
        }

        private void updateBallImageSummary(Preference preference) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
            String path = prefs.getString("floating_ball_image", "");
            if (path.isEmpty()) {
                preference.setSummary(R.string.summary_floating_ball_image);
            }
            else {
                preference.setSummary(getString(R.string.summary_floating_ball_image) + " (" +
                        new File(path).getName() + ")");
            }
        }

        private void showExportDialog() {
            final SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
            final List<Long> configIds = db.queryAllConfigIds();
            final String[] configNames = new String[configIds.size()];
            for (int i = 0; i < configIds.size(); i++) {
                configNames[i] = (String) db.queryConfigAttribute(configIds.get(i),
                        PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
            }

            LinearLayout layout = new LinearLayout(getActivity());
            layout.setOrientation(LinearLayout.VERTICAL);
            int padding = Math.round(20 * getResources().getDisplayMetrics().density);
            layout.setPadding(padding, padding / 2, padding, 0);

            final boolean[] configChecked = new boolean[configNames.length];
            SharedPreferences exportPrefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
            boolean hasSavedExportSelection = exportPrefs.getBoolean(EXPORT_LAST_SAVED, false);
            Set<String> savedExportConfigIds = exportPrefs.getStringSet(EXPORT_LAST_CONFIG_IDS, null);
            for (int i = 0; i < configChecked.length; i++) {
                configChecked[i] = !hasSavedExportSelection ||
                        (savedExportConfigIds != null &&
                                savedExportConfigIds.contains(String.valueOf(configIds.get(i))));
            }

            LinearLayout configList = new LinearLayout(getActivity());
            configList.setOrientation(LinearLayout.HORIZONTAL);
            int columns = 2;
            LinearLayout[] columnViews = new LinearLayout[columns];
            for (int c = 0; c < columns; c++) {
                columnViews[c] = new LinearLayout(getActivity());
                columnViews[c].setOrientation(LinearLayout.VERTICAL);
                configList.addView(columnViews[c], new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            for (int i = 0; i < configNames.length; i++) {
                final int index = i;
                CheckBox button = new CheckBox(getActivity());
                button.setText(configNames[i]);
                button.setTextSize(16);
                button.setChecked(configChecked[i]);
                button.setMinHeight(dpToPx(48));
                button.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        configChecked[index] = isChecked;
                    }
                });
                columnViews[i % columns].addView(button);
            }

            ScrollView scrollView = new ScrollView(getActivity());
            scrollView.addView(configList);
            int rowCount = (configNames.length + columns - 1) / columns;
            if (rowCount <= 6) {
                layout.addView(scrollView, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            else {
                int listHeight = Math.round(288 * getResources().getDisplayMetrics().density);
                layout.addView(scrollView, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, listHeight));
            }

            final CheckBox moonlightCheckBox = new CheckBox(getActivity());
            moonlightCheckBox.setText(R.string.backup_moonlight_config);
            moonlightCheckBox.setChecked(!hasSavedExportSelection ||
                    exportPrefs.getBoolean(EXPORT_LAST_MOONLIGHT, true));

            final CheckBox extrasCheckBox = new CheckBox(getActivity());
            extrasCheckBox.setText(R.string.backup_option_ball);
            extrasCheckBox.setChecked(!hasSavedExportSelection ||
                    exportPrefs.getBoolean(EXPORT_LAST_EXTRAS, true));

            LinearLayout optionsRow = new LinearLayout(getActivity());
            optionsRow.setOrientation(LinearLayout.HORIZONTAL);
            optionsRow.setPadding(0, dpToPx(8), 0, 0);
            optionsRow.addView(moonlightCheckBox, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            optionsRow.addView(extrasCheckBox, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            layout.addView(optionsRow);

            AlertDialog exportDialog = new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.title_export_backup)))
                    .setView(layout)
                    .setPositiveButton(R.string.title_export_backup, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            List<Long> selectedIds = new ArrayList<>();
                            List<String> selectedNames = new ArrayList<>();
                            for (int i = 0; i < configIds.size(); i++) {
                                if (configChecked[i]) {
                                    selectedIds.add(configIds.get(i));
                                    selectedNames.add(configNames[i]);
                                }
                            }
                            boolean includeMoonlight = moonlightCheckBox.isChecked();
                            boolean includeExtras = extrasCheckBox.isChecked();
                            if (selectedIds.isEmpty() && !includeMoonlight && !includeExtras) {
                                Toast.makeText(getActivity(), R.string.backup_export_nothing_selected, Toast.LENGTH_SHORT).show();
                                return;
                            }

                            pendingExportJson = buildBackupJson(db, new ArrayList<Long>(), includeMoonlight);
                            pendingExportConfigNames = selectedNames;
                            pendingExportConfigIds = selectedIds;
                            pendingExportExtras = includeExtras;
                            String fileName;
                            if (selectedNames.size() == 1) {
                                fileName = selectedNames.get(0);
                            }
                            else if (!selectedNames.isEmpty()) {
                                fileName = "moonlight-backup";
                            }
                            else {
                                fileName = "moonlight";
                            }
                            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                            intent.addCategory(Intent.CATEGORY_OPENABLE);
                            intent.setType("application/zip");
                            intent.putExtra(Intent.EXTRA_TITLE, fileName + ".zip");
                            startActivityForResult(intent, REQUEST_EXPORT);
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .create();
            exportDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    saveExportSelection(exportPrefs, configIds, configChecked,
                            moonlightCheckBox.isChecked(), extrasCheckBox.isChecked());
                }
            });
            exportDialog.show();
        }

        private void saveExportSelection(SharedPreferences prefs, List<Long> configIds,
                                         boolean[] configChecked, boolean includeMoonlight,
                                         boolean includeExtras) {
            Set<String> savedIds = new HashSet<>();
            for (int i = 0; i < configIds.size(); i++) {
                if (configChecked[i]) {
                    savedIds.add(String.valueOf(configIds.get(i)));
                }
            }
            prefs.edit()
                    .putBoolean(EXPORT_LAST_SAVED, true)
                    .putBoolean(EXPORT_LAST_MOONLIGHT, includeMoonlight)
                    .putBoolean(EXPORT_LAST_EXTRAS, includeExtras)
                    .putStringSet(EXPORT_LAST_CONFIG_IDS, savedIds)
                    .apply();
        }

        private int dpToPx(int dp) {
            return Math.round(dp * getResources().getDisplayMetrics().density);
        }

        private void showConfigManagementDialog() {
            showConfigManagementDialog(null);
        }

        private void showConfigManagementDialog(List<Long> initialOrder) {
            final SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
            final List<Long> configIds = initialOrder == null
                    ? new ArrayList<>(db.queryAllConfigIds())
                    : new ArrayList<>(initialOrder);
            final List<Long> originalOrder = new ArrayList<>(configIds);

            final LinearLayout rows = new LinearLayout(getActivity());
            rows.setOrientation(LinearLayout.VERTICAL);
            int horizontalPadding = dpToPx(20);
            rows.setPadding(horizontalPadding, dpToPx(8), horizontalPadding, dpToPx(8));

            final float[] dragStartY = {0};

            for (final Long configId : configIds) {
                String configName = (String) db.queryConfigAttribute(configId,
                        PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");

                final LinearLayout row = new LinearLayout(getActivity());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight(dpToPx(56));

                final TextView nameView = new TextView(getActivity());
                nameView.setText(configName);
                nameView.setTextSize(16);
                nameView.setMaxLines(2);
                LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                nameView.setLayoutParams(nameParams);
                row.addView(nameView);

                ImageButton renameButton = new ImageButton(getActivity());
                renameButton.setImageResource(android.R.drawable.ic_menu_edit);
                renameButton.setColorFilter(0xFF888888);
                renameButton.setBackgroundResource(0);
                renameButton.setContentDescription(getString(R.string.config_rename));
                renameButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showRenameConfigDialog(db, configId, nameView);
                    }
                });
                row.addView(renameButton, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));

                ImageButton shareButton = new ImageButton(getActivity());
                shareButton.setImageResource(android.R.drawable.ic_menu_share);
                shareButton.setColorFilter(0xFF888888);
                shareButton.setBackgroundResource(0);
                shareButton.setContentDescription(getString(R.string.config_share));
                shareButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        shareConfig(db, configId);
                    }
                });
                row.addView(shareButton, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));

                if (configId == 0L) {
                    ImageButton resetButton = new ImageButton(getActivity());
                    resetButton.setImageResource(android.R.drawable.ic_popup_sync);
                    resetButton.setColorFilter(0xFF888888);
                    resetButton.setBackgroundResource(0);
                    resetButton.setContentDescription(getString(R.string.config_reset));
                    resetButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            new AlertDialog.Builder(getActivity())
                                    .setTitle(R.string.config_reset_default)
                                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface dialog, int which) {
                                            db.clearConfigElements(0L);
                                            Toast.makeText(getActivity(), R.string.config_reset, Toast.LENGTH_SHORT).show();
                                        }
                                    })
                                    .setNegativeButton(android.R.string.cancel, null)
                                    .show();
                        }
                    });
                    row.addView(resetButton, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));
                }

                if (configId != 0L) {
                    ImageButton deleteButton = new ImageButton(getActivity());
                    deleteButton.setImageResource(android.R.drawable.ic_menu_delete);
                    deleteButton.setColorFilter(0xFF888888);
                    deleteButton.setBackgroundResource(0);
                    deleteButton.setContentDescription(getString(R.string.config_delete));
                    deleteButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showDeleteConfigDialog(db, configId, configIds);
                        }
                    });
                    row.addView(deleteButton, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));
                }

                TextView dragHandle = new TextView(getActivity());
                dragHandle.setText("≡");
                dragHandle.setTextSize(24);
                dragHandle.setGravity(Gravity.CENTER);
                dragHandle.setClickable(true);
                dragHandle.setFocusable(true);
                dragHandle.setContentDescription(getString(R.string.config_move_up));
                dragHandle.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                dragStartY[0] = event.getRawY();
                                row.setAlpha(0.6f);
                                if (row.getParent() != null && row.getParent().getParent() != null) {
                                    row.getParent().getParent().requestDisallowInterceptTouchEvent(true);
                                }
                                return true;

                            case MotionEvent.ACTION_MOVE: {
                                int index = configIds.indexOf(configId);
                                if (index < 0) {
                                    return true;
                                }
                                int rowHeight = Math.max(1, row.getHeight());
                                float deltaY = event.getRawY() - dragStartY[0];
                                if (deltaY > rowHeight / 2f && index < configIds.size() - 1) {
                                    Long moved = configIds.remove(index);
                                    configIds.add(index + 1, moved);
                                    View movedRow = rows.getChildAt(index);
                                    rows.removeViewAt(index);
                                    rows.addView(movedRow, index + 1);
                                    dragStartY[0] += rowHeight;
                                }
                                else if (deltaY < -rowHeight / 2f && index > 0) {
                                    Long moved = configIds.remove(index);
                                    configIds.add(index - 1, moved);
                                    View movedRow = rows.getChildAt(index);
                                    rows.removeViewAt(index);
                                    rows.addView(movedRow, index - 1);
                                    dragStartY[0] -= rowHeight;
                                }
                                return true;
                            }

                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL:
                                row.setAlpha(1f);
                                if (row.getParent() != null && row.getParent().getParent() != null) {
                                    row.getParent().getParent().requestDisallowInterceptTouchEvent(false);
                                }
                                return true;
                        }
                        return false;
                    }
                });
                row.addView(dragHandle, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));

                rows.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            ScrollView scrollView = new ScrollView(getActivity());
            scrollView.addView(rows);
            LinearLayout.LayoutParams scrollParams;
            if (configIds.size() <= 6) {
                scrollParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            else {
                scrollParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(360));
            }
            scrollView.setLayoutParams(scrollParams);

            configManagementDialog = new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.manage_configs)))
                    .setView(scrollView)
                    .setPositiveButton(R.string.config_manage_confirm, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            boolean orderChanged = !configIds.equals(originalOrder);
                            db.reorderConfigs(configIds);
                            if (orderChanged) {
                                Toast.makeText(getActivity(), R.string.config_order_changed, Toast.LENGTH_SHORT).show();
                            }
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }

        private void showStreamConfigManagementDialog() {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            if (streamConfigManagementDialog != null && streamConfigManagementDialog.isShowing()) {
                streamConfigManagementDialog.dismiss();
            }

            final List<Long> configIds = StreamConfigManager.getConfigIds(activity);
            final long activeId = StreamConfigManager.getActiveProfileId(activity);

            final LinearLayout rows = new LinearLayout(activity);
            rows.setOrientation(LinearLayout.VERTICAL);
            int horizontalPadding = dpToPx(20);
            rows.setPadding(horizontalPadding, dpToPx(8), horizontalPadding, dpToPx(8));

            for (int i = 0; i < configIds.size(); i++) {
                final long configId = configIds.get(i);
                final LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight(dpToPx(56));
                row.setBackgroundResource(android.R.drawable.list_selector_background);
                row.setClickable(true);
                row.setFocusable(true);

                TextView nameView = new TextView(activity);
                String displayName = StreamConfigManager.getProfileName(activity, configId);
                if (configId == activeId) {
                    displayName += " (" + activity.getString(R.string.stream_config_active) + ")";
                }
                nameView.setText(displayName);
                nameView.setTextSize(16);
                nameView.setMaxLines(2);
                row.addView(nameView, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (configId != StreamConfigManager.DEFAULT_CONFIG_ID) {
                    ImageButton renameButton = new ImageButton(activity);
                    renameButton.setImageResource(android.R.drawable.ic_menu_edit);
                    renameButton.setColorFilter(0xFF888888);
                    renameButton.setBackgroundResource(0);
                    renameButton.setContentDescription(getString(R.string.stream_config_rename));
                    renameButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (streamConfigManagementDialog != null) {
                                streamConfigManagementDialog.dismiss();
                            }
                            showRenameStreamConfigDialog(configId);
                        }
                    });
                    row.addView(renameButton, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));

                    ImageButton deleteButton = new ImageButton(activity);
                    deleteButton.setImageResource(android.R.drawable.ic_menu_delete);
                    deleteButton.setColorFilter(0xFF888888);
                    deleteButton.setBackgroundResource(0);
                    deleteButton.setContentDescription(getString(R.string.stream_config_delete));
                    deleteButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (streamConfigManagementDialog != null) {
                                streamConfigManagementDialog.dismiss();
                            }
                            showDeleteStreamConfigDialog(configId);
                        }
                    });
                    row.addView(deleteButton, new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));
                }

                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (StreamConfigManager.getActiveProfileId(activity) == configId) {
                            return;
                        }
                        boolean changed = StreamConfigManager.applyProfile(activity, configId);
                        if (streamConfigManagementDialog != null) {
                            streamConfigManagementDialog.dismiss();
                        }
                        if (changed) {
                            Toast.makeText(activity, R.string.stream_config_switched, Toast.LENGTH_SHORT).show();
                            if (!activity.isFinishing()) {
                                activity.recreate();
                            }
                        }
                    }
                });

                rows.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            ScrollView scrollView = new ScrollView(activity);
            scrollView.addView(rows);
            LinearLayout.LayoutParams scrollParams;
            if (configIds.size() <= 6) {
                scrollParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            else {
                scrollParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(360));
            }
            scrollView.setLayoutParams(scrollParams);

            streamConfigManagementDialog = new AlertDialog.Builder(activity)
                    .setCustomTitle(UiHelper.createDialogTitle(activity,
                            getString(R.string.stream_config_manage_title)))
                    .setView(scrollView)
                    .setPositiveButton(android.R.string.ok, null)
                    .setNeutralButton(R.string.stream_config_new, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            showCreateStreamConfigDialog();
                        }
                    })
                    .show();
        }

        private EditText createStreamConfigNameEditText(Activity activity, String initialText) {
            EditText editText = new EditText(activity);
            editText.setText(initialText);
            editText.setSelection(editText.getText().length());
            editText.setHint(R.string.stream_config_name_hint);
            editText.setTextSize(16);
            editText.setBackgroundResource(R.drawable.dialog_input_background);
            int padding = dpToPx(12);
            editText.setPadding(padding, padding, padding, padding);
            editText.setSingleLine(true);
            editText.setMinHeight(0);
            editText.setMinimumHeight(0);
            return editText;
        }

        private LinearLayout createStreamConfigNameContainer(Activity activity, EditText editText) {
            LinearLayout container = new LinearLayout(activity);
            container.setPadding(dpToPx(20), 0, dpToPx(20), 0);
            container.addView(editText, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(56)));
            return container;
        }

        private void showCreateStreamConfigDialog() {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            final EditText editText = createStreamConfigNameEditText(activity, "");
            new AlertDialog.Builder(activity)
                    .setCustomTitle(UiHelper.createDialogTitle(activity,
                            getString(R.string.stream_config_new_title)))
                    .setView(createStreamConfigNameContainer(activity, editText))
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            String newName = editText.getText().toString().trim();
                            if (newName.isEmpty() || newName.length() > 20) {
                                Toast.makeText(activity, R.string.stream_config_name_invalid,
                                        Toast.LENGTH_SHORT).show();
                            }
                            else {
                                StreamConfigManager.createProfile(activity, newName);
                                Toast.makeText(activity, R.string.stream_config_created,
                                        Toast.LENGTH_SHORT).show();
                                if (streamConfigManagementDialog != null) {
                                    streamConfigManagementDialog.dismiss();
                                }
                                if (!activity.isFinishing()) {
                                    activity.recreate();
                                }
                                return;
                            }
                            showStreamConfigManagementDialog();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            showStreamConfigManagementDialog();
                        }
                    })
                    .show();
        }

        private void showRenameStreamConfigDialog(final long configId) {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            String currentName = StreamConfigManager.getProfileName(activity, configId);
            final EditText editText = createStreamConfigNameEditText(activity, currentName);
            new AlertDialog.Builder(activity)
                    .setCustomTitle(UiHelper.createDialogTitle(activity,
                            getString(R.string.stream_config_rename_title)))
                    .setView(createStreamConfigNameContainer(activity, editText))
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            String newName = editText.getText().toString().trim();
                            if (newName.isEmpty() || newName.length() > 20) {
                                Toast.makeText(activity, R.string.stream_config_name_invalid,
                                        Toast.LENGTH_SHORT).show();
                            }
                            else {
                                StreamConfigManager.renameProfile(activity, configId, newName);
                                Toast.makeText(activity, R.string.stream_config_renamed,
                                        Toast.LENGTH_SHORT).show();
                            }
                            showStreamConfigManagementDialog();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            showStreamConfigManagementDialog();
                        }
                    })
                    .show();
        }

        private void showDeleteStreamConfigDialog(final long configId) {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            String configName = StreamConfigManager.getProfileName(activity, configId);
            new AlertDialog.Builder(activity)
                    .setCustomTitle(UiHelper.createDialogTitle(activity,
                            getString(R.string.stream_config_delete_title)))
                    .setMessage(getString(R.string.stream_config_delete_confirm, configName))
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            boolean wasActive = StreamConfigManager.getActiveProfileId(activity) == configId;
                            StreamConfigManager.deleteProfile(activity, configId);
                            Toast.makeText(activity, R.string.stream_config_deleted,
                                    Toast.LENGTH_SHORT).show();
                            if (wasActive) {
                                if (!activity.isFinishing()) {
                                    activity.recreate();
                                }
                            }
                            else {
                                showStreamConfigManagementDialog();
                            }
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            showStreamConfigManagementDialog();
                        }
                    })
                    .show();
        }

        private void shareConfig(SuperConfigDatabaseHelper db, long configId) {
            String configJson = db.exportConfig(configId);
            if (configJson == null) {
                Toast.makeText(getActivity(), R.string.config_share_title, Toast.LENGTH_SHORT).show();
                return;
            }
            String payload = QrShareHelper.encodeConfig(configJson);
            String configName = (String) db.queryConfigAttribute(configId,
                    PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
            Bitmap qr = QrShareHelper.generateQrBitmap(payload, 800, configName);
            if (qr == null) {
                Toast.makeText(getActivity(), R.string.config_share_title, Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                java.io.File dir = new java.io.File(getActivity().getCacheDir(), "shared");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                java.io.File imageFile = new java.io.File(dir, "config_" + configId + ".png");
                try (FileOutputStream out = new FileOutputStream(imageFile)) {
                    qr.compress(Bitmap.CompressFormat.PNG, 100, out);
                }

                android.net.Uri uri = FileProvider.getUriForFile(getActivity(),
                        getActivity().getPackageName() + ".fileprovider", imageFile);
                android.content.Intent shareIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                shareIntent.setType("image/png");
                shareIntent.putExtra(android.content.Intent.EXTRA_STREAM, uri);
                shareIntent.putExtra(android.content.Intent.EXTRA_SUBJECT,
                        getString(R.string.config_share_title));
                shareIntent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(android.content.Intent.createChooser(shareIntent,
                        getString(R.string.config_share_title)));
            } catch (Exception e) {
                Toast.makeText(getActivity(), R.string.config_share_title, Toast.LENGTH_SHORT).show();
            }
        }

        private void showRenameConfigDialog(final SuperConfigDatabaseHelper db, final long configId,
                                            final TextView nameView) {
            String currentName = (String) db.queryConfigAttribute(configId,
                    PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
            final EditText editText = new EditText(getActivity());
            editText.setText(currentName);
            editText.setSelection(editText.getText().length());
            editText.setHint(R.string.config_name_hint);
            editText.setTextSize(16);
            editText.setBackgroundResource(R.drawable.dialog_input_background);
            int padding = dpToPx(12);
            editText.setPadding(padding, padding, padding, padding);
            editText.setMinHeight(0);
            editText.setMinimumHeight(0);

            LinearLayout editContainer = new LinearLayout(getActivity());
            editContainer.setPadding(dpToPx(20), 0, dpToPx(20), 0);
            editContainer.addView(editText, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(56)));

            new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.config_rename_title)))
                    .setView(editContainer)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            String newName = editText.getText().toString().trim();
                            if (newName.isEmpty() || newName.length() > 20) {
                                Toast.makeText(getActivity(), R.string.config_name_invalid, Toast.LENGTH_SHORT).show();
                                return;
                            }
                            ContentValues values = new ContentValues();
                            values.put(PageConfigController.COLUMN_STRING_CONFIG_NAME, newName);
                            db.updateConfig(configId, values);
                            nameView.setText(newName);
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }

        private void showDeleteConfigDialog(final SuperConfigDatabaseHelper db, final long configId,
                                            final List<Long> configIds) {
            String configName = (String) db.queryConfigAttribute(configId,
                    PageConfigController.COLUMN_STRING_CONFIG_NAME, "default");
            new AlertDialog.Builder(getActivity())
                    .setCustomTitle(com.limelight.utils.UiHelper.createDialogTitle(getActivity(), getString(R.string.config_delete)))
                    .setMessage(getString(R.string.config_delete_confirm, configName))
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            db.deleteConfig(configId);
                            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
                            if (prefs.getLong("current_config_id", 0L) == configId) {
                                prefs.edit().putLong("current_config_id", 0L).apply();
                            }
                            configIds.remove(configId);
                            if (configManagementDialog != null) {
                                configManagementDialog.dismiss();
                                new Handler().postDelayed(new Runnable() {
                                    @Override
                                    public void run() {
                                        showConfigManagementDialog(configIds);
                                    }
                                }, 120);
                            }
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }

        private void writeBackupZip(OutputStream outputStream) throws IOException {
            java.util.zip.ZipOutputStream zipStream = new java.util.zip.ZipOutputStream(outputStream);

            if (pendingExportJson != null) {
                zipStream.putNextEntry(new java.util.zip.ZipEntry("settings.json"));
                zipStream.write(pendingExportJson.getBytes("UTF-8"));
                zipStream.closeEntry();
            }

            if (pendingExportConfigIds != null) {
                SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
                java.util.HashSet<String> usedNames = new java.util.HashSet<>();
                for (int i = 0; i < pendingExportConfigIds.size(); i++) {
                    Long configId = pendingExportConfigIds.get(i);
                    String configName = pendingExportConfigNames.get(i);
                    String safeName = configName == null ? "config" : configName
                            .replaceAll("[\\\\/:*?\"<>|]", "_");
                    String entryName = safeName;
                    int suffix = 2;
                    while (!usedNames.add(entryName)) {
                        entryName = safeName + " (" + suffix + ")";
                        suffix++;
                    }
                    String configJson = db.exportConfig(configId);
                    zipStream.putNextEntry(new java.util.zip.ZipEntry(entryName + ".mdat"));
                    zipStream.write(configJson.getBytes("UTF-8"));
                    zipStream.closeEntry();
                }
            }

            if (pendingExportExtras) {
                addFileToZip(zipStream, getActivity().getFilesDir(), "wallpaper", "bg");
                addFileToZip(zipStream, getActivity().getFilesDir(), "floating_ball_custom", "ball");
                addComputerIconsToZip(zipStream);
            }

            zipStream.close();
        }

        private void addFileToZip(java.util.zip.ZipOutputStream zipStream, File dir,
                                  String baseName, String zipBaseName) throws IOException {
            String[] extensions = {".png", ".jpg", ".jpeg", ".webp", ".gif"};
            for (String ext : extensions) {
                File file = new File(dir, baseName + ext);
                if (file.exists()) {
                    zipStream.putNextEntry(new java.util.zip.ZipEntry(zipBaseName + ext));
                    try (InputStream in = new FileInputStream(file)) {
                        byte[] buffer = new byte[8192];
                        int length;
                        while ((length = in.read(buffer)) > 0) {
                            zipStream.write(buffer, 0, length);
                        }
                    }
                    zipStream.closeEntry();
                    return;
                }
            }
        }

        private void addComputerIconsToZip(java.util.zip.ZipOutputStream zipStream) throws IOException {
            File iconsDir = new File(getActivity().getFilesDir(),
                    com.limelight.utils.ComputerIconHelper.ICONS_DIR);
            File[] files = iconsDir.listFiles();
            if (files == null) {
                return;
            }
            java.util.HashSet<String> usedNames = new java.util.HashSet<>();
            for (File file : files) {
                if (!file.isFile()) {
                    continue;
                }
                String name = file.getName();
                String lower = name.toLowerCase();
                String extension = null;
                for (String ext : new String[]{".jpg", ".png", ".gif"}) {
                    if (lower.endsWith(ext)) {
                        extension = ext;
                        break;
                    }
                }
                if (extension == null) {
                    continue;
                }
                String deviceName = name.substring(0, name.length() - extension.length());
                String entryName = deviceName;
                int suffix = 2;
                while (!usedNames.add(entryName.toLowerCase())) {
                    entryName = deviceName + " (" + suffix + ")";
                    suffix++;
                }
                zipStream.putNextEntry(new java.util.zip.ZipEntry("icon/" + entryName + extension));
                try (InputStream in = new FileInputStream(file)) {
                    byte[] buffer = new byte[8192];
                    int length;
                    while ((length = in.read(buffer)) > 0) {
                        zipStream.write(buffer, 0, length);
                    }
                }
                zipStream.closeEntry();
            }
        }

        private String buildBackupJson(SuperConfigDatabaseHelper db, List<Long> configIds,
                                       boolean includeMoonlight) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            JsonObject root = new JsonObject();
            root.addProperty("type", "moonlight-neko-backup");
            root.addProperty("version", com.limelight.BuildConfig.VERSION_CODE);

            if (configIds != null && !configIds.isEmpty()) {
                JsonArray configs = new JsonArray();
                for (Long configId : configIds) {
                    String configJson = db.exportConfig(configId);
                    configs.add(new JsonParser().parse(configJson));
                }
                root.add("configs", configs);
            }

            if (includeMoonlight) {
                PreferenceManager.setDefaultValues(getActivity(), R.xml.preferences, true);

                JsonObject prefsJson = new JsonObject();
                Map<String, ?> allPrefs = PreferenceManager
                        .getDefaultSharedPreferences(getActivity()).getAll();
                for (Map.Entry<String, ?> entry : allPrefs.entrySet()) {
                    String key = entry.getKey();
                    if (!isBackupableSettingKey(key)) {
                        continue;
                    }
                    Object value = entry.getValue();
                    if (value instanceof Boolean) {
                        prefsJson.addProperty(key, (Boolean) value);
                    }
                    else if (value instanceof Number) {
                        prefsJson.addProperty(key, (Number) value);
                    }
                    else if (value instanceof String) {
                        prefsJson.addProperty(key, (String) value);
                    }
                    else if (value instanceof Set) {
                        JsonArray array = new JsonArray();
                        for (Object item : (Set<?>) value) {
                            array.add(String.valueOf(item));
                        }
                        prefsJson.add(key, array);
                    }
                }

                if (!prefsJson.has(PreferenceConfiguration.BITRATE_PREF_STRING)) {
                    prefsJson.addProperty(PreferenceConfiguration.BITRATE_PREF_STRING,
                            PreferenceConfiguration.readPreferences(getActivity()).bitrate);
                }
                if (!prefsJson.has("element_auto_snap")) {
                    prefsJson.addProperty("element_auto_snap", true);
                }

                root.add("moonlight", prefsJson);
            }

            return gson.toJson(root);
        }

        private boolean isBackupableSettingKey(String key) {
            if (key.startsWith("default_desktop_") || key.startsWith("computer_note_")) {
                return false;
            }
            if (key.startsWith("backup_export_last_") || key.startsWith("migrated_")
                    || key.startsWith("stream_config_")) {
                return false;
            }
            if (key.startsWith("floating_ball_position_")) {
                return false;
            }
            if (key.equals("current_config_id")) {
                return false;
            }
            if (key.equals("custom_wallpaper") || key.equals("floating_ball_image")
                    || key.equals(AppIconHelper.PREF_KEY)) {
                return false;
            }
            return true;
        }

        private int applyMoonlightBackup(JsonObject moonlightJson) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
            SharedPreferences.Editor editor = prefs.edit();
            for (Map.Entry<String, JsonElement> entry : moonlightJson.entrySet()) {
                String key = entry.getKey();
                if (!isBackupableSettingKey(key)) {
                    continue;
                }
                JsonElement value = entry.getValue();
                Object current = prefs.getAll().get(key);
                if (value.isJsonArray()) {
                    java.util.HashSet<String> values = new java.util.HashSet<>();
                    for (JsonElement item : value.getAsJsonArray()) {
                        values.add(item.getAsString());
                    }
                    editor.putStringSet(key, values);
                }
                else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
                    editor.putBoolean(key, value.getAsBoolean());
                }
                else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                    if (current instanceof Long) {
                        editor.putLong(key, value.getAsLong());
                    }
                    else if (current instanceof Float) {
                        editor.putFloat(key, value.getAsFloat());
                    }
                    else {
                        editor.putInt(key, value.getAsInt());
                    }
                }
                else {
                    editor.putString(key, value.getAsString());
                }
            }
            return editor.commit() ? 0 : -1;
        }

        private int importBackup(String fileContent) {
            try {
                JsonElement element = new JsonParser().parse(fileContent);
                if (element.isJsonObject()) {
                    JsonObject root = element.getAsJsonObject();
                    if (root.has("type") && root.get("type").isJsonPrimitive()
                            && "moonlight-neko-backup".equals(root.get("type").getAsString())
                            && !root.has("configs") && !root.has("config") && !root.has("moonlight")) {
                        return 0;
                    }
                    if (root.has("configs") || root.has("config") || root.has("moonlight")) {
                        int result = 0;
                        SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
                        if (root.has("configs") && root.get("configs").isJsonArray()) {
                            for (JsonElement config : root.getAsJsonArray("configs")) {
                                result = db.importConfig(config.toString());
                                if (result != 0) {
                                    break;
                                }
                            }
                        }
                        else if (root.has("config")) {
                            result = db.importConfig(root.get("config").toString());
                        }
                        if (result == 0 && root.has("moonlight")) {
                            result = applyMoonlightBackup(root.getAsJsonObject("moonlight"));
                        }
                        return result;
                    }
                    SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
                    return db.importConfig(fileContent);
                }
            }
            catch (Exception e) {
                return -1;
            }
            return -1;
        }

        private void readTextFromUri(Uri uri, Callback<String> callback) {
            try (InputStream inputStream = getActivity().getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                StringBuilder stringBuilder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    stringBuilder.append(line).append("\n");
                }
                callback.onResult(stringBuilder.toString());
            }
            catch (IOException | NullPointerException e) {
                callback.onResult(null);
            }
        }

        private interface Callback<T> {
            void onResult(T value);
        }

        private void importFromUri(Uri uri) {
            String name = uri.getLastPathSegment();
            if (name != null && name.toLowerCase().endsWith(".zip")) {
                try (java.util.zip.ZipInputStream zipStream = new java.util.zip.ZipInputStream(
                        getActivity().getContentResolver().openInputStream(uri))) {
                    boolean importedAny = false;
                    int result = 0;
                    java.util.zip.ZipEntry entry;
                    while ((entry = zipStream.getNextEntry()) != null) {
                        if (entry.isDirectory()) {
                            continue;
                        }
                        String entryName = new File(entry.getName()).getName();
                        if (entryName.equals("settings.json")) {
                            String json = readStreamToString(zipStream);
                            int r = importBackup(json);
                            if (r != 0) {
                                result = r;
                            }
                            else {
                                importedAny = true;
                            }
                        }
                        else if (entryName.toLowerCase().endsWith(".mdat")) {
                            String mdat = readStreamToString(zipStream);
                            SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
                            int r = db.importConfig(mdat);
                            if (r != 0) {
                                result = r;
                            }
                            else {
                                importedAny = true;
                            }
                        }
                        else if (entryName.toLowerCase().startsWith("bg.")) {
                            importImageEntry(zipStream, "wallpaper",
                                    entryName.substring("bg.".length()));
                            importedAny = true;
                        }
                        else if (entryName.toLowerCase().startsWith("ball.")) {
                            importImageEntry(zipStream, "floating_ball_custom",
                                    entryName.substring("ball.".length()));
                            Preference imagePreference = findPreference("floating_ball_image");
                            if (imagePreference != null) {
                                updateBallImageSummary(imagePreference);
                            }
                            importedAny = true;
                        }
                        else if (entryName.toLowerCase().startsWith("icon/")
                                && entryName.length() > "icon/".length()) {
                            importComputerIconEntry(zipStream,
                                    entryName.substring("icon/".length()));
                            importedAny = true;
                        }
                    }
                    if (importedAny && result == 0) {
                        Toast.makeText(getActivity(), R.string.backup_import_success, Toast.LENGTH_SHORT).show();
                    }
                    else {
                        Toast.makeText(getActivity(), R.string.backup_import_failed, Toast.LENGTH_SHORT).show();
                    }
                }
                catch (IOException | NullPointerException e) {
                    Toast.makeText(getActivity(), R.string.backup_import_failed, Toast.LENGTH_SHORT).show();
                }
            }
            else {
                final boolean isMdat = name != null && name.toLowerCase().endsWith(".mdat");
                readTextFromUri(uri, new Callback<String>() {
                    @Override
                    public void onResult(String fileContent) {
                        if (fileContent == null) {
                            Toast.makeText(getActivity(), R.string.backup_import_failed, Toast.LENGTH_SHORT).show();
                            return;
                        }
                        int result;
                        if (isMdat) {
                            SuperConfigDatabaseHelper db = new SuperConfigDatabaseHelper(getActivity());
                            result = db.importConfig(fileContent);
                        }
                        else {
                            result = importBackup(fileContent);
                        }
                        if (result == 0) {
                            Toast.makeText(getActivity(), R.string.backup_import_success, Toast.LENGTH_SHORT).show();
                        }
                        else {
                            Toast.makeText(getActivity(), R.string.backup_import_failed, Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }

        private void importComputerIconEntry(InputStream in, String entryFileName) {
            try {
                String lower = entryFileName.toLowerCase();
                String extension = null;
                for (String ext : new String[]{".jpg", ".png", ".gif"}) {
                    if (lower.endsWith(ext)) {
                        extension = ext;
                        break;
                    }
                }
                if (extension == null || entryFileName.length() <= extension.length()) {
                    return;
                }
                String deviceName = entryFileName.substring(0,
                        entryFileName.length() - extension.length());
                if (deviceName.trim().isEmpty()) {
                    return;
                }

                File iconsDir = new File(getActivity().getFilesDir(),
                        com.limelight.utils.ComputerIconHelper.ICONS_DIR);
                if (!iconsDir.exists() && !iconsDir.mkdirs()) {
                    return;
                }
                String base = com.limelight.utils.ComputerIconHelper.getSafeName(deviceName);
                for (String ext : new String[]{".jpg", ".png", ".gif"}) {
                    File old = new File(iconsDir, base + ext);
                    if (old.exists()) {
                        old.delete();
                    }
                }
                File target = new File(iconsDir, base + extension);
                try (OutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[8192];
                    int length;
                    while ((length = in.read(buffer)) > 0) {
                        out.write(buffer, 0, length);
                    }
                }
            }
            catch (IOException | NullPointerException e) {
            }
        }

        private void importImageEntry(InputStream in, String baseName, String extension) {            try {
                for (String ext : new String[]{".png", ".jpg", ".jpeg", ".webp", ".gif"}) {
                    if (!ext.equals(extension)) {
                        File other = new File(getActivity().getFilesDir(), baseName + ext);
                        if (other.exists()) {
                            other.delete();
                        }
                    }
                }
                File target = new File(getActivity().getFilesDir(), baseName + extension);
                try (OutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[8192];
                    int length;
                    while ((length = in.read(buffer)) > 0) {
                        out.write(buffer, 0, length);
                    }
                }
                if (baseName.equals("wallpaper")) {
                    PreferenceManager.getDefaultSharedPreferences(getActivity())
                            .edit().putString("custom_wallpaper", target.getAbsolutePath()).apply();
                }
                else if (baseName.equals("floating_ball_custom")) {
                    PreferenceManager.getDefaultSharedPreferences(getActivity())
                            .edit().putString("floating_ball_image", target.getAbsolutePath()).apply();
                }
            }
            catch (IOException | NullPointerException e) {
            }
        }

        private String readStreamToString(InputStream in) throws IOException {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[8192];
            int length;
            while ((length = in.read(data)) > 0) {
                buffer.write(data, 0, length);
            }
            return new String(buffer.toByteArray(), "UTF-8");
        }

        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            super.onActivityResult(requestCode, resultCode, data);
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                return;
            }

            Uri uri = data.getData();

            if (requestCode == REQUEST_EXPORT) {
                try {
                    OutputStream outputStream = getActivity().getContentResolver().openOutputStream(uri);
                    if (outputStream != null) {
                        writeBackupZip(outputStream);
                        Toast.makeText(getActivity(), R.string.backup_export_success, Toast.LENGTH_SHORT).show();
                    }
                }
                catch (IOException e) {
                    Toast.makeText(getActivity(), R.string.backup_export_failed, Toast.LENGTH_SHORT).show();
                }
            }
            else if (requestCode == REQUEST_IMPORT) {
                importFromUri(uri);
            }
            else if (requestCode == REQUEST_BALL_IMAGE) {
                try {
                    String mimeType = getActivity().getContentResolver().getType(uri);
                    String pathName = uri.getLastPathSegment();
                    boolean isGif = (mimeType != null && mimeType.contains("gif"))
                            || (pathName != null && pathName.toLowerCase().endsWith(".gif"));
                    String extension = isGif ? ".gif" : ".png";
                    File target = new File(getActivity().getFilesDir(), "floating_ball_custom" + extension);
                    File pngFile = new File(getActivity().getFilesDir(), "floating_ball_custom.png");
                    File gifFile = new File(getActivity().getFilesDir(), "floating_ball_custom.gif");
                    if (pngFile.exists()) {
                        pngFile.delete();
                    }
                    if (gifFile.exists()) {
                        gifFile.delete();
                    }
                    try (InputStream inputStream = getActivity().getContentResolver().openInputStream(uri);
                         OutputStream outputStream = new FileOutputStream(target)) {
                        byte[] buffer = new byte[8192];
                        int length;
                        while ((length = inputStream.read(buffer)) > 0) {
                            outputStream.write(buffer, 0, length);
                        }
                    }
                    PreferenceManager.getDefaultSharedPreferences(getActivity())
                            .edit().putString("floating_ball_image", target.getAbsolutePath()).apply();
                    Preference imagePreference = findPreference("floating_ball_image");
                    if (imagePreference != null) {
                        updateBallImageSummary(imagePreference);
                    }
                }
                catch (IOException | NullPointerException e) {
                    Toast.makeText(getActivity(), R.string.floating_ball_image_failed, Toast.LENGTH_SHORT).show();
                }
            }
            else if (requestCode == REQUEST_WALLPAPER_IMAGE) {
                try {
                    String mimeType = getActivity().getContentResolver().getType(uri);
                    String pathName = uri.getLastPathSegment();
                    String extension = ".png";
                    if (mimeType != null && mimeType.contains("jpeg") || mimeType != null && mimeType.contains("jpg")) {
                        extension = ".jpg";
                    }
                    else if (mimeType != null && mimeType.contains("webp")) {
                        extension = ".webp";
                    }
                    else if (pathName != null) {
                        String lower = pathName.toLowerCase();
                        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                            extension = ".jpg";
                        }
                        else if (lower.endsWith(".webp")) {
                            extension = ".webp";
                        }
                    }
                    for (String ext : new String[]{".png", ".jpg", ".webp"}) {
                        if (!ext.equals(extension)) {
                            File other = new File(getActivity().getFilesDir(), "wallpaper" + ext);
                            if (other.exists()) {
                                other.delete();
                            }
                        }
                    }
                    File target = new File(getActivity().getFilesDir(), "wallpaper" + extension);
                    try (InputStream inputStream = getActivity().getContentResolver().openInputStream(uri);
                         OutputStream outputStream = new FileOutputStream(target)) {
                        byte[] buffer = new byte[8192];
                        int length;
                        while ((length = inputStream.read(buffer)) > 0) {
                            outputStream.write(buffer, 0, length);
                        }
                    }
                    PreferenceManager.getDefaultSharedPreferences(getActivity())
                            .edit().putString("custom_wallpaper", target.getAbsolutePath()).apply();
                }
                catch (IOException | NullPointerException e) {
                    Toast.makeText(getActivity(), R.string.wallpaper_image_failed, Toast.LENGTH_SHORT).show();
                }
            }
            else if (requestCode == REQUEST_EXPORT_LOG) {
                exportDebugLogToUri(uri);
            }
            else if (requestCode == REQUEST_ICON) {
                handleIconPickResult(uri);
            }
        }

        private Drawable createIconOptionBackground(boolean selected) {
            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.RECTANGLE);
            background.setCornerRadius(dpToPx(12));
            background.setColor(selected ? 0x3364B5F6 : 0x00000000);
            background.setStroke(dpToPx(selected ? 2 : 1),
                    selected ? 0xFF64B5F6 : 0x33FFFFFF);
            return background;
        }

        private void addIconOption(final Activity activity, LinearLayout row,
                                   final String key, Drawable drawable, Bitmap bitmap,
                                   String labelText, final String[] selected,
                                   final Runnable refreshSelection,
                                   final List<LinearLayout> tiles,
                                   final List<TextView> labels,
                                   final List<String> keys,
                                   final AlertDialog[] dialogRef) {
            int tilePadding = dpToPx(8);
            final LinearLayout tile = new LinearLayout(activity);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(tilePadding, tilePadding, tilePadding, tilePadding);
            tile.setClickable(true);
            tile.setFocusable(true);
            tile.setContentDescription(labelText);

            final ImageView imageView = new ImageView(activity);
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap);
            }
            else {
                imageView.setImageDrawable(drawable);
            }
            int iconSize = dpToPx(60);
            final float cornerRadius = iconSize * 0.22f;
            imageView.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    int width = Math.max(1, view.getWidth());
                    int height = Math.max(1, view.getHeight());
                    float radius = Math.min(cornerRadius, Math.min(width, height) / 2f);
                    outline.setRoundRect(0, 0, width, height, radius);
                }
            });
            imageView.setClipToOutline(true);
            tile.addView(imageView, new LinearLayout.LayoutParams(iconSize, iconSize));

            final TextView label = new TextView(activity);
            label.setText(labelText);
            label.setTextSize(14);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(2);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.topMargin = dpToPx(6);
            tile.addView(label, labelParams);

            tile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (AppIconHelper.ICON_CUSTOM.equals(key)) {
                        if (dialogRef[0] != null) {
                            dialogRef[0].dismiss();
                        }
                        launchIconPicker();
                        return;
                    }
                    selected[0] = key;
                    refreshSelection.run();
                }
            });

            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tileParams.leftMargin = dpToPx(4);
            tileParams.rightMargin = dpToPx(4);
            row.addView(tile, tileParams);
            keys.add(key);
            labels.add(label);
            tiles.add(tile);
        }

        private void showIconChooserDialog(String initialSelection) {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            Bitmap customBitmap = pendingCustomIcon;
            if (customBitmap == null && AppIconHelper.hasCustomIcon(activity)) {
                customBitmap = AppIconHelper.loadCustomIcon(activity);
            }
            String selectedValue = initialSelection;
            if (AppIconHelper.ICON_CUSTOM.equals(selectedValue) && customBitmap == null) {
                selectedValue = AppIconHelper.ICON_MOONLIGHT;
            }
            if (!AppIconHelper.isBuiltInIcon(selectedValue)
                    && !AppIconHelper.ICON_CUSTOM.equals(selectedValue)) {
                selectedValue = AppIconHelper.ICON_MOONLIGHT;
            }
            final Bitmap customIconBitmap = customBitmap;
            final String[] selected = {selectedValue};

            int horizontalPadding = dpToPx(12);
            LinearLayout content = new LinearLayout(activity);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(horizontalPadding, dpToPx(8), horizontalPadding, dpToPx(4));

            LinearLayout firstRow = new LinearLayout(activity);
            firstRow.setOrientation(LinearLayout.HORIZONTAL);
            firstRow.setGravity(Gravity.CENTER);
            content.addView(firstRow, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout secondRow = new LinearLayout(activity);
            secondRow.setOrientation(LinearLayout.HORIZONTAL);
            secondRow.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams secondRowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            secondRowParams.topMargin = dpToPx(4);
            content.addView(secondRow, secondRowParams);

            final List<LinearLayout> tiles = new ArrayList<>();
            final List<TextView> labels = new ArrayList<>();
            final List<String> keys = new ArrayList<>();
            final AlertDialog[] dialogRef = new AlertDialog[1];
            final Runnable refreshSelection = new Runnable() {
                @Override
                public void run() {
                    for (int i = 0; i < tiles.size(); i++) {
                        boolean isSelected = keys.get(i).equals(selected[0]);
                        LinearLayout tile = tiles.get(i);
                        tile.setSelected(isSelected);
                        tile.setBackground(createIconOptionBackground(isSelected));
                        TextView label = labels.get(i);
                        label.setTextColor(isSelected ? 0xFF64B5F6 : 0xFFDDDDDD);
                        label.setTypeface(Typeface.DEFAULT,
                                isSelected ? Typeface.BOLD : Typeface.NORMAL);
                    }
                }
            };

            addIconOption(activity, firstRow, AppIconHelper.ICON_MOONLIGHT,
                    activity.getDrawable(R.mipmap.ic_launcher), null,
                    getString(R.string.icon_option_moonlight), selected, refreshSelection,
                    tiles, labels, keys, dialogRef);
            addIconOption(activity, firstRow, AppIconHelper.ICON_SIMPLE,
                    activity.getDrawable(R.mipmap.ic_launcher_simple_image), null,
                    getString(R.string.icon_option_simple), selected, refreshSelection,
                    tiles, labels, keys, dialogRef);
            addIconOption(activity, firstRow, AppIconHelper.ICON_WACROWN,
                    activity.getDrawable(R.mipmap.ic_launcher_wacrown), null,
                    getString(R.string.icon_option_wacrown), selected, refreshSelection,
                    tiles, labels, keys, dialogRef);
            addIconOption(activity, secondRow, AppIconHelper.ICON_MOONSAKI,
                    activity.getDrawable(R.mipmap.ic_launcher_moonsaki_image), null,
                    getString(R.string.icon_option_moonsaki), selected, refreshSelection,
                    tiles, labels, keys, dialogRef);
            addIconOption(activity, secondRow, AppIconHelper.ICON_CYBER,
                    activity.getDrawable(R.mipmap.ic_launcher_cyber_image), null,
                    getString(R.string.icon_option_cyber), selected, refreshSelection,
                    tiles, labels, keys, dialogRef);
            addIconOption(activity, secondRow, AppIconHelper.ICON_CUSTOM,
                    activity.getDrawable(R.drawable.ic_icon_custom_placeholder), customIconBitmap,
                    getString(R.string.icon_option_custom), selected, refreshSelection,
                    tiles, labels, keys, dialogRef);
            refreshSelection.run();

            final AlertDialog dialog = new AlertDialog.Builder(activity)
                    .setCustomTitle(UiHelper.createDialogTitle(activity,
                            getString(R.string.title_change_app_icon)))
                    .setView(content)
                    .setNegativeButton(R.string.game_menu_cancel,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    pendingCustomIcon = null;
                                }
                            })
                    .setPositiveButton(R.string.config_manage_confirm,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    applyIconSelection(selected[0], customIconBitmap);
                                }
                            })
                    .create();
            dialogRef[0] = dialog;
            dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    pendingCustomIcon = null;
                }
            });
            dialog.show();
        }

        private void launchIconPicker() {
            Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            if (!AppIconHelper.isCustomShortcutSupported(activity)) {
                Toast.makeText(activity, R.string.icon_custom_unsupported,
                        Toast.LENGTH_LONG).show();
                showIconChooserDialog(AppIconHelper.getSelectedIcon(activity));
                return;
            }
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                    "image/png",
                    "image/x-png",
                    "application/octet-stream"
            });
            try {
                startActivityForResult(intent, REQUEST_ICON);
            }
            catch (ActivityNotFoundException e) {
                Toast.makeText(activity, R.string.icon_picker_unavailable,
                        Toast.LENGTH_SHORT).show();
                showIconChooserDialog(AppIconHelper.getSelectedIcon(activity));
            }
        }

        private String getIconDisplayName(Activity activity, Uri uri) {
            Cursor cursor = null;
            try {
                cursor = activity.getContentResolver().query(uri,
                        new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) {
                        return cursor.getString(index);
                    }
                }
            }
            catch (RuntimeException ignored) {
            }
            finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
            return null;
        }

        private void handleIconPickResult(Uri uri) {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            String displayName = getIconDisplayName(activity, uri);
            boolean invalidName = false;
            if (displayName != null && !displayName.trim().isEmpty()) {
                invalidName = !displayName.toLowerCase(Locale.US).endsWith(".png");
            }
            else {
                String lastSegment = uri.getLastPathSegment();
                if (lastSegment != null) {
                    String lower = lastSegment.toLowerCase(Locale.US);
                    if (lower.lastIndexOf('.') >= 0 && !lower.endsWith(".png")) {
                        invalidName = true;
                    }
                }
            }
            if (invalidName) {
                Toast.makeText(activity, R.string.icon_png_invalid, Toast.LENGTH_SHORT).show();
                showIconChooserDialog(AppIconHelper.getSelectedIcon(activity));
                return;
            }
            try (InputStream inputStream = activity.getContentResolver()
                    .openInputStream(uri)) {
                if (inputStream == null) {
                    throw new IOException("Unable to open icon");
                }
                Bitmap bitmap = AppIconHelper.decodePng(inputStream);
                if (bitmap == null) {
                    throw new IOException("Unable to decode icon");
                }
                pendingCustomIcon = bitmap;
                showIconChooserDialog(AppIconHelper.ICON_CUSTOM);
            }
            catch (IOException | SecurityException | IllegalArgumentException
                   | OutOfMemoryError e) {
                Toast.makeText(activity, R.string.icon_png_invalid, Toast.LENGTH_SHORT).show();
                showIconChooserDialog(AppIconHelper.getSelectedIcon(activity));
            }
        }

        private void applyIconSelection(String selection, Bitmap customBitmap) {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            if (AppIconHelper.ICON_CUSTOM.equals(selection)) {
                Bitmap bitmap = pendingCustomIcon != null ? pendingCustomIcon : customBitmap;
                if (bitmap == null) {
                    bitmap = AppIconHelper.loadCustomIcon(activity);
                }
                if (bitmap == null) {
                    Toast.makeText(activity, R.string.icon_png_invalid,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!AppIconHelper.isCustomShortcutSupported(activity)) {
                    Toast.makeText(activity, R.string.icon_custom_unsupported,
                            Toast.LENGTH_LONG).show();
                    return;
                }
                if (!AppIconHelper.saveCustomIcon(activity, bitmap)) {
                    Toast.makeText(activity, R.string.icon_save_failed,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                int result = AppIconHelper.selectCustomIcon(activity, bitmap);
                pendingCustomIcon = null;
                if (result == AppIconHelper.CUSTOM_RESULT_PIN_REQUESTED) {
                    Toast.makeText(activity, R.string.icon_custom_pin_requested,
                            Toast.LENGTH_LONG).show();
                }
                else if (result == AppIconHelper.CUSTOM_RESULT_LEGACY_REQUESTED) {
                    Toast.makeText(activity, R.string.icon_custom_legacy_requested,
                            Toast.LENGTH_LONG).show();
                }
                else if (result == AppIconHelper.CUSTOM_RESULT_SHORTCUT_READY) {
                    Toast.makeText(activity, R.string.icon_custom_shortcut_ready,
                            Toast.LENGTH_LONG).show();
                }
                else if (result == AppIconHelper.CUSTOM_RESULT_UPDATED) {
                    Toast.makeText(activity, R.string.icon_custom_updated,
                            Toast.LENGTH_SHORT).show();
                }
                else {
                    Toast.makeText(activity, R.string.icon_custom_pin_failed,
                            Toast.LENGTH_LONG).show();
                }
                return;
            }
            pendingCustomIcon = null;
            AppIconHelper.selectBuiltInIcon(activity, selection);
        }

        private void setupAboutPreferences() {
            Preference iconPreference = findPreference(AppIconHelper.PREF_KEY);
            if (iconPreference != null) {
                iconPreference.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                    @Override
                    public boolean onPreferenceClick(Preference preference) {
                        pendingCustomIcon = null;
                        showIconChooserDialog(AppIconHelper.getSelectedIcon(getActivity()));
                        return true;
                    }
                });
            }

            Preference aboutPreference = findPreference("about_app");
            if (aboutPreference != null) {
                aboutPreference.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                    @Override
                    public boolean onPreferenceClick(Preference preference) {
                        TextView messageView = new TextView(getActivity());
                        CharSequence message;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            message = Html.fromHtml(getString(R.string.about_app_message),
                                    Html.FROM_HTML_MODE_LEGACY);
                        }
                        else {
                            message = Html.fromHtml(getString(R.string.about_app_message));
                        }
                        messageView.setText(message);
                        messageView.setMovementMethod(LinkMovementMethod.getInstance());
                        messageView.setLinkTextColor(Color.parseColor("#64B5F6"));
                        messageView.setTextSize(16);
                        messageView.setLineSpacing(dpToPx(2), 1.2f);
                        int aboutPadding = dpToPx(20);
                        messageView.setPadding(aboutPadding, dpToPx(8), aboutPadding, dpToPx(8));

                        TextView titleView = new TextView(getActivity());
                        titleView.setText(R.string.title_about_app);
                        titleView.setTextSize(20);
                        titleView.setTypeface(Typeface.DEFAULT_BOLD);
                        titleView.setPadding(aboutPadding, aboutPadding, aboutPadding, 0);

                        new AlertDialog.Builder(getActivity())
                                .setCustomTitle(titleView)
                                .setView(messageView)
                                .setPositiveButton(android.R.string.ok, null)
                                .show();
                        return true;
                    }
                });
            }

            Preference checkUpdatePreference = findPreference("check_update");
            if (checkUpdatePreference != null) {
                checkUpdatePreference.setSummary(getString(R.string.summary_check_update,
                        getVersionName(), getVersionCode()));
                checkUpdatePreference.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                    @Override
                    public boolean onPreferenceClick(Preference preference) {
                        checkForUpdates();
                        return true;
                    }
                });
            }

            DebugModePreference debugPreference = (DebugModePreference) findPreference("debug_logging");
            if (debugPreference != null) {
                debugPreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                    @Override
                    public boolean onPreferenceChange(Preference preference, Object newValue) {
                        DebugLogger.setEnabled(getActivity(), Boolean.TRUE.equals(newValue));
                        return true;
                    }
                });
                debugPreference.setOnLongClickListener(new DebugModePreference.OnLongClickListener() {
                    @Override
                    public boolean onLongClick() {
                        exportDebugLog();
                        return true;
                    }
                });
            }
        }

        private void exportDebugLog() {
            File logFile = DebugLogger.getLogFile(getActivity());
            if (!logFile.exists() || logFile.length() == 0) {
                Toast.makeText(getActivity(), R.string.debug_log_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, "moonlight-neko-log.txt");
            startActivityForResult(intent, REQUEST_EXPORT_LOG);
        }

        private void exportDebugLogToUri(Uri uri) {
            if (uri == null) {
                return;
            }
            DebugLogger.flush();
            File logFile = DebugLogger.getLogFile(getActivity());
            if (!logFile.exists() || logFile.length() == 0) {
                Toast.makeText(getActivity(), R.string.debug_log_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            try (InputStream inputStream = new FileInputStream(logFile);
                 OutputStream outputStream = getActivity().getContentResolver().openOutputStream(uri)) {
                if (outputStream == null) {
                    throw new IOException("Unable to open output stream");
                }
                byte[] buffer = new byte[8192];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }
                Toast.makeText(getActivity(), R.string.debug_log_export_success, Toast.LENGTH_SHORT).show();
            }
            catch (IOException e) {
                Toast.makeText(getActivity(), R.string.debug_log_export_failed, Toast.LENGTH_SHORT).show();
            }
        }

        private String getVersionName() {
            try {
                return getActivity().getPackageManager()
                        .getPackageInfo(getActivity().getPackageName(), 0).versionName;
            }
            catch (PackageManager.NameNotFoundException e) {
                return "";
            }
        }

        private long getVersionCode() {
            try {
                PackageInfo packageInfo = getActivity().getPackageManager()
                        .getPackageInfo(getActivity().getPackageName(), 0);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    return packageInfo.getLongVersionCode();
                }
                return packageInfo.versionCode;
            }
            catch (PackageManager.NameNotFoundException e) {
                return 0;
            }
        }

        private void checkForUpdates() {
            final Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            final String currentVersion = getVersionName();
            final SpinnerDialog spinner = SpinnerDialog.displayDialog(activity,
                    getString(R.string.title_check_update),
                    getString(R.string.check_update_checking), false);

            new Thread(new Runnable() {
                @Override
                public void run() {
                    JSONObject release = null;
                    String error = null;
                    try {
                        release = fetchLatestRelease();
                    }
                    catch (Exception e) {
                        error = e.getMessage();
                    }

                    final JSONObject finalRelease = release;
                    final String finalError = error;
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            spinner.dismiss();
                            if (activity.isFinishing()) {
                                return;
                            }
                            if (finalError != null) {
                                showCheckUpdateResult(getString(R.string.check_update_failed));
                                return;
                            }
                            if (finalRelease == null) {
                                showCheckUpdateResult(getString(R.string.check_update_no_release));
                                return;
                            }

                            String tagName = finalRelease.optString("tag_name", "");
                            if (tagName.length() == 0) {
                                showCheckUpdateResult(getString(R.string.check_update_no_release));
                                return;
                            }

                            String normalizedTag = tagName;
                            if (normalizedTag.startsWith("v") || normalizedTag.startsWith("V")) {
                                normalizedTag = normalizedTag.substring(1);
                            }
                            if (normalizedTag.equals(currentVersion)) {
                                showCheckUpdateResult(getString(R.string.check_update_latest, currentVersion));
                            }
                            else {
                                String releaseUrl = finalRelease.optString("html_url", "");
                                if (releaseUrl.length() == 0) {
                                    releaseUrl = "https://github.com/Carteahere/moonlight-neko/releases/latest";
                                }
                                String releaseBody = finalRelease.optString("body", "");
                                showCheckUpdateAvailable(getString(R.string.check_update_available,
                                        tagName, currentVersion), releaseUrl, releaseBody);
                            }
                        }
                    });
                }
            }).start();
        }

        private JSONObject fetchLatestRelease() throws Exception {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.github.com/repos/Carteahere/moonlight-neko/releases/latest");
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "moonlight-neko");
                int statusCode = connection.getResponseCode();
                if (statusCode == 404) {
                    return null;
                }
                if (statusCode != 200) {
                    throw new IOException("HTTP " + statusCode);
                }
                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
                return new JSONObject(response.toString());
            }
            finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }

        private TextView buildCheckUpdateTitle(Activity activity) {
            return com.limelight.utils.UiHelper.createDialogTitle(
                    activity, activity.getString(R.string.title_check_update));
        }

        private void showCheckUpdateResult(String message) {
            Activity activity = getActivity();
            if (activity == null || activity.isFinishing()) {
                return;
            }
            new AlertDialog.Builder(activity)
                    .setCustomTitle(buildCheckUpdateTitle(activity))
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        }

        private CharSequence renderMarkdown(String markdown) {
            SpannableStringBuilder builder = new SpannableStringBuilder();
            String[] lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
            boolean inCodeBlock = false;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.startsWith("```")) {
                    inCodeBlock = !inCodeBlock;
                    continue;
                }
                if (inCodeBlock) {
                    int start = builder.length();
                    builder.append(line).append('\n');
                    builder.setSpan(new TypefaceSpan("monospace"), start, builder.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    continue;
                }
                if (trimmed.isEmpty()) {
                    builder.append('\n');
                    continue;
                }

                int headingLevel = 0;
                while (headingLevel < trimmed.length() && trimmed.charAt(headingLevel) == '#') {
                    headingLevel++;
                }
                if (headingLevel >= 1 && headingLevel <= 6
                        && headingLevel < trimmed.length()
                        && trimmed.charAt(headingLevel) == ' ') {
                    int start = builder.length();
                    appendInlineMarkdown(builder, trimmed.substring(headingLevel + 1).trim());
                    builder.setSpan(new StyleSpan(Typeface.BOLD), start, builder.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    builder.setSpan(new RelativeSizeSpan(1.15f), start, builder.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")
                        || trimmed.startsWith("+ ")) {
                    builder.append("• ");
                    appendInlineMarkdown(builder, trimmed.substring(2).trim());
                }
                else if (isOrderedListItem(trimmed)) {
                    int index = 0;
                    while (index < trimmed.length()
                            && Character.isDigit(trimmed.charAt(index))) {
                        index++;
                    }
                    builder.append(trimmed, 0, index + 1).append(' ');
                    appendInlineMarkdown(builder, trimmed.substring(index + 2).trim());
                }
                else if (trimmed.startsWith(">")) {
                    builder.append("│ ");
                    appendInlineMarkdown(builder, trimmed.substring(1).trim());
                }
                else if (trimmed.equals("---") || trimmed.equals("***") || trimmed.equals("___")) {
                    builder.append("────────");
                }
                else {
                    appendInlineMarkdown(builder, trimmed);
                }
                builder.append('\n');
            }
            return builder;
        }

        private boolean isOrderedListItem(String line) {
            int index = 0;
            while (index < line.length() && Character.isDigit(line.charAt(index))) {
                index++;
            }
            return index > 0 && index + 1 < line.length()
                    && (line.charAt(index) == '.' || line.charAt(index) == ')')
                    && line.charAt(index + 1) == ' ';
        }

        private void appendInlineMarkdown(SpannableStringBuilder builder, String text) {
            int i = 0;
            while (i < text.length()) {
                char c = text.charAt(i);

                if (c == '\\' && i + 1 < text.length()) {
                    builder.append(text.charAt(i + 1));
                    i += 2;
                    continue;
                }

                if (c == '`') {
                    int end = text.indexOf('`', i + 1);
                    if (end > i) {
                        int start = builder.length();
                        builder.append(text, i + 1, end);
                        builder.setSpan(new TypefaceSpan("monospace"), start, builder.length(),
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        i = end + 1;
                        continue;
                    }
                }

                if (i + 1 < text.length()) {
                    char next = text.charAt(i + 1);
                    if ((c == '*' && next == '*') || (c == '_' && next == '_')) {
                        String delimiter = text.substring(i, i + 2);
                        int end = text.indexOf(delimiter, i + 2);
                        if (end > i + 2) {
                            int start = builder.length();
                            appendInlineMarkdown(builder, text.substring(i + 2, end));
                            builder.setSpan(new StyleSpan(Typeface.BOLD), start, builder.length(),
                                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            i = end + 2;
                            continue;
                        }
                    }
                }

                if (c == '*' || c == '_') {
                    int end = text.indexOf(c, i + 1);
                    if (end > i + 1) {
                        int start = builder.length();
                        appendInlineMarkdown(builder, text.substring(i + 1, end));
                        builder.setSpan(new StyleSpan(Typeface.ITALIC), start, builder.length(),
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        i = end + 1;
                        continue;
                    }
                }

                if (c == '[') {
                    int labelEnd = text.indexOf("](", i + 1);
                    if (labelEnd > i) {
                        int urlEnd = text.indexOf(')', labelEnd + 2);
                        if (urlEnd > labelEnd) {
                            int start = builder.length();
                            appendInlineMarkdown(builder, text.substring(i + 1, labelEnd));
                            String url = text.substring(labelEnd + 2, urlEnd).trim();
                            if (!url.isEmpty()) {
                                builder.setSpan(new URLSpan(url), start, builder.length(),
                                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }
                            i = urlEnd + 1;
                            continue;
                        }
                    }
                }

                builder.append(c);
                i++;
            }
        }

        private void showCheckUpdateAvailable(String message, final String releaseUrl, String releaseBody) {
            final Activity activity = getActivity();
            if (activity == null || activity.isFinishing()) {
                return;
            }

            final int padding = dpToPx(20);
            final LinearLayout container = new LinearLayout(activity);
            container.setOrientation(LinearLayout.VERTICAL);

            TextView messageView = new TextView(activity);
            messageView.setText(message);
            messageView.setTextSize(16);
            messageView.setLineSpacing(dpToPx(2), 1.2f);
            messageView.setPadding(padding, dpToPx(8), padding, dpToPx(4));
            container.addView(messageView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            final String bodyText = releaseBody == null ? "" : releaseBody.trim();
            final ScrollView scrollView = new ScrollView(activity);
            final TextView bodyView = new TextView(activity);
            bodyView.setTextSize(15);
            bodyView.setLineSpacing(dpToPx(2), 1.2f);
            bodyView.setPadding(padding, dpToPx(4), padding, dpToPx(8));
            if (!bodyText.isEmpty()) {
                bodyView.setText(renderMarkdown(bodyText));
                bodyView.setMovementMethod(LinkMovementMethod.getInstance());
            }
            scrollView.addView(bodyView, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            scrollView.setVisibility(View.GONE);
            container.addView(scrollView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            final AlertDialog dialog = new AlertDialog.Builder(activity)
                    .setCustomTitle(buildCheckUpdateTitle(activity))
                    .setView(container)
                    .setPositiveButton(R.string.check_update_go, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            try {
                                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)));
                            }
                            catch (ActivityNotFoundException e) {
                                Toast.makeText(activity, R.string.check_update_failed, Toast.LENGTH_SHORT).show();
                            }
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .create();

            dialog.setOnShowListener(new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface dialogInterface) {
                    if (bodyText.isEmpty() || dialog.getWindow() == null) {
                        return;
                    }
                    dialog.getWindow().getDecorView().post(new Runnable() {
                        @Override
                        public void run() {
                            if (activity.isFinishing() || dialog.getWindow() == null) {
                                return;
                            }

                            int baseHeight = dialog.getWindow().getDecorView().getHeight();
                            if (baseHeight <= 0) {
                                baseHeight = dpToPx(220);
                            }

                            int scrollWidth = container.getWidth();
                            if (scrollWidth <= 0) {
                                scrollWidth = activity.getResources().getDisplayMetrics().widthPixels;
                            }
                            scrollWidth = Math.max(1, scrollWidth);

                            bodyView.measure(
                                    View.MeasureSpec.makeMeasureSpec(scrollWidth, View.MeasureSpec.AT_MOST),
                                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                            int contentHeight = bodyView.getMeasuredHeight();

                            int maxBodyHeight = Math.round(baseHeight * 1.5f);
                            int screenHeight = activity.getResources().getDisplayMetrics().heightPixels;
                            maxBodyHeight = Math.min(maxBodyHeight,
                                    Math.max(dpToPx(80), screenHeight - baseHeight - dpToPx(48)));
                            int targetHeight = Math.min(contentHeight, maxBodyHeight);

                            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT, targetHeight);
                            scrollView.setLayoutParams(params);
                            scrollView.setVisibility(View.VISIBLE);
                        }
                    });
                }
            });
            dialog.show();
        }

    }
}
