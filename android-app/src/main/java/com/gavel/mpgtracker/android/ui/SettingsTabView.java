/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.ThemeMode;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import java.io.IOException;
import java.util.List;

/** Settings tab managing vehicles, offline CSV transfer, theme, wake lock, and diagnostics. */
public final class SettingsTabView {

  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 10;
  private static final int SMALL_GAP_DP = 4;
  private static final int ACTION_END_PAD_DP = 16;
  private static final int DIVIDER_HEIGHT_DP = 1;
  private static final int DIVIDER_TOP_DP = 6;
  private static final int VEHICLE_NAME_SP = 15;
  private static final int MIN_TOUCH_DP = 48;

  /** Callbacks from Settings into {@link com.gavel.mpgtracker.android.MainActivity}. */
  public interface HostActions {
    /** Called when theme, wake lock, or vehicle list changes. */
    void onStateChanged();

    /** Opens the About dialog. */
    void onShowAbout();

    /** Launches SAF document creation to export the active vehicle's CSV. */
    void onExportActiveCsv();

    /** Launches SAF document creation to export all vehicles' CSV. */
    void onExportAllCsv();

    /** Launches SAF document picker to import a CSV file. */
    void onImportCsv();
  }

  private final Context context;
  private final MPGTrackerApp app;
  private final HostActions host;
  private final ScrollView root;
  private final LinearLayout vehiclesListContainer;
  private final RadioButton systemBtn;
  private final RadioButton lightBtn;
  private final RadioButton darkBtn;
  private final MaterialSwitch keepAwakeSwitch;
  private boolean binding;

  /**
   * Builds the Settings tab view.
   *
   * @param context Android context
   * @param app application service container
   * @param host host activity callbacks
   */
  public SettingsTabView(Context context, MPGTrackerApp app, HostActions host) {
    this.context = context;
    this.app = app;
    this.host = host;
    this.root = new ScrollView(context);

    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, OUTER_PAD_DP);
    column.setPadding(pad, pad, pad, pad);

    this.vehiclesListContainer = new LinearLayout(context);
    vehiclesListContainer.setOrientation(LinearLayout.VERTICAL);
    column.addView(buildVehiclesCard());
    column.addView(buildCsvCard());

    RadioGroup themeGroup = new RadioGroup(context);
    this.systemBtn = addThemeRadio(themeGroup, R.string.settings_theme_system);
    this.lightBtn = addThemeRadio(themeGroup, R.string.settings_theme_light);
    this.darkBtn = addThemeRadio(themeGroup, R.string.settings_theme_dark);
    themeGroup.setOnCheckedChangeListener((g, id) -> saveThemeFromRadios());

    this.keepAwakeSwitch = new MaterialSwitch(context);
    keepAwakeSwitch.setText(R.string.settings_keep_screen_on);
    keepAwakeSwitch.setOnCheckedChangeListener((b, checked) -> saveKeepAwake(checked));
    column.addView(buildAppearanceCard(themeGroup));

    root.addView(column);
  }

  /**
   * Returns the root view of this tab.
   *
   * @return tab root view
   */
  public View view() {
    return root;
  }

  /** Refreshes vehicle rows and persisted appearance/device toggles. */
  public void render() {
    renderVehicleRows();
    binding = true;
    try {
      AppSettings current = app.settings();
      switch (current.themeMode()) {
        case LIGHT -> lightBtn.setChecked(true);
        case DARK -> darkBtn.setChecked(true);
        case SYSTEM -> systemBtn.setChecked(true);
      }
      keepAwakeSwitch.setChecked(current.keepScreenOn());
    } finally {
      binding = false;
    }
  }

  private LinearLayout buildVehiclesCard() {
    LinearLayout card = UiHelper.createCard(context, 0);
    card.addView(
        UiHelper.createHeading(context, context.getString(R.string.settings_vehicles_heading)));
    card.addView(vehiclesListContainer);
    MaterialButton addBtn = new MaterialButton(context);
    addBtn.setText(R.string.settings_add_vehicle_cta);
    addBtn.setOnClickListener(
        v ->
            VehicleEditorDialog.show(
                context,
                app,
                null,
                () -> {
                  render();
                  host.onStateChanged();
                }));
    card.addView(addBtn, marginTop(GAP_DP));
    return card;
  }

  private void renderVehicleRows() {
    vehiclesListContainer.removeAllViews();
    try {
      List<Vehicle> all = app.vehicleService().listAll();
      for (int i = 0; i < all.size(); i++) {
        if (i > 0) {
          vehiclesListContainer.addView(buildDivider());
        }
        vehiclesListContainer.addView(buildVehicleRow(all.get(i)));
      }
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Failed loading vehicles in Settings: " + ex.getMessage());
    }
  }

  private View buildDivider() {
    View divider = new View(context);
    divider.setBackgroundColor(ContextCompat.getColor(context, R.color.card_border));
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(context, DIVIDER_HEIGHT_DP));
    lp.topMargin = UiHelper.dp(context, DIVIDER_TOP_DP);
    divider.setLayoutParams(lp);
    return divider;
  }

  private LinearLayout buildVehicleRow(Vehicle vehicle) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.VERTICAL);
    row.setPadding(0, UiHelper.dp(context, GAP_DP), 0, UiHelper.dp(context, SMALL_GAP_DP));

    String title =
        vehicle.archived()
            ? vehicle.nickname() + " (" + context.getString(R.string.vehicle_archived_badge) + ")"
            : vehicle.nickname();
    TextView nameTv = new TextView(context);
    nameTv.setText(title);
    nameTv.setTextSize(VEHICLE_NAME_SP);
    nameTv.setTypeface(nameTv.getTypeface(), Typeface.BOLD);
    nameTv.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    row.addView(nameTv);

    String secondary = vehicle.secondaryDescription();
    if (!secondary.isEmpty()) {
      row.addView(UiHelper.createMuted(context, secondary));
    }

    LinearLayout actions = new LinearLayout(context);
    actions.setOrientation(LinearLayout.HORIZONTAL);
    actions.addView(textBtn(R.string.action_edit, R.color.accent_text, () -> editVehicle(vehicle)));
    actions.addView(
        textBtn(
            vehicle.archived() ? R.string.vehicle_unarchive : R.string.vehicle_archive,
            R.color.accent_text,
            () -> toggleArchive(vehicle)));
    actions.addView(
        textBtn(R.string.action_delete, R.color.danger_fg, () -> confirmDeleteVehicle(vehicle)));
    row.addView(actions);
    return row;
  }

  private void editVehicle(Vehicle vehicle) {
    VehicleEditorDialog.show(
        context,
        app,
        vehicle,
        () -> {
          render();
          host.onStateChanged();
        });
  }

  private void toggleArchive(Vehicle vehicle) {
    try {
      app.vehicleService().setArchived(vehicle.id(), !vehicle.archived());
      render();
      host.onStateChanged();
    } catch (IOException ex) {
      Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private void confirmDeleteVehicle(Vehicle vehicle) {
    try {
      int count = app.vehicleService().countFillUpsForVehicle(vehicle.id());
      new MaterialAlertDialogBuilder(context)
          .setTitle(context.getString(R.string.vehicle_delete_title, vehicle.nickname()))
          .setMessage(
              context
                  .getResources()
                  .getQuantityString(
                      R.plurals.vehicle_delete_message, count, vehicle.nickname(), count))
          .setPositiveButton(
              R.string.action_delete,
              (d, w) -> {
                try {
                  app.vehicleService().deleteVehicle(vehicle.id());
                  render();
                  host.onStateChanged();
                } catch (IOException ex) {
                  Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
                }
              })
          .setNegativeButton(R.string.action_cancel, null)
          .show();
    } catch (IOException ex) {
      Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private LinearLayout buildCsvCard() {
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    card.addView(UiHelper.createHeading(context, context.getString(R.string.settings_csv_heading)));
    card.addView(
        outlinedBtn(R.string.settings_export_vehicle_cta, host::onExportActiveCsv),
        marginTop(GAP_DP));
    card.addView(
        outlinedBtn(R.string.settings_export_all_cta, host::onExportAllCsv), marginTop(GAP_DP / 2));
    card.addView(
        outlinedBtn(R.string.settings_import_csv_cta, host::onImportCsv), marginTop(GAP_DP / 2));
    return card;
  }

  private LinearLayout buildAppearanceCard(RadioGroup themeGroup) {
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    card.addView(UiHelper.createHeading(context, context.getString(R.string.settings_heading)));
    card.addView(
        UiHelper.createMuted(context, context.getString(R.string.settings_theme_label)),
        marginTop(GAP_DP / 2));
    card.addView(themeGroup);
    card.addView(keepAwakeSwitch);
    MaterialButton aboutBtn = new MaterialButton(context);
    aboutBtn.setText(R.string.settings_about_cta);
    aboutBtn.setOnClickListener(v -> host.onShowAbout());
    card.addView(aboutBtn, marginTop(GAP_DP));
    return card;
  }

  private void saveThemeFromRadios() {
    if (binding) {
      return;
    }
    ThemeMode mode =
        lightBtn.isChecked()
            ? ThemeMode.LIGHT
            : darkBtn.isChecked() ? ThemeMode.DARK : ThemeMode.SYSTEM;
    app.updateSettings(app.settings().withThemeMode(mode));
    host.onStateChanged();
  }

  private void saveKeepAwake(boolean keepAwake) {
    if (binding) {
      return;
    }
    app.updateSettings(app.settings().withKeepScreenOn(keepAwake));
    host.onStateChanged();
  }

  private RadioButton addThemeRadio(RadioGroup group, int labelRes) {
    RadioButton btn = new RadioButton(context);
    btn.setId(View.generateViewId());
    btn.setText(labelRes);
    btn.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    group.addView(btn);
    return btn;
  }

  private MaterialButton outlinedBtn(int textRes, Runnable action) {
    MaterialButton btn =
        new MaterialButton(
            context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    btn.setText(textRes);
    btn.setTextColor(ContextCompat.getColor(context, R.color.accent_text));
    btn.setOnClickListener(v -> action.run());
    return btn;
  }

  private MaterialButton textBtn(int textRes, int colorRes, Runnable action) {
    MaterialButton btn = new MaterialButton(context, null, android.R.attr.borderlessButtonStyle);
    btn.setText(textRes);
    btn.setTextColor(ContextCompat.getColor(context, colorRes));
    btn.setInsetTop(0);
    btn.setInsetBottom(0);
    btn.setMinWidth(0);
    btn.setMinimumWidth(0);
    btn.setMinHeight(UiHelper.dp(context, MIN_TOUCH_DP));
    btn.setPadding(0, 0, UiHelper.dp(context, ACTION_END_PAD_DP), 0);
    btn.setOnClickListener(v -> action.run());
    return btn;
  }

  private LinearLayout.LayoutParams marginTop(int dpVal) {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = UiHelper.dp(context, dpVal);
    return lp;
  }
}
