/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.util.Locale;

/** Optional fuel grade metadata recorded with a fill-up. */
public enum FuelGrade {
  /** No fuel grade specified. */
  UNSPECIFIED("Unspecified"),
  /** Regular 87 octane unleaded gasoline. */
  REGULAR_87("Regular (87)"),
  /** Mid-grade 89 octane unleaded gasoline. */
  MID_GRADE_89("Mid-Grade (89)"),
  /** Premium 91/93 octane unleaded gasoline. */
  PREMIUM_91_93("Premium (91/93)"),
  /** Diesel fuel. */
  DIESEL("Diesel"),
  /** E85 flex-fuel ethanol blend. */
  E85("E85");

  private final String displayLabel;

  FuelGrade(String displayLabel) {
    this.displayLabel = displayLabel;
  }

  /**
   * Returns the human-readable fuel grade label for UI display.
   *
   * @return display label
   */
  public String displayLabel() {
    return displayLabel;
  }

  /**
   * Parses a fuel grade from enum name or display label, returning {@link #UNSPECIFIED} when blank.
   *
   * @param raw raw string value
   * @return matched {@link FuelGrade}
   */
  public static FuelGrade parse(String raw) {
    if (raw == null || raw.isBlank()) {
      return UNSPECIFIED;
    }
    String trimmed = raw.trim();
    String upper = trimmed.toUpperCase(Locale.ROOT);
    for (FuelGrade grade : values()) {
      if (grade.name().equals(upper) || grade.displayLabel.equalsIgnoreCase(trimmed)) {
        return grade;
      }
    }
    throw new IllegalArgumentException("Unknown fuel grade: " + trimmed);
  }
}
