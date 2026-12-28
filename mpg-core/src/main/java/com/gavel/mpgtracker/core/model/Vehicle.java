/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Persisted vehicle profile identified primarily by its user-chosen {@code nickname}.
 *
 * @param id stable UUID
 * @param nickname required primary identifier shown on the startup Log screen ({@code 1..30} chars)
 * @param year optional 4-digit model year ({@code 1900..2100})
 * @param make optional manufacturer name ({@code <= 50} chars)
 * @param model optional model name ({@code <= 50} chars)
 * @param tankCapacityGallons optional tank capacity in US gallons ({@code 1.0..99.9})
 * @param notes optional free-form notes ({@code <= 250} chars)
 * @param archived whether this vehicle is archived (hidden from quick switcher)
 * @param createdAt UTC creation timestamp
 */
public record Vehicle(
    String id,
    String nickname,
    Integer year,
    String make,
    String model,
    BigDecimal tankCapacityGallons,
    String notes,
    boolean archived,
    Instant createdAt) {

  /** Validates vehicle invariants and normalizes text/decimal fields. */
  public Vehicle {
    id = ValidationUtils.requireNonBlankSingleLine(id, "id", AppConstants.MAX_SHORT_TEXT_LENGTH);
    nickname =
        ValidationUtils.requireNonBlankSingleLine(
            nickname, "nickname", AppConstants.MAX_NICKNAME_LENGTH);
    year = ValidationUtils.requireOptionalYear(year, "year");
    make =
        ValidationUtils.normalizeOptionalSingleLine(
            make, "make", AppConstants.MAX_SHORT_TEXT_LENGTH);
    model =
        ValidationUtils.normalizeOptionalSingleLine(
            model, "model", AppConstants.MAX_SHORT_TEXT_LENGTH);
    tankCapacityGallons =
        ValidationUtils.normalizeOptionalDecimalInRange(
            tankCapacityGallons,
            AppConstants.MIN_TANK_CAPACITY,
            AppConstants.MAX_TANK_CAPACITY,
            AppConstants.DISTANCE_SCALE,
            "tankCapacityGallons");
    notes = ValidationUtils.normalizeNote(notes, AppConstants.MAX_NOTE_LENGTH);
    createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
  }

  /**
   * Formats optional year/make/model metadata as a compact secondary subtitle.
   *
   * @return secondary subtitle string, or empty string when none is set
   */
  public String secondaryDescription() {
    StringBuilder sb = new StringBuilder();
    if (year != null) {
      sb.append(year);
    }
    appendPart(sb, make);
    appendPart(sb, model);
    return sb.toString();
  }

  private static void appendPart(StringBuilder sb, String part) {
    if (part != null && !part.isBlank()) {
      if (!sb.isEmpty()) {
        sb.append(' ');
      }
      sb.append(part);
    }
  }
}
