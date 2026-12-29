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
import androidx.appcompat.app.AlertDialog;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.IOException;
import java.math.BigDecimal;

/** Modal dialog for adding or editing a {@link Vehicle} profile ({@code REQ-2.2.1}). */
public final class VehicleEditorDialog {

  private static final int PAD_DP = 16;
  private static final int YEAR_MAX_DIGITS = 4;
  private static final int TANK_INT_DIGITS = 2;
  private static final int DECIMAL_INPUT =
      InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

  private VehicleEditorDialog() {}

  /**
   * Opens the Add or Edit Vehicle dialog.
   *
   * @param context Android context
   * @param app application service container
   * @param existing vehicle to edit, or null to create a new vehicle
   * @param onSaved callback invoked after persisting changes
   */
  public static void show(Context context, MPGTrackerApp app, Vehicle existing, Runnable onSaved) {
    Fields fields = createFields(context, existing);
    ScrollView scroll = buildFormView(context, fields);
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(context)
            .setTitle(existing == null ? R.string.vehicle_add_title : R.string.vehicle_edit_title)
            .setView(scroll)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .show();
    dialog
        .getButton(AlertDialog.BUTTON_POSITIVE)
        .setOnClickListener(
            v -> {
              if (saveVehicle(context, app, existing, fields, onSaved)) {
                dialog.dismiss();
              }
            });
  }

  private static Fields createFields(Context context, Vehicle existing) {
    String nick = existing == null ? "" : existing.nickname();
    String year = existing == null || existing.year() == null ? "" : existing.year().toString();
    String make = existing == null ? "" : existing.make();
    String model = existing == null ? "" : existing.model();
    String tank =
        existing == null || existing.tankCapacityGallons() == null
            ? ""
            : existing.tankCapacityGallons().toPlainString();
    String notes = existing == null ? "" : existing.notes();
    EditText nickEt =
        field(context, R.string.vehicle_nickname_hint, nick, InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(nickEt, AppConstants.MAX_NICKNAME_LENGTH);
    EditText yearEt = field(context, R.string.vehicle_year_hint, year, InputType.TYPE_CLASS_NUMBER);
    UiHelper.applyMaxLength(yearEt, YEAR_MAX_DIGITS);
    EditText makeEt = field(context, R.string.vehicle_make_hint, make, InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(makeEt, AppConstants.MAX_SHORT_TEXT_LENGTH);
    EditText modelEt =
        field(context, R.string.vehicle_model_hint, model, InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(modelEt, AppConstants.MAX_SHORT_TEXT_LENGTH);
    EditText tankEt = field(context, R.string.vehicle_tank_hint, tank, DECIMAL_INPUT);
    UiHelper.applyDecimalFilter(tankEt, TANK_INT_DIGITS, AppConstants.DISTANCE_SCALE);
    EditText notesEt =
        field(context, R.string.vehicle_notes_hint, notes, InputType.TYPE_CLASS_TEXT);
    UiHelper.applyMaxLength(notesEt, AppConstants.MAX_NOTE_LENGTH);
    return new Fields(nickEt, yearEt, makeEt, modelEt, tankEt, notesEt);
  }

  private static ScrollView buildFormView(Context context, Fields f) {
    ScrollView scroll = new ScrollView(context);
    LinearLayout col = new LinearLayout(context);
    col.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, PAD_DP);
    col.setPadding(pad, pad, pad, pad);
    col.addView(f.nick);
    col.addView(f.year);
    col.addView(f.make);
    col.addView(f.model);
    col.addView(f.tank);
    col.addView(f.notes);
    scroll.addView(col);
    return scroll;
  }

  private static boolean saveVehicle(
      Context context, MPGTrackerApp app, Vehicle existing, Fields f, Runnable onSaved) {
    try {
      String yearStr = textOf(f.year);
      Integer year = yearStr.isEmpty() ? null : Integer.valueOf(yearStr);
      BigDecimal tank = UiHelper.parseDecimalOrNull(textOf(f.tank));
      VehicleDraft draft =
          new VehicleDraft(
              textOf(f.nick), year, textOf(f.make), textOf(f.model), tank, textOf(f.notes));
      if (existing == null) {
        app.vehicleService().addVehicle(draft);
      } else {
        app.vehicleService().updateVehicle(existing.id(), draft);
      }
      onSaved.run();
      return true;
    } catch (RuntimeException | IOException ex) {
      Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
      return false;
    }
  }

  private static EditText field(Context context, int hintRes, String val, int inputType) {
    EditText et = LogFormWidgets.createTextInput(context, hintRes, inputType);
    et.setText(val);
    return et;
  }

  private static String textOf(EditText et) {
    return et.getText() == null ? "" : et.getText().toString().trim();
  }

  private record Fields(
      EditText nick, EditText year, EditText make, EditText model, EditText tank, EditText notes) {}
}
