package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.preference.Preference;
import android.preference.PreferenceManager;
import android.text.InputFilter;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.utils.UiHelper;

public class GyroAimParametersPreference extends Preference {

    public GyroAimParametersPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onClick() {
        showParametersDialog();
    }

    private void showParametersDialog() {
        final Context context = getContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        final int minSensitivity = PreferenceConfiguration.GYRO_AIM_SENSITIVITY_MIN;
        final int maxSensitivity = PreferenceConfiguration.GYRO_AIM_SENSITIVITY_MAX;
        final int defaultSensitivity = PreferenceConfiguration.DEFAULT_GYRO_AIM_SENSITIVITY;

        int currentSensitivity = prefs.getInt(
                PreferenceConfiguration.GYRO_AIM_SENSITIVITY_PREF_STRING, defaultSensitivity);
        currentSensitivity = Math.max(minSensitivity, Math.min(maxSensitivity, currentSensitivity));
        boolean currentInvertVertical = prefs.getBoolean(
                PreferenceConfiguration.GYRO_AIM_INVERT_VERTICAL_PREF_STRING, false);
        boolean currentInvertHorizontal = prefs.getBoolean(
                PreferenceConfiguration.GYRO_AIM_INVERT_HORIZONTAL_PREF_STRING, false);

        View contentView = View.inflate(context, R.layout.dialog_gyro_aim_parameters, null);
        final EditText sensitivityEdit = (EditText) contentView.findViewById(
                R.id.gyro_aim_sensitivity_edit);
        final SeekBar sensitivitySeekBar = (SeekBar) contentView.findViewById(
                R.id.gyro_aim_sensitivity_seekbar);
        final Switch invertVerticalSwitch = (Switch) contentView.findViewById(
                R.id.gyro_aim_invert_vertical);
        final Switch invertHorizontalSwitch = (Switch) contentView.findViewById(
                R.id.gyro_aim_invert_horizontal);

        sensitivityEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        sensitivityEdit.setFilters(new InputFilter[] { new InputFilter.LengthFilter(3) });
        sensitivitySeekBar.setMax(maxSensitivity - minSensitivity);
        sensitivitySeekBar.setProgress(currentSensitivity - minSensitivity);
        sensitivityEdit.setText(String.valueOf(currentSensitivity));
        sensitivityEdit.setSelection(sensitivityEdit.getText().length());
        invertVerticalSwitch.setChecked(currentInvertVertical);
        invertHorizontalSwitch.setChecked(currentInvertHorizontal);

        final Runnable applyTypedValue = new Runnable() {
            @Override
            public void run() {
                int value;
                try {
                    value = Integer.parseInt(sensitivityEdit.getText().toString().trim());
                }
                catch (NumberFormatException e) {
                    value = sensitivitySeekBar.getProgress() + minSensitivity;
                }
                value = Math.max(minSensitivity, Math.min(maxSensitivity, value));
                sensitivitySeekBar.setProgress(value - minSensitivity);
                String normalized = String.valueOf(value);
                sensitivityEdit.setText(normalized);
                sensitivityEdit.setSelection(normalized.length());
            }
        };

        final Runnable resetToDefaults = new Runnable() {
            @Override
            public void run() {
                sensitivitySeekBar.setProgress(defaultSensitivity - minSensitivity);
                String normalized = String.valueOf(defaultSensitivity);
                sensitivityEdit.setText(normalized);
                sensitivityEdit.setSelection(normalized.length());
                invertVerticalSwitch.setChecked(false);
                invertHorizontalSwitch.setChecked(false);
                PreferenceConfiguration.saveGyroAimParameters(context, defaultSensitivity,
                        false, false);
            }
        };

        sensitivitySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int value = progress + minSensitivity;
                String text = String.valueOf(value);
                if (!text.equals(sensitivityEdit.getText().toString())) {
                    sensitivityEdit.setText(text);
                    sensitivityEdit.setSelection(text.length());
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        sensitivityEdit.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO
                        || actionId == EditorInfo.IME_ACTION_NEXT
                        || actionId == EditorInfo.IME_ACTION_SEND
                        || actionId == EditorInfo.IME_ACTION_SEARCH
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    applyTypedValue.run();
                    sensitivityEdit.clearFocus();
                    return true;
                }
                return false;
            }
        });

        sensitivityEdit.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) {
                    applyTypedValue.run();
                }
            }
        });

        final AlertDialog dialog = new AlertDialog.Builder(context)
                .setCustomTitle(UiHelper.createDialogTitle(context, getTitle()))
                .setView(contentView)
                .setNeutralButton(R.string.gyro_aim_reset, null)
                .setNegativeButton(R.string.gyro_aim_cancel, null)
                .setPositiveButton(R.string.gyro_aim_confirm,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                applyTypedValue.run();
                                int sensitivity = sensitivitySeekBar.getProgress() + minSensitivity;
                                PreferenceConfiguration.saveGyroAimParameters(context, sensitivity,
                                        invertVerticalSwitch.isChecked(),
                                        invertHorizontalSwitch.isChecked());
                            }
                        })
                .create();

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                resetToDefaults.run();
                            }
                        });
            }
        });

        dialog.show();
    }
}
