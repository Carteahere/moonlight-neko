package com.limelight.binding.input.advance_setting;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.advance_setting.superpage.SuperPageLayout;

public class FunctionPickerController {

    public interface FunctionCallBack {
        void onFunctionSelected(int index);
    }

    private final Context context;
    private final ControllerManager controllerManager;

    public FunctionPickerController(Context context, ControllerManager controllerManager) {
        this.context = context;
        this.controllerManager = controllerManager;
    }

    public void open(String title, String description, final String[] options,
                     int selectedIndex, final FunctionCallBack callBack) {
        SuperPageLayout page = (SuperPageLayout) LayoutInflater.from(context)
                .inflate(R.layout.page_function_picker, null);
        ((TextView) page.findViewById(R.id.function_picker_title)).setText(title);

        TextView descriptionView = page.findViewById(R.id.function_picker_description);
        if (description != null && !description.isEmpty()) {
            descriptionView.setText(description);
            descriptionView.setVisibility(View.VISIBLE);
        }

        LinearLayout optionsContainer = page.findViewById(R.id.function_picker_options);
        for (int i = 0; i < options.length; i++) {
            final int index = i;
            TextView optionView = new TextView(context);
            optionView.setText(options[i]);
            optionView.setTextSize(16);
            optionView.setPadding(12, 24, 12, 24);
            optionView.setBackgroundResource(R.drawable.enabled_square);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 4, 0, 4);
            optionView.setLayoutParams(params);
            if (i == selectedIndex) {
                optionView.setTextColor(context.getResources().getColor(android.R.color.holo_blue_light));
            }
            optionView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    callBack.onFunctionSelected(index);
                    controllerManager.getSuperPagesController()
                            .openNewPage(page.getLastPage());
                }
            });
            optionsContainer.addView(optionView);
        }

        page.setPageReturnListener(new SuperPageLayout.ReturnListener() {
            @Override
            public void returnCallBack() {
                controllerManager.getSuperPagesController()
                        .openNewPage(page.getLastPage());
            }
        });
        controllerManager.getSuperPagesController().openNewPage(page);
    }
}
