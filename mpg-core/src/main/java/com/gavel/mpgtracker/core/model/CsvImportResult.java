/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.util.List;

/**
 * Summary returned after an offline CSV import operation.
 *
 * @param importedCount number of new fill-ups persisted
 * @param skippedDuplicates number of exact duplicate rows skipped
 * @param createdVehicles number of new vehicles auto-created during import
 * @param errors row-level validation error messages (empty when all rows succeeded)
 */
public record CsvImportResult(
    int importedCount, int skippedDuplicates, int createdVehicles, List<String> errors) {

  /** Defensively copies {@code errors}. */
  public CsvImportResult {
    errors = errors == null ? List.of() : List.copyOf(errors);
  }
}
