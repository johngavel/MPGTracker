/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Windowed chart data series and summary callouts for {@link TrendMetric}.
 *
 * @param metric plotted metric
 * @param window selected window filter
 * @param points chronological list of plottable data points
 * @param minValue minimum value in {@code points} (nullable when empty)
 * @param averageValue average reference value across {@code points} (nullable when empty)
 * @param maxValue maximum value in {@code points} (nullable when empty)
 */
public record TrendSeries(
    TrendMetric metric,
    TrendWindow window,
    List<TrendPoint> points,
    BigDecimal minValue,
    BigDecimal averageValue,
    BigDecimal maxValue) {

  /** Defensively copies {@code points} to maintain immutability. */
  public TrendSeries {
    Objects.requireNonNull(metric, "metric must not be null");
    Objects.requireNonNull(window, "window must not be null");
    points = points == null ? List.of() : List.copyOf(points);
  }
}
