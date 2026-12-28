/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Single chronological data point plotted on a trend chart.
 *
 * @param date fill-up date
 * @param label short X-axis label (e.g., {@code "Dec 28"})
 * @param value plotted metric value
 */
public record TrendPoint(LocalDate date, String label, BigDecimal value) {

  /** Validates point fields are non-null. */
  public TrendPoint {
    Objects.requireNonNull(date, "date must not be null");
    Objects.requireNonNull(label, "label must not be null");
    Objects.requireNonNull(value, "value must not be null");
  }
}
