/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

/** Distance entry mode selected when logging a fuel fill-up. */
public enum DistanceMode {
  /** Current odometer reading in miles ({@code XXXXXX.X}); distance is derived from prior entry. */
  ODOMETER,
  /** Direct trip distance in miles ({@code XXX.X}) driven since the last fill-up. */
  TRIP
}
