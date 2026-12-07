package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.ListPreference;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.GridView;

public class GridListPreference extends ListPreference {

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
            return;
        }

        GridView gridView = new GridView(getContext());
        gridView.setNumColumns(2);
        gridView.setChoiceMode(AbsListView.CHOICE_MODE_SINGLE);
        gridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        gridView.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));
        gridView.setVerticalSpacing(dpToPx(2));
        gridView.setHorizontalSpacing(dpToPx(2));

        final ArrayAdapter<CharSequence> adapter = new ArrayAdapter<CharSequence>(
                getContext(), android.R.layout.simple_list_item_single_choice, entries) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                view.setMinimumHeight(dpToPx(48));
                return view;
            }
        };
        gridView.setAdapter(adapter);

        int checked = -1;
        String currentValue = getValue();
        for (int i = 0; i < entryValues.length; i++) {
            if (entryValues[i].toString().equals(currentValue)) {
                checked = i;
                break;
            }
        }
        if (checked >= 0) {
            gridView.setItemChecked(checked, true);
        }

        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String value = entryValues[position].toString();
                GridListPreference.this.setValue(value);
                DialogInterface dialog = getDialog();
                if (dialog != null) {
                    dialog.dismiss();
                }
            }
        });

        builder.setView(gridView);
        builder.setPositiveButton(null, null);
        builder.setNegativeButton(null, null);
    }
}
