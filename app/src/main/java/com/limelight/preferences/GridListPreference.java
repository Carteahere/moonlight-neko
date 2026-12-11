package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.ListPreference;
import android.preference.PreferenceManager;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayList;
import java.util.List;

public class GridListPreference extends ListPreference {

    private static final int CUSTOM_COLUMNS = 2;
    private static final int LONG_ENTRY_LENGTH = 8;

    public GridListPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public GridListPreference(Context context) {
        super(context);
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                getContext().getResources().getDisplayMetrics()));
    }

    @Override
    protected void onPrepareDialogBuilder(AlertDialog.Builder builder) {
        final CharSequence[] entries = getEntries();
        final CharSequence[] entryValues = getEntryValues();
        if (entries == null || entryValues == null) {
            super.onPrepareDialogBuilder(builder);
            com.limelight.utils.UiHelper.applyDialogTitle(builder, getContext(),
                    getDialogTitle() != null ? getDialogTitle() : getTitle());
            return;
        }

        com.limelight.utils.UiHelper.applyDialogTitle(builder, getContext(),
                getDialogTitle() != null ? getDialogTitle() : getTitle());

        String customValue = PreferenceManager.getDefaultSharedPreferences(getContext())
                .getString("custom_resolution", "");
        int customIndex = -1;
        if (customValue != null && !customValue.isEmpty()) {
            for (int i = 0; i < entryValues.length; i++) {
                if (customValue.equals(entryValues[i].toString())) {
                    customIndex = i;
                    break;
                }
            }
        }

        List<Integer> normalIndices = new ArrayList<>();
        for (int i = 0; i < entryValues.length; i++) {
            if (i != customIndex) {
                normalIndices.add(i);
            }
        }

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

        LinearLayout row = null;
        for (int index : normalIndices) {
            CharSequence text = entries[index];
            if (text != null && text.length() > LONG_ENTRY_LENGTH) {
                row = null;
                LinearLayout fullRow = newRow();
                root.addView(fullRow, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                addCell(fullRow, text, entryValues[index].toString(), true);
            }
            else {
                if (row == null) {
                    row = newRow();
                    root.addView(row, new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT));
                }
                addCell(row, text, entryValues[index].toString(), true);
                if (row.getChildCount() >= CUSTOM_COLUMNS) {
                    row = null;
                }
            }
        }

        if (customIndex >= 0) {
            LinearLayout customRow = newRow();
            root.addView(customRow, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            addCell(customRow, entries[customIndex], entryValues[customIndex].toString(), true);
        }

        ScrollView scrollView = new ScrollView(getContext());
        scrollView.addView(root);
        builder.setView(scrollView);
        builder.setPositiveButton(null, null);
        builder.setNegativeButton(null, null);
    }

    private LinearLayout newRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private void addCell(LinearLayout row, CharSequence text, final String value,
                         boolean weightColumn) {
        CheckedTextView cell = (CheckedTextView) android.view.LayoutInflater.from(getContext())
                .inflate(com.limelight.R.layout.compact_list_item, row, false);
        cell.setText(text);
        cell.setSingleLine(true);
        cell.setChecked(value.equals(getValue()));
        cell.setCompoundDrawablePadding(dpToPx(2));
        cell.setPadding(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6));
        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GridListPreference.this.setValue(value);
                DialogInterface dialog = getDialog();
                if (dialog != null) {
                    dialog.dismiss();
                }
            }
        });
        LinearLayout.LayoutParams params = weightColumn
                ? new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        row.addView(cell, params);
    }
}
