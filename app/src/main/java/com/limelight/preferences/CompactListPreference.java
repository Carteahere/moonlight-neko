package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.ListPreference;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.limelight.utils.UiHelper;

/** 单列单选列表，圆形选中样式与两列面板保持一致，间距更紧凑。 */
public class CompactListPreference extends ListPreference {

    public CompactListPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CompactListPreference(Context context) {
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

        UiHelper.applyDialogTitle(builder, getContext(),
                getDialogTitle() != null ? getDialogTitle() : getTitle());

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

        for (int i = 0; i < entries.length; i++) {
            root.addView(createCell(entries[i], entryValues[i].toString()));
        }

        ScrollView scrollView = new ScrollView(getContext());
        scrollView.addView(root);
        builder.setView(scrollView);
        builder.setPositiveButton(null, null);
        builder.setNegativeButton(null, null);
    }

    private View createCell(CharSequence text, final String value) {
        CheckedTextView cell = (CheckedTextView) android.view.LayoutInflater.from(getContext())
                .inflate(com.limelight.R.layout.compact_list_item, null, false);
        cell.setText(text);
        cell.setSingleLine(true);
        cell.setChecked(value.equals(getValue()));
        // 收紧选中圈与文字的间距
        cell.setCompoundDrawablePadding(dpToPx(2));
        cell.setPadding(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6));
        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CompactListPreference.this.setValue(value);
                DialogInterface dialog = getDialog();
                if (dialog != null) {
                    dialog.dismiss();
                }
            }
        });
        cell.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return cell;
    }
}
