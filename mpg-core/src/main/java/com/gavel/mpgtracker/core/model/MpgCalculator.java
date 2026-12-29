/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stateless {@link BigDecimal} calculator for fuel cost linking, {@code XX.XX9} price
 * normalization, odometer delta derivation, and live fill-up previews.
 */
public final class MpgCalculator {

  private static final int AUTO_NINE_DECIMAL_PLACES = 2;

  /** Chronological ordering comparator: date ascending, then createdAt, then id. */
  public static final Comparator<FillUp> CHRONOLOGICAL_ORDER =
      Comparator.comparing(FillUp::date).thenComparing(FillUp::createdAt).thenComparing(FillUp::id);

  private MpgCalculator() {}

  /**
   * Parses a manually entered price-per-gallon string, automatically appending {@code '9'} when the
   * user enters exactly 2 decimal places (e.g., {@code "3.45"} becomes {@code 3.459}).
   *
   * @param rawInput raw user input string
   * @return validated scale-3 price per gallon
   */
  public static BigDecimal normalizeManualPricePerGallon(String rawInput) {
    if (rawInput == null || rawInput.isBlank()) {
      throw new IllegalArgumentException("pricePerGallon must not be blank");
    }
    String trimmed = rawInput.trim();
    int dot = trimmed.indexOf('.');
    String candidate =
        dot >= 0 && trimmed.length() - dot - 1 == AUTO_NINE_DECIMAL_PLACES
            ? trimmed + "9"
            : trimmed;
    final BigDecimal parsed;
    try {
      parsed = new BigDecimal(candidate);
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("Invalid pricePerGallon: " + trimmed, ex);
    }
    return ValidationUtils.requireDecimalInRange(
        parsed,
        AppConstants.MIN_PRICE_PER_GALLON,
        AppConstants.MAX_PRICE_PER_GALLON,
        AppConstants.PRICE_PER_GALLON_SCALE,
        "pricePerGallon");
  }

  /**
   * Computes total cost ({@code gallons * pricePerGallon}) rounded {@code HALF_UP} to 2 decimals.
   *
   * @param gallons fuel volume in US gallons
   * @param pricePerGallon price per gallon in USD
   * @return validated total cost in USD
   */
  public static BigDecimal computeTotalCost(BigDecimal gallons, BigDecimal pricePerGallon) {
    Objects.requireNonNull(gallons, "gallons");
    Objects.requireNonNull(pricePerGallon, "pricePerGallon");
    BigDecimal total =
        gallons
            .multiply(pricePerGallon)
            .setScale(AppConstants.TOTAL_COST_SCALE, AppConstants.ROUNDING);
    return ValidationUtils.requireDecimalInRange(
        total,
        AppConstants.MIN_TOTAL_COST,
        AppConstants.MAX_TOTAL_COST,
        AppConstants.TOTAL_COST_SCALE,
        "totalCost");
  }

  /**
   * Computes price per gallon ({@code totalCost / gallons}) rounded {@code HALF_UP} to 3 decimals.
   *
   * @param gallons strictly positive fuel volume in US gallons
   * @param totalCost total fill-up cost in USD
   * @return validated price per gallon in USD
   */
  public static BigDecimal computePricePerGallon(BigDecimal gallons, BigDecimal totalCost) {
    Objects.requireNonNull(gallons, "gallons");
    Objects.requireNonNull(totalCost, "totalCost");
    if (gallons.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("gallons must be > 0");
    }
    BigDecimal price =
        totalCost.divide(gallons, AppConstants.PRICE_PER_GALLON_SCALE, AppConstants.ROUNDING);
    return ValidationUtils.requireDecimalInRange(
        price,
        AppConstants.MIN_PRICE_PER_GALLON,
        AppConstants.MAX_PRICE_PER_GALLON,
        AppConstants.PRICE_PER_GALLON_SCALE,
        "pricePerGallon");
  }

  /**
   * Computes fuel volume in US gallons ({@code totalCost / pricePerGallon}) rounded {@code HALF_UP}
   * to 3 decimals ({@code XX.XXX}).
   *
   * @param pricePerGallon strictly positive price per gallon in USD
   * @param totalCost strictly positive total fill-up cost in USD
   * @return validated fuel volume in US gallons
   */
  public static BigDecimal computeGallons(BigDecimal pricePerGallon, BigDecimal totalCost) {
    Objects.requireNonNull(pricePerGallon, "pricePerGallon");
    Objects.requireNonNull(totalCost, "totalCost");
    if (pricePerGallon.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("pricePerGallon must be > 0");
    }
    BigDecimal gallons =
        totalCost.divide(pricePerGallon, AppConstants.GALLONS_SCALE, AppConstants.ROUNDING);
    return ValidationUtils.requireDecimalInRange(
        gallons,
        AppConstants.MIN_GALLONS,
        AppConstants.MAX_GALLONS,
        AppConstants.GALLONS_SCALE,
        "gallons");
  }

  /**
   * Sorts fill-ups in deterministic chronological order.
   *
   * @param fillUps unsorted fill-ups
   * @return new sorted list
   */
  public static List<FillUp> sortChronological(List<FillUp> fillUps) {
    if (fillUps == null || fillUps.isEmpty()) {
      return List.of();
    }
    List<FillUp> sorted = new ArrayList<>(fillUps);
    sorted.sort(CHRONOLOGICAL_ORDER);
    return List.copyOf(sorted);
  }

  /**
   * Derives distance, MPG, and cost-per-mile for a single vehicle's fill-ups in chronological
   * order.
   *
   * @param vehicleFillUps fill-ups belonging to one vehicle
   * @return chronological list of computed fill-ups
   */
  public static List<ComputedFillUp> computeFillUps(List<FillUp> vehicleFillUps) {
    List<FillUp> sorted = sortChronological(vehicleFillUps);
    List<ComputedFillUp> result = new ArrayList<>(sorted.size());
    BigDecimal lastOdometer = null;
    for (FillUp fillUp : sorted) {
      if (fillUp.distanceMode() == DistanceMode.ODOMETER) {
        result.add(computeOdometerEntry(fillUp, lastOdometer));
        lastOdometer = fillUp.odometerMiles();
      } else {
        result.add(computeWithDistance(fillUp, fillUp.tripMiles()));
        if (lastOdometer != null) {
          lastOdometer = lastOdometer.add(fillUp.tripMiles());
        }
      }
    }
    return List.copyOf(result);
  }

  /**
   * Computes the latest running odometer reading for a vehicle, advancing it by {@code tripMiles}
   * on subsequent {@link DistanceMode#TRIP} entries whenever a prior odometer baseline exists.
   *
   * @param vehicleFillUps fill-ups belonging to one vehicle
   * @return latest running odometer miles, or null if no odometer baseline exists yet
   */
  public static BigDecimal latestOdometer(List<FillUp> vehicleFillUps) {
    return odometerPrecedingDate(vehicleFillUps, null);
  }

  /**
   * Computes the running odometer reading up to and including {@code targetDate}, advancing by
   * {@code tripMiles} on subsequent {@link DistanceMode#TRIP} entries whenever a prior baseline
   * exists.
   *
   * @param vehicleFillUps fill-ups belonging to one vehicle
   * @param targetDate inclusive cutoff date (nullable for all entries)
   * @return running odometer miles preceding or on {@code targetDate}, or null if none exists
   */
  public static BigDecimal odometerPrecedingDate(
      List<FillUp> vehicleFillUps, LocalDate targetDate) {
    BigDecimal running = null;
    for (FillUp entry : sortChronological(vehicleFillUps)) {
      if (targetDate != null && entry.date().isAfter(targetDate)) {
        break;
      }
      if (entry.distanceMode() == DistanceMode.ODOMETER && entry.odometerMiles() != null) {
        running = entry.odometerMiles();
      } else if (running != null && entry.tripMiles() != null) {
        running = running.add(entry.tripMiles());
      }
    }
    return running;
  }

  private static ComputedFillUp computeOdometerEntry(FillUp fillUp, BigDecimal previousOdometer) {
    if (previousOdometer == null) {
      return new ComputedFillUp(fillUp, null, null, null, true);
    }
    BigDecimal delta = fillUp.odometerMiles().subtract(previousOdometer);
    if (delta.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException(
          "odometerMiles (" + fillUp.odometerMiles() + ") must exceed prior " + previousOdometer);
    }
    return computeWithDistance(fillUp, delta);
  }

  private static ComputedFillUp computeWithDistance(FillUp fillUp, BigDecimal distance) {
    BigDecimal scaledDistance =
        distance.setScale(AppConstants.DISTANCE_SCALE, AppConstants.ROUNDING);
    BigDecimal mpg =
        scaledDistance.divide(
            fillUp.gallons(), AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING);
    BigDecimal costPerMile =
        fillUp.totalCost().compareTo(BigDecimal.ZERO) > 0
            ? fillUp
                .totalCost()
                .divide(scaledDistance, AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING)
            : null;
    return new ComputedFillUp(fillUp, scaledDistance, mpg, costPerMile, false);
  }

  /**
   * Produces a live non-persisted MPG and cost-per-mile preview for the startup Log screen.
   *
   * @param draft unsaved fill-up inputs
   * @param previousOdometer vehicle's most recent odometer reading (nullable)
   * @return live preview estimate
   */
  public static FillUpEstimate previewEstimate(FillUpDraft draft, BigDecimal previousOdometer) {
    if (draft == null || draft.distanceMode() == null) {
      return FillUpEstimate.invalid("");
    }
    BigDecimal gallons = resolvePreviewGallons(draft);
    if (gallons == null
        || gallons.compareTo(AppConstants.MIN_GALLONS) < 0
        || gallons.compareTo(AppConstants.MAX_GALLONS) > 0) {
      return FillUpEstimate.invalid("Enter gallons (0.001–99.999)");
    }
    FillUpDraft normalized =
        draft.gallons() != null
            ? draft
            : new FillUpDraft(
                draft.vehicleId(),
                draft.date(),
                draft.distanceMode(),
                draft.odometerMiles(),
                draft.tripMiles(),
                gallons,
                draft.pricePerGallon(),
                draft.totalCost(),
                draft.fuelGrade(),
                draft.station(),
                draft.notes());
    return normalized.distanceMode() == DistanceMode.ODOMETER
        ? previewOdometer(normalized, previousOdometer)
        : previewTrip(normalized);
  }

  private static BigDecimal resolvePreviewGallons(FillUpDraft draft) {
    if (draft.gallons() != null) {
      return draft.gallons();
    }
    if (draft.pricePerGallon() != null
        && draft.totalCost() != null
        && draft.pricePerGallon().compareTo(BigDecimal.ZERO) > 0
        && draft.totalCost().compareTo(BigDecimal.ZERO) > 0) {
      return draft
          .totalCost()
          .divide(draft.pricePerGallon(), AppConstants.GALLONS_SCALE, AppConstants.ROUNDING);
    }
    return null;
  }

  private static FillUpEstimate previewOdometer(FillUpDraft draft, BigDecimal previousOdometer) {
    BigDecimal odo = draft.odometerMiles();
    if (odo == null
        || odo.compareTo(AppConstants.MIN_ODOMETER_MILES) < 0
        || odo.compareTo(AppConstants.MAX_ODOMETER_MILES) > 0) {
      return FillUpEstimate.invalid("Enter odometer (0.0–999,999.9)");
    }
    if (previousOdometer == null) {
      return FillUpEstimate.baselineEntry();
    }
    BigDecimal delta = odo.subtract(previousOdometer);
    if (delta.compareTo(BigDecimal.ZERO) <= 0) {
      return FillUpEstimate.invalid("Odometer must exceed " + previousOdometer);
    }
    return buildValidEstimate(delta, draft);
  }

  private static FillUpEstimate previewTrip(FillUpDraft draft) {
    BigDecimal trip = draft.tripMiles();
    if (trip == null
        || trip.compareTo(AppConstants.MIN_TRIP_MILES) < 0
        || trip.compareTo(AppConstants.MAX_TRIP_MILES) > 0) {
      return FillUpEstimate.invalid("Enter trip miles (0.1–999.9)");
    }
    return buildValidEstimate(trip, draft);
  }

  private static FillUpEstimate buildValidEstimate(BigDecimal distance, FillUpDraft draft) {
    BigDecimal mpg =
        distance.divide(draft.gallons(), AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING);
    BigDecimal total = resolvePreviewTotal(draft);
    BigDecimal costPerMile =
        total != null && total.compareTo(BigDecimal.ZERO) > 0
            ? total.divide(distance, AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING)
            : null;
    return new FillUpEstimate(
        distance.setScale(AppConstants.DISTANCE_SCALE, AppConstants.ROUNDING),
        mpg,
        costPerMile,
        false,
        true,
        "");
  }

  private static BigDecimal resolvePreviewTotal(FillUpDraft draft) {
    if (draft.totalCost() != null) {
      return draft.totalCost();
    }
    if (draft.pricePerGallon() != null) {
      return draft
          .gallons()
          .multiply(draft.pricePerGallon())
          .setScale(AppConstants.TOTAL_COST_SCALE, AppConstants.ROUNDING);
    }
    return null;
  }

  /**
   * Delegates dashboard statistics aggregation to {@link TrendAnalytics#computeStats(List)}.
   *
   * @param computed chronological computed fill-ups
   * @return vehicle statistics summary
   */
  public static VehicleStats computeStats(List<ComputedFillUp> computed) {
    return TrendAnalytics.computeStats(computed);
  }

  /**
   * Delegates trend chart series construction to {@link TrendAnalytics#buildTrendSeries}.
   *
   * @param computed chronological computed fill-ups
   * @param metric metric to plot
   * @param window window filter
   * @param currentYear calendar year used for {@link TrendWindow#THIS_YEAR}
   * @return windowed trend series
   */
  public static TrendSeries buildTrendSeries(
      List<ComputedFillUp> computed, TrendMetric metric, TrendWindow window, int currentYear) {
    return TrendAnalytics.buildTrendSeries(computed, metric, window, currentYear);
  }
}
