package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.BackgroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.limelight.R;

public final class UpdateDialog {

    private static final int INLINE_CODE_BACKGROUND = 0x2A888888;
    private static final int QUOTE_BACKGROUND = 0x2A888888;

    private UpdateDialog() {
    }

    private static int dpToPx(Activity activity, int dp) {
        return Math.round(dp * activity.getResources().getDisplayMetrics().density);
    }

    public static boolean show(final Activity activity, String message, final String releaseUrl,
                               String releaseBody, DialogInterface.OnDismissListener dismissListener) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return false;
        }

        final int padding = dpToPx(activity, 20);
        final LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        TextView messageView = new TextView(activity);
        messageView.setText(message);
        messageView.setTextSize(16);
        messageView.setLineSpacing(dpToPx(activity, 2), 1.2f);
        messageView.setPadding(padding, dpToPx(activity, 8), padding, dpToPx(activity, 4));
        container.addView(messageView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final String bodyText = releaseBody == null ? "" : releaseBody.trim();
        final ScrollView scrollView = new ScrollView(activity);
        final TextView bodyView = new TextView(activity);
        bodyView.setTextSize(15);
        bodyView.setLineSpacing(dpToPx(activity, 2), 1.2f);
        bodyView.setPadding(padding, dpToPx(activity, 4), padding, dpToPx(activity, 8));
        if (!bodyText.isEmpty()) {
            bodyView.setText(renderMarkdown(bodyText));
            bodyView.setMovementMethod(LinkMovementMethod.getInstance());
        }
        scrollView.addView(bodyView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollView.setVisibility(View.GONE);
        container.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setCustomTitle(UiHelper.createDialogTitle(
                        activity, activity.getString(R.string.title_check_update)))
                .setView(container)
                .setPositiveButton(R.string.check_update_go, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)));
                        }
                        catch (ActivityNotFoundException e) {
                            Toast.makeText(activity, R.string.check_update_failed, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null);
        if (dismissListener != null) {
            builder.setOnDismissListener(dismissListener);
        }

        final AlertDialog dialog = builder.create();

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface dialogInterface) {
                if (bodyText.isEmpty() || dialog.getWindow() == null) {
                    return;
                }
                dialog.getWindow().getDecorView().post(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing() || dialog.getWindow() == null) {
                            return;
                        }

                        int baseHeight = dialog.getWindow().getDecorView().getHeight();
                        if (baseHeight <= 0) {
                            baseHeight = dpToPx(activity, 220);
                        }

                        int scrollWidth = container.getWidth();
                        if (scrollWidth <= 0) {
                            scrollWidth = activity.getResources().getDisplayMetrics().widthPixels;
                        }
                        scrollWidth = Math.max(1, scrollWidth);

                        bodyView.measure(
                                View.MeasureSpec.makeMeasureSpec(scrollWidth, View.MeasureSpec.AT_MOST),
                                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                        int contentHeight = bodyView.getMeasuredHeight();

                        int maxBodyHeight = Math.round(baseHeight * 1.5f);
                        int screenHeight = activity.getResources().getDisplayMetrics().heightPixels;
                        maxBodyHeight = Math.min(maxBodyHeight,
                                Math.max(dpToPx(activity, 80), screenHeight - baseHeight - dpToPx(activity, 48)));
                        int targetHeight = Math.min(contentHeight, maxBodyHeight);

                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, targetHeight);
                        scrollView.setLayoutParams(params);
                        scrollView.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
        dialog.show();
        return true;
    }

    private static CharSequence renderMarkdown(String markdown) {
        SpannableStringBuilder builder = new SpannableStringBuilder();
        String[] lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        boolean inCodeBlock = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock;
                continue;
            }
            if (inCodeBlock) {
                int start = builder.length();
                builder.append(line).append('\n');
                builder.setSpan(new TypefaceSpan("monospace"), start, builder.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                continue;
            }
            if (trimmed.isEmpty()) {
                // 忽略段落之间的空行，避免渲染出多余的间距
                continue;
            }

            int headingLevel = 0;
            while (headingLevel < trimmed.length() && trimmed.charAt(headingLevel) == '#') {
                headingLevel++;
            }
            if (headingLevel >= 1 && headingLevel <= 6
                    && headingLevel < trimmed.length()
                    && trimmed.charAt(headingLevel) == ' ') {
                int start = builder.length();
                appendInlineMarkdown(builder, trimmed.substring(headingLevel + 1).trim());
                builder.setSpan(new StyleSpan(Typeface.BOLD), start, builder.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                builder.setSpan(new RelativeSizeSpan(1.15f), start, builder.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")
                    || trimmed.startsWith("+ ")) {
                builder.append("• ");
                appendInlineMarkdown(builder, trimmed.substring(2).trim());
            }
            else if (isOrderedListItem(trimmed)) {
                int index = 0;
                while (index < trimmed.length()
                        && Character.isDigit(trimmed.charAt(index))) {
                    index++;
                }
                builder.append(trimmed, 0, index + 1).append(' ');
                appendInlineMarkdown(builder, trimmed.substring(index + 2).trim());
            }
            else if (trimmed.startsWith(">")) {
                int start = builder.length();
                builder.append("│ ");
                appendInlineMarkdown(builder, trimmed.substring(1).trim());
                builder.setSpan(new BackgroundColorSpan(QUOTE_BACKGROUND), start, builder.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            else if (trimmed.equals("---") || trimmed.equals("***") || trimmed.equals("___")) {
                builder.append("────────");
            }
            else {
                appendInlineMarkdown(builder, trimmed);
            }
            builder.append('\n');
        }
        return builder;
    }

    private static boolean isOrderedListItem(String line) {
        int index = 0;
        while (index < line.length() && Character.isDigit(line.charAt(index))) {
            index++;
        }
        return index > 0 && index + 1 < line.length()
                && (line.charAt(index) == '.' || line.charAt(index) == ')')
                && line.charAt(index + 1) == ' ';
    }

    private static void appendInlineMarkdown(SpannableStringBuilder builder, String text) {
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);

            if (c == '\\' && i + 1 < text.length()) {
                builder.append(text.charAt(i + 1));
                i += 2;
                continue;
            }

            if (c == '`') {
                int end = text.indexOf('`', i + 1);
                if (end > i) {
                    int start = builder.length();
                    builder.append(text, i + 1, end);
                    builder.setSpan(new TypefaceSpan("monospace"), start, builder.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    builder.setSpan(new BackgroundColorSpan(INLINE_CODE_BACKGROUND), start, builder.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 1;
                    continue;
                }
            }

            if (i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                if ((c == '*' && next == '*') || (c == '_' && next == '_')) {
                    String delimiter = text.substring(i, i + 2);
                    int end = text.indexOf(delimiter, i + 2);
                    if (end > i + 2) {
                        int start = builder.length();
                        appendInlineMarkdown(builder, text.substring(i + 2, end));
                        builder.setSpan(new StyleSpan(Typeface.BOLD), start, builder.length(),
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        i = end + 2;
                        continue;
                    }
                }
            }

            if (c == '*' || c == '_') {
                int end = text.indexOf(c, i + 1);
                if (end > i + 1) {
                    int start = builder.length();
                    appendInlineMarkdown(builder, text.substring(i + 1, end));
                    builder.setSpan(new StyleSpan(Typeface.ITALIC), start, builder.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 1;
                    continue;
                }
            }

            if (c == '[') {
                int labelEnd = text.indexOf("](", i + 1);
                if (labelEnd > i) {
                    int urlEnd = text.indexOf(')', labelEnd + 2);
                    if (urlEnd > labelEnd) {
                        int start = builder.length();
                        appendInlineMarkdown(builder, text.substring(i + 1, labelEnd));
                        String url = text.substring(labelEnd + 2, urlEnd).trim();
                        if (!url.isEmpty()) {
                            builder.setSpan(new URLSpan(url), start, builder.length(),
                                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        }
                        i = urlEnd + 1;
                        continue;
                    }
                }
            }

            builder.append(c);
            i++;
        }
    }
}
