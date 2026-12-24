package com.limelight.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.computers.ComputerDatabaseManager;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.utils.UiHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WolWidgetConfigureActivity extends Activity {
    private static final String STATE_SELECTED_UUID = "selected_uuid";
    public static final String EXTRA_WIDGET_MODE = "widget_mode";
    public static final String MODE_WAKE = "wake";
    public static final String MODE_START = "start";

    private final List<ComputerDetails> computers = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private String widgetMode = MODE_WAKE;
    private String selectedUuid;
    private int selectedIndex = -1;
    private PcAdapter adapter;
    private ListView listView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private Button confirmButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);

        appWidgetId = getIntent().getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        widgetMode = resolveWidgetMode(getIntent());

        UiHelper.setLocale(this);
        setContentView(R.layout.activity_wol_widget_configure);
        UiHelper.notifyNewRootView(this);

        listView = findViewById(R.id.wol_config_pc_list);
        progressBar = findViewById(R.id.wol_config_progress);
        emptyView = findViewById(R.id.wol_config_empty);
        confirmButton = findViewById(R.id.wol_config_confirm);

        TextView titleView = findViewById(R.id.wol_config_title);
        TextView descView = findViewById(R.id.wol_config_desc);
        if (MODE_START.equals(widgetMode)) {
            titleView.setText(R.string.wol_widget_start_name);
            descView.setText(R.string.wol_widget_start_configure_desc);
        }

        if (savedInstanceState != null) {
            selectedUuid = savedInstanceState.getString(STATE_SELECTED_UUID, null);
        } else {
            selectedUuid = WolWidgetProvider.getWidgetComputerUuid(this, appWidgetId);
        }

        listView.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= computers.size()) {
                return;
            }
            ComputerDetails computer = computers.get(position);
            if (computer.uuid == null) {
                return;
            }
            selectedUuid = computer.uuid;
            selectedIndex = position;
            if (adapter != null) {
                adapter.setSelectedIndex(position);
            }
            confirmButton.setEnabled(true);
        });

        Button cancelButton = findViewById(R.id.wol_config_cancel);
        cancelButton.setOnClickListener(v -> finish());
        confirmButton.setOnClickListener(v -> confirmSelection());

        loadComputers();
    }

    private void loadComputers() {
        final Context appContext = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<ComputerDetails> loaded = new ArrayList<>();
                ComputerDatabaseManager dbManager = null;
                try {
                    dbManager = new ComputerDatabaseManager(appContext);
                    loaded.addAll(dbManager.getAllComputers());
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    if (dbManager != null) {
                        dbManager.close();
                    }
                }

                Collections.sort(loaded, new Comparator<ComputerDetails>() {
                    @Override
                    public int compare(ComputerDetails lhs, ComputerDetails rhs) {
                        String leftName = lhs.name == null ? "" : lhs.name;
                        String rightName = rhs.name == null ? "" : rhs.name;
                        return leftName.toLowerCase(Locale.ROOT).compareTo(rightName.toLowerCase(Locale.ROOT));
                    }
                });

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        showComputers(loaded);
                    }
                });
            }
        }).start();
    }

    private void showComputers(List<ComputerDetails> loaded) {
        computers.clear();
        computers.addAll(loaded);
        progressBar.setVisibility(View.GONE);

        if (computers.isEmpty()) {
            listView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
            confirmButton.setEnabled(false);
            return;
        }

        emptyView.setVisibility(View.GONE);
        listView.setVisibility(View.VISIBLE);
        adapter = new PcAdapter(this, computers);
        listView.setAdapter(adapter);

        selectedIndex = -1;
        if (selectedUuid != null) {
            for (int i = 0; i < computers.size(); i++) {
                if (selectedUuid.equals(computers.get(i).uuid)) {
                    selectedIndex = i;
                    break;
                }
            }
        }
        if (selectedIndex >= 0) {
            selectedUuid = computers.get(selectedIndex).uuid;
            adapter.setSelectedIndex(selectedIndex);
            listView.setSelection(selectedIndex);
            confirmButton.setEnabled(true);
        } else {
            selectedUuid = null;
            confirmButton.setEnabled(false);
        }
    }

    private void confirmSelection() {
        if (selectedIndex < 0 || selectedIndex >= computers.size()) {
            return;
        }
        ComputerDetails selected = computers.get(selectedIndex);
        if (selected.uuid == null) {
            return;
        }

        WolWidgetProvider.saveWidgetComputer(this, appWidgetId, selected.uuid, selected.name);
        WolWidgetProvider.saveWidgetMode(this, appWidgetId, widgetMode);
        WolWidgetProvider.updateWidget(this, AppWidgetManager.getInstance(this), appWidgetId);

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, resultValue);
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_UUID, selectedUuid);
    }

    protected String resolveWidgetMode(Intent intent) {
        String mode = intent.getStringExtra(EXTRA_WIDGET_MODE);
        return MODE_START.equals(mode) ? MODE_START : MODE_WAKE;
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private static String getComputerAddress(ComputerDetails computer) {
        ComputerDetails.AddressTuple address = computer.localAddress;
        if (address == null) {
            address = computer.manualAddress;
        }
        if (address == null) {
            address = computer.remoteAddress;
        }
        if (address == null) {
            address = computer.ipv6Address;
        }
        return address == null ? "" : address.toString();
    }

    private static class PcViewHolder {
        ImageView icon;
        TextView name;
        TextView address;
    }

    private static class PcAdapter extends BaseAdapter {
        private final Context context;
        private final List<ComputerDetails> items;
        private final Map<String, Bitmap> iconCache = new HashMap<>();
        private int selectedIndex = -1;

        PcAdapter(Context context, List<ComputerDetails> items) {
            this.context = context;
            this.items = items;
        }

        void setSelectedIndex(int selectedIndex) {
            this.selectedIndex = selectedIndex;
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public ComputerDetails getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            PcViewHolder holder;
            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(
                        R.layout.item_wol_widget_pc, parent, false);
                holder = new PcViewHolder();
                holder.icon = convertView.findViewById(R.id.wol_config_pc_icon);
                holder.name = convertView.findViewById(R.id.wol_config_pc_name);
                holder.address = convertView.findViewById(R.id.wol_config_pc_address);
                convertView.setTag(holder);
            } else {
                holder = (PcViewHolder) convertView.getTag();
            }

            ComputerDetails computer = getItem(position);
            String name = computer.name == null ? "" : computer.name;
            holder.name.setText(name);
            String address = getComputerAddress(computer);
            holder.address.setText(address);
            holder.address.setVisibility(address.isEmpty() ? View.GONE : View.VISIBLE);

            Bitmap icon;
            if (iconCache.containsKey(name)) {
                icon = iconCache.get(name);
            } else {
                int iconSize = Math.min(Math.max(
                        Math.round(48 * context.getResources().getDisplayMetrics().density), 96), 192);
                icon = WolWidgetProvider.loadComputerIcon(context, name, iconSize);
                iconCache.put(name, icon);
            }
            if (icon != null) {
                holder.icon.setImageBitmap(icon);
            } else {
                holder.icon.setImageResource(R.drawable.ic_computer);
            }
            convertView.setBackgroundResource(position == selectedIndex
                    ? R.drawable.wol_widget_item_selected
                    : R.drawable.wol_widget_item_background);
            return convertView;
        }
    }
}
