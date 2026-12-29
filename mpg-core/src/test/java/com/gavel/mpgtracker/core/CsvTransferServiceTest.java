/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.mpgtracker.core.model.CsvImportResult;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.gavel.mpgtracker.core.service.CsvTransferService;
import com.gavel.mpgtracker.core.service.FillUpService;
import com.gavel.mpgtracker.core.service.VehicleService;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvTransferServiceTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC);

  @Test
  @DisplayName("CSV export and re-import round-trips quoted fields and deduplicates idempotently")
  void csvTransfer_roundTripAndIdempotentImport(@TempDir Path tempDir) throws IOException {
    String exported = seedAndExportSampleCsv(tempDir.resolve("src"));
    assertTrue(exported.startsWith("vehicle_nickname,date,distance_mode,"));
    assertTrue(exported.contains("\"Shell, Main St\""));

    LocalRepository dstRepo = new LocalRepository(tempDir.resolve("dst"));
    CsvTransferService dstCsv = new CsvTransferService(dstRepo, FIXED_CLOCK);

    CsvImportResult firstImport = dstCsv.importCsv(exported, null);
    assertTrue(firstImport.errors().isEmpty());
    assertEquals(2, firstImport.importedCount());
    assertEquals(0, firstImport.skippedDuplicates());
    assertEquals(1, firstImport.createdVehicles());
    assertNotNull(dstRepo.loadSettings().activeVehicleId());

    CsvImportResult secondImport = dstCsv.importCsv(exported, null);
    assertTrue(secondImport.errors().isEmpty());
    assertEquals(0, secondImport.importedCount());
    assertEquals(2, secondImport.skippedDuplicates());
    assertEquals(0, secondImport.createdVehicles());
  }

  @Test
  @DisplayName("CSV import rejects invalid rows without corrupting existing persisted data")
  void csvTransfer_rejectsInvalidRowsTransactionally(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    CsvTransferService csv = new CsvTransferService(repo, FIXED_CLOCK);

    String badCsv =
        "vehicle_nickname,date,distance_mode,odometer_miles,trip_miles,"
            + "gallons,price_per_gallon,total_cost\n"
            + "Truck,2026-12-20,TRIP,,250.0,10.000,3.459,34.59\n"
            + "Truck,2026-12-21,TRIP,,9999.9,10.000,3.459,34.59\n";

    CsvImportResult result = csv.importCsv(badCsv, null);
    assertFalse(result.errors().isEmpty());
    assertEquals(0, result.importedCount());
    assertTrue(repo.loadVehicles().isEmpty());
    assertTrue(repo.loadFillUps().isEmpty());
  }

  @Test
  @DisplayName("CSV import reports malformed dates as row errors instead of throwing")
  void csvTransfer_handlesMalformedDateGracefully(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    CsvTransferService csv = new CsvTransferService(repo, FIXED_CLOCK);

    String badDateCsv =
        "vehicle_nickname,date,distance_mode,odometer_miles,trip_miles,"
            + "gallons,price_per_gallon,total_cost\n"
            + "Truck,12/28/2026,TRIP,,250.0,10.000,3.459,34.59\n";

    CsvImportResult result = csv.importCsv(badDateCsv, null);
    assertFalse(result.errors().isEmpty());
    assertTrue(result.errors().get(0).startsWith("Row 2:"));
    assertEquals(0, result.importedCount());
  }

  @Test
  @DisplayName("CSV import into archived vehicle preserves archived status")
  void csvTransfer_preservesArchivedVehicle(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);
    CsvTransferService csv = new CsvTransferService(repo, FIXED_CLOCK);
    Vehicle old = vehicles.addVehicle(VehicleDraft.ofNickname("Old Van"));
    vehicles.setArchived(old.id(), true);

    String importData =
        "vehicle_nickname,date,distance_mode,odometer_miles,trip_miles,"
            + "gallons,price_per_gallon,total_cost\n"
            + "Old Van,2026-12-20,TRIP,,200.0,10.000,3.459,34.59\n";
    CsvImportResult res = csv.importCsv(importData, null);
    assertTrue(res.errors().isEmpty());
    assertEquals(1, res.importedCount());
    assertTrue(vehicles.findById(old.id()).orElseThrow().archived());
  }

  private static String seedAndExportSampleCsv(Path srcDir) throws IOException {
    LocalRepository srcRepo = new LocalRepository(srcDir);
    VehicleService srcVehicles = new VehicleService(srcRepo, FIXED_CLOCK);
    FillUpService srcFillUps = new FillUpService(srcRepo, FIXED_CLOCK);
    CsvTransferService srcCsv = new CsvTransferService(srcRepo, FIXED_CLOCK);

    Vehicle civic = srcVehicles.addVehicle(VehicleDraft.ofNickname("Daily Civic"));
    srcFillUps.addFillUp(
        new FillUpDraft(
            civic.id(),
            LocalDate.of(2026, 12, 10),
            DistanceMode.ODOMETER,
            new BigDecimal("10000.0"),
            null,
            new BigDecimal("10.000"),
            new BigDecimal("3.459"),
            null,
            FuelGrade.REGULAR_87,
            "Shell, Main St",
            "Line 1\n\"Quoted\""));
    srcFillUps.addFillUp(
        new FillUpDraft(
            civic.id(),
            LocalDate.of(2026, 12, 20),
            DistanceMode.ODOMETER,
            new BigDecimal("10340.0"),
            null,
            new BigDecimal("10.000"),
            new BigDecimal("3.559"),
            null,
            FuelGrade.REGULAR_87,
            "Costco",
            "Highway"));
    return srcCsv.exportAllVehiclesCsv();
  }
}
