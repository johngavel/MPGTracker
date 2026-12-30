/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android;

import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.android.ui.DashboardTabView;
import com.gavel.mpgtracker.android.ui.HistoryTabView;
import com.gavel.mpgtracker.android.ui.LogTabView;
import com.gavel.mpgtracker.android.ui.SettingsTabView;
import com.gavel.mpgtracker.android.ui.TrendsTabView;
import com.gavel.mpgtracker.core.BuildInfo;
import com.gavel.mpgtracker.core.model.CsvImportResult;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Single-activity host coordinating 5 bottom-navigation tabs (cold-launching on Log), state
 * restoration, SAF CSV export/import, wake lock, and toolbar actions.
 */
public class MainActivity extends AppCompatActivity {

  private static final int IO_BUFFER_SIZE = 4096;
  private static final String STATE_TAB_INDEX = "tab_index";
  private static final String STATE_EXPORT_ALL = "export_all_mode";
  private static final String STATE_EXPORT_VEHICLE_ID = "export_vehicle_id";
  private static final int TAB_LOG = 0;
  private static final int TAB_DASHBOARD = 1;
  private static final int TAB_HISTORY = 2;
  private static final int TAB_TRENDS = 3;
  private static final int TAB_SETTINGS = 4;
  private static final int[] NAV_IDS = {
    R.id.nav_log, R.id.nav_dashboard, R.id.nav_history, R.id.nav_trends, R.id.nav_settings
  };

  private MPGTrackerApp app;
  private FrameLayout tabContainer;
  private BottomNavigationView bottomNav;
  private LogTabView logTab;
  private DashboardTabView dashboardTab;
  private HistoryTabView historyTab;
  private TrendsTabView trendsTab;
  private SettingsTabView settingsTab;
  private int currentTabIndex = TAB_LOG;
  private boolean exportAllMode;
  private String exportVehicleId;

  private final ActivityResultLauncher<String> exportCsvLauncher =
      registerForActivityResult(
          new ActivityResultContracts.CreateDocument("text/csv"), this::handleExportUri);

  private final ActivityResultLauncher<String[]> importCsvLauncher =
      registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImportUri);

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    this.app = MPGTrackerApp.from(this);

    MaterialToolbar toolbar = findViewById(R.id.toolbar);
    setSupportActionBar(toolbar);
    this.tabContainer = findViewById(R.id.tab_container);
    this.bottomNav = findViewById(R.id.bottom_navigation);

    initTabs();
    applyKeepScreenOn();
    if (savedInstanceState != null) {
      exportAllMode = savedInstanceState.getBoolean(STATE_EXPORT_ALL, false);
      exportVehicleId = savedInstanceState.getString(STATE_EXPORT_VEHICLE_ID, null);
      logTab.restoreState(savedInstanceState);
      trendsTab.restoreState(savedInstanceState);
    }

    // Cold launch always opens directly to Log (REQ-2.1.1); rotations preserve current tab.
    int initialIndex =
        savedInstanceState != null ? savedInstanceState.getInt(STATE_TAB_INDEX, TAB_LOG) : TAB_LOG;
    bottomNav.setOnItemSelectedListener(
        item -> {
          selectTabByMenuId(item.getItemId());
          return true;
        });
    bottomNav.setSelectedItemId(NAV_IDS[Math.max(TAB_LOG, Math.min(TAB_SETTINGS, initialIndex))]);
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putInt(STATE_TAB_INDEX, currentTabIndex);
    outState.putBoolean(STATE_EXPORT_ALL, exportAllMode);
    outState.putString(STATE_EXPORT_VEHICLE_ID, exportVehicleId);
    if (logTab != null) {
      logTab.saveState(outState);
    }
    if (trendsTab != null) {
      trendsTab.saveState(outState);
    }
  }

  @Override
  public boolean onCreateOptionsMenu(Menu menu) {
    getMenuInflater().inflate(R.menu.main_menu, menu);
    return true;
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    if (item.getItemId() == R.id.menu_about) {
      showAboutDialog();
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  private void initTabs() {
    this.logTab = new LogTabView(this, app, this::onDataChanged);
    this.dashboardTab = new DashboardTabView(this, app);
    this.historyTab = new HistoryTabView(this, app, this::onDataChanged);
    this.trendsTab = new TrendsTabView(this, app);
    this.settingsTab =
        new SettingsTabView(
            this,
            app,
            new SettingsTabView.HostActions() {
              @Override
              public void onStateChanged() {
                applyKeepScreenOn();
                onDataChanged();
              }

              @Override
              public void onShowAbout() {
                showAboutDialog();
              }

              @Override
              public void onExportActiveCsv() {
                launchExport(false);
              }

              @Override
              public void onExportAllCsv() {
                launchExport(true);
              }

              @Override
              public void onImportCsv() {
                importCsvLauncher.launch(new String[] {"text/*", "application/csv"});
              }
            });
  }

  private void selectTabByMenuId(int menuId) {
    int index = findNavIndex(menuId);
    currentTabIndex = index;
    tabContainer.removeAllViews();
    renderCurrentTab();
  }

  private void renderCurrentTab() {
    switch (currentTabIndex) {
      case TAB_DASHBOARD -> {
        dashboardTab.render();
        tabContainer.addView(dashboardTab.view());
      }
      case TAB_HISTORY -> {
        historyTab.render();
        tabContainer.addView(historyTab.view());
      }
      case TAB_TRENDS -> {
        trendsTab.render();
        tabContainer.addView(trendsTab.view());
      }
      case TAB_SETTINGS -> {
        settingsTab.render();
        tabContainer.addView(settingsTab.view());
      }
      default -> {
        logTab.render();
        tabContainer.addView(logTab.view());
      }
    }
  }

  private void onDataChanged() {
    if (tabContainer.getChildCount() > 0) {
      tabContainer.removeAllViews();
      renderCurrentTab();
    }
  }

  private void launchExport(boolean allVehicles) {
    if (allVehicles) {
      this.exportAllMode = true;
      this.exportVehicleId = null;
      exportCsvLauncher.launch("mpgtracker-all.csv");
      return;
    }
    try {
      List<Vehicle> all = app.vehicleService().listAll();
      if (all.isEmpty()) {
        Toast.makeText(this, R.string.dashboard_empty_title, Toast.LENGTH_SHORT).show();
        return;
      }
      if (all.size() == 1) {
        startSingleVehicleExport(all.get(0));
        return;
      }
      String[] labels = new String[all.size()];
      for (int i = 0; i < all.size(); i++) {
        Vehicle v = all.get(i);
        labels[i] =
            v.archived()
                ? v.nickname() + " (" + getString(R.string.vehicle_archived_badge) + ")"
                : v.nickname();
      }
      new MaterialAlertDialogBuilder(this)
          .setTitle(R.string.settings_export_pick_title)
          .setItems(labels, (d, which) -> startSingleVehicleExport(all.get(which)))
          .show();
    } catch (IOException ex) {
      Toast.makeText(this, ex.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private void startSingleVehicleExport(Vehicle vehicle) {
    this.exportAllMode = false;
    this.exportVehicleId = vehicle.id();
    String slug =
        vehicle
            .nickname()
            .toLowerCase(java.util.Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
    if (slug.isEmpty()) {
      slug = "vehicle";
    }
    exportCsvLauncher.launch("mpgtracker-" + slug + ".csv");
  }

  private void handleExportUri(Uri uri) {
    if (uri == null) {
      return;
    }
    try {
      String csv = buildExportPayload();
      try (OutputStream out = getContentResolver().openOutputStream(uri)) {
        if (out != null) {
          out.write(csv.getBytes(StandardCharsets.UTF_8));
        }
      }
      Toast.makeText(this, R.string.settings_csv_export_ok, Toast.LENGTH_SHORT).show();
    } catch (RuntimeException | IOException ex) {
      Toast.makeText(this, ex.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private String buildExportPayload() throws IOException {
    if (exportAllMode) {
      return app.csvTransferService().exportAllVehiclesCsv();
    }
    String targetId = exportVehicleId;
    if (targetId == null) {
      targetId =
          app.vehicleService()
              .getActiveVehicle()
              .map(Vehicle::id)
              .orElseThrow(() -> new IllegalStateException("No vehicle selected to export"));
    }
    return app.csvTransferService().exportVehicleCsv(targetId);
  }

  private void handleImportUri(Uri uri) {
    if (uri == null) {
      return;
    }
    try {
      String raw = readUtf8(uri);
      String activeId = app.vehicleService().getActiveVehicle().map(Vehicle::id).orElse(null);
      CsvImportResult res = app.csvTransferService().importCsv(raw, activeId);
      String message =
          res.errors().isEmpty()
              ? getResources()
                  .getQuantityString(
                      R.plurals.settings_csv_import_ok,
                      res.importedCount(),
                      res.importedCount(),
                      res.skippedDuplicates(),
                      res.createdVehicles())
              : String.join("\n", res.errors());
      new MaterialAlertDialogBuilder(this)
          .setTitle(R.string.settings_csv_import_title)
          .setMessage(message)
          .setPositiveButton(R.string.about_close, null)
          .show();
      if (res.errors().isEmpty()) {
        onDataChanged();
      }
    } catch (IOException ex) {
      Toast.makeText(this, ex.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private String readUtf8(Uri uri) throws IOException {
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      return in == null ? "" : readStreamUtf8(in);
    }
  }

  private String readStreamUtf8(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[IO_BUFFER_SIZE];
    int n;
    while ((n = in.read(buf)) >= 0) {
      out.write(buf, 0, n);
    }
    return out.toString(StandardCharsets.UTF_8.name());
  }

  private int findNavIndex(int menuId) {
    for (int i = 0; i < NAV_IDS.length; i++) {
      if (NAV_IDS[i] == menuId) {
        return i;
      }
    }
    return TAB_LOG;
  }

  private void applyKeepScreenOn() {
    if (app.settings().keepScreenOn()) {
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    } else {
      getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
  }

  private void showAboutDialog() {
    String body = getString(R.string.about_body, BuildInfo.version());
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.app_name)
        .setMessage(body)
        .setNeutralButton(R.string.about_licenses_cta, (d, w) -> showLicensesDialog())
        .setPositiveButton(R.string.about_close, null)
        .show();
  }

  private void showLicensesDialog() {
    String text;
    try (InputStream in = getAssets().open("third_party_licenses.txt")) {
      text = readStreamUtf8(in);
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Failed reading licenses asset: " + ex.getMessage());
      text = ex.getMessage();
    }
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.about_licenses_title)
        .setMessage(text)
        .setPositiveButton(R.string.about_close, null)
        .show();
  }
}
