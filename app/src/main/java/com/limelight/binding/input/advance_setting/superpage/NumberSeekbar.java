package com.limelight.binding.input.advance_setting.superpage;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Build;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.limelight.R;

public class NumberSeekbar extends LinearLayout {

    private TextView numberSeekbarTitle;
    private View numberSeekbarMinus;
    private EditText numberSeekbarNumber;
    private View numberSeekbarAdd;
    private SeekBar numberSeekbarSeekbar;
    private int minProgress;
    private OnNumberSeekbarChangeListener onNumberSeekbarChangeListener;

    public interface OnNumberSeekbarChangeListener{
        void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser);
        void onStartTrackingTouch(SeekBar seekBar);
        void onStopTrackingTouch(SeekBar seekBar);
    }

    public NumberSeekbar(Context context) {
        super(context);
        init(context,null);
    }

    public NumberSeekbar(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init(context,attrs);
    }

    public NumberSeekbar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context,attrs);
    }

    public NumberSeekbar(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context,attrs);
    }

    private void init(Context context,AttributeSet attrs) {
        LayoutInflater.from(context).inflate(R.layout.number_seekbar, this, true);

        numberSeekbarTitle = findViewById(R.id.number_seekbar_title);
        numberSeekbarMinus = findViewById(R.id.number_seekbar_minus);
        numberSeekbarNumber = findViewById(R.id.number_seekbar_number);
        numberSeekbarAdd = findViewById(R.id.number_seekbar_add);
        numberSeekbarSeekbar = findViewById(R.id.number_seekbar_seekbar);
        numberSeekbarNumber.setText(String.valueOf(numberSeekbarSeekbar.getProgress()));
        numberSeekbarNumber.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) {
                    applyNumberInput();
                }
            }
        });
        numberSeekbarNumber.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                applyNumberInput();
                numberSeekbarNumber.clearFocus();
                return true;
            }
        });

        if (attrs != null) {
            TypedArray a = context.getTheme().obtainStyledAttributes(
                    attrs,
                    R.styleable.NumberSeekbar,
                    0, 0);

            try {
                int maxValue = a.getInt(R.styleable.NumberSeekbar_max, 100);
                int minValue = a.getInt(R.styleable.NumberSeekbar_min, 0);
                int progressValue = a.getInt(R.styleable.NumberSeekbar_progress, 0);
                numberSeekbarSeekbar.setMax(maxValue);
                setProgressMin(minValue);
                numberSeekbarSeekbar.setProgress(progressValue);
                numberSeekbarNumber.setText(String.valueOf(progressValue));

                String title = a.getString(R.styleable.NumberSeekbar_text);
                numberSeekbarTitle.setText(title);
            } finally {
                a.recycle();
            }
        }

        numberSeekbarSeekbar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!numberSeekbarNumber.hasFocus()) {
                    numberSeekbarNumber.setText(String.valueOf(progress));
                }
                if (onNumberSeekbarChangeListener != null){
                    onNumberSeekbarChangeListener.onProgressChanged(seekBar, progress, fromUser);
                }

            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                if (onNumberSeekbarChangeListener != null){
                    onNumberSeekbarChangeListener.onStartTrackingTouch(seekBar);
                }

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (onNumberSeekbarChangeListener != null){
                    onNumberSeekbarChangeListener.onStopTrackingTouch(seekBar);
                }
            }
        });

        numberSeekbarSeekbar.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, android.view.MotionEvent event) {
                if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    numberSeekbarNumber.clearFocus();
                }
                return false;
            }
        });

        numberSeekbarMinus.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                numberSeekbarNumber.clearFocus();
                int progress = numberSeekbarSeekbar.getProgress();
                if (progress > getProgressMin()) {
                    if (onNumberSeekbarChangeListener != null){
                        onNumberSeekbarChangeListener.onStartTrackingTouch(numberSeekbarSeekbar);
                        numberSeekbarSeekbar.setProgress(progress - 1);
                        onNumberSeekbarChangeListener.onStopTrackingTouch(numberSeekbarSeekbar);
                    }

                }
            }
        });

        numberSeekbarAdd.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                numberSeekbarNumber.clearFocus();
                int progress = numberSeekbarSeekbar.getProgress();
                if (progress < numberSeekbarSeekbar.getMax()) {
                    numberSeekbarSeekbar.setProgress(progress + 1);
                    if (onNumberSeekbarChangeListener != null){
                        onNumberSeekbarChangeListener.onStopTrackingTouch(numberSeekbarSeekbar);
                    }
                }
            }
        });
    }

    public void commitNumberInput() {
        applyNumberInput();
    }

    private void applyNumberInput() {
        try {
            int value = Integer.parseInt(numberSeekbarNumber.getText().toString().trim());
            value = Math.max(getProgressMin(),
                    Math.min(numberSeekbarSeekbar.getMax(), value));
            numberSeekbarSeekbar.setProgress(value);
            if (onNumberSeekbarChangeListener != null) {
                onNumberSeekbarChangeListener.onStopTrackingTouch(numberSeekbarSeekbar);
            }
        }
        catch (NumberFormatException ignored) {
        }
        numberSeekbarNumber.setText(String.valueOf(numberSeekbarSeekbar.getProgress()));
    }

    public int getValue() {
        return numberSeekbarSeekbar.getProgress();
    }

    public void setValueWithNoCallBack(int value) {
        int clampedValue = Math.max(getProgressMin(),
                Math.min(numberSeekbarSeekbar.getMax(), value));
        OnNumberSeekbarChangeListener onNumberSeekbarChangeListenerTemp = onNumberSeekbarChangeListener;
        onNumberSeekbarChangeListener = null;
        numberSeekbarSeekbar.setProgress(clampedValue);
        numberSeekbarNumber.setText(String.valueOf(clampedValue));
        onNumberSeekbarChangeListener = onNumberSeekbarChangeListenerTemp;
    }

    public void setTitle(String title){
        numberSeekbarTitle.setText(title);
    }

    public void setProgressMax(int max){
        if (max < 0) {
            max = 0;
        }
        int previousValue = numberSeekbarSeekbar.getProgress();
        OnNumberSeekbarChangeListener listener = onNumberSeekbarChangeListener;
        // Avoid the SeekBar's own callback firing while we clamp the progress; dispatch once below.
        onNumberSeekbarChangeListener = null;
        numberSeekbarSeekbar.setMax(max);
        int clampedValue = numberSeekbarSeekbar.getMax();
        if (previousValue > clampedValue) {
            setValueWithNoCallBack(clampedValue);
        }
        onNumberSeekbarChangeListener = listener;
        if (previousValue > clampedValue && listener != null) {
            listener.onProgressChanged(numberSeekbarSeekbar, clampedValue, false);
        }
    }

    public void setProgressMin(int min){
        minProgress = min;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            numberSeekbarSeekbar.setMin(min);
        }
    }

    private int getProgressMin(){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return numberSeekbarSeekbar.getMin();
        }
        return minProgress;
    }

    public void setOnNumberSeekbarChangeListener(OnNumberSeekbarChangeListener onNumberSeekbarChangeListener){
        this.onNumberSeekbarChangeListener = onNumberSeekbarChangeListener;
    }

}
