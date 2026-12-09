package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.preference.DialogPreference;
import android.preference.ListPreference;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.limelight.R;

import java.util.Arrays;

public class CustomResolutionPreference extends DialogPreference {

    private static final String CUSTOM_RESOLUTION_KEY = "custom_resolution";
    private static final String RESOLUTION_KEY = "list_resolution";
    private static final long MAX_RESOLUTION = 2100000000L;

    private EditText widthEdit;
    private EditText heightEdit;
    private String customResolution;

    private static final String[] STANDARD_RESOLUTIONS = {
            "640x360", "854x480", "1280x720", "1920x1080", "2560x1440", "3840x2160"
    };

    public CustomResolutionPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setDialogTitle(R.string.title_custom_resolution);
    }

    @Override
    protected void onSetInitialValue(boolean restoreValue, Object defaultValue) {
        if (restoreValue) {
            customResolution = getPersistedString("");
        }
        else {
            customResolution = defaultValue == null ? "" : defaultValue.toString();
        }
        updateSummary();
    }

    private void updateSummary() {
        if (customResolution != null && customResolution.contains("x")) {
            setSummary(customResolution.replace("x", " x "));
        }
        else {
            setSummary(getContext().getString(R.string.summary_custom_resolution));
        }
    }

    @Override
    protected View onCreateDialogView() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        int padding = Math.round(20 * getContext().getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        widthEdit = new EditText(getContext());
        widthEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        widthEdit.setHint(R.string.custom_resolution_width);
        widthEdit.setGravity(Gravity.CENTER);
        widthEdit.setTextSize(16);
        widthEdit.setMinWidth(0);
        widthEdit.setMinimumWidth(0);
        widthEdit.setBackgroundResource(com.limelight.R.drawable.dialog_input_background);
        int editHeight = Math.round(48 * getContext().getResources().getDisplayMetrics().density);
        widthEdit.setMinimumHeight(editHeight);
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(
                0, editHeight, 1f);
        layout.addView(widthEdit, editParams);

        TextView separator = new TextView(getContext());
        separator.setText(" x ");
        separator.setGravity(Gravity.CENTER);
        layout.addView(separator, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        heightEdit = new EditText(getContext());
        heightEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        heightEdit.setHint(R.string.custom_resolution_height);
        heightEdit.setGravity(Gravity.CENTER);
        heightEdit.setTextSize(16);
        heightEdit.setMinWidth(0);
        heightEdit.setMinimumWidth(0);
        heightEdit.setBackgroundResource(com.limelight.R.drawable.dialog_input_background);
        heightEdit.setMinimumHeight(editHeight);
        layout.addView(heightEdit, new LinearLayout.LayoutParams(0, editHeight, 1f));

        return layout;
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        String width = "";
        String height = "";
        if (customResolution != null && customResolution.contains("x")) {
            String[] parts = customResolution.split("x");
            if (parts.length == 2) {
                width = parts[0];
                height = parts[1];
            }
        }
        if (width.isEmpty() || height.isEmpty()) {
            String current = PreferenceManager.getDefaultSharedPreferences(getContext())
                    .getString(RESOLUTION_KEY, "");
            if (current.contains("x")) {
                String[] parts = current.split("x");
                if (parts.length == 2) {
                    width = parts[0];
                    height = parts[1];
                }
            }
        }
        widthEdit.setText(width);
        heightEdit.setText(height);
        widthEdit.setSelection(widthEdit.getText().length());
        heightEdit.setSelection(heightEdit.getText().length());
    }

    @Override
    protected void onDialogClosed(boolean positiveResult) {
        if (!positiveResult) {
            return;
        }

        int width;
        int height;
        try {
            long widthValue = Long.parseLong(widthEdit.getText().toString().trim());
            long heightValue = Long.parseLong(heightEdit.getText().toString().trim());
            if (widthValue < 320 || heightValue < 180
                    || widthValue > MAX_RESOLUTION || heightValue > MAX_RESOLUTION) {
                Toast.makeText(getContext(), R.string.custom_resolution_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            width = (int) widthValue;
            height = (int) heightValue;
        }
        catch (NumberFormatException e) {
            Toast.makeText(getContext(), R.string.custom_resolution_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        String oldValue = customResolution;
        customResolution = width + "x" + height;
        persistString(customResolution);
        updateSummary();

        applyResolution(oldValue, customResolution);
    }

    private void applyResolution(String oldValue, String newValue) {
        ListPreference resolutionPref = (ListPreference) getPreferenceManager().findPreference(RESOLUTION_KEY);
        if (resolutionPref == null) {
            return;
        }

        CharSequence[] entries = resolutionPref.getEntries();
        CharSequence[] values = resolutionPref.getEntryValues();

        if (oldValue != null && !oldValue.isEmpty() && !Arrays.asList(STANDARD_RESOLUTIONS).contains(oldValue)) {
            int removeIndex = -1;
            for (int i = 0; i < values.length; i++) {
                if (oldValue.equals(values[i].toString())) {
                    removeIndex = i;
                    break;
                }
            }
            if (removeIndex >= 0) {
                CharSequence[] newEntries = new CharSequence[entries.length - 1];
                CharSequence[] newValues = new CharSequence[values.length - 1];
                int out = 0;
                for (int i = 0; i < values.length; i++) {
                    if (i == removeIndex) {
                        continue;
                    }
                    newEntries[out] = entries[i];
                    newValues[out] = values[i];
                    out++;
                }
                entries = newEntries;
                values = newValues;
            }
        }

        boolean found = false;
        for (CharSequence value : values) {
            if (newValue.equals(value.toString())) {
                found = true;
                break;
            }
        }

        if (!found) {
            CharSequence[] newEntries = Arrays.copyOf(entries, entries.length + 1);
            CharSequence[] newValues = Arrays.copyOf(values, values.length + 1);
            newEntries[newEntries.length - 1] = getContext().getString(
                    R.string.resolution_custom_entry, newValue.split("x")[0], newValue.split("x")[1]);
            newValues[newValues.length - 1] = newValue;
            resolutionPref.setEntries(newEntries);
            resolutionPref.setEntryValues(newValues);
        }

        if (isOversizedResolution(newValue)) {
            // Show a dedicated warning dialog for oversized resolutions:
            // only the first three paragraphs and no help button.
            showOversizedResolutionWarning();
        }
        else if (resolutionPref.getOnPreferenceChangeListener() != null) {
            resolutionPref.getOnPreferenceChangeListener().onPreferenceChange(resolutionPref, newValue);
        }

        resolutionPref.setValue(newValue);
    }

    private static boolean isOversizedResolution(String resolution) {
        if (resolution == null || !resolution.contains("x")) {
            return false;
        }
        try {
            String[] parts = resolution.split("x");
            int width = Integer.parseInt(parts[0]);
            int height = Integer.parseInt(parts[1]);
            return width > 3840 || height > 2160;
        }
        catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    protected void onPrepareDialogBuilder(AlertDialog.Builder builder) {
        super.onPrepareDialogBuilder(builder);
        com.limelight.utils.UiHelper.applyDialogTitle(builder, getContext(),
                getDialogTitle() != null ? getDialogTitle() : getTitle());
    }

    private void showOversizedResolutionWarning() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        com.limelight.utils.UiHelper.applyDialogTitle(builder, getContext(),
                getContext().getString(R.string.title_oversized_resolution_dialog));
        builder.setMessage(R.string.text_oversized_resolution_dialog)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
