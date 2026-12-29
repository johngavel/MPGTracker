/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Spinner;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Creates, saves, restores, resets, and reads {@link LogTabView} form inputs. */
final class LogFormState {

  private static final int DECIMAL_INPUT =
      InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

  private static final String KEY_DIST = "log_dist";
  private static final String KEY_DATE = "log_date";
  private static final String KEY_GAL = "log_gal";
  private static final String KEY_PPG = "log_ppg";
  private static final String KEY_TOT = "log_tot";
  private static final String KEY_STN = "log_stn";
  private static final String KEY_NOTE = "log_note";
  private static final String KEY_ODO = "log_odo";
  private static final String KEY_MORE = "log_more";
  private static final String KEY_GRADE = "log_grade";

  private LogFormState() {}

  record Inputs(
      RadioButton odoRadio,
      RadioButton tripRadio,
      EditText distance,
      EditText date,
      EditText gallons,
      EditText ppg,
      EditText total,
      EditText station,
      EditText notes,
      Spinner grade) {}

  static Inputs createInputs(Context context) {
    EditText distance =
        LogFormWidgets.createTextInput(context, R.string.log_trip_hint, DECIMAL_INPUT);
    EditText date =
        LogFormWidgets.createDatePickerField(context, R.string.log_date_hint, LocalDate.now());
    EditText gallons =
        LogFormWidgets.createTextInput(context, R.string.log_gallons_hint, DECIMAL_INPUT);
    EditText ppg = LogFormWidgets.createTextInput(context, R.string.log_ppg_hint, DECIMAL_INPUT);
    EditText total =
        LogFormWidgets.createTextInput(context, R.string.log_total_hint, DECIMAL_INPUT);
    EditText station =
        LogFormWidgets.createTextInput(
            context, R.string.log_station_hint, InputType.TYPE_CLASS_TEXT);
    EditText notes =
        LogFormWidgets.createTextInput(context, R.string.log_notes_hint, InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(station, AppConstants.MAX_SHORT_TEXT_LENGTH);
    UiHelper.applyMaxLength(notes, AppConstants.MAX_NOTE_LENGTH);
    UiHelper.applyFuelFilters(gallons, ppg, total);
    return new Inputs(
        LogFormWidgets.createModeRadio(context, R.string.log_mode_odometer),
        LogFormWidgets.createModeRadio(context, R.string.log_mode_trip),
        distance,
        date,
        gallons,
        ppg,
        total,
        station,
        notes,
        LogFormWidgets.createGradeSpinner(context));
  }

  static void save(Bundle outState, Inputs f, boolean moreExpanded) {
    outState.putString(KEY_DIST, LogFormWidgets.textOf(f.distance));
    outState.putString(KEY_DATE, LogFormWidgets.textOf(f.date));
    outState.putString(KEY_GAL, LogFormWidgets.textOf(f.gallons));
    outState.putString(KEY_PPG, LogFormWidgets.textOf(f.ppg));
    outState.putString(KEY_TOT, LogFormWidgets.textOf(f.total));
    outState.putString(KEY_STN, LogFormWidgets.textOf(f.station));
    outState.putString(KEY_NOTE, LogFormWidgets.textOf(f.notes));
    outState.putBoolean(KEY_ODO, f.odoRadio.isChecked());
    outState.putBoolean(KEY_MORE, moreExpanded);
    outState.putInt(KEY_GRADE, f.grade.getSelectedItemPosition());
  }

  static boolean restore(Bundle state, Inputs f) {
    (state.getBoolean(KEY_ODO, false) ? f.odoRadio : f.tripRadio).setChecked(true);
    f.distance.setText(state.getString(KEY_DIST, ""));
    String savedDate = state.getString(KEY_DATE, "");
    if (!savedDate.isEmpty()) {
      f.date.setText(savedDate);
    }
    f.gallons.setText(state.getString(KEY_GAL, ""));
    f.ppg.setText(state.getString(KEY_PPG, ""));
    f.total.setText(state.getString(KEY_TOT, ""));
    f.station.setText(state.getString(KEY_STN, ""));
    f.notes.setText(state.getString(KEY_NOTE, ""));
    f.grade.setSelection(state.getInt(KEY_GRADE, 0));
    return state.getBoolean(KEY_MORE, false);
  }

  static FillUpDraft buildDraft(Inputs f, String vehicleId, boolean includeOptional) {
    DistanceMode mode = f.odoRadio.isChecked() ? DistanceMode.ODOMETER : DistanceMode.TRIP;
    BigDecimal dist = UiHelper.parseDecimalOrNull(LogFormWidgets.textOf(f.distance));
    String dateText = includeOptional ? LogFormWidgets.textOf(f.date) : "";
    LocalDate date = dateText.isEmpty() ? null : LogFormWidgets.parseDisplayDateOrNull(dateText);
    FuelGrade grade =
        includeOptional
            ? FuelGrade.values()[Math.max(0, f.grade.getSelectedItemPosition())]
            : FuelGrade.UNSPECIFIED;
    return new FillUpDraft(
        vehicleId,
        date,
        mode,
        mode == DistanceMode.ODOMETER ? dist : null,
        mode == DistanceMode.TRIP ? dist : null,
        UiHelper.parseDecimalOrNull(LogFormWidgets.textOf(f.gallons)),
        LogFormWidgets.parseManualPpgOrNull(LogFormWidgets.textOf(f.ppg)),
        UiHelper.parseDecimalOrNull(LogFormWidgets.textOf(f.total)),
        grade,
        includeOptional ? LogFormWidgets.textOf(f.station) : "",
        includeOptional ? LogFormWidgets.textOf(f.notes) : "");
  }

  static boolean hasAnyCoreInput(Inputs f) {
    return !LogFormWidgets.textOf(f.distance).isEmpty()
        || !LogFormWidgets.textOf(f.gallons).isEmpty()
        || !LogFormWidgets.textOf(f.ppg).isEmpty()
        || !LogFormWidgets.textOf(f.total).isEmpty();
  }

  static void reset(Inputs f) {
    for (EditText et : new EditText[] {f.distance, f.gallons, f.ppg, f.total, f.station, f.notes}) {
      et.setText("");
    }
    f.date.setText(LogFormWidgets.formatDisplayDate(LocalDate.now()));
    f.grade.setSelection(0);
  }
}
