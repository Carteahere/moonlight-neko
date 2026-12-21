package com.limelight.preferences;

import android.app.Fragment;
import android.content.Context;
import android.content.res.XmlResourceParser;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;

import org.xmlpull.v1.XmlPullParser;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SettingsCategoriesFragment extends Fragment {

    public interface OnCategorySelectedListener {
        void onCategorySelected(String categoryKey);
        void onCategorySelected(String categoryKey, String preferenceKey);
    }

    private static final String ARG_SELECTED_CATEGORY = "selected_category";
    private static final String ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android";

    private static final class SearchEntry {
        final String categoryKey;
        final String categoryTitle;
        final String preferenceKey;
        final String title;
        final String summary;
        final boolean isCategory;

        SearchEntry(String categoryKey, String categoryTitle, String preferenceKey,
                    String title, String summary, boolean isCategory) {
            this.categoryKey = categoryKey;
            this.categoryTitle = categoryTitle;
            this.preferenceKey = preferenceKey;
            this.title = title;
            this.summary = summary;
            this.isCategory = isCategory;
        }
    }

    private LinearLayout categoryContainer;
    private EditText searchInput;
    private OnCategorySelectedListener listener;
    private List<SearchEntry> searchEntries;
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
        searchInput = (EditText) root.findViewById(R.id.settings_search_input);
        listener = (OnCategorySelectedListener) getActivity();

        buildSearchEntries();

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim();
                if (query.length() == 0) {
                    showAllCategories();
                }
                else {
                    showSearchResults(query);
                }
            }
        });

        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    hideSoftKeyboard();
                    searchInput.clearFocus();
                    return true;
                }
                return false;
            }
        });

        showAllCategories();
        return root;
    }

    private String getXmlStringAttribute(XmlResourceParser parser, String name) {
        int resId = parser.getAttributeResourceValue(ANDROID_NAMESPACE, name, 0);
        if (resId != 0) {
            try {
                return getString(resId);
            }
            catch (Exception e) {
                return null;
            }
        }
        String value = parser.getAttributeValue(ANDROID_NAMESPACE, name);
        return value != null ? value.trim() : null;
    }

    private void buildSearchEntries() {
        if (searchEntries != null) {
            return;
        }
        searchEntries = new ArrayList<SearchEntry>();
        XmlResourceParser parser = null;
        try {
            parser = getResources().getXml(R.xml.preferences);
            String categoryKey = null;
            String categoryTitle = null;
            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    String tagName = parser.getName();
                    if ("PreferenceCategory".equals(tagName)) {
                        categoryKey = getXmlStringAttribute(parser, "key");
                        categoryTitle = getXmlStringAttribute(parser, "title");
                        if (!TextUtils.isEmpty(categoryKey) && !TextUtils.isEmpty(categoryTitle)) {
                            searchEntries.add(new SearchEntry(categoryKey, categoryTitle, null,
                                    categoryTitle, null, true));
                        }
                    }
                    else if (!TextUtils.isEmpty(categoryKey) && !TextUtils.isEmpty(categoryTitle)) {
                        String title = getXmlStringAttribute(parser, "title");
                        if (!TextUtils.isEmpty(title)) {
                            String key = getXmlStringAttribute(parser, "key");
                            String summary = getXmlStringAttribute(parser, "summary");
                            searchEntries.add(new SearchEntry(categoryKey, categoryTitle, key,
                                    title, summary, false));
                        }
                    }
                }
                else if (event == XmlPullParser.END_TAG
                        && "PreferenceCategory".equals(parser.getName())) {
                    categoryKey = null;
                    categoryTitle = null;
                }
                event = parser.next();
            }
        }
        catch (Exception e) {
            searchEntries.clear();
        }
        finally {
            if (parser != null) {
                parser.close();
            }
        }
    }

    private void addDivider() {
        View divider = new View(getActivity());
        divider.setBackgroundColor(ContextCompat.getColor(getActivity(), R.color.configuration_line));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1));
        int horizontalMargin = dpToPx(20);
        params.setMargins(horizontalMargin, 0, horizontalMargin, 0);
        categoryContainer.addView(divider, params);
    }

    private void showAllCategories() {
        categoryContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getActivity());

        for (int i = 0; i < StreamSettings.CATEGORY_KEYS.length; i++) {
            final String categoryKey = StreamSettings.CATEGORY_KEYS[i];
            View row = inflater.inflate(R.layout.item_settings_category, categoryContainer, false);
            row.setTag(categoryKey);
            TextView title = (TextView) row.findViewById(R.id.settings_category_title);
            title.setText(StreamSettings.getCategoryTitleRes(categoryKey));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hideSoftKeyboard();
                    listener.onCategorySelected(categoryKey);
                }
            });
            categoryContainer.addView(row);

            if (i < StreamSettings.CATEGORY_KEYS.length - 1) {
                addDivider();
            }
        }

        updateCategoryActivation();
    }

    private void showSearchResults(String query) {
        categoryContainer.removeAllViews();
        String lowerQuery = query.toLowerCase(Locale.ROOT);
        List<SearchEntry> matches = new ArrayList<SearchEntry>();
        for (SearchEntry entry : searchEntries) {
            boolean matched;
            if (entry.isCategory) {
                matched = entry.title.toLowerCase(Locale.ROOT).contains(lowerQuery);
            }
            else {
                matched = entry.title.toLowerCase(Locale.ROOT).contains(lowerQuery)
                        || (entry.summary != null
                        && entry.summary.toLowerCase(Locale.ROOT).contains(lowerQuery));
            }
            if (matched) {
                matches.add(entry);
            }
        }

        LayoutInflater inflater = LayoutInflater.from(getActivity());
        if (matches.isEmpty()) {
            TextView emptyView = new TextView(getActivity());
            emptyView.setText(R.string.settings_search_no_results);
            emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            TypedValue typedValue = new TypedValue();
            if (getActivity().getTheme().resolveAttribute(android.R.attr.textColorSecondary,
                    typedValue, true)) {
                emptyView.setTextColor(typedValue.data);
            }
            emptyView.setGravity(Gravity.CENTER_HORIZONTAL);
            emptyView.setPadding(dpToPx(20), dpToPx(32), dpToPx(20), dpToPx(32));
            categoryContainer.addView(emptyView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            return;
        }

        for (int i = 0; i < matches.size(); i++) {
            final SearchEntry entry = matches.get(i);
            View row = inflater.inflate(R.layout.item_settings_search_result, categoryContainer, false);
            TextView title = (TextView) row.findViewById(R.id.settings_search_result_title);
            TextView categoryView = (TextView) row.findViewById(
                    R.id.settings_search_result_category);
            title.setText(entry.title);
            if (entry.isCategory) {
                categoryView.setVisibility(View.GONE);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        hideSoftKeyboard();
                        listener.onCategorySelected(entry.categoryKey);
                    }
                });
            }
            else {
                categoryView.setVisibility(View.VISIBLE);
                categoryView.setText(entry.categoryTitle);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        hideSoftKeyboard();
                        listener.onCategorySelected(entry.categoryKey, entry.preferenceKey);
                    }
                });
            }
            categoryContainer.addView(row);

            if (i < matches.size() - 1) {
                addDivider();
            }
        }
    }

    private void hideSoftKeyboard() {
        if (getActivity() == null || searchInput == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(
                Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
    }

    private void updateCategoryActivation() {
        if (categoryContainer == null) {
            return;
        }
        for (int i = 0; i < categoryContainer.getChildCount(); i++) {
            View child = categoryContainer.getChildAt(i);
            Object tag = child.getTag();
            if (tag instanceof String) {
                child.setActivated(tag.equals(selectedCategory));
            }
        }
    }

    public void setSelectedCategory(String categoryKey) {
        selectedCategory = categoryKey;
        updateCategoryActivation();
    }
}
