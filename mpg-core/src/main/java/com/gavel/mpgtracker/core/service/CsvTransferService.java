/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.service;

import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.CsvImportResult;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.gavel.mpgtracker.core.model.ValidationUtils;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Offline RFC 4180 CSV export and transactional import service for vehicles and fill-ups. */
public final class CsvTransferService {

  /** Fixed column header order for exported CSV files. */
  public static final List<String> CSV_HEADERS =
      List.of(
          "vehicle_nickname",
          "date",
          "distance_mode",
          "odometer_miles",
          "trip_miles",
          "gallons",
          "price_per_gallon",
          "total_cost",
          "mpg",
          "fuel_grade",
          "station",
          "notes");

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a CSV transfer service backed by {@code repository} and {@code clock}.
   *
   * @param repository local JSON repository
   * @param clock injectable clock
   */
  public CsvTransferService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Exports all fill-ups for a single vehicle to RFC 4180 UTF-8 CSV.
   *
   * @param vehicleId target vehicle UUID
   * @return CSV text with header row
   * @throws IOException if storage cannot be read
   */
  public String exportVehicleCsv(String vehicleId) throws IOException {
    Vehicle vehicle =
        repository.loadVehicles().stream()
            .filter(v -> v.id().equals(vehicleId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Vehicle not found: " + vehicleId));
    return exportVehiclesCsv(List.of(vehicle));
  }

  /**
   * Exports all fill-ups across all vehicles to RFC 4180 UTF-8 CSV.
   *
   * @return CSV text with header row
   * @throws IOException if storage cannot be read
   */
  public String exportAllVehiclesCsv() throws IOException {
    return exportVehiclesCsv(repository.loadVehicles());
  }

  private String exportVehiclesCsv(List<Vehicle> vehicles) throws IOException {
    List<FillUp> allFillUps = repository.loadFillUps();
    StringBuilder out = new StringBuilder();
    out.append(CsvCodec.formatRow(CSV_HEADERS)).append('\n');

    for (Vehicle vehicle : vehicles) {
      List<FillUp> vehicleFillUps = fillUpsForVehicle(allFillUps, vehicle.id());
      for (ComputedFillUp entry : MpgCalculator.computeFillUps(vehicleFillUps)) {
        out.append(CsvCodec.formatRow(toCsvRow(vehicle.nickname(), entry))).append('\n');
      }
    }
    return out.toString();
  }

  private static List<FillUp> fillUpsForVehicle(List<FillUp> allFillUps, String vehicleId) {
    return Collections.unmodifiableList(
        allFillUps.stream()
            .filter(f -> f.vehicleId().equals(vehicleId))
            .collect(Collectors.toList()));
  }

  private List<String> toCsvRow(String nickname, ComputedFillUp computed) {
    FillUp f = computed.fillUp();
    String mpgStr =
        computed.mpg() == null
            ? ""
            : computed
                .mpg()
                .setScale(AppConstants.MPG_DISPLAY_SCALE, AppConstants.ROUNDING)
                .toPlainString();
    return List.of(
        nickname,
        f.date().toString(),
        f.distanceMode().name(),
        f.odometerMiles() == null ? "" : f.odometerMiles().toPlainString(),
        f.tripMiles() == null ? "" : f.tripMiles().toPlainString(),
        f.gallons().toPlainString(),
        f.pricePerGallon().toPlainString(),
        f.totalCost().toPlainString(),
        mpgStr,
        f.fuelGrade() == FuelGrade.UNSPECIFIED ? "" : f.fuelGrade().name(),
        f.station(),
        f.notes());
  }

  /**
   * Imports fill-ups from UTF-8 CSV content, matching or auto-creating vehicles by nickname,
   * skipping exact duplicates, and reporting row-level validation errors without corrupting data.
   *
   * @param csvContent raw UTF-8 CSV content
   * @param fallbackVehicleId optional active vehicle UUID used when {@code vehicle_nickname} is
   *     blank or omitted
   * @return import summary
   * @throws IOException if storage cannot be read or written
   */
  public CsvImportResult importCsv(String csvContent, String fallbackVehicleId) throws IOException {
    List<List<String>> rows;
    try {
      rows = CsvCodec.parse(csvContent);
    } catch (IllegalArgumentException ex) {
      return new CsvImportResult(0, 0, 0, List.of("CSV syntax error: " + ex.getMessage()));
    }
    if (rows.isEmpty()) {
      return new CsvImportResult(0, 0, 0, List.of("CSV file is empty"));
    }
    Map<String, Integer> headerIndex = CsvCodec.mapHeaders(rows.get(0));
    if (!headerIndex.containsKey("date") || !headerIndex.containsKey("gallons")) {
      return new CsvImportResult(0, 0, 0, List.of("Missing required CSV columns (date, gallons)"));
    }
    return processImportRows(rows, headerIndex, fallbackVehicleId);
  }

  private CsvImportResult processImportRows(
      List<List<String>> rows, Map<String, Integer> headerIndex, String fallbackVehicleId)
      throws IOException {
    List<Vehicle> existingVehicles = repository.loadVehicles();
    ImportContext ctx =
        new ImportContext(
            new ArrayList<>(existingVehicles),
            new ArrayList<>(repository.loadFillUps()),
            fallbackVehicleId,
            clock.instant());

    List<String> errors = new ArrayList<>();
    int imported = 0;
    int skipped = 0;

    for (int r = 1; r < rows.size(); r++) {
      List<String> row = rows.get(r);
      try {
        Vehicle target = resolveTargetVehicle(row, headerIndex, ctx);
        FillUp candidate = parseRowFillUp(row, headerIndex, target.id(), ctx.baseNow.plusMillis(r));
        String dupKey = duplicateKey(candidate);
        if (ctx.existingKeys.contains(dupKey)) {
          skipped++;
          continue;
        }
        ctx.workingFillUps.add(candidate);
        ctx.existingKeys.add(dupKey);
        ctx.touchedVehicleIds.add(target.id());
        imported++;
      } catch (IllegalArgumentException | DateTimeParseException ex) {
        errors.add("Row " + (r + 1) + ": " + ex.getMessage());
      }
    }

    int createdVehicles = ctx.workingVehicles.size() - existingVehicles.size();
    validateTouchedTimelines(ctx.workingFillUps, ctx.touchedVehicleIds, errors);
    if (!errors.isEmpty()) {
      return new CsvImportResult(0, skipped, 0, errors);
    }
    return persistImport(ctx, imported, skipped, createdVehicles);
  }

  private CsvImportResult persistImport(
      ImportContext ctx, int imported, int skipped, int createdVehicles) throws IOException {
    if (imported > 0 || createdVehicles > 0) {
      repository.saveVehicles(ctx.workingVehicles);
      repository.saveFillUps(ctx.workingFillUps);
      if (createdVehicles > 0) {
        ensureActiveVehicleSelected(ctx.workingVehicles);
      }
    }
    return new CsvImportResult(imported, skipped, createdVehicles, List.of());
  }

  private void ensureActiveVehicleSelected(List<Vehicle> vehicles) throws IOException {
    AppSettings settings = repository.loadSettings();
    String currentId = settings.activeVehicleId();
    if (currentId != null
        && vehicles.stream().anyMatch(v -> !v.archived() && v.id().equals(currentId))) {
      return;
    }
    for (Vehicle v : vehicles) {
      if (!v.archived()) {
        repository.saveSettings(settings.withActiveVehicleId(v.id()));
        return;
      }
    }
  }

  private void validateTouchedTimelines(
      List<FillUp> allFillUps, Set<String> touchedVehicleIds, List<String> errors) {
    for (String vehicleId : touchedVehicleIds) {
      List<FillUp> vehicleFillUps = fillUpsForVehicle(allFillUps, vehicleId);
      try {
        MpgCalculator.computeFillUps(vehicleFillUps);
      } catch (IllegalArgumentException ex) {
        errors.add("Odometer order error: " + ex.getMessage());
      }
    }
  }

  private Vehicle resolveTargetVehicle(
      List<String> row, Map<String, Integer> headerIndex, ImportContext ctx) {
    String nick = CsvCodec.cell(row, headerIndex, "vehicle_nickname");
    if (nick.isEmpty()) {
      nick = CsvCodec.cell(row, headerIndex, "vehicle_name");
    }
    if (!nick.isEmpty()) {
      Vehicle existing = ctx.byNickname.get(keyOf(nick));
      if (existing != null) {
        return existing;
      }
      Vehicle created =
          new Vehicle(
              UUID.randomUUID().toString(), nick, null, "", "", null, "", false, ctx.baseNow);
      ctx.workingVehicles.add(created);
      ctx.byNickname.put(keyOf(created.nickname()), created);
      return created;
    }
    if (ctx.fallbackVehicleId != null && !ctx.fallbackVehicleId.isBlank()) {
      for (Vehicle v : ctx.workingVehicles) {
        if (v.id().equals(ctx.fallbackVehicleId)) {
          return v;
        }
      }
    }
    throw new IllegalArgumentException("Missing vehicle_nickname and no active vehicle selected");
  }

  private FillUp parseRowFillUp(
      List<String> row, Map<String, Integer> headerIndex, String vehicleId, Instant createdAt) {
    LocalDate today = LocalDate.now(clock);
    LocalDate date = LocalDate.parse(CsvCodec.cell(row, headerIndex, "date"));
    ValidationUtils.requireDateInRange(date, today.plusDays(1), "date");

    BigDecimal gallons =
        parseRequiredDecimal(CsvCodec.cell(row, headerIndex, "gallons"), "gallons");
    String odoStr = CsvCodec.cell(row, headerIndex, "odometer_miles");
    String tripStr = CsvCodec.cell(row, headerIndex, "trip_miles");
    DistanceMode mode =
        resolveMode(CsvCodec.cell(row, headerIndex, "distance_mode"), odoStr, tripStr);
    BigDecimal odometer =
        mode == DistanceMode.ODOMETER ? parseRequiredDecimal(odoStr, "odometer_miles") : null;
    BigDecimal trip =
        mode == DistanceMode.TRIP ? parseRequiredDecimal(tripStr, "trip_miles") : null;

    BigDecimal price = parseOptionalDecimal(CsvCodec.cell(row, headerIndex, "price_per_gallon"));
    BigDecimal total = parseOptionalDecimal(CsvCodec.cell(row, headerIndex, "total_cost"));
    if (price == null && total != null) {
      price = MpgCalculator.computePricePerGallon(gallons, total);
    } else if (total == null && price != null) {
      total = MpgCalculator.computeTotalCost(gallons, price);
    } else if (price == null) {
      price = AppConstants.MIN_PRICE_PER_GALLON;
      total = AppConstants.MIN_TOTAL_COST;
    }

    FuelGrade grade = FuelGrade.parse(CsvCodec.cell(row, headerIndex, "fuel_grade"));
    return new FillUp(
        UUID.randomUUID().toString(),
        vehicleId,
        date,
        mode,
        odometer,
        trip,
        gallons,
        price,
        total,
        grade,
        CsvCodec.cell(row, headerIndex, "station"),
        CsvCodec.cell(row, headerIndex, "notes"),
        createdAt);
  }

  private DistanceMode resolveMode(String rawMode, String odoStr, String tripStr) {
    if (!rawMode.isEmpty()) {
      return DistanceMode.valueOf(rawMode.toUpperCase(Locale.ROOT));
    }
    if (!odoStr.isEmpty()) {
      return DistanceMode.ODOMETER;
    }
    if (!tripStr.isEmpty()) {
      return DistanceMode.TRIP;
    }
    throw new IllegalArgumentException("Missing distance_mode / odometer_miles / trip_miles");
  }

  private BigDecimal parseRequiredDecimal(String raw, String field) {
    if (raw.isEmpty()) {
      throw new IllegalArgumentException(field + " is required");
    }
    try {
      return new BigDecimal(raw);
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("Invalid " + field + ": " + raw, ex);
    }
  }

  private BigDecimal parseOptionalDecimal(String raw) {
    if (raw.isEmpty()) {
      return null;
    }
    try {
      return new BigDecimal(raw);
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("Invalid decimal: " + raw, ex);
    }
  }

  private String duplicateKey(FillUp f) {
    String dist =
        f.distanceMode() == DistanceMode.ODOMETER
            ? f.odometerMiles().toPlainString()
            : f.tripMiles().toPlainString();
    return String.join(
        "|",
        f.vehicleId(),
        f.date().toString(),
        f.distanceMode().name(),
        dist,
        f.gallons().toPlainString(),
        f.totalCost().toPlainString());
  }

  private String keyOf(String nickname) {
    return nickname.trim().toLowerCase(Locale.ROOT);
  }

  private final class ImportContext {
    final List<Vehicle> workingVehicles;
    final List<FillUp> workingFillUps;
    final Map<String, Vehicle> byNickname;
    final Set<String> existingKeys;
    final Set<String> touchedVehicleIds = new HashSet<>();
    final String fallbackVehicleId;
    final Instant baseNow;

    ImportContext(List<Vehicle> vehicles, List<FillUp> fillUps, String fallbackId, Instant now) {
      this.workingVehicles = vehicles;
      this.workingFillUps = fillUps;
      this.byNickname = new HashMap<>();
      for (Vehicle v : vehicles) {
        byNickname.put(keyOf(v.nickname()), v);
      }
      this.existingKeys = new HashSet<>();
      for (FillUp f : fillUps) {
        existingKeys.add(duplicateKey(f));
      }
      this.fallbackVehicleId = fallbackId;
      this.baseNow = now;
    }
  }
}
