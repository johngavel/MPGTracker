/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Modal dialog for editing or deleting an existing fill-up from the History tab. */
public final class EditFillUpDialog {

  private static final int PAD_DP = 16;
  private static final int DECIMAL_INPUT =
      InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
  private static final int FIELD_GALLONS = 0;
  private static final int FIELD_PPG = 1;
  private static final int FIELD_TOTAL = 2;

  private EditFillUpDialog() {}

  /**
   * Opens an edit/delete dialog for {@code computed}.
   *
   * @param context Android context
   * @param app application service container
   * @param computed existing fill-up to edit
   * @param onUpdated callback invoked after saving or deleting
   */
  public static void show(
      Context context, MPGTrackerApp app, ComputedFillUp computed, Runnable onUpdated) {
    FillUp existing = computed.fillUp();
    FormFields fields = createFields(context, existing);
    wireThreeWaySync(fields);
    ScrollView scroll = buildFormView(context, fields);
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(context)
            .setTitle(R.string.history_edit_title)
            .setView(scroll)
            .setPositiveButton(R.string.action_save, null)
            .setNeutralButton(
                R.string.history_delete_cta,
                (d, w) -> confirmDelete(context, app, existing, onUpdated))
            .setNegativeButton(R.string.action_cancel, null)
            .show();
    dialog
        .getButton(AlertDialog.BUTTON_POSITIVE)
        .setOnClickListener(
            v -> {
              if (saveEdits(context, app, existing, fields, onUpdated)) {
                dialog.dismiss();
              }
            });
  }

  private static FormFields createFields(Context context, FillUp existing) {
    boolean isOdo = existing.distanceMode() == DistanceMode.ODOMETER;
    String distVal =
        isOdo ? existing.odometerMiles().toPlainString() : existing.tripMiles().toPlainString();
    int distHint = isOdo ? R.string.log_odometer_hint : R.string.log_trip_hint;

    EditText distEt = field(context, distHint, distVal, DECIMAL_INPUT);
    UiHelper.applyDistanceFilter(distEt, isOdo);
    EditText galEt =
        field(
            context, R.string.log_gallons_hint, existing.gallons().toPlainString(), DECIMAL_INPUT);
    EditText ppgEt =
        field(
            context,
            R.string.log_ppg_hint,
            existing.pricePerGallon().toPlainString(),
            DECIMAL_INPUT);
    EditText totalEt =
        field(
            context, R.string.log_total_hint, existing.totalCost().toPlainString(), DECIMAL_INPUT);
    UiHelper.applyFuelFilters(galEt, ppgEt, totalEt);

    Spinner gradeSpinner = LogFormWidgets.createGradeSpinner(context);
    gradeSpinner.setSelection(existing.fuelGrade().ordinal());
    EditText stationEt =
        field(context, R.string.log_station_hint, existing.station(), InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(stationEt, AppConstants.MAX_SHORT_TEXT_LENGTH);
    EditText notesEt =
        field(context, R.string.log_notes_hint, existing.notes(), InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(notesEt, AppConstants.MAX_NOTE_LENGTH);

    return new FormFields(
        LogFormWidgets.createDatePickerField(context, R.string.log_date_hint, existing.date()),
        distEt,
        galEt,
        ppgEt,
        totalEt,
        gradeSpinner,
        stationEt,
        notesEt);
  }

  private static void wireThreeWaySync(FormFields f) {
    int[] edited = {FIELD_GALLONS, FIELD_PPG};
    boolean[] busy = {false};
    Runnable[] sync = new Runnable[1];
    sync[0] =
        () -> {
          if (busy[0]) {
            return;
          }
          busy[0] = true;
          try {
            LogFormWidgets.deriveThirdFuelField(edited[0], edited[1], f.gal, f.ppg, f.total);
          } finally {
            busy[0] = false;
          }
        };
    attachFieldListener(f.gal, FIELD_GALLONS, edited, busy, sync[0]);
    attachFieldListener(f.ppg, FIELD_PPG, edited, busy, sync[0]);
    attachFieldListener(f.total, FIELD_TOTAL, edited, busy, sync[0]);
  }

  private static void attachFieldListener(
      EditText et, int fieldId, int[] edited, boolean[] busy, Runnable sync) {
    et.addTextChangedListener(
        LogFormWidgets.afterChange(
            () -> {
              if (busy[0]) {
                return;
              }
              if (edited[0] != fieldId) {
                edited[1] = edited[0];
                edited[0] = fieldId;
              }
              sync.run();
            }));
  }

  private static ScrollView buildFormView(Context context, FormFields f) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = new LinearLayout(context);
    col.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, PAD_DP);
    col.setPadding(pad, pad, pad, pad);
    col.addView(f.date);
    col.addView(f.dist);
    col.addView(f.gal);
    col.addView(f.ppg);
    col.addView(f.total);
    col.addView(UiHelper.createMuted(context, context.getString(R.string.log_grade_label)));
    col.addView(f.grade);
    col.addView(f.station);
    col.addView(f.notes);
    scroll.addView(col);
    return scroll;
  }

  private static boolean saveEdits(
      Context context, MPGTrackerApp app, FillUp existing, FormFields f, Runnable onUpdated) {
    try {
      LocalDate date = LogFormWidgets.parseDisplayDateOrNull(textOf(f.date));
      BigDecimal dist = UiHelper.parseDecimalOrNull(textOf(f.dist));
      BigDecimal gal = UiHelper.parseDecimalOrNull(textOf(f.gal));
      BigDecimal ppg = LogFormWidgets.parseManualPpgOrNull(textOf(f.ppg));
      BigDecimal total = UiHelper.parseDecimalOrNull(textOf(f.total));
      FuelGrade grade = FuelGrade.values()[Math.max(0, f.grade.getSelectedItemPosition())];
      FillUpDraft draft =
          new FillUpDraft(
              existing.vehicleId(),
              date,
              existing.distanceMode(),
              existing.distanceMode() == DistanceMode.ODOMETER ? dist : null,
              existing.distanceMode() == DistanceMode.TRIP ? dist : null,
              gal,
              ppg,
              total,
              grade,
              textOf(f.station),
              textOf(f.notes));
      app.fillUpService().updateFillUp(existing.id(), draft);
      onUpdated.run();
      return true;
    } catch (RuntimeException | IOException ex) {
      Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
      return false;
    }
  }

  private static void confirmDelete(
      Context context, MPGTrackerApp app, FillUp existing, Runnable onUpdated) {
    new MaterialAlertDialogBuilder(context)
        .setTitle(R.string.history_delete_confirm_title)
        .setMessage(
            context.getString(
                R.string.history_delete_confirm_msg,
                LogFormWidgets.formatDisplayDate(existing.date())))
        .setPositiveButton(
            R.string.action_delete,
            (d, w) -> {
              try {
                app.fillUpService().deleteFillUp(existing.id());
                onUpdated.run();
              } catch (IOException ex) {
                Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
              }
            })
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  private static EditText field(Context context, int hintRes, String value, int inputType) {
    EditText et = LogFormWidgets.createTextInput(context, hintRes, inputType);
    et.setText(value);
    return et;
  }

  private static String textOf(EditText et) {
    return et.getText() == null ? "" : et.getText().toString().trim();
  }

  private record FormFields(
      EditText date,
      EditText dist,
      EditText gal,
      EditText ppg,
      EditText total,
      Spinner grade,
      EditText station,
      EditText notes) {}
}
