/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.storage;

import com.gavel.mpgtracker.core.model.ValidationUtils;
import java.util.List;

/**
 * Versioned JSON container wrapping serialized entity lists cleanly on disk.
 *
 * @param schemaVersion positive schema version integer
 * @param items immutable list of stored items
 * @param <T> element type
 */
public record SchemaEnvelope<T>(int schemaVersion, List<T> items) {

  /** Validates positive schema version and creates a defensive immutable list copy. */
  public SchemaEnvelope {
    schemaVersion = ValidationUtils.requirePositive(schemaVersion, "schemaVersion");
    items = items == null ? List.of() : List.copyOf(items);
  }
}
