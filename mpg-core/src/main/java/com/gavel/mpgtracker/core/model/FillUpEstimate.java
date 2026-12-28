/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;

/**
 * Live preview estimate displayed on the startup Log screen before saving a fill-up.
 *
 * @param distanceMiles derived miles driven (null when baseline or incomplete)
 * @param mpg estimated MPG (null when baseline or incomplete)
 * @param costPerMile estimated USD per mile (null when baseline, incomplete, or zero cost)
 * @param baseline true when the input represents a vehicle's initial odometer baseline entry
 * @param valid true when inputs are sufficiently valid to preview
 * @param message optional human-readable hint or validation error
 */
public record FillUpEstimate(
    BigDecimal distanceMiles,
    BigDecimal mpg,
    BigDecimal costPerMile,
    boolean baseline,
    boolean valid,
    String message) {

  /**
   * Creates an invalid or incomplete estimate with a diagnostic message.
   *
   * @param message explanation for the UI
   * @return invalid estimate
   */
  public static FillUpEstimate invalid(String message) {
    return new FillUpEstimate(null, null, null, false, false, message == null ? "" : message);
  }

  /**
   * Creates a valid baseline-entry estimate (first odometer reading for a vehicle).
   *
   * @return baseline estimate
   */
  public static FillUpEstimate baselineEntry() {
    return new FillUpEstimate(null, null, null, true, true, "Baseline odometer entry");
  }
}
