package com.limelight.binding.input.advance_setting;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.binding.input.advance_setting.element.ElementController;
import com.limelight.binding.input.advance_setting.superpage.NumberSeekbar;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;
import com.limelight.binding.input.advance_setting.superpage.SuperPagesController;
import com.limelight.preferences.PreferenceConfiguration;

public class PageSuperMenuController {

    private Context context;
    private ControllerManager controllerManager;
    private SuperPagesController superPagesController;
    private SuperPageLayout pageNull;
    private SuperPageLayout superMenuPage;
    private SuperPageLayout fastSettingsPage;
    private LinearLayout listLayout;
    private TextView editModeText;

    public PageSuperMenuController(Context context, ControllerManager controllerManager) {
        this.context = context;
        this.controllerManager = controllerManager;
        superMenuPage = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_super_menu,null);
        listLayout = superMenuPage.findViewById(R.id.page_super_menu_list);
        editModeText = superMenuPage.findViewById(R.id.page_super_menu_edit_mode_text);
        superPagesController = controllerManager.getSuperPagesController();
        pageNull = superPagesController.getPageNull();
        pageNull.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                superPagesController.openNewPage(superMenuPage);
            }
        });
        superMenuPage.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                superPagesController.openNewPage(pageNull);
                pageNull.setPageReturnListener(new SuperPageLayout.ReturnListener() {
                    @Override
                    public void returnCallBack() {
                        superPagesController.openNewPage(superMenuPage);
                    }
                });
            }
        });
        superMenuPage.findViewById(R.id.page_super_menu_config_page).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                controllerManager.getPageConfigController().open();
            }
        });

        superMenuPage.findViewById(R.id.page_super_menu_edit_mode).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ElementController elementController = controllerManager.getElementController();
                if (elementController.getMode() == ElementController.Mode.Edit) {
                    elementController.changeMode(ElementController.Mode.Normal);
                    elementController.clearLastEditInfoPage();
                    updateEditModeText();
                }
                else {
                    elementController.clearLastEditInfoPage();
                    elementController.changeMode(ElementController.Mode.Edit);
                    elementController.open();
                    updateEditModeText();
                }
            }
        });
        superMenuPage.findViewById(R.id.page_super_menu_keyboard).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                controllerManager.getKeyboardUIController().toggle();
            }
        });

        fastSettingsPage = (SuperPageLayout) LayoutInflater.from(context)
                .inflate(R.layout.page_fast_settings, null);
        fastSettingsPage.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                superPagesController.openNewPage(superMenuPage);
            }
        });

        NumberSeekbar brightnessSeekbar = fastSettingsPage.findViewById(
                R.id.page_fast_settings_brightness);
        brightnessSeekbar.setProgressMin(PreferenceConfiguration.BRIGHTNESS_MIN);
        brightnessSeekbar.setProgressMax(PreferenceConfiguration.BRIGHTNESS_MAX);
        brightnessSeekbar.setValueWithNoCallBack(PreferenceConfiguration.clampBrightness(
                ((Game) context).getPrefConfig().brightness));
        brightnessSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int clamped = PreferenceConfiguration.clampBrightness(progress);
                if (clamped != progress) {
                    setBrightnessSeekbarValue(clamped);
                    return;
                }
                ((Game) context).previewBrightness(clamped);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                ((Game) context).applyBrightness(
                        PreferenceConfiguration.clampBrightness(seekBar.getProgress()));
            }
        });

        NumberSeekbar audioDelaySeekbar = fastSettingsPage.findViewById(
                R.id.page_fast_settings_audio_delay);
        audioDelaySeekbar.setProgressMin(PreferenceConfiguration.AUDIO_DELAY_MIN);
        audioDelaySeekbar.setProgressMax(PreferenceConfiguration.AUDIO_DELAY_MAX);
        audioDelaySeekbar.setValueWithNoCallBack(PreferenceConfiguration.clampAudioDelay(
                ((Game) context).getPrefConfig().audioDelay));
        audioDelaySeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int clamped = PreferenceConfiguration.clampAudioDelay(progress);
                if (clamped != progress) {
                    setAudioDelaySeekbarValue(clamped);
                    return;
                }
                ((Game) context).previewAudioDelay(clamped);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                ((Game) context).applyAudioDelay(
                        PreferenceConfiguration.clampAudioDelay(seekBar.getProgress()));
            }
        });

        NumberSeekbar bitrateSeekbar = fastSettingsPage.findViewById(R.id.page_fast_settings_bitrate);
        bitrateSeekbar.setProgressMin(1);
        bitrateSeekbar.setProgressMax(1000);
        bitrateSeekbar.setValueWithNoCallBack(Math.max(1,
                Math.round(((Game) context).getPrefConfig().bitrate / 1000f)));
        bitrateSeekbar.setOnNumberSeekbarChangeListener(new NumberSeekbar.OnNumberSeekbarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                ((Game) context).applyBitrate(seekBar.getProgress() * 1000);
            }
        });

        Switch stretchSwitch = fastSettingsPage.findViewById(R.id.page_fast_settings_stretch);
        stretchSwitch.setChecked(((Game) context).getPrefConfig().stretchVideo);
        stretchSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ((Game) context).applyStretchVideo(isChecked);
            }
        });

        Switch gyroAimSwitch = fastSettingsPage.findViewById(R.id.page_fast_settings_gyro_aim);
        gyroAimSwitch.setChecked(((Game) context).getPrefConfig().gyroAim);
        gyroAimSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ((Game) context).applyGyroAim(isChecked);
            }
        });

        Switch autoRotateSwitch = fastSettingsPage.findViewById(R.id.page_fast_settings_auto_rotate);
        autoRotateSwitch.setChecked(((Game) context).getPrefConfig().autoRotate);
        autoRotateSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ((Game) context).applyAutoRotate(isChecked);
            }
        });

        Switch buttonFadeOutSwitch = fastSettingsPage.findViewById(
                R.id.page_fast_settings_button_fade_out);
        buttonFadeOutSwitch.setChecked(((Game) context).getPrefConfig().buttonFadeOut);
        buttonFadeOutSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ((Game) context).applyButtonFadeOut(isChecked);
            }
        });

        Switch twoFingerZoomSwitch = fastSettingsPage.findViewById(
                R.id.page_fast_settings_two_finger_zoom);
        twoFingerZoomSwitch.setChecked(((Game) context).getPrefConfig().twoFingerZoom);
        twoFingerZoomSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ((Game) context).applyTwoFingerZoom(isChecked);
            }
        });

        fastSettingsPage.findViewById(R.id.page_fast_settings_send_clipboard).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ((Game) context).sendClipboardText();
            }
        });

        fastSettingsPage.findViewById(R.id.page_fast_settings_reconnect).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ((Game) context).reconnect();
            }
        });

        superMenuPage.findViewById(R.id.page_super_menu_fast_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshFastSettings();
                superPagesController.openNewPage(fastSettingsPage);
            }
        });

        superMenuPage.findViewById(R.id.page_super_menu_disconnect).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ((Game)context).disconnect();
            }
        });

    }

    private void setBrightnessSeekbarValue(int percent) {
        if (fastSettingsPage == null) {
            return;
        }
        NumberSeekbar brightnessSeekbar = fastSettingsPage.findViewById(
                R.id.page_fast_settings_brightness);
        if (brightnessSeekbar != null) {
            brightnessSeekbar.setValueWithNoCallBack(percent);
        }
    }

    private void setAudioDelaySeekbarValue(int delayMs) {
        if (fastSettingsPage == null) {
            return;
        }
        NumberSeekbar audioDelaySeekbar = fastSettingsPage.findViewById(
                R.id.page_fast_settings_audio_delay);
        if (audioDelaySeekbar != null) {
            audioDelaySeekbar.setValueWithNoCallBack(delayMs);
        }
    }

    private void refreshFastSettings() {
        if (fastSettingsPage == null) {
            return;
        }
        NumberSeekbar brightnessSeekbar = fastSettingsPage.findViewById(
                R.id.page_fast_settings_brightness);
        brightnessSeekbar.setValueWithNoCallBack(PreferenceConfiguration.clampBrightness(
                ((Game) context).getPrefConfig().brightness));
        NumberSeekbar audioDelaySeekbar = fastSettingsPage.findViewById(
                R.id.page_fast_settings_audio_delay);
        audioDelaySeekbar.setValueWithNoCallBack(PreferenceConfiguration.clampAudioDelay(
                ((Game) context).getPrefConfig().audioDelay));
        NumberSeekbar bitrateSeekbar = fastSettingsPage.findViewById(R.id.page_fast_settings_bitrate);
        bitrateSeekbar.setValueWithNoCallBack(Math.max(1,
                Math.min(1000, Math.round(((Game) context).getPrefConfig().bitrate / 1000f))));
        Switch stretchSwitch = fastSettingsPage.findViewById(R.id.page_fast_settings_stretch);
        stretchSwitch.setChecked(((Game) context).getPrefConfig().stretchVideo);
        Switch autoRotateSwitch = fastSettingsPage.findViewById(R.id.page_fast_settings_auto_rotate);
        autoRotateSwitch.setChecked(((Game) context).getPrefConfig().autoRotate);
        Switch buttonFadeOutSwitch = fastSettingsPage.findViewById(
                R.id.page_fast_settings_button_fade_out);
        buttonFadeOutSwitch.setChecked(((Game) context).getPrefConfig().buttonFadeOut);
        Switch twoFingerZoomSwitch = fastSettingsPage.findViewById(
                R.id.page_fast_settings_two_finger_zoom);
        twoFingerZoomSwitch.setChecked(((Game) context).getPrefConfig().twoFingerZoom);
        Switch gyroAimSwitch = fastSettingsPage.findViewById(R.id.page_fast_settings_gyro_aim);
        gyroAimSwitch.setChecked(((Game) context).getPrefConfig().gyroAim);
    }

    public void updateEditModeText() {
        if (editModeText == null) {
            return;
        }
        boolean editing = controllerManager.getElementController().getMode() == ElementController.Mode.Edit;
        editModeText.setText(editing
                ? context.getString(R.string.super_menu_exit_edit)
                : context.getString(R.string.super_menu_edit_mode));
    }

    public void open(){
        updateEditModeText();
        superPagesController.openNewPage(pageNull);
        pageNull.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                superPagesController.openNewPage(superMenuPage);
            }
        });
        superMenuPage.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                superPagesController.openNewPage(pageNull);
                pageNull.setPageReturnListener(new SuperPageLayout.ReturnListener() {
                    @Override
                    public void returnCallBack() {
                        superPagesController.openNewPage(superMenuPage);
                    }
                });
            }
        });
    }

    public void addItem(ItemPageSuperMenu itemPageSuperMenu){
        listLayout.addView(itemPageSuperMenu.getView(),listLayout.getChildCount() - 1);
    }

}
