/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Input validation helpers enforcing length, non-blank, decimal scale, and range invariants. */
public final class ValidationUtils {

  private ValidationUtils() {}

  /**
   * Ensures an integer value is strictly positive ({@code >= 1}).
   *
   * @param value integer to check
   * @param field field name for error reporting
   * @return validated value
   */
  public static int requirePositive(int value, String field) {
    if (value < 1) {
      throw new IllegalArgumentException(field + " must be >= 1");
    }
    return value;
  }

  /**
   * Validates an optional vehicle year within {@link AppConstants#MIN_VEHICLE_YEAR} and {@link
   * AppConstants#MAX_VEHICLE_YEAR}.
   *
   * @param year optional year (may be null)
   * @param field field name for error reporting
   * @return validated year or null
   */
  public static Integer requireOptionalYear(Integer year, String field) {
    if (year == null) {
      return null;
    }
    if (year < AppConstants.MIN_VEHICLE_YEAR || year > AppConstants.MAX_VEHICLE_YEAR) {
      throw new IllegalArgumentException(
          field
              + " must be between "
              + AppConstants.MIN_VEHICLE_YEAR
              + " and "
              + AppConstants.MAX_VEHICLE_YEAR);
    }
    return year;
  }

  /**
   * Trims and validates a required single-line string within {@code maxLength}.
   *
   * @param value raw text input
   * @param field field name for error reporting
   * @param maxLength maximum allowed character count
   * @return trimmed valid string
   */
  public static String requireNonBlankSingleLine(String value, String field, int maxLength) {
    if (value == null) {
      throw new IllegalArgumentException(field + " must not be null");
    }
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException(field + " must not be blank");
    }
    requireSingleLine(trimmed, field);
    if (trimmed.length() > maxLength) {
      throw new IllegalArgumentException(field + " exceeds max length " + maxLength);
    }
    return trimmed;
  }

  /**
   * Trims and validates an optional single-line string within {@code maxLength}.
   *
   * @param value raw optional text (may be null)
   * @param field field name for error reporting
   * @param maxLength maximum allowed character count
   * @return trimmed string, or empty string when null/blank
   */
  public static String normalizeOptionalSingleLine(String value, String field, int maxLength) {
    if (value == null) {
      return "";
    }
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return "";
    }
    requireSingleLine(trimmed, field);
    if (trimmed.length() > maxLength) {
      throw new IllegalArgumentException(field + " exceeds max length " + maxLength);
    }
    return trimmed;
  }

  private static void requireSingleLine(String value, String field) {
    if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
      throw new IllegalArgumentException(field + " must be a single line");
    }
  }

  /**
   * Normalizes an optional note string to a trimmed value bounded by {@code maxLength}.
   *
   * @param value raw optional note (may be null)
   * @param maxLength maximum allowed character count
   * @return trimmed note string (empty when null)
   */
  public static String normalizeNote(String value, int maxLength) {
    if (value == null) {
      return "";
    }
    String trimmed = value.trim();
    if (trimmed.length() > maxLength) {
      throw new IllegalArgumentException("note exceeds max length " + maxLength);
    }
    return trimmed;
  }

  /**
   * Validates a required {@link BigDecimal} within {@code [min, max]} and normalizes its scale.
   *
   * @param value raw decimal value
   * @param min inclusive minimum bound
   * @param max inclusive maximum bound
   * @param scale target fixed scale
   * @param field field name for error reporting
   * @return scale-normalized validated value
   */
  public static BigDecimal requireDecimalInRange(
      BigDecimal value, BigDecimal min, BigDecimal max, int scale, String field) {
    if (value == null) {
      throw new IllegalArgumentException(field + " must not be null");
    }
    if (value.stripTrailingZeros().scale() > scale) {
      throw new IllegalArgumentException(field + " supports at most " + scale + " decimal places");
    }
    BigDecimal normalized = value.setScale(scale, AppConstants.ROUNDING);
    if (normalized.compareTo(min) < 0 || normalized.compareTo(max) > 0) {
      throw new IllegalArgumentException(field + " must be between " + min + " and " + max);
    }
    return normalized;
  }

  /**
   * Validates an optional {@link BigDecimal} within {@code [min, max]} and normalizes its scale.
   *
   * @param value optional decimal value (may be null)
   * @param min inclusive minimum bound
   * @param max inclusive maximum bound
   * @param scale target fixed scale
   * @param field field name for error reporting
   * @return scale-normalized validated value, or null
   */
  public static BigDecimal normalizeOptionalDecimalInRange(
      BigDecimal value, BigDecimal min, BigDecimal max, int scale, String field) {
    if (value == null) {
      return null;
    }
    return requireDecimalInRange(value, min, max, scale, field);
  }

  /**
   * Validates a fill-up date is non-null and within {@link AppConstants#MIN_FILLUP_DATE} through
   * {@code maxDate}.
   *
   * @param date date to validate
   * @param maxDate inclusive latest allowed date
   * @param field field name for error reporting
   * @return validated date
   */
  public static LocalDate requireDateInRange(LocalDate date, LocalDate maxDate, String field) {
    if (date == null) {
      throw new IllegalArgumentException(field + " must not be null");
    }
    if (date.isBefore(AppConstants.MIN_FILLUP_DATE) || date.isAfter(maxDate)) {
      throw new IllegalArgumentException(
          field + " must be between " + AppConstants.MIN_FILLUP_DATE + " and " + maxDate);
    }
    return date;
  }
}
