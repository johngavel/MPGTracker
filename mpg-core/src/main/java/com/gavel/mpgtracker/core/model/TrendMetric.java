/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

/** Selectable Y-axis metric plotted on the Trends tab. */
public enum TrendMetric {
  /** Miles per gallon per fill-up. */
  MPG("MPG"),
  /** Fuel price per US gallon (USD). */
  PRICE_PER_GALLON("$/gal"),
  /** Fuel cost per mile driven (USD). */
  COST_PER_MILE("$/mi");

  private final String displayLabel;

  TrendMetric(String displayLabel) {
    this.displayLabel = displayLabel;
  }

  /**
   * Returns the compact UI label for this metric.
   *
   * @return display label
   */
  public String displayLabel() {
    return displayLabel;
  }
}
