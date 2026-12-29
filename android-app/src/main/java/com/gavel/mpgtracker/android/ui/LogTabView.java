/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.google.android.material.button.MaterialButton;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Startup quick-entry tab for logging fuel fill-ups with minimal taps ({@code REQ-2.1.1}, {@code
 * REQ-2.3.1}).
 */
public final class LogTabView {

  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 8;
  private static final int DECIMAL_INPUT =
      InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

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
  private final RadioButton odoRadio;
  private final RadioButton tripRadio;
  private final EditText distanceInput;
  private final EditText gallonsInput;
  private final EditText ppgInput;
  private final EditText totalInput;
  private final MaterialButton moreDetailsBtn;
  private final LinearLayout moreDetailsPanel;
  private final EditText dateInput;
  private final Spinner gradeSpinner;
  private final EditText stationInput;
  private final EditText notesInput;
  private final TextView previewBanner;
  private final TextView statusBanner;
  private static final int FIELD_GALLONS = 0;
  private static final int FIELD_PPG = 1;
  private static final int FIELD_TOTAL = 2;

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

    this.firstNicknameInput = textInput(R.string.vehicle_nickname_hint);
    this.onboardingCard =
        LogFormWidgets.buildOnboardingCard(context, firstNicknameInput, this::createFirstVehicle);
    this.formContainer = new LinearLayout(context);
    this.vehicleButtonsRow = new LinearLayout(context);
    this.vehicleButtonsBar = LogFormWidgets.createVehicleBar(context, vehicleButtonsRow);
    this.summaryStrip = LogFormWidgets.createBanner(context, R.drawable.bg_pill, R.color.chip_fg);
    this.modeGroup = new RadioGroup(context);
    this.odoRadio = LogFormWidgets.createModeRadio(context, R.string.log_mode_odometer);
    this.tripRadio = LogFormWidgets.createModeRadio(context, R.string.log_mode_trip);
    this.distanceInput = numInput(R.string.log_trip_hint);
    this.gallonsInput = numInput(R.string.log_gallons_hint);
    this.ppgInput = numInput(R.string.log_ppg_hint);
    this.totalInput = numInput(R.string.log_total_hint);
    this.moreDetailsBtn =
        LogFormWidgets.createOutlinedBtn(context, R.string.log_more_details_show, this::toggleMore);
    this.dateInput =
        LogFormWidgets.createDatePickerField(context, R.string.log_date_hint, LocalDate.now());
    this.gradeSpinner = LogFormWidgets.createGradeSpinner(context);
    this.stationInput = textInput(R.string.log_station_hint);
    this.notesInput = textInput(R.string.log_notes_hint);
    this.moreDetailsPanel =
        LogFormWidgets.buildMoreDetailsPanel(context, gradeSpinner, stationInput, notesInput);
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
    column.addView(onboardingCard);
    column.addView(formContainer);
    root.addView(column);
  }

  private EditText numInput(int hintRes) {
    return LogFormWidgets.createTextInput(context, hintRes, DECIMAL_INPUT);
  }

  private EditText textInput(int hintRes) {
    return LogFormWidgets.createTextInput(context, hintRes, InputType.TYPE_CLASS_TEXT);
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
    modeGroup.addView(tripRadio);
    modeGroup.addView(odoRadio);
    card.addView(modeGroup);
    card.addView(distanceInput, LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(dateInput, LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(gallonsInput, LogFormWidgets.marginTop(context, GAP_DP));
    card.addView(
        LogFormWidgets.buildCostRow(context, ppgInput, totalInput),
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
    distanceInput.addTextChangedListener(LogFormWidgets.afterChange(this::updateLivePreview));
    gallonsInput.addTextChangedListener(
        LogFormWidgets.afterChange(() -> onFuelFieldEdited(FIELD_GALLONS)));
    ppgInput.addTextChangedListener(LogFormWidgets.afterChange(() -> onFuelFieldEdited(FIELD_PPG)));
    ppgInput.setOnFocusChangeListener(
        (v, hasFocus) -> {
          if (!hasFocus) {
            runCostSync(
                () -> {
                  LogFormWidgets.normalizePpgField(
                      lastEditedField, secondLastEditedField, gallonsInput, ppgInput, totalInput);
                  updateLivePreview();
                });
          }
        });
    totalInput.addTextChangedListener(
        LogFormWidgets.afterChange(() -> onFuelFieldEdited(FIELD_TOTAL)));
  }

  private void onFuelFieldEdited(int field) {
    if (updatingCost) {
      return;
    }
    if (lastEditedField != field) {
      secondLastEditedField = lastEditedField;
      lastEditedField = field;
    }
    runCostSync(
        () ->
            LogFormWidgets.deriveThirdFuelField(
                lastEditedField, secondLastEditedField, gallonsInput, ppgInput, totalInput));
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
    runCostSync(
        () ->
            LogFormWidgets.normalizePpgField(
                lastEditedField, secondLastEditedField, gallonsInput, ppgInput, totalInput));
    try {
      ComputedFillUp saved = app.fillUpService().addFillUp(buildDraft(true));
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

  private FillUpDraft buildDraft(boolean includeOptional) {
    DistanceMode mode = selectedMode();
    BigDecimal dist = UiHelper.parseDecimalOrNull(LogFormWidgets.textOf(distanceInput));
    String dateText = includeOptional ? LogFormWidgets.textOf(dateInput) : "";
    LocalDate date = dateText.isEmpty() ? null : LogFormWidgets.parseDisplayDateOrNull(dateText);
    FuelGrade grade =
        includeOptional
            ? FuelGrade.values()[Math.max(0, gradeSpinner.getSelectedItemPosition())]
            : FuelGrade.UNSPECIFIED;
    return new FillUpDraft(
        activeVehicle.id(),
        date,
        mode,
        mode == DistanceMode.ODOMETER ? dist : null,
        mode == DistanceMode.TRIP ? dist : null,
        UiHelper.parseDecimalOrNull(LogFormWidgets.textOf(gallonsInput)),
        LogFormWidgets.parseManualPpgOrNull(LogFormWidgets.textOf(ppgInput)),
        UiHelper.parseDecimalOrNull(LogFormWidgets.textOf(totalInput)),
        grade,
        includeOptional ? LogFormWidgets.textOf(stationInput) : "",
        includeOptional ? LogFormWidgets.textOf(notesInput) : "");
  }

  private void updateLivePreview() {
    if (activeVehicle == null) {
      return;
    }
    boolean hasAnyInput =
        !LogFormWidgets.textOf(distanceInput).isEmpty()
            || !LogFormWidgets.textOf(gallonsInput).isEmpty()
            || !LogFormWidgets.textOf(ppgInput).isEmpty()
            || !LogFormWidgets.textOf(totalInput).isEmpty();
    var estimate = MpgCalculator.previewEstimate(buildDraft(false), previousOdometer);
    previewBanner.setText(LogFormWidgets.formatPreview(context, estimate, hasAnyInput));
    int colorRes = estimate.valid() && !estimate.baseline() ? R.color.accent : R.color.text_muted;
    previewBanner.setTextColor(ContextCompat.getColor(context, colorRes));
  }

  private void applyRememberedMode() {
    if (odoRadio.isChecked() || tripRadio.isChecked()) {
      return;
    }
    (app.settings().lastDistanceMode() == DistanceMode.ODOMETER ? odoRadio : tripRadio)
        .setChecked(true);
  }

  private void updateDistanceHint() {
    if (selectedMode() == DistanceMode.TRIP) {
      distanceInput.setHint(R.string.log_trip_hint);
    } else if (previousOdometer != null) {
      distanceInput.setHint(
          context.getString(
              R.string.log_odometer_prev_hint, UiHelper.formatMiles(previousOdometer)));
    } else {
      distanceInput.setHint(R.string.log_odometer_hint);
    }
  }

  private void resetForm() {
    updatingCost = true;
    for (EditText et :
        new EditText[] {
          distanceInput, gallonsInput, ppgInput, totalInput, stationInput, notesInput
        }) {
      et.setText("");
    }
    dateInput.setText(LogFormWidgets.formatDisplayDate(LocalDate.now()));
    gradeSpinner.setSelection(0);
    lastEditedField = -1;
    secondLastEditedField = -1;
    updatingCost = false;
    moreExpanded = false;
    moreDetailsPanel.setVisibility(View.GONE);
    moreDetailsBtn.setText(R.string.log_more_details_show);
  }

  private DistanceMode selectedMode() {
    return odoRadio.isChecked() ? DistanceMode.ODOMETER : DistanceMode.TRIP;
  }

  private void toggleMore() {
    moreExpanded = !moreExpanded;
    moreDetailsPanel.setVisibility(moreExpanded ? View.VISIBLE : View.GONE);
    moreDetailsBtn.setText(
        moreExpanded ? R.string.log_more_details_hide : R.string.log_more_details_show);
  }
}
