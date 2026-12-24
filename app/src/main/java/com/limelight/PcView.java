package com.limelight;

import java.io.FileNotFoundException;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.LinkedList;
import java.util.List;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;

import com.limelight.binding.PlatformBinding;
import com.limelight.binding.crypto.AndroidCryptoProvider;
import com.limelight.computers.ComputerManagerListener;
import com.limelight.computers.ComputerManagerService;
import com.limelight.grid.PcGridAdapter;
import com.limelight.grid.assets.DiskAssetLoader;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;
import com.limelight.nvstream.http.NvHTTP;
import com.limelight.nvstream.http.PairingManager;
import com.limelight.nvstream.http.PairingManager.PairState;
import com.limelight.nvstream.wol.WakeOnLanSender;
import com.limelight.preferences.AddComputerManually;
import com.limelight.preferences.GlPreferences;
import com.limelight.preferences.PreferenceConfiguration;
import com.limelight.preferences.StreamConfigManager;
import com.limelight.preferences.StreamSettings;
import com.limelight.ui.AdapterFragment;
import com.limelight.ui.AdapterFragmentCallbacks;
import com.limelight.utils.CacheHelper;
import com.limelight.utils.ComputerIconHelper;
import com.limelight.utils.Dialog;
import com.limelight.utils.HelpLauncher;
import com.limelight.utils.QrShareHelper;
import com.limelight.utils.ServerHelper;
import com.limelight.utils.SpinnerDialog;
import com.limelight.utils.ShortcutHelper;
import com.limelight.utils.UiHelper;
import com.limelight.utils.WallpaperHelper;
import com.limelight.widget.WolWidgetProvider;

import com.journeyapps.barcodescanner.ScanIntentResult;
import com.journeyapps.barcodescanner.ScanOptions;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Service;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.View.OnClickListener;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Toast;
import android.widget.AdapterView.AdapterContextMenuInfo;

import org.xmlpull.v1.XmlPullParserException;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class PcView extends Activity implements AdapterFragmentCallbacks {
    private RelativeLayout noPcFoundLayout;
    private PcGridAdapter pcGridAdapter;
    private ShortcutHelper shortcutHelper;
    private ComputerManagerService.ComputerManagerBinder managerBinder;
    private boolean freezeUpdates, runningPolling, inForeground, completeOnCreateCalled;
    private boolean startingDesktop = false;
    private int appliedUiScale = 100;
    private String appliedLanguage = "zh-CN";
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName className, IBinder binder) {
            final ComputerManagerService.ComputerManagerBinder localBinder =
                    ((ComputerManagerService.ComputerManagerBinder)binder);

            new Thread() {
                @Override
                public void run() {
                    localBinder.waitForReady();

                    managerBinder = localBinder;

                    startComputerUpdates();

                    new AndroidCryptoProvider(PcView.this).getClientCertificate();
                }
            }.start();
        }

        public void onServiceDisconnected(ComponentName className) {
            managerBinder = null;
        }
    };

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        if (completeOnCreateCalled) {
            initializeViews();
        }
    }

    private final static int PAIR_ID = 2;
    private final static int UNPAIR_ID = 3;
    private final static int WOL_ID = 4;
    private final static int DELETE_ID = 5;
    private final static int QUIT_ID = 7;
    private final static int VIEW_DETAILS_ID = 8;
    private final static int FULL_APP_LIST_ID = 9;
    private final static int TEST_NETWORK_ID = 10;
    private final static int GAMESTREAM_EOL_ID = 11;
    private final static int DEFAULT_DESKTOP_ID = 12;
    private final static int NOTE_ID = 13;
    private final static int CHANGE_ICON_ID = 14;
    private final static int CHANGE_CONFIG_ID = 15;

    private static final String DEFAULT_DESKTOP_PREF_PREFIX = "default_desktop_";
    private static final String COMPUTER_NOTE_PREF_PREFIX = "computer_note_";
    private static final int REQUEST_CHANGE_ICON = 0x5C11;
    private static final int REQUEST_SCAN_QR = 0x5C12;

    private boolean isDefaultDesktop(String uuid) {
        return PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean(DEFAULT_DESKTOP_PREF_PREFIX + uuid, false);
    }

    private void setDefaultDesktop(String uuid, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(this)
                .edit().putBoolean(DEFAULT_DESKTOP_PREF_PREFIX + uuid, enabled).apply();
    }

    private String pendingIconComputerName;

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SCAN_QR) {
            if (data == null) {
                return;
            }
            ScanIntentResult result = ScanIntentResult.parseActivityResult(resultCode, data);
            if (result == null || result.getContents() == null) {
                return;
            }
            if (result.getContents().length() == 0) {
                Toast.makeText(PcView.this,
                        getResources().getString(R.string.scan_qr_invalid, ""),
                        Toast.LENGTH_LONG).show();
                return;
            }
            String scanned = result.getContents().trim();
            if (QrShareHelper.isConfigShare(scanned)) {
                importConfigFromQr(scanned);
            } else {
                addComputerFromQr(scanned);
            }
        }
        else if (requestCode == REQUEST_CHANGE_ICON) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null ||
                    pendingIconComputerName == null) {
                pendingIconComputerName = null;
                return;
            }
            final String deviceName = pendingIconComputerName;
            pendingIconComputerName = null;
            final android.net.Uri uri = data.getData();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final int result = ComputerIconHelper.saveIconFromUri(
                            PcView.this, uri, deviceName);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            switch (result) {
                                case ComputerIconHelper.RESULT_OK:
                                    pcGridAdapter.notifyDataSetChanged();
                                    WolWidgetProvider.updateAllWidgets(PcView.this);
                                    break;
                                case ComputerIconHelper.RESULT_UNSUPPORTED:
                                    Toast.makeText(PcView.this,
                                            R.string.computer_icon_unsupported, Toast.LENGTH_SHORT).show();
                                    break;
                                default:
                                    Toast.makeText(PcView.this,
                                            R.string.computer_icon_failed, Toast.LENGTH_SHORT).show();
                                    break;
                            }
                        }
                    });
                }
            }).start();
        }
    }

    private void removeComputerIcon(String deviceName) {
        if (deviceName == null) {
            return;
        }
        File iconsDir = new File(getFilesDir(), ComputerIconHelper.ICONS_DIR);
        String base = ComputerIconHelper.getSafeName(deviceName);
        for (String ext : new String[]{".jpg", ".png", ".gif"}) {
            File file = new File(iconsDir, base + ext);
            if (file.exists()) {
                file.delete();
            }
        }
    }

    private void showComputerNoteDialog(ComputerDetails details) {
        final EditText editText = new EditText(this);
        editText.setHint(R.string.computer_note_hint);
        String note = PreferenceManager.getDefaultSharedPreferences(this)
                .getString(COMPUTER_NOTE_PREF_PREFIX + details.uuid, "");
        editText.setText(note);
        editText.setSelection(editText.getText().length());
        editText.setTextSize(16);
        editText.setBackgroundResource(R.drawable.dialog_input_background);
        int padding = Math.round(12 * getResources().getDisplayMetrics().density);
        editText.setPadding(padding, padding, padding, padding);
        editText.setSingleLine(false);
        editText.setMinHeight(0);
        editText.setMinimumHeight(0);

        LinearLayout editContainer = new LinearLayout(this);
        int horizontalMargin = Math.round(20 * getResources().getDisplayMetrics().density);
        editContainer.setPadding(horizontalMargin, 0, horizontalMargin, 0);
        editContainer.addView(editText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Math.round(56 * getResources().getDisplayMetrics().density)));

        new android.app.AlertDialog.Builder(this)
                .setCustomTitle(UiHelper.createDialogTitle(this, getString(R.string.computer_note_title)))
                .setView(editContainer)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    PreferenceManager.getDefaultSharedPreferences(PcView.this)
                            .edit().putString(COMPUTER_NOTE_PREF_PREFIX + details.uuid,
                                    editText.getText().toString().trim()).apply();
                    pcGridAdapter.notifyDataSetChanged();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showChangeConfigDialog(final ComputerDetails computer) {
        final List<Long> configIds = StreamConfigManager.getConfigIds(this);
        String[] configNames = new String[configIds.size()];
        for (int i = 0; i < configIds.size(); i++) {
            configNames[i] = StreamConfigManager.getProfileName(this, configIds.get(i));
        }
        long currentConfigId = StreamConfigManager.getComputerConfigId(this, computer.uuid);
        int checkedIndex = configIds.indexOf(currentConfigId);
        if (checkedIndex < 0) {
            checkedIndex = 0;
        }
        final int[] selectedIndex = {checkedIndex};
        new AlertDialog.Builder(this)
                .setCustomTitle(UiHelper.createDialogTitle(this,
                        getString(R.string.stream_config_change_title)))
                .setSingleChoiceItems(configNames, checkedIndex, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        selectedIndex[0] = which;
                    }
                })
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        long configId = configIds.get(selectedIndex[0]);
                        StreamConfigManager.setComputerConfigId(PcView.this, computer.uuid, configId);
                        Toast.makeText(PcView.this, R.string.stream_config_change_success,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void initializeViews() {
        setContentView(R.layout.activity_pc_view);

        UiHelper.notifyNewRootView(this);

        WallpaperHelper.applyWallpaper(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setShouldDockBigOverlays(false);
        }

        PreferenceManager.setDefaultValues(this, R.xml.preferences, false);

        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        if (!sharedPreferences.getBoolean("migrated_disable_warnings_default", false)) {
            sharedPreferences.edit()
                    .putBoolean("checkbox_disable_warnings", true)
                    .putBoolean("migrated_disable_warnings_default", true)
                    .apply();
        }

        pcGridAdapter.updateLayoutWithPreferences(this, PreferenceConfiguration.readPreferences(this));

        ImageButton settingsButton = findViewById(R.id.settingsButton);
        ImageButton addComputerButton = findViewById(R.id.manuallyAddPc);

        settingsButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(PcView.this, StreamSettings.class);
                int orientation = getResources().getConfiguration().orientation;
                intent.putExtra(StreamSettings.EXTRA_LAUNCH_ORIENTATION, orientation);
                startActivity(intent);
            }
        });
        ImageButton gamepadDebugButton = findViewById(R.id.gamepadDebugButton);
        gamepadDebugButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PcView.this, GamepadTestActivity.class));
            }
        });
        addComputerButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(PcView.this, AddComputerManually.class);
                startActivity(i);
            }
        });
        ImageButton scanQrButton = findViewById(R.id.scanQrPc);
        scanQrButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                startQrScanner();
            }
        });
        getFragmentManager().beginTransaction()
            .replace(R.id.pcFragmentContainer, new AdapterFragment())
            .commitAllowingStateLoss();

        noPcFoundLayout = findViewById(R.id.no_pc_found_layout);
        if (pcGridAdapter.getCount() == 0) {
            noPcFoundLayout.setVisibility(View.VISIBLE);
        }
        else {
            noPcFoundLayout.setVisibility(View.INVISIBLE);
        }
        pcGridAdapter.notifyDataSetChanged();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        StreamConfigManager.ensureInitialized(this);
        inForeground = true;

        PreferenceConfiguration startupPrefs = PreferenceConfiguration.readPreferences(this);
        appliedUiScale = startupPrefs.uiScale;
        appliedLanguage = startupPrefs.language;

        final GlPreferences glPrefs = GlPreferences.readPreferences(this);
        if (!glPrefs.savedFingerprint.equals(Build.FINGERPRINT) || glPrefs.glRenderer.isEmpty()) {
            GLSurfaceView surfaceView = new GLSurfaceView(this);
            surfaceView.setRenderer(new GLSurfaceView.Renderer() {
                @Override
                public void onSurfaceCreated(GL10 gl10, EGLConfig eglConfig) {
                    glPrefs.glRenderer = gl10.glGetString(GL10.GL_RENDERER);
                    glPrefs.savedFingerprint = Build.FINGERPRINT;
                    glPrefs.writePreferences();

                    LimeLog.info("Fetched GL Renderer: " + glPrefs.glRenderer);

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            completeOnCreate();
                        }
                    });
                }

                @Override
                public void onSurfaceChanged(GL10 gl10, int i, int i1) {
                }

                @Override
                public void onDrawFrame(GL10 gl10) {
                }
            });
            setContentView(surfaceView);
        }
        else {
            LimeLog.info("Cached GL Renderer: " + glPrefs.glRenderer);
            completeOnCreate();
        }
    }

    private void completeOnCreate() {
        completeOnCreateCalled = true;

        shortcutHelper = new ShortcutHelper(this);

        UiHelper.setLocale(this);

        bindService(new Intent(PcView.this, ComputerManagerService.class), serviceConnection,
                Service.BIND_AUTO_CREATE);

        pcGridAdapter = new PcGridAdapter(this, PreferenceConfiguration.readPreferences(this));

        initializeViews();
    }

    private void startComputerUpdates() {
        if (managerBinder != null && !runningPolling && inForeground) {
            freezeUpdates = false;
            managerBinder.startPolling(new ComputerManagerListener() {
                @Override
                public void notifyComputerUpdated(final ComputerDetails details) {
                    if (!freezeUpdates) {
                        PcView.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                updateComputer(details);
                            }
                        });

                        if (details.pairState == PairState.PAIRED) {
                            shortcutHelper.createAppViewShortcutForOnlineHost(details);
                        }
                    }
                }
            });
            runningPolling = true;
        }
    }

    private void stopComputerUpdates(boolean wait) {
        if (managerBinder != null) {
            if (!runningPolling) {
                return;
            }

            freezeUpdates = true;

            managerBinder.stopPolling();

            if (wait) {
                managerBinder.waitForPollingStopped();
            }

            runningPolling = false;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (managerBinder != null) {
            unbindService(serviceConnection);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        WallpaperHelper.applyWallpaper(this);

        PreferenceConfiguration currentPrefs = PreferenceConfiguration.readPreferences(this);
        if (currentPrefs.uiScale != appliedUiScale
                || !currentPrefs.language.equals(appliedLanguage)) {
            recreate();
            return;
        }

        UiHelper.showDecoderCrashDialog(this);

        inForeground = true;
        startComputerUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();

        inForeground = false;
        stopComputerUpdates(false);
    }

    @Override
    protected void onStop() {
        super.onStop();

        Dialog.closeDialogs();
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {
        stopComputerUpdates(false);

        super.onCreateContextMenu(menu, v, menuInfo);

        AdapterContextMenuInfo info = (AdapterContextMenuInfo) menuInfo;
        ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(info.position);

        menu.clearHeader();
        String headerTitle = computer.details.name + " - ";
        switch (computer.details.state)
        {
            case ONLINE:
                headerTitle += getResources().getString(R.string.pcview_menu_header_online);
                break;
            case OFFLINE:
                menu.setHeaderIcon(R.drawable.ic_pc_offline);
                headerTitle += getResources().getString(R.string.pcview_menu_header_offline);
                break;
            case UNKNOWN:
                headerTitle += getResources().getString(R.string.pcview_menu_header_unknown);
                break;
        }

        menu.setHeaderTitle(headerTitle);

        if (computer.details.state == ComputerDetails.State.OFFLINE ||
            computer.details.state == ComputerDetails.State.UNKNOWN) {
            menu.add(Menu.NONE, WOL_ID, 1, getResources().getString(R.string.pcview_menu_send_wol));
            menu.add(Menu.NONE, GAMESTREAM_EOL_ID, 2, getResources().getString(R.string.pcview_menu_eol));
        }
        else if (computer.details.pairState != PairState.PAIRED) {
            menu.add(Menu.NONE, PAIR_ID, 1, getResources().getString(R.string.pcview_menu_pair_pc));
            if (computer.details.nvidiaServer) {
                menu.add(Menu.NONE, GAMESTREAM_EOL_ID, 2, getResources().getString(R.string.pcview_menu_eol));
            }
        }
        else {
            if (computer.details.runningGameId != 0) {
                menu.add(Menu.NONE, QUIT_ID, 2, getResources().getString(R.string.applist_menu_quit));
            }

            if (computer.details.nvidiaServer) {
                menu.add(Menu.NONE, GAMESTREAM_EOL_ID, 3, getResources().getString(R.string.pcview_menu_eol));
            }

            menu.add(Menu.NONE, FULL_APP_LIST_ID, 4, getResources().getString(R.string.pcview_menu_app_list));
        }

        menu.add(Menu.NONE, TEST_NETWORK_ID, 5, getResources().getString(R.string.pcview_menu_test_network));
        if (computer.details.pairState == PairState.PAIRED) {
            MenuItem defaultDesktopItem = menu.add(Menu.NONE, DEFAULT_DESKTOP_ID, 6,
                    getResources().getString(R.string.pcview_menu_default_desktop));
            defaultDesktopItem.setCheckable(true);
            defaultDesktopItem.setChecked(isDefaultDesktop(computer.details.uuid));
        }
        menu.add(Menu.NONE, CHANGE_CONFIG_ID, 7,
                getResources().getString(R.string.pcview_menu_change_config));
        menu.add(Menu.NONE, CHANGE_ICON_ID, 8, getResources().getString(R.string.pcview_menu_change_icon));
        menu.add(Menu.NONE, NOTE_ID, 9, getResources().getString(R.string.pcview_menu_note_pc));
        menu.add(Menu.NONE, DELETE_ID, 10, getResources().getString(R.string.pcview_menu_delete_pc));
        menu.add(Menu.NONE, VIEW_DETAILS_ID, 11,  getResources().getString(R.string.pcview_menu_details));
    }

    @Override
    public void onContextMenuClosed(Menu menu) {
        startComputerUpdates();
    }

    private void doPair(final ComputerDetails computer) {
        if (computer.state == ComputerDetails.State.OFFLINE || computer.activeAddress == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.pair_pc_offline), Toast.LENGTH_SHORT).show();
            return;
        }
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(PcView.this, getResources().getString(R.string.pairing), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                NvHTTP httpConn;
                String message;
                boolean success = false;
                try {
                    stopComputerUpdates(true);

                    httpConn = new NvHTTP(ServerHelper.getCurrentAddressFromComputer(computer),
                            computer.httpsPort, managerBinder.getUniqueId(), computer.serverCert,
                            PlatformBinding.getCryptoProvider(PcView.this));
                    if (httpConn.getPairState() == PairState.PAIRED) {
                        message = null;
                        success = true;
                    }
                    else {
                        final String pinStr = PairingManager.generatePinString();

                        Dialog.displayDialog(PcView.this, getResources().getString(R.string.pair_pairing_title),
                                getResources().getString(R.string.pair_pairing_msg)+" "+pinStr+"\n\n"+
                                getResources().getString(R.string.pair_pairing_help), false);

                        PairingManager pm = httpConn.getPairingManager();

                        PairState pairState = pm.pair(httpConn.getServerInfo(true), pinStr);
                        if (pairState == PairState.PIN_WRONG) {
                            message = getResources().getString(R.string.pair_incorrect_pin);
                        }
                        else if (pairState == PairState.FAILED) {
                            if (computer.runningGameId != 0) {
                                message = getResources().getString(R.string.pair_pc_ingame);
                            }
                            else {
                                message = getResources().getString(R.string.pair_fail);
                            }
                        }
                        else if (pairState == PairState.ALREADY_IN_PROGRESS) {
                            message = getResources().getString(R.string.pair_already_in_progress);
                        }
                        else if (pairState == PairState.PAIRED) {
                            message = null;
                            success = true;

                            managerBinder.getComputer(computer.uuid).serverCert = pm.getPairedCert();

                            managerBinder.invalidateStateForComputer(computer.uuid);
                        }
                        else {
                            message = null;
                        }
                    }
                } catch (UnknownHostException e) {
                    message = getResources().getString(R.string.error_unknown_host);
                } catch (FileNotFoundException e) {
                    message = getResources().getString(R.string.error_404);
                } catch (XmlPullParserException | IOException e) {
                    e.printStackTrace();
                    message = e.getMessage();
                }

                Dialog.closeDialogs();

                final String toastMessage = message;
                final boolean toastSuccess = success;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (toastMessage != null) {
                            Toast.makeText(PcView.this, toastMessage, Toast.LENGTH_LONG).show();
                        }

                        if (toastSuccess) {
                            doAppList(computer, true, false);
                        }
                        else {
                            startComputerUpdates();
                        }
                    }
                });
            }
        }).start();
    }

    private void doWakeOnLan(final ComputerDetails computer) {
        if (computer.state == ComputerDetails.State.ONLINE) {
            Toast.makeText(PcView.this, getResources().getString(R.string.wol_pc_online), Toast.LENGTH_SHORT).show();
            return;
        }

        if (computer.macAddress == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.wol_no_mac), Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                String message;
                try {
                    WakeOnLanSender.sendWolPacket(computer);
                    message = getResources().getString(R.string.wol_waking_msg);
                } catch (IOException e) {
                    message = getResources().getString(R.string.wol_fail);
                }

                final String toastMessage = message;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(PcView.this, toastMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void doUnpair(final ComputerDetails computer) {
        if (computer.state == ComputerDetails.State.OFFLINE || computer.activeAddress == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_pc_offline), Toast.LENGTH_SHORT).show();
            return;
        }
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(PcView.this, getResources().getString(R.string.unpairing), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                NvHTTP httpConn;
                String message;
                try {
                    httpConn = new NvHTTP(ServerHelper.getCurrentAddressFromComputer(computer),
                            computer.httpsPort, managerBinder.getUniqueId(), computer.serverCert,
                            PlatformBinding.getCryptoProvider(PcView.this));
                    if (httpConn.getPairState() == PairingManager.PairState.PAIRED) {
                        httpConn.unpair();
                        if (httpConn.getPairState() == PairingManager.PairState.NOT_PAIRED) {
                            message = getResources().getString(R.string.unpair_success);
                        }
                        else {
                            message = getResources().getString(R.string.unpair_fail);
                        }
                    }
                    else {
                        message = getResources().getString(R.string.unpair_error);
                    }
                } catch (UnknownHostException e) {
                    message = getResources().getString(R.string.error_unknown_host);
                } catch (FileNotFoundException e) {
                    message = getResources().getString(R.string.error_404);
                } catch (XmlPullParserException | IOException e) {
                    message = e.getMessage();
                    e.printStackTrace();
                }

                final String toastMessage = message;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(PcView.this, toastMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void doStartDesktop(final ComputerDetails computer) {
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }
        if (startingDesktop) {
            return;
        }
        startingDesktop = true;

        final ComputerManagerService.ComputerManagerBinder binder = managerBinder;
        final SpinnerDialog spinner = SpinnerDialog.displayDialog(this,
                getResources().getString(R.string.conn_establishing_title),
                getResources().getString(R.string.conn_establishing_msg), false);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final NvApp[] desktopApp = {null};
                final boolean[] appListLoaded = {false};
                for (int attempt = 0; attempt < 2 && desktopApp[0] == null; attempt++) {
                    try {
                        NvHTTP http = new NvHTTP(ServerHelper.getCurrentAddressFromComputer(computer),
                                computer.httpsPort, binder.getUniqueId(), computer.serverCert,
                                PlatformBinding.getCryptoProvider(PcView.this));
                        LinkedList<NvApp> appList = http.getAppList();
                        appListLoaded[0] = true;
                        for (NvApp app : appList) {
                            if ("Desktop".equalsIgnoreCase(app.getAppName())) {
                                desktopApp[0] = app;
                                break;
                            }
                        }
                        if (desktopApp[0] == null && appList.size() == 1) {
                            desktopApp[0] = appList.get(0);
                            LimeLog.info("No Desktop app found; using only app " + desktopApp[0].getAppId());
                        }
                    }
                    catch (Exception e) {
                        e.printStackTrace();
                    }
                    if (desktopApp[0] == null && attempt < 1) {
                        try {
                            Thread.sleep(1000);
                        }
                        catch (InterruptedException e) {
                            break;
                        }
                    }
                }

                final NvApp appToStart = desktopApp[0] != null
                        ? desktopApp[0]
                        : (appListLoaded[0] ? null : new NvApp("Desktop", 0, false));
                if (appToStart != null) {
                    LimeLog.info("Starting desktop with app ID " + appToStart.getAppId());
                }

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        spinner.dismiss();
                        startingDesktop = false;
                        if (appToStart != null) {
                            ServerHelper.doStart(PcView.this, appToStart, computer, binder);
                        }
                        else {
                            Toast.makeText(PcView.this,
                                    getResources().getString(R.string.error_desktop_not_found),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void doAppList(ComputerDetails computer, boolean newlyPaired, boolean showHiddenGames) {
        if (computer.state == ComputerDetails.State.OFFLINE) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_pc_offline), Toast.LENGTH_SHORT).show();
            return;
        }
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }

        Intent i = new Intent(this, AppView.class);
        i.putExtra(AppView.NAME_EXTRA, computer.name);
        i.putExtra(AppView.UUID_EXTRA, computer.uuid);
        i.putExtra(AppView.NEW_PAIR_EXTRA, newlyPaired);
        i.putExtra(AppView.SHOW_HIDDEN_APPS_EXTRA, showHiddenGames);
        startActivity(i);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterContextMenuInfo info = (AdapterContextMenuInfo) item.getMenuInfo();
        final ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(info.position);
        switch (item.getItemId()) {
            case PAIR_ID:
                doPair(computer.details);
                return true;

            case UNPAIR_ID:
                doUnpair(computer.details);
                return true;

            case WOL_ID:
                doWakeOnLan(computer.details);
                return true;

            case DELETE_ID:
                if (ActivityManager.isUserAMonkey()) {
                    LimeLog.info("Ignoring delete PC request from monkey");
                    return true;
                }
                UiHelper.displayDeletePcConfirmationDialog(this, computer.details, new Runnable() {
                    @Override
                    public void run() {
                        if (managerBinder == null) {
                            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
                            return;
                        }
                        removeComputer(computer.details);
                    }
                }, null);
                return true;

            case FULL_APP_LIST_ID:
                doAppList(computer.details, false, true);
                return true;

            case DEFAULT_DESKTOP_ID: {
                boolean defaultDesktop = !isDefaultDesktop(computer.details.uuid);
                setDefaultDesktop(computer.details.uuid, defaultDesktop);
                item.setChecked(defaultDesktop);
                return true;
            }

            case CHANGE_CONFIG_ID:
                showChangeConfigDialog(computer.details);
                return true;

            case CHANGE_ICON_ID:
                pendingIconComputerName = computer.details.name;
                Intent iconIntent = new Intent(Intent.ACTION_GET_CONTENT);
                iconIntent.addCategory(Intent.CATEGORY_OPENABLE);
                iconIntent.setType("image/*");
                startActivityForResult(iconIntent, REQUEST_CHANGE_ICON);
                return true;

            case NOTE_ID:
                showComputerNoteDialog(computer.details);
                return true;

            case QUIT_ID:
                if (managerBinder == null) {
                    Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
                    return true;
                }

                UiHelper.displayQuitConfirmationDialog(this, new Runnable() {
                    @Override
                    public void run() {
                        ServerHelper.doQuit(PcView.this, computer.details,
                                new NvApp("app", 0, false), managerBinder, null);
                    }
                }, null);
                return true;

            case VIEW_DETAILS_ID:
                Dialog.displayDialog(PcView.this, getResources().getString(R.string.title_details), computer.details.toString(), false);
                return true;

            case TEST_NETWORK_ID:
                ServerHelper.doNetworkTest(PcView.this);
                return true;

            case GAMESTREAM_EOL_ID:
                HelpLauncher.launchGameStreamEolFaq(PcView.this);
                return true;

            default:
                return super.onContextItemSelected(item);
        }
    }

    private void startQrScanner() {
        ScanOptions options = new ScanOptions();
        options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
        options.setPrompt(getResources().getString(R.string.scan_qr_hint));
        options.setBeepEnabled(true);
        options.setCaptureActivity(QrScannerActivity.class);
        try {
            startActivityForResult(options.createScanIntent(this), REQUEST_SCAN_QR);
        } catch (Exception e) {
            Toast.makeText(this, getResources().getString(R.string.scan_qr_no_camera),
                    Toast.LENGTH_LONG).show();
        }
    }

    private ComputerDetails.AddressTuple parseQrAddress(String rawInput) {
        URI uri = null;
        try {
            uri = new URI("moonlight://" + rawInput);
            if (uri.getHost() == null || uri.getHost().isEmpty()) {
                uri = null;
            }
        } catch (URISyntaxException ignored) {
        }

        if (uri == null) {
            try {
                uri = new URI("moonlight://[" + rawInput + "]");
                if (uri.getHost() == null || uri.getHost().isEmpty()) {
                    uri = null;
                }
            } catch (URISyntaxException ignored) {
            }
        }

        if (uri == null) {
            return null;
        }

        int port = uri.getPort();
        if (port == -1) {
            port = NvHTTP.DEFAULT_HTTP_PORT;
        }
        return new ComputerDetails.AddressTuple(uri.getHost(), port);
    }

    private void addComputerFromQr(final String rawInput) {
        final ComputerDetails.AddressTuple address = parseQrAddress(rawInput);
        if (address == null) {
            Toast.makeText(this, getResources().getString(R.string.scan_qr_invalid, rawInput),
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (managerBinder == null) {
            Toast.makeText(this, getResources().getString(R.string.error_manager_not_running),
                    Toast.LENGTH_LONG).show();
            return;
        }

        final ComputerManagerService.ComputerManagerBinder binder = managerBinder;
        final SpinnerDialog spinner = SpinnerDialog.displayDialog(this,
                getResources().getString(R.string.title_add_pc),
                getResources().getString(R.string.msg_add_pc), false);

        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean success = false;
                try {
                    ComputerDetails details = new ComputerDetails();
                    details.manualAddress = address;
                    success = binder.addComputerBlocking(details);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                final boolean added = success;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        spinner.dismiss();
                        if (added) {
                            Toast.makeText(PcView.this,
                                    getResources().getString(R.string.addpc_success),
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(PcView.this,
                                    getResources().getString(R.string.addpc_fail),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void importConfigFromQr(String payload) {
        String configJson = QrShareHelper.decodeConfig(payload);
        if (configJson == null) {
            Toast.makeText(this, R.string.config_import_failed, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper db =
                    new com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper(this);
            int result = db.importConfig(configJson);
            Toast.makeText(this, result == 0 ? R.string.config_import_success : R.string.config_import_failed,
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.config_import_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void removeComputer(ComputerDetails details) {
        managerBinder.removeComputer(details);

        new DiskAssetLoader(this).deleteAssetsForComputer(details.uuid);
        removeComputerIcon(details.name);
        WolWidgetProvider.onComputerRemoved(this, details.uuid);

        getSharedPreferences(AppView.HIDDEN_APPS_PREF_FILENAME, MODE_PRIVATE)
                .edit()
                .remove(details.uuid)
                .apply();
        StreamConfigManager.clearComputerConfig(this, details.uuid);

        for (int i = 0; i < pcGridAdapter.getCount(); i++) {
            ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(i);

            if (details.equals(computer.details)) {
                shortcutHelper.disableComputerShortcut(details,
                        getResources().getString(R.string.scut_deleted_pc));

                pcGridAdapter.removeComputer(computer);
                pcGridAdapter.notifyDataSetChanged();

                if (pcGridAdapter.getCount() == 0) {
                    noPcFoundLayout.setVisibility(View.VISIBLE);
                }

                break;
            }
        }
    }

    private void updateComputer(ComputerDetails details) {
        ComputerObject existingEntry = null;

        for (int i = 0; i < pcGridAdapter.getCount(); i++) {
            ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(i);

            if (details.uuid.equals(computer.details.uuid)) {
                existingEntry = computer;
                break;
            }
        }

        if (existingEntry != null) {
            existingEntry.details = details;
        }
        else {
            pcGridAdapter.addComputer(new ComputerObject(details));

            noPcFoundLayout.setVisibility(View.INVISIBLE);
        }

        pcGridAdapter.notifyDataSetChanged();
    }

    @Override
    public int getAdapterFragmentLayoutId() {
        return R.layout.pc_grid_view;
    }

    @Override
    public void receiveAbsListView(AbsListView listView) {
        listView.setAdapter(pcGridAdapter);
        listView.setOnItemClickListener(new OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> arg0, View arg1, int pos,
                                    long id) {
                ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(pos);
                if (computer.details.state == ComputerDetails.State.UNKNOWN ||
                    computer.details.state == ComputerDetails.State.OFFLINE) {
                    openContextMenu(arg1);
                } else if (computer.details.pairState != PairState.PAIRED) {
                    doPair(computer.details);
                } else if (isDefaultDesktop(computer.details.uuid)) {
                    doStartDesktop(computer.details);
                } else {
                    doAppList(computer.details, false, false);
                }
            }
        });
        UiHelper.applyStatusBarPadding(listView);
        registerForContextMenu(listView);
    }

    public static class ComputerObject {
        public ComputerDetails details;

        public ComputerObject(ComputerDetails details) {
            if (details == null) {
                throw new IllegalArgumentException("details must not be null");
            }
            this.details = details;
        }

        @Override
        public String toString() {
            return details.name;
        }
    }
}
