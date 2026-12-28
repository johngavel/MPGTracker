/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Starter domain entity demonstrating immutable records, validation, and section/tag grouping.
 *
 * @param id stable unique identifier
 * @param section display section grouping name
 * @param title concise item title
 * @param tag short pill tag label
 * @param dueDate optional target date (may be null)
 * @param completed whether the item has been completed
 * @param updatedAt UTC last-modified timestamp
 */
public record SampleItem(
    String id,
    String section,
    String title,
    String tag,
    LocalDate dueDate,
    boolean completed,
    Instant updatedAt) {

  /** Validates all required fields on construction. */
  public SampleItem {
    id = ValidationUtils.requireNonBlankSingleLine(id, "id", AppConstants.MAX_TITLE_LENGTH);
    section =
        ValidationUtils.requireNonBlankSingleLine(
            section, "section", AppConstants.MAX_TITLE_LENGTH);
    title =
        ValidationUtils.requireNonBlankSingleLine(title, "title", AppConstants.MAX_TITLE_LENGTH);
    tag = ValidationUtils.requireNonBlankSingleLine(tag, "tag", AppConstants.MAX_TITLE_LENGTH);
    updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
  }

  /**
   * Returns a copy of this item with its completion flag toggled and timestamp updated.
   *
   * @param now current UTC timestamp
   * @return updated {@link SampleItem}
   */
  public SampleItem toggled(Instant now) {
    return new SampleItem(id, section, title, tag, dueDate, !completed, now);
  }
}
