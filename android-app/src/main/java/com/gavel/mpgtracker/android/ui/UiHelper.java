/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.AppConstants;
import java.math.BigDecimal;
import java.util.Locale;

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
   * Formats a signed MPG delta (e.g., {@code "+1.8"} or {@code "-0.9"}).
   *
   * @param delta nullable MPG delta
   * @return formatted delta string
   */
  public static String formatSignedMpgDelta(BigDecimal delta) {
    if (delta == null) {
      return "";
    }
    BigDecimal rounded = delta.setScale(AppConstants.MPG_DISPLAY_SCALE, AppConstants.ROUNDING);
    String prefix = rounded.compareTo(BigDecimal.ZERO) > 0 ? "+" : "";
    return prefix + rounded.toPlainString() + " MPG vs avg";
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
    return String.format(
        Locale.US,
        "%.1f",
        miles.setScale(AppConstants.DISTANCE_SCALE, AppConstants.ROUNDING).doubleValue());
  }
}
