/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.service;

import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FillUpEstimate;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.gavel.mpgtracker.core.model.TrendMetric;
import com.gavel.mpgtracker.core.model.TrendSeries;
import com.gavel.mpgtracker.core.model.TrendWindow;
import com.gavel.mpgtracker.core.model.ValidationUtils;
import com.gavel.mpgtracker.core.model.VehicleStats;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Pure-Java service managing fill-up CRUD, odometer validation, live previews, and analytics. */
public final class FillUpService {

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a fill-up service backed by {@code repository} and {@code clock}.
   *
   * @param repository local JSON repository
   * @param clock injectable clock for default dates and timestamps
   */
  public FillUpService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Lists computed fill-ups for {@code vehicleId} in ascending chronological order.
   *
   * @param vehicleId target vehicle UUID
   * @return chronological computed fill-ups
   * @throws IOException if storage cannot be read
   */
  public List<ComputedFillUp> listComputedForVehicle(String vehicleId) throws IOException {
    List<FillUp> vehicleEntries = filterByVehicle(repository.loadFillUps(), vehicleId);
    return MpgCalculator.computeFillUps(vehicleEntries);
  }

  /**
   * Lists computed fill-ups for {@code vehicleId} in reverse-chronological order for the History
   * tab.
   *
   * @param vehicleId target vehicle UUID
   * @return newest-first computed fill-ups
   * @throws IOException if storage cannot be read
   */
  public List<ComputedFillUp> listHistoryForVehicle(String vehicleId) throws IOException {
    List<ComputedFillUp> chrono = new ArrayList<>(listComputedForVehicle(vehicleId));
    Collections.reverse(chrono);
    return List.copyOf(chrono);
  }

  /**
   * Returns the most recent odometer reading for {@code vehicleId}, or null if none exists.
   *
   * @param vehicleId target vehicle UUID
   * @return latest odometer miles or null
   * @throws IOException if storage cannot be read
   */
  public BigDecimal latestOdometerForVehicle(String vehicleId) throws IOException {
    return MpgCalculator.latestOdometer(filterByVehicle(repository.loadFillUps(), vehicleId));
  }

  /**
   * Returns the running odometer reading on or before {@code targetDate} for {@code vehicleId}, or
   * null if none exists.
   *
   * @param vehicleId target vehicle UUID
   * @param targetDate inclusive cutoff date (nullable for latest)
   * @return running odometer miles or null
   * @throws IOException if storage cannot be read
   */
  public BigDecimal odometerPrecedingDate(String vehicleId, LocalDate targetDate)
      throws IOException {
    return MpgCalculator.odometerPrecedingDate(
        filterByVehicle(repository.loadFillUps(), vehicleId), targetDate);
  }

  /**
   * Computes dashboard statistics for {@code vehicleId}.
   *
   * @param vehicleId target vehicle UUID
   * @return aggregated vehicle statistics
   * @throws IOException if storage cannot be read
   */
  public VehicleStats statsForVehicle(String vehicleId) throws IOException {
    return MpgCalculator.computeStats(listComputedForVehicle(vehicleId));
  }

  /**
   * Computes dashboard statistics for all vehicles in a single repository read.
   *
   * @return map of vehicle UUID to aggregated {@link VehicleStats}
   * @throws IOException if storage cannot be read
   */
  public Map<String, VehicleStats> statsByVehicle() throws IOException {
    Map<String, List<FillUp>> grouped = groupByVehicle(repository.loadFillUps());
    Map<String, VehicleStats> result = new HashMap<>();
    for (Map.Entry<String, List<FillUp>> entry : grouped.entrySet()) {
      result.put(
          entry.getKey(),
          MpgCalculator.computeStats(MpgCalculator.computeFillUps(entry.getValue())));
    }
    return Map.copyOf(result);
  }

  /**
   * Builds a windowed chart {@link TrendSeries} for {@code vehicleId}.
   *
   * @param vehicleId target vehicle UUID
   * @param metric chart metric
   * @param window window filter
   * @return computed trend series
   * @throws IOException if storage cannot be read
   */
  public TrendSeries trendForVehicle(String vehicleId, TrendMetric metric, TrendWindow window)
      throws IOException {
    int currentYear = LocalDate.now(clock).getYear();
    return MpgCalculator.buildTrendSeries(
        listComputedForVehicle(vehicleId), metric, window, currentYear);
  }

  /**
   * Builds windowed chart {@link TrendSeries} for all vehicles in a single repository read.
   *
   * @param metric chart metric
   * @param window window filter
   * @return map of vehicle UUID to computed {@link TrendSeries}
   * @throws IOException if storage cannot be read
   */
  public Map<String, TrendSeries> trendsByVehicle(TrendMetric metric, TrendWindow window)
      throws IOException {
    int currentYear = LocalDate.now(clock).getYear();
    Map<String, List<FillUp>> grouped = groupByVehicle(repository.loadFillUps());
    Map<String, TrendSeries> result = new HashMap<>();
    for (Map.Entry<String, List<FillUp>> entry : grouped.entrySet()) {
      List<ComputedFillUp> computed = MpgCalculator.computeFillUps(entry.getValue());
      result.put(
          entry.getKey(), MpgCalculator.buildTrendSeries(computed, metric, window, currentYear));
    }
    return Map.copyOf(result);
  }

  /**
   * Produces a live non-persisted MPG and cost-per-mile preview for {@code draft}.
   *
   * @param draft unsaved fill-up inputs
   * @return live estimate
   * @throws IOException if storage cannot be read
   */
  public FillUpEstimate previewFillUp(FillUpDraft draft) throws IOException {
    if (draft == null || draft.vehicleId() == null || draft.vehicleId().isBlank()) {
      return FillUpEstimate.invalid("Select a vehicle");
    }
    BigDecimal previousOdometer = odometerPrecedingDate(draft.vehicleId(), draft.date());
    return MpgCalculator.previewEstimate(draft, previousOdometer);
  }

  /**
   * Validates, persists, and returns the computed result for a new fill-up entry.
   *
   * @param draft fill-up input fields
   * @return newly created computed fill-up
   * @throws IOException if storage cannot be read or written
   */
  public ComputedFillUp addFillUp(FillUpDraft draft) throws IOException {
    Objects.requireNonNull(draft, "draft");
    requireVehicleExists(draft.vehicleId());
    FillUp created = buildFillUp(UUID.randomUUID().toString(), draft, clock.instant());

    List<FillUp> all = new ArrayList<>(repository.loadFillUps());
    all.add(created);
    List<ComputedFillUp> computed = validateVehicleTimeline(all, created.vehicleId());

    repository.saveFillUps(all);
    AppSettings settings = repository.loadSettings();
    if (settings.lastDistanceMode() != created.distanceMode()) {
      repository.saveSettings(settings.withLastDistanceMode(created.distanceMode()));
    }
    return findComputedById(computed, created.id());
  }

  /**
   * Updates an existing fill-up entry, re-validating odometer monotonicity across the vehicle's
   * timeline.
   *
   * @param fillUpId target fill-up UUID
   * @param draft updated fill-up fields
   * @return updated computed fill-up
   * @throws IOException if storage cannot be read or written
   */
  public ComputedFillUp updateFillUp(String fillUpId, FillUpDraft draft) throws IOException {
    Objects.requireNonNull(draft, "draft");
    List<FillUp> all = new ArrayList<>(repository.loadFillUps());
    int index = findIndexById(all, fillUpId);
    if (index < 0) {
      throw new IllegalArgumentException("Fill-up not found: " + fillUpId);
    }
    FillUp existing = all.get(index);
    requireVehicleExists(draft.vehicleId());
    FillUp updated = buildFillUp(existing.id(), draft, existing.createdAt());
    all.set(index, updated);

    List<ComputedFillUp> computed = validateVehicleTimeline(all, updated.vehicleId());
    if (!existing.vehicleId().equals(updated.vehicleId())) {
      validateVehicleTimeline(all, existing.vehicleId());
    }
    repository.saveFillUps(all);
    return findComputedById(computed, updated.id());
  }

  /**
   * Deletes a fill-up entry by UUID.
   *
   * @param fillUpId target fill-up UUID
   * @throws IOException if storage cannot be read or written
   */
  public void deleteFillUp(String fillUpId) throws IOException {
    List<FillUp> all = new ArrayList<>(repository.loadFillUps());
    int index = findIndexById(all, fillUpId);
    if (index < 0) {
      throw new IllegalArgumentException("Fill-up not found: " + fillUpId);
    }
    all.remove(index);
    repository.saveFillUps(all);
  }

  private FillUp buildFillUp(String id, FillUpDraft draft, Instant createdAt) {
    LocalDate today = LocalDate.now(clock);
    LocalDate date = draft.date() == null ? today : draft.date();
    ValidationUtils.requireDateInRange(date, today.plusDays(1), "date");

    BigDecimal rawGallons = draft.gallons();
    if (rawGallons == null
        && draft.pricePerGallon() != null
        && draft.totalCost() != null
        && draft.pricePerGallon().compareTo(BigDecimal.ZERO) > 0) {
      rawGallons = MpgCalculator.computeGallons(draft.pricePerGallon(), draft.totalCost());
    }
    BigDecimal gallons =
        ValidationUtils.requireDecimalInRange(
            rawGallons,
            AppConstants.MIN_GALLONS,
            AppConstants.MAX_GALLONS,
            AppConstants.GALLONS_SCALE,
            "gallons");
    BigDecimal[] resolvedCosts =
        resolveCostPair(gallons, draft.pricePerGallon(), draft.totalCost());

    return new FillUp(
        id,
        draft.vehicleId(),
        date,
        draft.distanceMode(),
        draft.odometerMiles(),
        draft.tripMiles(),
        gallons,
        resolvedCosts[0],
        resolvedCosts[1],
        draft.fuelGrade(),
        draft.station(),
        draft.notes(),
        createdAt);
  }

  private BigDecimal[] resolveCostPair(
      BigDecimal gallons, BigDecimal pricePerGallon, BigDecimal totalCost) {
    if (pricePerGallon != null && totalCost != null) {
      return new BigDecimal[] {pricePerGallon, totalCost};
    }
    if (pricePerGallon != null) {
      BigDecimal computedTotal = MpgCalculator.computeTotalCost(gallons, pricePerGallon);
      return new BigDecimal[] {pricePerGallon, computedTotal};
    }
    if (totalCost != null) {
      BigDecimal computedPrice = MpgCalculator.computePricePerGallon(gallons, totalCost);
      return new BigDecimal[] {computedPrice, totalCost};
    }
    return new BigDecimal[] {AppConstants.MIN_PRICE_PER_GALLON, AppConstants.MIN_TOTAL_COST};
  }

  private void requireVehicleExists(String vehicleId) throws IOException {
    boolean exists = repository.loadVehicles().stream().anyMatch(v -> v.id().equals(vehicleId));
    if (!exists) {
      throw new IllegalArgumentException("Vehicle not found: " + vehicleId);
    }
  }

  private List<ComputedFillUp> validateVehicleTimeline(List<FillUp> all, String vehicleId) {
    return MpgCalculator.computeFillUps(filterByVehicle(all, vehicleId));
  }

  private Map<String, List<FillUp>> groupByVehicle(List<FillUp> all) {
    Map<String, List<FillUp>> grouped = new HashMap<>();
    for (FillUp entry : all) {
      grouped.computeIfAbsent(entry.vehicleId(), k -> new ArrayList<>()).add(entry);
    }
    return grouped;
  }

  private List<FillUp> filterByVehicle(List<FillUp> all, String vehicleId) {
    List<FillUp> filtered = new ArrayList<>();
    for (FillUp entry : all) {
      if (entry.vehicleId().equals(vehicleId)) {
        filtered.add(entry);
      }
    }
    return filtered;
  }

  private int findIndexById(List<FillUp> all, String fillUpId) {
    for (int i = 0; i < all.size(); i++) {
      if (all.get(i).id().equals(fillUpId)) {
        return i;
      }
    }
    return -1;
  }

  private ComputedFillUp findComputedById(List<ComputedFillUp> computed, String fillUpId) {
    for (ComputedFillUp item : computed) {
      if (item.fillUp().id().equals(fillUpId)) {
        return item;
      }
    }
    throw new IllegalStateException("Computed fill-up missing after save: " + fillUpId);
  }
}
