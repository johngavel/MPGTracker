/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

/** Selectable time/count window for MPG and fuel cost trend charts. */
public enum TrendWindow {
  /** Most recent 10 plottable fill-ups. */
  LAST_10("Last 10"),
  /** Most recent 25 plottable fill-ups. */
  LAST_25("Last 25"),
  /** Plottable fill-ups recorded in the current calendar year. */
  THIS_YEAR("This Year"),
  /** All plottable fill-ups for the active vehicle. */
  ALL_TIME("All Time");

  private final String displayLabel;

  TrendWindow(String displayLabel) {
    this.displayLabel = displayLabel;
  }

  /**
   * Returns the UI chip label for this trend window.
   *
   * @return display label
   */
  public String displayLabel() {
    return displayLabel;
  }
}
