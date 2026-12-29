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
import android.widget.Toast;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Modal dialog for editing or deleting an existing fill-up from the History tab. */
public final class EditFillUpDialog {

  private static final int PAD_DP = 16;
  private static final int DECIMAL_INPUT =
      InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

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
    ScrollView scroll = buildFormView(context, fields);
    new MaterialAlertDialogBuilder(context)
        .setTitle(R.string.history_edit_title)
        .setView(scroll)
        .setPositiveButton(
            R.string.action_save, (d, w) -> saveEdits(context, app, existing, fields, onUpdated))
        .setNeutralButton(
            R.string.history_delete_cta, (d, w) -> confirmDelete(context, app, existing, onUpdated))
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  private static FormFields createFields(Context context, FillUp existing) {
    boolean isOdo = existing.distanceMode() == DistanceMode.ODOMETER;
    String distVal =
        isOdo ? existing.odometerMiles().toPlainString() : existing.tripMiles().toPlainString();
    int distHint = isOdo ? R.string.log_odometer_hint : R.string.log_trip_hint;
    return new FormFields(
        LogFormWidgets.createDatePickerField(context, R.string.log_date_hint, existing.date()),
        field(context, distHint, distVal, DECIMAL_INPUT),
        field(
            context, R.string.log_gallons_hint, existing.gallons().toPlainString(), DECIMAL_INPUT),
        field(
            context,
            R.string.log_ppg_hint,
            existing.pricePerGallon().toPlainString(),
            DECIMAL_INPUT),
        field(
            context, R.string.log_total_hint, existing.totalCost().toPlainString(), DECIMAL_INPUT),
        field(context, R.string.log_station_hint, existing.station(), InputType.TYPE_CLASS_TEXT),
        field(context, R.string.log_notes_hint, existing.notes(), InputType.TYPE_CLASS_TEXT));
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
    col.addView(f.station);
    col.addView(f.notes);
    scroll.addView(col);
    return scroll;
  }

  private static void saveEdits(
      Context context, MPGTrackerApp app, FillUp existing, FormFields f, Runnable onUpdated) {
    try {
      LocalDate date = LogFormWidgets.parseDisplayDateOrNull(textOf(f.date));
      BigDecimal dist = UiHelper.parseDecimalOrNull(textOf(f.dist));
      BigDecimal gal = UiHelper.parseDecimalOrNull(textOf(f.gal));
      BigDecimal ppg = MpgCalculator.normalizeManualPricePerGallon(textOf(f.ppg));
      BigDecimal total = UiHelper.parseDecimalOrNull(textOf(f.total));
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
              existing.fuelGrade(),
              textOf(f.station),
              textOf(f.notes));
      app.fillUpService().updateFillUp(existing.id(), draft);
      onUpdated.run();
    } catch (RuntimeException | IOException ex) {
      Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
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
    EditText et = new EditText(context);
    et.setHint(hintRes);
    et.setText(value);
    et.setInputType(inputType);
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
      EditText station,
      EditText notes) {}
}
