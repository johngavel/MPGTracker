/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.AppConstants;
import java.math.BigDecimal;

/** Shared Material 3 View builders and deterministic number formatters for Android tabs. */
public final class UiHelper {

  private static final int CARD_PADDING_DP = 14;
  private static final int HEADING_SP = 16;
  private static final int LABEL_SP = 12;

  private UiHelper() {}

  /**
   * Converts density-independent pixels to pixels.
   *
   * @param context Android context
   * @param value dp value
   * @return pixel size
   */
  public static int dp(Context context, int value) {
    return Math.round(value * context.getResources().getDisplayMetrics().density);
  }

  /**
   * Creates a standard bordered Material card container with top margin.
   *
   * @param context Android context
   * @param topMarginDp top margin in dp
   * @return configured card layout
   */
  public static LinearLayout createCard(Context context, int topMarginDp) {
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackgroundResource(R.drawable.bg_card);
    int pad = dp(context, CARD_PADDING_DP);
    card.setPadding(pad, pad, pad, pad);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = dp(context, topMarginDp);
    card.setLayoutParams(lp);
    return card;
  }

  /**
   * Creates a bold section heading {@link TextView}.
   *
   * @param context Android context
   * @param text heading text
   * @return heading view
   */
  public static TextView createHeading(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(HEADING_SP);
    tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    tv.setTypeface(tv.getTypeface(), Typeface.BOLD);
    return tv;
  }

  /**
   * Creates a muted caption/label {@link TextView}.
   *
   * @param context Android context
   * @param text label text
   * @return label view
   */
  public static TextView createMuted(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(LABEL_SP);
    tv.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
    return tv;
  }

  /**
   * Formats an MPG value to 1 decimal place ({@code 32.4}) or {@code "—"} when null.
   *
   * @param mpg nullable MPG value
   * @return formatted MPG string
   */
  public static String formatMpg(BigDecimal mpg) {
    if (mpg == null) {
      return "—";
    }
    return mpg.setScale(AppConstants.MPG_DISPLAY_SCALE, AppConstants.ROUNDING).toPlainString();
  }

  /**
   * Formats a signed MPG delta computed from the displayed 1-decimal MPG values (e.g., {@code "+0.9
   * MPG vs avg"} or {@code "-0.9 MPG vs avg"}).
   *
   * @param context Android context for localized unit string
   * @param lastMpg nullable last fill-up MPG
   * @param overallMpg nullable overall average MPG
   * @return formatted delta string
   */
  public static String formatDisplayedMpgDelta(
      Context context, BigDecimal lastMpg, BigDecimal overallMpg) {
    if (lastMpg == null || overallMpg == null) {
      return "";
    }
    BigDecimal lastDisplay =
        lastMpg.setScale(AppConstants.MPG_DISPLAY_SCALE, AppConstants.ROUNDING);
    BigDecimal overallDisplay =
        overallMpg.setScale(AppConstants.MPG_DISPLAY_SCALE, AppConstants.ROUNDING);
    BigDecimal diff = lastDisplay.subtract(overallDisplay);
    String prefix = diff.compareTo(BigDecimal.ZERO) > 0 ? "+" : "";
    return context.getString(R.string.dashboard_delta_vs_avg, prefix + diff.toPlainString());
  }

  /**
   * Formats a USD total cost ({@code "$34.59"}).
   *
   * @param amount nullable USD amount
   * @return formatted currency string
   */
  public static String formatUsd(BigDecimal amount) {
    if (amount == null) {
      return "—";
    }
    return "$"
        + amount.setScale(AppConstants.TOTAL_COST_SCALE, AppConstants.ROUNDING).toPlainString();
  }

  /**
   * Formats a USD price per gallon ({@code "$3.459"}).
   *
   * @param ppg nullable price per gallon
   * @return formatted price-per-gallon string
   */
  public static String formatPpg(BigDecimal ppg) {
    if (ppg == null) {
      return "—";
    }
    return "$"
        + ppg.setScale(AppConstants.PRICE_PER_GALLON_SCALE, AppConstants.ROUNDING).toPlainString();
  }

  /**
   * Formats a USD cost per mile ({@code "$0.11"}).
   *
   * @param cpm nullable cost per mile
   * @return formatted cost-per-mile string
   */
  public static String formatCostPerMile(BigDecimal cpm) {
    if (cpm == null) {
      return "—";
    }
    return "$"
        + cpm.setScale(AppConstants.COST_PER_MILE_DISPLAY_SCALE, AppConstants.ROUNDING)
            .toPlainString();
  }

  /**
   * Parses a trimmed numeric string into a {@link BigDecimal}, returning null when blank or
   * invalid.
   *
   * @param raw raw input text
   * @return parsed decimal or null
   */
  public static BigDecimal parseDecimalOrNull(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return new BigDecimal(raw.trim());
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  /**
   * Formats a distance in miles to 1 decimal place.
   *
   * @param miles nullable miles value
   * @return formatted miles string
   */
  public static String formatMiles(BigDecimal miles) {
    if (miles == null) {
      return "—";
    }
    return miles.setScale(AppConstants.DISTANCE_SCALE, AppConstants.ROUNDING).toPlainString();
  }

  /**
   * Applies a maximum character-length {@link InputFilter} to {@code input}.
   *
   * @param input target text field
   * @param maxChars inclusive max character count
   */
  public static void applyMaxLength(EditText input, int maxChars) {
    input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxChars)});
  }

  /**
   * Applies a decimal precision and digit-count {@link InputFilter} to {@code input}.
   *
   * @param input target numeric field
   * @param maxIntegerDigits maximum digits before decimal point
   * @param maxFractionDigits maximum digits after decimal point
   */
  public static void applyDecimalFilter(
      EditText input, int maxIntegerDigits, int maxFractionDigits) {
    InputFilter filter =
        (source, start, end, dest, dstart, dend) -> {
          String candidate =
              dest.subSequence(0, dstart).toString()
                  + source.subSequence(start, end)
                  + dest.subSequence(dend, dest.length());
          if (candidate.isEmpty()) {
            return null;
          }
          return isValidDecimalDraft(candidate, maxIntegerDigits, maxFractionDigits) ? null : "";
        };
    input.setFilters(new InputFilter[] {filter});
  }

  private static boolean isValidDecimalDraft(
      String text, int maxIntegerDigits, int maxFractionDigits) {
    int dot = text.indexOf('.');
    if (dot < 0) {
      return text.length() <= maxIntegerDigits && allDigits(text);
    }
    if (text.indexOf('.', dot + 1) >= 0) {
      return false;
    }
    String intPart = text.substring(0, dot);
    String fracPart = text.substring(dot + 1);
    return intPart.length() <= maxIntegerDigits
        && fracPart.length() <= maxFractionDigits
        && allDigits(intPart)
        && allDigits(fracPart);
  }

  private static final int ODO_INT_DIGITS = 6;
  private static final int TRIP_INT_DIGITS = 3;
  private static final int GAL_INT_DIGITS = 2;
  private static final int PPG_INT_DIGITS = 2;
  private static final int TOTAL_INT_DIGITS = 3;

  /**
   * Applies distance decimal precision filtering for odometer or trip mode.
   *
   * @param distanceInput target distance input
   * @param odometerMode true for odometer ({@code XXXXXX.X}), false for trip ({@code XXX.X})
   */
  public static void applyDistanceFilter(EditText distanceInput, boolean odometerMode) {
    applyDecimalFilter(
        distanceInput,
        odometerMode ? ODO_INT_DIGITS : TRIP_INT_DIGITS,
        AppConstants.DISTANCE_SCALE);
  }

  /**
   * Applies decimal precision filters to gallons, price-per-gallon, and total cost fields.
   *
   * @param gallonsInput gallons input ({@code XX.XXX})
   * @param ppgInput price-per-gallon input ({@code XX.XXX})
   * @param totalInput total cost input ({@code XXX.XX})
   */
  public static void applyFuelFilters(
      EditText gallonsInput, EditText ppgInput, EditText totalInput) {
    applyDecimalFilter(gallonsInput, GAL_INT_DIGITS, AppConstants.GALLONS_SCALE);
    applyDecimalFilter(ppgInput, PPG_INT_DIGITS, AppConstants.PRICE_PER_GALLON_SCALE);
    applyDecimalFilter(totalInput, TOTAL_INT_DIGITS, AppConstants.TOTAL_COST_SCALE);
  }

  private static boolean allDigits(String s) {
    for (int i = 0; i < s.length(); i++) {
      if (!Character.isDigit(s.charAt(i))) {
        return false;
      }
    }
    return true;
  }
}
