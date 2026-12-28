/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;

/**
 * Aggregated fuel economy and cost statistics for a single vehicle.
 *
 * @param fillUpCount total fill-up entries (including any baseline odometer entry)
 * @param trackedFillUpCount fill-up entries with valid derived distance and MPG
 * @param lastMpg most recent tracked fill-up MPG (nullable)
 * @param lastMpgDelta difference {@code lastMpg - overallAverageMpg} (nullable)
 * @param overallAverageMpg weighted overall MPG ({@code totalTrackedMiles / totalTrackedGallons})
 * @param recentAverageMpg weighted MPG across the last 5 tracked fill-ups (nullable)
 * @param bestMpg highest single-tank MPG (nullable)
 * @param worstMpg lowest single-tank MPG (nullable)
 * @param averageCostPerMile average USD per tracked mile (nullable)
 * @param averagePricePerGallon weighted average USD per gallon across all fill-ups (nullable)
 * @param totalSpend total USD spent across all fill-ups
 * @param totalGallons total US gallons purchased across all fill-ups
 * @param totalTrackedMiles total miles tracked across entries with derived distance
 */
public record VehicleStats(
    int fillUpCount,
    int trackedFillUpCount,
    BigDecimal lastMpg,
    BigDecimal lastMpgDelta,
    BigDecimal overallAverageMpg,
    BigDecimal recentAverageMpg,
    BigDecimal bestMpg,
    BigDecimal worstMpg,
    BigDecimal averageCostPerMile,
    BigDecimal averagePricePerGallon,
    BigDecimal totalSpend,
    BigDecimal totalGallons,
    BigDecimal totalTrackedMiles) {

  /**
   * Returns an empty statistics summary when a vehicle has no fill-ups.
   *
   * @return empty stats instance
   */
  public static VehicleStats empty() {
    return new VehicleStats(
        0,
        0,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        AppConstants.MIN_TOTAL_COST,
        BigDecimal.ZERO.setScale(AppConstants.GALLONS_SCALE, AppConstants.ROUNDING),
        AppConstants.MIN_ODOMETER_MILES);
  }
}
