package com.limelight.preferences;

import android.content.Context;
import android.preference.CheckBoxPreference;
import android.preference.Preference;
import android.util.AttributeSet;
import android.view.View;

public class DebugModePreference extends CheckBoxPreference {

    public interface OnLongClickListener {
        boolean onLongClick();
    }

    private OnLongClickListener longClickListener;

    public DebugModePreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public DebugModePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DebugModePreference(Context context) {
        super(context);
    }

    public void setOnLongClickListener(OnLongClickListener listener) {
        this.longClickListener = listener;
        View view = getView(null, null);
        if (view != null) {
            attachLongClickListener(view);
        }
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        attachLongClickListener(view);
    }

    private void attachLongClickListener(View view) {
        view.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return longClickListener != null && longClickListener.onLongClick();
            }
        });
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleChecked();
            }
        });
    }

    private void toggleChecked() {
        boolean newValue = !isChecked();
        setChecked(newValue);
        Preference.OnPreferenceChangeListener listener = getOnPreferenceChangeListener();
        if (listener != null && !listener.onPreferenceChange(this, newValue)) {
            setChecked(!newValue);
        }
    }
}
