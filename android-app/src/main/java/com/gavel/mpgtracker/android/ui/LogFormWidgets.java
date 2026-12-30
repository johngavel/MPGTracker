/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.FillUpEstimate;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleStats;
import com.google.android.material.button.MaterialButton;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Widget factory, formatting, and cost-linking helpers shared by {@link LogTabView}. */
final class LogFormWidgets {

  private static final int MIN_TOUCH_DP = 48;
  private static final int BANNER_PAD_DP = 10;
  private static final int GAP_DP = 8;
  private static final int STROKE_DP = 1;
  private static final DateTimeFormatter DISPLAY_DATE_FMT =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

  private LogFormWidgets() {}

  static EditText createTextInput(Context context, int hintRes, int inputType) {
    EditText et = new EditText(context);
    et.setHint(hintRes);
    et.setInputType(inputType);
    et.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    et.setHintTextColor(ContextCompat.getColor(context, R.color.text_muted));
    et.setMinHeight(UiHelper.dp(context, MIN_TOUCH_DP));
    return et;
  }

  static EditText createDatePickerField(Context context, int hintRes, LocalDate initialDate) {
    EditText et = createTextInput(context, hintRes, android.text.InputType.TYPE_NULL);
    et.setFocusable(false);
    et.setClickable(true);
    et.setCursorVisible(false);
    et.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_calendar, 0);
    et.setCompoundDrawablePadding(UiHelper.dp(context, GAP_DP));
    LocalDate start = initialDate == null ? LocalDate.now() : initialDate;
    String formatted = formatDisplayDate(start);
    et.setText(formatted);
    et.setContentDescription(context.getString(R.string.log_date_content_desc, formatted));
    et.setOnClickListener(v -> showDatePicker(context, et, start));
    return et;
  }

  static String formatDisplayDate(LocalDate date) {
    return date == null ? "" : DISPLAY_DATE_FMT.format(date);
  }

  static LocalDate parseDisplayDateOrNull(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String trimmed = raw.trim();
    try {
      return LocalDate.parse(trimmed, DISPLAY_DATE_FMT);
    } catch (RuntimeException ex) {
      return LocalDate.parse(trimmed);
    }
  }

  private static void showDatePicker(Context context, EditText target, LocalDate fallbackDate) {
    LocalDate current = parseDateOrFallback(textOf(target), fallbackDate);
    new DatePickerDialog(
            context,
            (view, year, month, dayOfMonth) -> {
              String formatted = formatDisplayDate(LocalDate.of(year, month + 1, dayOfMonth));
              target.setText(formatted);
              target.setContentDescription(
                  context.getString(R.string.log_date_content_desc, formatted));
            },
            current.getYear(),
            current.getMonthValue() - 1,
            current.getDayOfMonth())
        .show();
  }

  private static LocalDate parseDateOrFallback(String raw, LocalDate fallbackDate) {
    try {
      LocalDate parsed = parseDisplayDateOrNull(raw);
      return parsed == null ? fallbackDate : parsed;
    } catch (RuntimeException ex) {
      return fallbackDate;
    }
  }

  static RadioButton createModeRadio(Context context, int labelRes) {
    RadioButton rb = new RadioButton(context);
    rb.setId(View.generateViewId());
    rb.setText(labelRes);
    rb.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    return rb;
  }

  static TextView createBanner(Context context, int bgRes, int fgColorRes) {
    TextView tv = new TextView(context);
    tv.setBackgroundResource(bgRes);
    tv.setTextColor(ContextCompat.getColor(context, fgColorRes));
    int pad = UiHelper.dp(context, BANNER_PAD_DP);
    tv.setPadding(pad, pad, pad, pad);
    return tv;
  }

  static Spinner createGradeSpinner(Context context) {
    Spinner spinner = new Spinner(context);
    String[] labels = new String[FuelGrade.values().length];
    for (int i = 0; i < FuelGrade.values().length; i++) {
      labels[i] = FuelGrade.values()[i].displayLabel();
    }
    ArrayAdapter<String> adapter =
        new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, labels);
    spinner.setAdapter(adapter);
    return spinner;
  }

  static HorizontalScrollView createVehicleBar(Context context, LinearLayout rowContainer) {
    HorizontalScrollView scroll = new HorizontalScrollView(context);
    scroll.setHorizontalScrollBarEnabled(false);
    rowContainer.setOrientation(LinearLayout.HORIZONTAL);
    scroll.addView(rowContainer);
    return scroll;
  }

  static void populateVehicleButtons(
      Context context,
      LinearLayout rowContainer,
      List<Vehicle> vehicles,
      String selectedVehicleId,
      Consumer<Vehicle> onSelect) {
    rowContainer.removeAllViews();
    int accent = ContextCompat.getColor(context, R.color.accent);
    int cardBg = ContextCompat.getColor(context, R.color.card_bg);
    int border = ContextCompat.getColor(context, R.color.card_border);
    int textPrimary = ContextCompat.getColor(context, R.color.text_primary);
    for (Vehicle vehicle : vehicles) {
      boolean selected = vehicle.id().equals(selectedVehicleId);
      MaterialButton btn = new MaterialButton(context);
      btn.setText(vehicle.nickname());
      btn.setMinHeight(UiHelper.dp(context, MIN_TOUCH_DP));
      btn.setSelected(selected);
      btn.setBackgroundTintList(ColorStateList.valueOf(selected ? accent : cardBg));
      btn.setTextColor(selected ? Color.WHITE : textPrimary);
      btn.setStrokeColor(ColorStateList.valueOf(selected ? accent : border));
      btn.setStrokeWidth(UiHelper.dp(context, STROKE_DP));
      btn.setOnClickListener(v -> onSelect.accept(vehicle));
      LinearLayout.LayoutParams lp =
          new LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      lp.rightMargin = UiHelper.dp(context, GAP_DP);
      rowContainer.addView(btn, lp);
    }
  }

  static LinearLayout buildOnboardingCard(
      Context context, EditText nicknameInput, Runnable onCreate) {
    LinearLayout card = UiHelper.createCard(context, 0);
    card.addView(
        UiHelper.createHeading(context, context.getString(R.string.vehicle_create_first_title)));
    card.addView(
        UiHelper.createMuted(context, context.getString(R.string.vehicle_create_first_subtitle)));
    card.addView(nicknameInput, marginTop(context, GAP_DP));
    MaterialButton createBtn = new MaterialButton(context);
    createBtn.setText(R.string.vehicle_create_cta);
    createBtn.setOnClickListener(v -> onCreate.run());
    card.addView(createBtn, marginTop(context, GAP_DP));
    return card;
  }

  static LinearLayout buildCostRow(Context context, EditText ppgInput, EditText totalInput) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams leftLp =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    leftLp.rightMargin = UiHelper.dp(context, GAP_DP);
    LinearLayout.LayoutParams rightLp =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    row.addView(ppgInput, leftLp);
    row.addView(totalInput, rightLp);
    return row;
  }

  static String formatSummary(Context context, Vehicle vehicle, VehicleStats stats) {
    if (stats.trackedFillUpCount() == 0) {
      return context.getString(R.string.log_summary_empty, vehicle.nickname());
    }
    return context.getString(
        R.string.log_summary_stats,
        vehicle.nickname(),
        UiHelper.formatMpg(stats.lastMpg()) + " MPG",
        UiHelper.formatMpg(stats.overallAverageMpg()) + " MPG");
  }

  static String formatPreview(Context context, FillUpEstimate est, boolean hasAnyInput) {
    if (!hasAnyInput) {
      return context.getString(R.string.log_preview_placeholder);
    }
    if (!est.valid()) {
      return est.message().isEmpty()
          ? context.getString(R.string.log_preview_placeholder)
          : est.message();
    }
    if (est.baseline()) {
      return context.getString(R.string.log_preview_baseline);
    }
    if (est.costPerMile() != null) {
      return context.getString(
          R.string.log_preview_mpg_cost,
          UiHelper.formatMpg(est.mpg()),
          UiHelper.formatCostPerMile(est.costPerMile()));
    }
    return context.getString(R.string.log_preview_mpg, UiHelper.formatMpg(est.mpg()));
  }

  static String formatSavedMessage(Context context, ComputedFillUp saved) {
    if (saved.baseline()) {
      return context.getString(
          R.string.log_saved_baseline, UiHelper.formatMiles(saved.fillUp().odometerMiles()));
    }
    return context.getString(
        R.string.log_saved_mpg,
        UiHelper.formatMpg(saved.mpg()),
        UiHelper.formatMiles(saved.derivedDistanceMiles()),
        saved.fillUp().gallons().setScale(AppConstants.GALLONS_SCALE, AppConstants.ROUNDING));
  }

  static MaterialButton createOutlinedBtn(Context context, int textRes, Runnable onClick) {
    MaterialButton btn =
        new MaterialButton(
            context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    btn.setText(textRes);
    btn.setTextColor(ContextCompat.getColor(context, R.color.accent_text));
    btn.setOnClickListener(v -> onClick.run());
    return btn;
  }

  static LinearLayout buildMoreDetailsPanel(
      Context context, Spinner grade, EditText station, EditText notes) {
    LinearLayout panel = new LinearLayout(context);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setVisibility(View.GONE);
    panel.addView(
        UiHelper.createMuted(context, context.getString(R.string.log_grade_label)),
        marginTop(context, GAP_DP));
    panel.addView(grade, marginTop(context, GAP_DP / 2));
    panel.addView(station, marginTop(context, GAP_DP));
    panel.addView(notes, marginTop(context, GAP_DP));
    return panel;
  }

  static LinearLayout.LayoutParams marginTop(Context context, int dpVal) {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = UiHelper.dp(context, dpVal);
    return lp;
  }

  static String textOf(EditText input) {
    return input.getText() == null ? "" : input.getText().toString().trim();
  }

  static void deriveThirdFuelField(
      int lastField,
      int secondLastField,
      EditText gallonsInput,
      EditText ppgInput,
      EditText totalInput) {
    if (lastField < 0 || secondLastField < 0) {
      return;
    }
    boolean hasGal = lastField == 0 || secondLastField == 0;
    boolean hasPpg = lastField == 1 || secondLastField == 1;
    if (hasGal && hasPpg) {
      syncTotalFromPpg(gallonsInput, ppgInput, totalInput);
    } else if (hasGal) {
      syncPpgFromTotal(gallonsInput, totalInput, ppgInput);
    } else {
      syncGallonsFromCost(ppgInput, totalInput, gallonsInput);
    }
  }

  static void normalizePpgField(
      int lastField,
      int secondLastField,
      EditText gallonsInput,
      EditText ppgInput,
      EditText totalInput) {
    String raw = textOf(ppgInput);
    if (raw.isEmpty()) {
      return;
    }
    try {
      ppgInput.setText(MpgCalculator.normalizeManualPricePerGallon(raw).toPlainString());
      deriveThirdFuelField(lastField, secondLastField, gallonsInput, ppgInput, totalInput);
    } catch (IllegalArgumentException ignored) {
      // Save-time validation reports invalid input.
    }
  }

  static void syncTotalFromPpg(EditText gallonsInput, EditText ppgInput, EditText totalInput) {
    BigDecimal gal = UiHelper.parseDecimalOrNull(textOf(gallonsInput));
    BigDecimal ppg = parseManualPpgOrNull(textOf(ppgInput));
    if (gal == null || ppg == null || gal.compareTo(BigDecimal.ZERO) <= 0) {
      totalInput.setText("");
      return;
    }
    try {
      totalInput.setText(MpgCalculator.computeTotalCost(gal, ppg).toPlainString());
    } catch (IllegalArgumentException ignored) {
      // Validated on save.
    }
  }

  static void syncGallonsFromCost(EditText ppgInput, EditText totalInput, EditText gallonsInput) {
    BigDecimal ppg = parseManualPpgOrNull(textOf(ppgInput));
    BigDecimal total = UiHelper.parseDecimalOrNull(textOf(totalInput));
    if (ppg == null || total == null || ppg.compareTo(BigDecimal.ZERO) <= 0) {
      gallonsInput.setText("");
      return;
    }
    try {
      gallonsInput.setText(MpgCalculator.computeGallons(ppg, total).toPlainString());
    } catch (IllegalArgumentException ignored) {
      // Validated on save.
    }
  }

  static void syncPpgFromTotal(EditText gallonsInput, EditText totalInput, EditText ppgInput) {
    BigDecimal gal = UiHelper.parseDecimalOrNull(textOf(gallonsInput));
    BigDecimal total = UiHelper.parseDecimalOrNull(textOf(totalInput));
    if (gal == null || total == null || gal.compareTo(BigDecimal.ZERO) <= 0) {
      ppgInput.setText("");
      return;
    }
    try {
      ppgInput.setText(MpgCalculator.computePricePerGallon(gal, total).toPlainString());
    } catch (IllegalArgumentException ignored) {
      // Validated on save.
    }
  }

  static BigDecimal parseManualPpgOrNull(String raw) {
    if (raw.isEmpty()) {
      return null;
    }
    try {
      return MpgCalculator.normalizeManualPricePerGallon(raw);
    } catch (IllegalArgumentException ex) {
      return UiHelper.parseDecimalOrNull(raw);
    }
  }

  static TextWatcher afterChange(Runnable action) {
    return new TextWatcher() {
      @Override
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

      @Override
      public void onTextChanged(CharSequence s, int start, int before, int count) {}

      @Override
      public void afterTextChanged(Editable s) {
        action.run();
      }
    };
  }
}
