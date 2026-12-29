/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.google.android.material.button.MaterialButton;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Startup quick-entry tab for logging fuel fill-ups with minimal taps ({@code REQ-2.1.1}, {@code
 * REQ-2.3.1}).
 */
public final class LogTabView {

  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 8;
  private static final int FIELD_GALLONS = 0;
  private static final int FIELD_PPG = 1;
  private static final int FIELD_TOTAL = 2;

  private final Context context;
  private final MPGTrackerApp app;
  private final Runnable onDataMutated;
  private final ScrollView root;
  private final LinearLayout onboardingCard;
  private final EditText firstNicknameInput;
  private final LinearLayout formContainer;
  private final LinearLayout vehicleButtonsRow;
  private final HorizontalScrollView vehicleButtonsBar;
  private final TextView summaryStrip;
  private final RadioGroup modeGroup;
  private final LogFormState.Inputs inputs;
  private final MaterialButton moreDetailsBtn;
  private final LinearLayout moreDetailsPanel;
  private final TextView previewBanner;
  private final TextView statusBanner;

  private boolean updatingCost;
  private boolean moreExpanded;
  private int lastEditedField = -1;
  private int secondLastEditedField = -1;
  private Vehicle activeVehicle;
  private BigDecimal previousOdometer;

  /**
   * Builds the startup quick-entry Log tab view.
   *
   * @param context Android context
   * @param app application service container
   * @param onDataMutated callback invoked after creating a vehicle or saving a fill-up
   */
  public LogTabView(Context context, MPGTrackerApp app, Runnable onDataMutated) {
    this.context = context;
    this.app = app;
    this.onDataMutated = onDataMutated;
    this.root = new ScrollView(context);

    this.firstNicknameInput =
        LogFormWidgets.createTextInput(
            context, R.string.vehicle_nickname_hint, InputType.TYPE_CLASS_TEXT);
    this.onboardingCard =
        LogFormWidgets.buildOnboardingCard(context, firstNicknameInput, this::createFirstVehicle);
    this.formContainer = new LinearLayout(context);
    this.vehicleButtonsRow = new LinearLayout(context);
    this.vehicleButtonsBar = LogFormWidgets.createVehicleBar(context, vehicleButtonsRow);
    this.summaryStrip = LogFormWidgets.createBanner(context, R.drawable.bg_pill, R.color.chip_fg);
    this.modeGroup = new RadioGroup(context);
    this.inputs = LogFormState.createInputs(context);
    this.moreDetailsBtn =
        LogFormWidgets.createOutlinedBtn(context, R.string.log_more_details_show, this::toggleMore);
    this.moreDetailsPanel =
        LogFormWidgets.buildMoreDetailsPanel(
            context, inputs.grade(), inputs.station(), inputs.notes());
    this.previewBanner =
        UiHelper.createMuted(context, context.getString(R.string.log_preview_placeholder));
    this.statusBanner =
        LogFormWidgets.createBanner(context, R.drawable.bg_pill, R.color.success_fg);
    mountViews();
    wireInputListeners();
  }

  private void mountViews() {
    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, OUTER_PAD_DP);
    column.setPadding(pad, pad, pad, pad);
    formContainer.setOrientation(LinearLayout.VERTICAL);
    statusBanner.setVisibility(View.GONE);
    assembleFormCard();
    UiHelper.applyMaxLength(firstNicknameInput, AppConstants.MAX_NICKNAME_LENGTH);
    column.addView(onboardingCard);
    column.addView(formContainer);
    root.addView(column);
  }

  /**
   * Saves in-progress form fields across screen rotations.
   *
   * @param outState activity state bundle
   */
  public void saveState(Bundle outState) {
    LogFormState.save(outState, inputs, moreExpanded);
  }

  /**
   * Restores in-progress form fields after screen rotations.
   *
   * @param state saved state bundle
   */
  public void restoreState(Bundle state) {
    if (state == null) {
      return;
    }
    updatingCost = true;
    try {
      if (LogFormState.restore(state, inputs) != moreExpanded) {
        toggleMore();
      }
    } finally {
      updatingCost = false;
    }
  }

  /**
   * Returns the root view of this tab.
   *
   * @return tab root view
   */
  public View view() {
    return root;
  }

  /** Refreshes active vehicle context, summary strip, and previous odometer hint. */
  public void render() {
    try {
      Optional<Vehicle> active = app.vehicleService().getActiveVehicle();
      if (active.isEmpty()) {
        activeVehicle = null;
        onboardingCard.setVisibility(View.VISIBLE);
        formContainer.setVisibility(View.GONE);
        return;
      }
      activeVehicle = active.get();
      onboardingCard.setVisibility(View.GONE);
      formContainer.setVisibility(View.VISIBLE);
      LogFormWidgets.populateVehicleButtons(
          context,
          vehicleButtonsRow,
          app.vehicleService().listActive(),
          activeVehicle.id(),
          this::selectVehicle);
      previousOdometer = app.fillUpService().latestOdometerForVehicle(activeVehicle.id());
      summaryStrip.setText(
          LogFormWidgets.formatSummary(
              context, activeVehicle, app.fillUpService().statsForVehicle(activeVehicle.id())));
      applyRememberedMode();
      updateDistanceHint();
      updateLivePreview();
    } catch (IOException ex) {
      app.logManager().log("ERROR", "LogTabView render failed: " + ex.getMessage());
    }
  }

  private void selectVehicle(Vehicle vehicle) {
    if (activeVehicle != null && activeVehicle.id().equals(vehicle.id())) {
      return;
    }
    try {
      statusBanner.setVisibility(View.GONE);
      app.vehicleService().setActiveVehicle(vehicle.id());
      render();
      onDataMutated.run();
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Vehicle switch failed: " + ex.getMessage());
    }
  }

  private void createFirstVehicle() {
    try {
      app.vehicleService()
          .addVehicle(VehicleDraft.ofNickname(LogFormWidgets.textOf(firstNicknameInput)));
      firstNicknameInput.setText("");
      statusBanner.setVisibility(View.GONE);
      render();
      onDataMutated.run();
    } catch (IllegalArgumentException | IOException ex) {
      firstNicknameInput.setError(ex.getMessage());
    }
  }

  private void assembleFormCard() {
    formContainer.addView(vehicleButtonsBar);
    formContainer.addView(summaryStrip, LogFormWidgets.marginTop(context, GAP_DP));
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    modeGroup.setOrientation(LinearLayout.HORIZONTAL);
    modeGroup.addView(inputs.tripRadio());
    modeGroup.addView(inputs.odoRadio());
    card.addView(modeGroup);
    card.addView(inputs.distance(), LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(inputs.date(), LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(inputs.gallons(), LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(
        LogFormWidgets.buildCostRow(context, inputs.ppg(), inputs.total()),
        LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(moreDetailsBtn, LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(moreDetailsPanel);
    card.addView(previewBanner, LogFormWidgets.marginTop(context, GAP_DP));

    MaterialButton saveBtn = new MaterialButton(context);
    saveBtn.setText(R.string.log_save_cta);
    saveBtn.setOnClickListener(v -> handleSaveFillUp());
    card.addView(saveBtn, LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(statusBanner, LogFormWidgets.marginTop(context, GAP_DP));
    formContainer.addView(card);
  }

  private void wireInputListeners() {
    modeGroup.setOnCheckedChangeListener(
        (g, id) -> {
          updateDistanceHint();
          updateLivePreview();
        });
    inputs
        .distance()
        .addTextChangedListener(
            LogFormWidgets.afterChange(
                () -> {
                  if (!updatingCost) {
                    statusBanner.setVisibility(View.GONE);
                  }
                  updateLivePreview();
                }));
    inputs
        .gallons()
        .addTextChangedListener(LogFormWidgets.afterChange(() -> onFuelFieldEdited(FIELD_GALLONS)));
    inputs
        .ppg()
        .addTextChangedListener(LogFormWidgets.afterChange(() -> onFuelFieldEdited(FIELD_PPG)));
    inputs
        .ppg()
        .setOnFocusChangeListener(
            (v, hasFocus) -> {
              if (!hasFocus) {
                normalizePpg();
                updateLivePreview();
              }
            });
    inputs
        .total()
        .addTextChangedListener(LogFormWidgets.afterChange(() -> onFuelFieldEdited(FIELD_TOTAL)));
  }

  private void normalizePpg() {
    runCostSync(
        () ->
            LogFormWidgets.normalizePpgField(
                lastEditedField,
                secondLastEditedField,
                inputs.gallons(),
                inputs.ppg(),
                inputs.total()));
  }

  private void onFuelFieldEdited(int field) {
    if (updatingCost) {
      return;
    }
    statusBanner.setVisibility(View.GONE);
    if (lastEditedField != field) {
      secondLastEditedField = lastEditedField;
      lastEditedField = field;
    }
    runCostSync(
        () ->
            LogFormWidgets.deriveThirdFuelField(
                lastEditedField,
                secondLastEditedField,
                inputs.gallons(),
                inputs.ppg(),
                inputs.total()));
    updateLivePreview();
  }

  private void runCostSync(Runnable action) {
    if (updatingCost) {
      return;
    }
    updatingCost = true;
    try {
      action.run();
    } finally {
      updatingCost = false;
    }
  }

  private void handleSaveFillUp() {
    if (activeVehicle == null) {
      return;
    }
    normalizePpg();
    try {
      ComputedFillUp saved =
          app.fillUpService().addFillUp(LogFormState.buildDraft(inputs, activeVehicle.id(), true));
      statusBanner.setVisibility(View.VISIBLE);
      statusBanner.setTextColor(ContextCompat.getColor(context, R.color.success_fg));
      statusBanner.setText(LogFormWidgets.formatSavedMessage(context, saved));
      resetForm();
      render();
      onDataMutated.run();
    } catch (IllegalArgumentException | IOException ex) {
      statusBanner.setVisibility(View.VISIBLE);
      statusBanner.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
      statusBanner.setText(ex.getMessage());
    }
  }

  private void updateLivePreview() {
    if (activeVehicle == null) {
      return;
    }
    var estimate =
        MpgCalculator.previewEstimate(
            LogFormState.buildDraft(inputs, activeVehicle.id(), false), previousOdometer);
    previewBanner.setText(
        LogFormWidgets.formatPreview(context, estimate, LogFormState.hasAnyCoreInput(inputs)));
    int colorRes = estimate.valid() && !estimate.baseline() ? R.color.accent : R.color.text_muted;
    previewBanner.setTextColor(ContextCompat.getColor(context, colorRes));
  }

  private void applyRememberedMode() {
    if (inputs.odoRadio().isChecked() || inputs.tripRadio().isChecked()) {
      return;
    }
    (app.settings().lastDistanceMode() == DistanceMode.ODOMETER
            ? inputs.odoRadio()
            : inputs.tripRadio())
        .setChecked(true);
  }

  private void updateDistanceHint() {
    boolean isOdo = inputs.odoRadio().isChecked();
    UiHelper.applyDistanceFilter(inputs.distance(), isOdo);
    if (!isOdo) {
      inputs.distance().setHint(R.string.log_trip_hint);
    } else if (previousOdometer != null) {
      inputs
          .distance()
          .setHint(
              context.getString(
                  R.string.log_odometer_prev_hint, UiHelper.formatMiles(previousOdometer)));
    } else {
      inputs.distance().setHint(R.string.log_odometer_hint);
    }
  }

  private void resetForm() {
    updatingCost = true;
    LogFormState.reset(inputs);
    lastEditedField = -1;
    secondLastEditedField = -1;
    updatingCost = false;
    moreExpanded = false;
    moreDetailsPanel.setVisibility(View.GONE);
    moreDetailsBtn.setText(R.string.log_more_details_show);
  }

  private void toggleMore() {
    moreExpanded = !moreExpanded;
    moreDetailsPanel.setVisibility(moreExpanded ? View.VISIBLE : View.GONE);
    moreDetailsBtn.setText(
        moreExpanded ? R.string.log_more_details_hide : R.string.log_more_details_show);
  }
}
