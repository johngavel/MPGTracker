/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

/** Input validation helpers enforcing length, non-blank, and numeric range invariants. */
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
}
