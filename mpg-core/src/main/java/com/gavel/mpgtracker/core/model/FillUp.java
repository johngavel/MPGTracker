/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Persisted fuel fill-up entry belonging to a {@link Vehicle}.
 *
 * @param id stable UUID
 * @param vehicleId owning vehicle UUID
 * @param date fill-up calendar date
 * @param distanceMode {@link DistanceMode#ODOMETER} or {@link DistanceMode#TRIP}
 * @param odometerMiles odometer reading ({@code XXXXXX.X}), required when {@code ODOMETER}
 * @param tripMiles trip distance ({@code XXX.X}), required when {@code TRIP}
 * @param gallons fuel volume in US gallons ({@code XX.XXX})
 * @param pricePerGallon price per gallon in USD ({@code XX.XX9})
 * @param totalCost total fill-up cost in USD ({@code XXX.XX})
 * @param fuelGrade optional fuel grade metadata
 * @param station optional gas station name ({@code <= 50} chars)
 * @param notes optional free-form notes ({@code <= 250} chars)
 * @param createdAt UTC creation timestamp used as deterministic chronological tie-breaker
 */
public record FillUp(
    String id,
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
    String notes,
    Instant createdAt) {

  /** Validates all fill-up invariants, bounds, and decimal scales. */
  public FillUp {
    id = ValidationUtils.requireNonBlankSingleLine(id, "id", AppConstants.MAX_SHORT_TEXT_LENGTH);
    vehicleId =
        ValidationUtils.requireNonBlankSingleLine(
            vehicleId, "vehicleId", AppConstants.MAX_SHORT_TEXT_LENGTH);
    date = Objects.requireNonNull(date, "date must not be null");
    distanceMode = Objects.requireNonNull(distanceMode, "distanceMode must not be null");
    odometerMiles = distanceMode == DistanceMode.ODOMETER ? validateOdometer(odometerMiles) : null;
    tripMiles = distanceMode == DistanceMode.TRIP ? validateTrip(tripMiles) : null;
    gallons = validateGallons(gallons);
    pricePerGallon = validatePricePerGallon(pricePerGallon);
    totalCost = validateTotalCost(totalCost);
    fuelGrade = fuelGrade == null ? FuelGrade.UNSPECIFIED : fuelGrade;
    station =
        ValidationUtils.normalizeOptionalSingleLine(
            station, "station", AppConstants.MAX_SHORT_TEXT_LENGTH);
    notes = ValidationUtils.normalizeNote(notes, AppConstants.MAX_NOTE_LENGTH);
    createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
  }

  private static BigDecimal validateOdometer(BigDecimal value) {
    return ValidationUtils.requireDecimalInRange(
        value,
        AppConstants.MIN_ODOMETER_MILES,
        AppConstants.MAX_ODOMETER_MILES,
        AppConstants.DISTANCE_SCALE,
        "odometerMiles");
  }

  private static BigDecimal validateTrip(BigDecimal value) {
    return ValidationUtils.requireDecimalInRange(
        value,
        AppConstants.MIN_TRIP_MILES,
        AppConstants.MAX_TRIP_MILES,
        AppConstants.DISTANCE_SCALE,
        "tripMiles");
  }

  private static BigDecimal validateGallons(BigDecimal value) {
    return ValidationUtils.requireDecimalInRange(
        value,
        AppConstants.MIN_GALLONS,
        AppConstants.MAX_GALLONS,
        AppConstants.GALLONS_SCALE,
        "gallons");
  }

  private static BigDecimal validatePricePerGallon(BigDecimal value) {
    return ValidationUtils.requireDecimalInRange(
        value,
        AppConstants.MIN_PRICE_PER_GALLON,
        AppConstants.MAX_PRICE_PER_GALLON,
        AppConstants.PRICE_PER_GALLON_SCALE,
        "pricePerGallon");
  }

  private static BigDecimal validateTotalCost(BigDecimal value) {
    return ValidationUtils.requireDecimalInRange(
        value,
        AppConstants.MIN_TOTAL_COST,
        AppConstants.MAX_TOTAL_COST,
        AppConstants.TOTAL_COST_SCALE,
        "totalCost");
  }
}
