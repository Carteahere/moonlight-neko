package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.Preference;
import android.text.InputFilter;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.utils.UiHelper;

public class AudioDelayPreference extends Preference {

    public AudioDelayPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onClick() {
        showAudioDelayDialog();
    }

    private void showAudioDelayDialog() {
        final Context context = getContext();
        final int minDelay = PreferenceConfiguration.AUDIO_DELAY_MIN;
        final int maxDelay = PreferenceConfiguration.AUDIO_DELAY_MAX;
        final int defaultDelay = PreferenceConfiguration.DEFAULT_AUDIO_DELAY;
        final int currentDelay = PreferenceConfiguration.getAudioDelay(context);

        View contentView = View.inflate(context, R.layout.dialog_audio_delay, null);
        final EditText delayEdit = (EditText) contentView.findViewById(R.id.audio_delay_edit);
        final SeekBar delaySeekBar = (SeekBar) contentView.findViewById(R.id.audio_delay_seekbar);

        delayEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        delayEdit.setFilters(new InputFilter[] { new InputFilter.LengthFilter(4) });
        delaySeekBar.setMax(maxDelay - minDelay);
        delaySeekBar.setProgress(currentDelay - minDelay);
        delayEdit.setText(String.valueOf(currentDelay));
        delayEdit.setSelection(delayEdit.getText().length());

        final Runnable applyTypedValue = new Runnable() {
            @Override
            public void run() {
                int value;
                try {
                    value = Integer.parseInt(delayEdit.getText().toString().trim());
                }
                catch (NumberFormatException e) {
                    value = delaySeekBar.getProgress() + minDelay;
                }
                value = Math.max(minDelay, Math.min(maxDelay, value));
                delaySeekBar.setProgress(value - minDelay);
                String normalized = String.valueOf(value);
                delayEdit.setText(normalized);
                delayEdit.setSelection(normalized.length());
            }
        };

        final Runnable resetToDefaults = new Runnable() {
            @Override
            public void run() {
                delaySeekBar.setProgress(defaultDelay - minDelay);
                String normalized = String.valueOf(defaultDelay);
                delayEdit.setText(normalized);
                delayEdit.setSelection(normalized.length());
                PreferenceConfiguration.setAudioDelay(context, defaultDelay);
            }
        };

        delaySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int value = progress + minDelay;
                String text = String.valueOf(value);
                if (!text.equals(delayEdit.getText().toString())) {
                    delayEdit.setText(text);
                    delayEdit.setSelection(text.length());
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        delayEdit.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO
                        || actionId == EditorInfo.IME_ACTION_NEXT
                        || actionId == EditorInfo.IME_ACTION_SEND
                        || actionId == EditorInfo.IME_ACTION_SEARCH
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    applyTypedValue.run();
                    delayEdit.clearFocus();
                    return true;
                }
                return false;
            }
        });

        delayEdit.setOnFocusChangeListener(new View.OnFocusChangeListener() {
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
                                int delay = delaySeekBar.getProgress() + minDelay;
                                PreferenceConfiguration.setAudioDelay(context, delay);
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
