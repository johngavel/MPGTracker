/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Input payload for adding or updating a {@link FillUp}.
 *
 * @param vehicleId owning vehicle UUID
 * @param date fill-up calendar date (defaults to today when null)
 * @param distanceMode {@link DistanceMode#ODOMETER} or {@link DistanceMode#TRIP}
 * @param odometerMiles odometer miles when {@code ODOMETER}
 * @param tripMiles trip miles when {@code TRIP}
 * @param gallons fuel volume in US gallons
 * @param pricePerGallon price per gallon in USD (may be null if {@code totalCost} is provided)
 * @param totalCost total fill-up cost in USD (may be null if {@code pricePerGallon} is provided)
 * @param fuelGrade optional fuel grade
 * @param station optional station name
 * @param notes optional free-form notes
 */
public record FillUpDraft(
    String vehicleId,
    LocalDate date,
    DistanceMode distanceMode,
    BigDecimal odometerMiles,
    BigDecimal tripMiles,
    BigDecimal gallons,
    BigDecimal pricePerGallon,
    BigDecimal totalCost,
    FuelGrade fuelGrade,
    String station,
    String notes) {}
