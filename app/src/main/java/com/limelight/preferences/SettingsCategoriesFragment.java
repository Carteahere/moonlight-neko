package com.limelight.preferences;

import android.app.Fragment;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;

import androidx.core.content.ContextCompat;

public class SettingsCategoriesFragment extends Fragment {

    public interface OnCategorySelectedListener {
        void onCategorySelected(String categoryKey);
    }

    private static final String ARG_SELECTED_CATEGORY = "selected_category";

    private LinearLayout categoryContainer;
    private String selectedCategory;

    public static SettingsCategoriesFragment newInstance(String selectedCategory) {
        SettingsCategoriesFragment fragment = new SettingsCategoriesFragment();
        Bundle args = new Bundle();
        args.putString(ARG_SELECTED_CATEGORY, selectedCategory);
        fragment.setArguments(args);
        return fragment;
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                getResources().getDisplayMetrics()));
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            selectedCategory = args.getString(ARG_SELECTED_CATEGORY);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_settings_categories, container, false);
        categoryContainer = (LinearLayout) root.findViewById(R.id.settings_category_container);
        final OnCategorySelectedListener listener = (OnCategorySelectedListener) getActivity();

        for (int i = 0; i < StreamSettings.CATEGORY_KEYS.length; i++) {
            final String categoryKey = StreamSettings.CATEGORY_KEYS[i];
            View row = inflater.inflate(R.layout.item_settings_category, categoryContainer, false);
            row.setTag(categoryKey);
            TextView title = (TextView) row.findViewById(R.id.settings_category_title);
            title.setText(StreamSettings.getCategoryTitleRes(categoryKey));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCategorySelected(categoryKey);
                }
            });
            categoryContainer.addView(row);

            if (i < StreamSettings.CATEGORY_KEYS.length - 1) {
                View divider = new View(getActivity());
                divider.setBackgroundColor(ContextCompat.getColor(getActivity(), R.color.configuration_line));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1));
                int horizontalMargin = dpToPx(20);
                params.setMargins(horizontalMargin, 0, horizontalMargin, 0);
                categoryContainer.addView(divider, params);
            }
        }

        setSelectedCategory(selectedCategory);
        return root;
    }

    public void setSelectedCategory(String categoryKey) {
        selectedCategory = categoryKey;
        if (categoryContainer == null) {
            return;
        }
        for (int i = 0; i < categoryContainer.getChildCount(); i++) {
            View child = categoryContainer.getChildAt(i);
            Object tag = child.getTag();
            if (tag instanceof String) {
                child.setActivated(tag.equals(categoryKey));
            }
        }
    }
}
