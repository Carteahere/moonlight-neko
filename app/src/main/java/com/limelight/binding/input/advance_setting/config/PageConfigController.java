    package com.limelight.binding.input.advance_setting.config;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.ControllerManager;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

import java.util.ArrayList;
import java.util.List;

public class PageConfigController {


    private static final String CURRENT_CONFIG_KEY = "current_config_id";
    public static final String COLUMN_STRING_CONFIG_NAME = "config_name";
    public static final String COLUMN_BOOLEAN_TOUCH_ENABLE = "touch_enable";
    public static final String COLUMN_BOOLEAN_TOUCH_MODE = "touch_mode";
    public static final String COLUMN_BOOLEAN_MULTI_TOUCH = "multi_touch";
    private static final String COLUMN_INT_TOUCH_SENSE = "touch_sense";
    public static final String COLUMN_BOOLEAN_GAME_VIBRATOR = "game_vibrator";
    public static final String COLUMN_BOOLEAN_BUTTON_VIBRATOR = "button_vibrator";
    public static final String COLUMN_BOOLEAN_LOCAL_CURSOR = "local_cursor";
    public static final String COLUMN_LONG_CONFIG_ID = "config_id";

    private SuperPageLayout pageConfig;
    private Context context;
    private ControllerManager controllerManager;
    private Long currentConfigId = 0L;
    private Spinner configSelectSpinner;

    private List<Long> configIds = new ArrayList<>();
    private List<String> configNames = new ArrayList<>();

    // Shared listeners for the two mutually-exclusive mode switches. Kept as
    // fields so programmatic state sync can detach/reattach without recursion.
    private final CompoundButton.OnCheckedChangeListener trackpadListener =
            new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    ContentValues values = new ContentValues();
                    values.put(COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(isChecked));
                    if (isChecked) {
                        setMultiTouchSwitchChecked(false);
                    }
                    controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, values);
                    controllerManager.getTouchController().setTouchMode(isChecked);
                    refreshSwitchStates();
                }
            };

    private final CompoundButton.OnCheckedChangeListener multiTouchListener =
            new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    ContentValues values = new ContentValues();
                    values.put(COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(isChecked));
                    if (isChecked) {
                        values.put(COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(false));
                        setTrackpadSwitchChecked(false);
                        controllerManager.getTouchController().setTouchMode(false);
                    }
                    controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, values);
                    ((com.limelight.Game) context).setMultiTouchEnabled(isChecked);
                    refreshSwitchStates();
                }
            };



    public PageConfigController(ControllerManager controllerManager, Context context){
        this.context = context;
        this.pageConfig = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_config,null);
        this.controllerManager = controllerManager;
        configSelectSpinner = pageConfig.findViewById(R.id.config_select_spinner);

        pageConfig.findViewById(R.id.add_config_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SuperPageLayout pageWindow = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_window,null);
                TextView title = pageWindow.findViewById(R.id.window_title);
                title.setText(context.getString(R.string.config_name_title));
                EditText editText = pageWindow.findViewById(R.id.window_edittext);
                pageWindow.findViewById(R.id.window_confirm).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String configName = editText.getText().toString();
                        if (!configName.matches("^.{1,10}$")){
                            Toast.makeText(context, context.getString(R.string.config_name_invalid_short), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        ContentValues contentValues = new ContentValues();
                        contentValues.put(COLUMN_LONG_CONFIG_ID,System.currentTimeMillis());
                        contentValues.put(COLUMN_STRING_CONFIG_NAME,configName);
                        contentValues.put(COLUMN_BOOLEAN_TOUCH_ENABLE,String.valueOf(true));
                        contentValues.put(COLUMN_BOOLEAN_TOUCH_MODE,String.valueOf(true));
                        contentValues.put(COLUMN_INT_TOUCH_SENSE,100);
                        controllerManager.getSuperConfigDatabaseHelper().insertConfig(contentValues);
                        returnPrePage(pageWindow.getLastPage());
                        loadAllConfigToSpinner();
                        loadCurrentConfig();
                    }
                });
                pageWindow.findViewById(R.id.window_cancel).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        returnPrePage(pageWindow.getLastPage());
                    }
                });
                controllerManager.getSuperPagesController().openNewPage(pageWindow);
            }
        });
        pageConfig.findViewById(R.id.rename_config_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SuperPageLayout pageWindow = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_window,null);
                TextView title = pageWindow.findViewById(R.id.window_title);
                title.setText(context.getString(R.string.config_name_title));
                EditText editText = pageWindow.findViewById(R.id.window_edittext);
                editText.setText((String) controllerManager.getSuperConfigDatabaseHelper()
                        .queryConfigAttribute(currentConfigId, COLUMN_STRING_CONFIG_NAME, "default"));
                pageWindow.findViewById(R.id.window_confirm).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (currentConfigId.equals(0L)){
                            returnPrePage(pageWindow.getLastPage());
                            return;
                        }
                        String configNewName = editText.getText().toString();
                        if (!configNewName.matches("^.{1,10}$")){
                            Toast.makeText(context, context.getString(R.string.config_name_invalid_short), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        ContentValues contentValues = new ContentValues();
                        contentValues.put(COLUMN_STRING_CONFIG_NAME,configNewName);
                        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId,contentValues);
                        returnPrePage(pageWindow.getLastPage());
                        loadAllConfigToSpinner();
                        loadCurrentConfig();
                    }
                });
                pageWindow.findViewById(R.id.window_cancel).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        returnPrePage(pageWindow.getLastPage());
                    }
                });
                controllerManager.getSuperPagesController().openNewPage(pageWindow);
            }
        });
        pageConfig.findViewById(R.id.delete_config_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SuperPageLayout pageWindow = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_window,null);
                TextView title = pageWindow.findViewById(R.id.window_title);
                String titleString = context.getString(R.string.config_delete_short, configNames.get(configIds.indexOf(currentConfigId)));
                title.setText(titleString);
                pageWindow.findViewById(R.id.window_edittext).setVisibility(View.GONE);
                pageWindow.findViewById(R.id.window_confirm).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (currentConfigId.equals(0L)){
                            returnPrePage(pageWindow.getLastPage());
                            return;
                        }
                        controllerManager.getSuperConfigDatabaseHelper().deleteConfig(currentConfigId);
                        SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
                        editor.putLong(CURRENT_CONFIG_KEY,0L);
                        editor.apply();
                        loadAllConfigToSpinner();
                        loadCurrentConfig();
                        returnPrePage(pageWindow.getLastPage());
                    }
                });
                pageWindow.findViewById(R.id.window_cancel).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        returnPrePage(pageWindow.getLastPage());
                    }
                });
                controllerManager.getSuperPagesController().openNewPage(pageWindow);
            }
        });

    }

    public void initConfig(){
        loadAllConfigToSpinner();
        loadCurrentConfig();
    }

    private void loadAllConfigToSpinner(){
        configIds = controllerManager.getSuperConfigDatabaseHelper().queryAllConfigIds();
        if (!configIds.contains(0L)){
            ContentValues contentValues = new ContentValues();
            contentValues.put(COLUMN_LONG_CONFIG_ID,0L);
            contentValues.put(COLUMN_STRING_CONFIG_NAME,"default");
            controllerManager.getSuperConfigDatabaseHelper().insertConfig(contentValues);
            configIds = controllerManager.getSuperConfigDatabaseHelper().queryAllConfigIds();
        }
        configNames.clear();
        for (Long configId : configIds){
            String name = (String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(configId,COLUMN_STRING_CONFIG_NAME,"default");
            configNames.add(name);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context,
                R.layout.config_spinner_item,
                configNames
        );
        adapter.setDropDownViewResource(R.layout.config_spinner_dropdown_item);
        configSelectSpinner.setAdapter(adapter);
    }

    private void loadCurrentConfig(){
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        currentConfigId = sharedPreferences.getLong(CURRENT_CONFIG_KEY,0L);
        if (!configIds.contains(currentConfigId)) {
            currentConfigId = 0L;
            sharedPreferences.edit().putLong(CURRENT_CONFIG_KEY, currentConfigId).apply();
        }
        configSelectSpinner.setOnItemSelectedListener(null);
        configSelectSpinner.setSelection(configIds.indexOf(currentConfigId));
        configSelectSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Long configId = configIds.get(position);
                PreferenceManager.getDefaultSharedPreferences(context)
                        .edit().putLong(CURRENT_CONFIG_KEY, configId).apply();
                if (!configId.equals(currentConfigId)) {
                    loadCurrentConfig();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        loadMouseEnable();
        loadMouseMode();
        loadMultiTouch();
        loadMouseSense();
        loadGameVibrator();
        loadButtonVibrator();
        loadLocalCursor();
        controllerManager.getElementController().loadAllElement(currentConfigId);
        if (currentConfigId == 0L){
            pageConfig.findViewById(R.id.rename_config_button).setVisibility(View.GONE);
            pageConfig.findViewById(R.id.delete_config_button).setVisibility(View.GONE);
        } else {
            pageConfig.findViewById(R.id.rename_config_button).setVisibility(View.VISIBLE);
            pageConfig.findViewById(R.id.delete_config_button).setVisibility(View.VISIBLE);
        }
    }

    private void loadMouseEnable(){
        Switch mouseEnableSwitch = pageConfig.findViewById(R.id.mouse_enable_switch);
        boolean mouseEnable = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, COLUMN_BOOLEAN_TOUCH_ENABLE, String.valueOf(true)));
        mouseEnableSwitch.setOnCheckedChangeListener(null);
        mouseEnableSwitch.setChecked(mouseEnable);
        controllerManager.getTouchController().enableTouch(mouseEnable);
        mouseEnableSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_BOOLEAN_TOUCH_ENABLE,String.valueOf(isChecked));
                controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId,contentValues);
                controllerManager.getTouchController().enableTouch(isChecked);
                refreshSwitchStates();
            }
        });
    }

    /**
     * Programmatically unchecks the multi-touch switch without firing its
     * listener (avoids recursive mutual-exclusion callbacks) and syncs the
     * underlying mode state.
     */
    private void setMultiTouchSwitchChecked(boolean checked) {
        Switch multiTouchSwitch = pageConfig.findViewById(R.id.multi_touch_enable_switch);
        multiTouchSwitch.setOnCheckedChangeListener(null);
        multiTouchSwitch.setChecked(checked);
        ((com.limelight.Game) context).setMultiTouchEnabled(checked);
        ContentValues values = new ContentValues();
        values.put(COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(checked));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, values);
        multiTouchSwitch.setOnCheckedChangeListener(multiTouchListener);
    }

    /** Programmatically sets the trackpad switch without firing its listener. */
    private void setTrackpadSwitchChecked(boolean checked) {
        Switch trackpadSwitch = pageConfig.findViewById(R.id.trackpad_enable_switch);
        trackpadSwitch.setOnCheckedChangeListener(null);
        trackpadSwitch.setChecked(checked);
        ContentValues values = new ContentValues();
        values.put(COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(checked));
        controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId, values);
        controllerManager.getTouchController().setTouchMode(checked);
        trackpadSwitch.setOnCheckedChangeListener(trackpadListener);
    }

    /** Greys out and re-enables dependent switches per the current toggle states. */
    private void refreshSwitchStates() {
        Switch touchEnableSwitch = pageConfig.findViewById(R.id.mouse_enable_switch);
        Switch trackpadSwitch = pageConfig.findViewById(R.id.trackpad_enable_switch);
        Switch multiTouchSwitch = pageConfig.findViewById(R.id.multi_touch_enable_switch);
        Switch localCursorSwitch = pageConfig.findViewById(R.id.local_cursor_enable_switch);
        boolean touchEnable = touchEnableSwitch.isChecked();
        boolean trackpad = trackpadSwitch.isChecked();

        multiTouchSwitch.setEnabled(touchEnable);
        multiTouchSwitch.setAlpha(touchEnable ? 1f : 0.4f);

        trackpadSwitch.setEnabled(touchEnable);
        trackpadSwitch.setAlpha(touchEnable ? 1f : 0.4f);

        boolean cursorUsable = touchEnable && trackpad;
        localCursorSwitch.setEnabled(cursorUsable);
        localCursorSwitch.setAlpha(cursorUsable ? 1f : 0.4f);
    }

    private void loadMouseMode(){
        Switch mouseModeSwitch = pageConfig.findViewById(R.id.trackpad_enable_switch);
        boolean mouseMode = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, COLUMN_BOOLEAN_TOUCH_MODE, String.valueOf(true)));
        mouseModeSwitch.setOnCheckedChangeListener(null);
        mouseModeSwitch.setChecked(mouseMode);
        controllerManager.getTouchController().setTouchMode(mouseMode);
        mouseModeSwitch.setOnCheckedChangeListener(trackpadListener);
    }

    private void loadMultiTouch(){
        Switch multiTouchSwitch = pageConfig.findViewById(R.id.multi_touch_enable_switch);
        boolean multiTouch = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper()
                .queryConfigAttribute(currentConfigId, COLUMN_BOOLEAN_MULTI_TOUCH, String.valueOf(false)));
        multiTouchSwitch.setOnCheckedChangeListener(null);
        multiTouchSwitch.setChecked(multiTouch);
        ((com.limelight.Game) context).setMultiTouchEnabled(multiTouch);
        multiTouchSwitch.setOnCheckedChangeListener(multiTouchListener);
    }

    private void loadMouseSense(){
        NumberSeekbar mouseSenseSeekBar = pageConfig.findViewById(R.id.mouse_sense_number_seekbar);
        int mouseSense = ((Long) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, COLUMN_INT_TOUCH_SENSE, 100L)).intValue();
        mouseSenseSeekBar.setValueWithNoCallBack(mouseSense);
        controllerManager.getTouchController().adjustTouchSense(mouseSense);
        mouseSenseSeekBar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_INT_TOUCH_SENSE,seekBar.getProgress());
                controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId,contentValues);
                controllerManager.getTouchController().adjustTouchSense(seekBar.getProgress());
            }
        });
    }


    private void loadGameVibrator(){
        Switch gameVibratorSwitch = pageConfig.findViewById(R.id.game_vibrator_enable_switch);
        boolean gameVibrator = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, COLUMN_BOOLEAN_GAME_VIBRATOR, String.valueOf(false)));
        gameVibratorSwitch.setOnCheckedChangeListener(null);
        gameVibratorSwitch.setChecked(gameVibrator);
        controllerManager.getElementController().setGameVibrator(gameVibrator);
        gameVibratorSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_BOOLEAN_GAME_VIBRATOR,String.valueOf(isChecked));
                controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId,contentValues);
                controllerManager.getElementController().setGameVibrator(isChecked);
            }
        });
    }

    private void loadButtonVibrator(){
        Switch buttonVibratorSwitch = pageConfig.findViewById(R.id.button_vibrator_enable_switch);
        boolean buttonVibrator = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, COLUMN_BOOLEAN_BUTTON_VIBRATOR, String.valueOf(false)));
        buttonVibratorSwitch.setOnCheckedChangeListener(null);
        buttonVibratorSwitch.setChecked(buttonVibrator);
        controllerManager.getElementController().setButtonVibrator(buttonVibrator);
        buttonVibratorSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_BOOLEAN_BUTTON_VIBRATOR,String.valueOf(isChecked));
                controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId,contentValues);
                controllerManager.getElementController().setButtonVibrator(isChecked);
            }
        });
    }

    private void loadLocalCursor(){
        Switch localCursorSwitch = pageConfig.findViewById(R.id.local_cursor_enable_switch);
        boolean localCursor = Boolean.parseBoolean((String) controllerManager.getSuperConfigDatabaseHelper().queryConfigAttribute(currentConfigId, COLUMN_BOOLEAN_LOCAL_CURSOR, String.valueOf(false)));
        localCursorSwitch.setOnCheckedChangeListener(null);
        localCursorSwitch.setChecked(localCursor);
        ((com.limelight.Game) context).setLocalCursorEnabled(localCursor);
        refreshSwitchStates();
        localCursorSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(COLUMN_BOOLEAN_LOCAL_CURSOR,String.valueOf(isChecked));
                controllerManager.getSuperConfigDatabaseHelper().updateConfig(currentConfigId,contentValues);
                ((com.limelight.Game) context).setLocalCursorEnabled(isChecked);
            }
        });
    }

    public Long getCurrentConfigId(){
        return currentConfigId;
    }

    public boolean switchConfig(long configId) {
        if (!configIds.contains(configId)) {
            return false;
        }
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putLong(CURRENT_CONFIG_KEY, configId).apply();
        loadCurrentConfig();
        return true;
    }

    public void open(){
        controllerManager.getSuperPagesController().openNewPage(pageConfig);
        pageConfig.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                controllerManager.getSuperPagesController().openNewPage(controllerManager.getSuperPagesController().getPageNull());
            }
        });

    }

    public void returnPrePage(SuperPageLayout prePage){
        controllerManager.getSuperPagesController().openNewPage(prePage);
    }

}
