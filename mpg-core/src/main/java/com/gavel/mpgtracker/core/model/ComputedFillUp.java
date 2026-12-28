/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Fill-up entry paired with its chronologically derived distance, MPG, and cost-per-mile metrics.
 *
 * @param fillUp underlying persisted fill-up
 * @param derivedDistanceMiles miles driven for this tank (null when {@code baseline} is true)
 * @param mpg calculated miles per gallon at internal scale (null when {@code baseline} is true)
 * @param costPerMile calculated USD per mile at internal scale (null when {@code baseline} is true)
 * @param baseline true for a vehicle's first odometer-only fill-up with no prior baseline reading
 */
public record ComputedFillUp(
    FillUp fillUp,
    BigDecimal derivedDistanceMiles,
    BigDecimal mpg,
    BigDecimal costPerMile,
    boolean baseline) {

  /** Ensures the wrapped fill-up is non-null. */
  public ComputedFillUp {
    Objects.requireNonNull(fillUp, "fillUp must not be null");
  }
}
