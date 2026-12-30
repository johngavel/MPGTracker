/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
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
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FillUpServiceTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC);

  @Test
  @DisplayName("FillUpService saves odometer entries and rejects non-increasing odometer")
  void fillUpService_savesAndValidatesMonotonicity(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);
    FillUpService fillUps = new FillUpService(repo, FIXED_CLOCK);
    Vehicle civic = vehicles.addVehicle(VehicleDraft.ofNickname("Civic"));

    ComputedFillUp first =
        fillUps.addFillUp(
            odometerDraft(civic.id(), LocalDate.of(2026, 12, 1), "50000.0", "3.459", null));
    assertTrue(first.baseline());
    assertEquals(new BigDecimal("34.59"), first.fillUp().totalCost());

    ComputedFillUp second =
        fillUps.addFillUp(
            odometerDraft(civic.id(), LocalDate.of(2026, 12, 15), "50350.0", null, "35.00"));
    assertEquals(new BigDecimal("35.0000"), second.mpg());
    assertEquals(new BigDecimal("3.500"), second.fillUp().pricePerGallon());
    assertEquals(new BigDecimal("50350.0"), fillUps.latestOdometerForVehicle(civic.id()));

    assertThrows(
        IllegalArgumentException.class,
        () ->
            fillUps.addFillUp(
                odometerDraft(civic.id(), LocalDate.of(2026, 12, 20), "50350.0", "3.459", null)));
  }

  @Test
  @DisplayName("FillUpService recomputes on edit, persists lastDistanceMode, and deletes")
  void fillUpService_editRecomputesAndDeletes(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);
    FillUpService fillUps = new FillUpService(repo, FIXED_CLOCK);
    Vehicle civic = vehicles.addVehicle(VehicleDraft.ofNickname("Civic"));

    ComputedFillUp first =
        fillUps.addFillUp(
            odometerDraft(civic.id(), LocalDate.of(2026, 12, 1), "50000.0", "3.459", null));
    ComputedFillUp second =
        fillUps.addFillUp(
            odometerDraft(civic.id(), LocalDate.of(2026, 12, 15), "50350.0", "3.500", null));

    fillUps.updateFillUp(
        first.fillUp().id(),
        odometerDraft(civic.id(), LocalDate.of(2026, 12, 1), "50050.0", "3.459", null));
    List<ComputedFillUp> history = fillUps.listHistoryForVehicle(civic.id());
    assertEquals(new BigDecimal("30.0000"), history.get(0).mpg());
    ComputedFillUp derivedGal =
        fillUps.addFillUp(
            tripDerivedDraft(civic.id(), LocalDate.of(2026, 12, 20), "320.0", "3.200", "32.00"));
    assertEquals(new BigDecimal("10.000"), derivedGal.fillUp().gallons());
    assertEquals(DistanceMode.TRIP, repo.loadSettings().lastDistanceMode());
    assertEquals(new BigDecimal("50670.0"), fillUps.latestOdometerForVehicle(civic.id()));
    ComputedFillUp afterTripOdo =
        fillUps.addFillUp(
            odometerDraft(civic.id(), LocalDate.of(2026, 12, 28), "51000.0", "3.459", null));
    assertEquals(new BigDecimal("330.0"), afterTripOdo.derivedDistanceMiles());
    fillUps.deleteFillUp(second.fillUp().id());
    assertEquals(3, fillUps.listComputedForVehicle(civic.id()).size());
    assertEquals(3, fillUps.statsByVehicle().get(civic.id()).fillUpCount());
  }

  @Test
  @DisplayName("FillUpService previewFillUp uses odometer preceding draft date")
  void fillUpService_previewUsesDatePrecedingOdometer(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);
    FillUpService fillUps = new FillUpService(repo, FIXED_CLOCK);
    Vehicle civic = vehicles.addVehicle(VehicleDraft.ofNickname("Civic"));
    fillUps.addFillUp(
        odometerDraft(civic.id(), LocalDate.of(2026, 12, 1), "50000.0", "3.459", null));
    fillUps.addFillUp(
        odometerDraft(civic.id(), LocalDate.of(2026, 12, 15), "50350.0", "3.500", null));

    var estimate =
        fillUps.previewFillUp(
            odometerDraft(civic.id(), LocalDate.of(2026, 12, 5), "50150.0", "3.459", null));
    assertEquals(new BigDecimal("150.0"), estimate.distanceMiles());
    assertEquals(new BigDecimal("15.0000"), estimate.mpg());
  }

  private static FillUpDraft odometerDraft(
      String vehicleId, LocalDate date, String odo, String ppg, String total) {
    return new FillUpDraft(
        vehicleId,
        date,
        DistanceMode.ODOMETER,
        new BigDecimal(odo),
        null,
        new BigDecimal("10.000"),
        ppg == null ? null : new BigDecimal(ppg),
        total == null ? null : new BigDecimal(total),
        FuelGrade.REGULAR_87,
        "Shell",
        "");
  }

  private static FillUpDraft tripDerivedDraft(
      String vehicleId, LocalDate date, String trip, String ppg, String total) {
    return new FillUpDraft(
        vehicleId,
        date,
        DistanceMode.TRIP,
        null,
        new BigDecimal(trip),
        null,
        new BigDecimal(ppg),
        new BigDecimal(total),
        FuelGrade.UNSPECIFIED,
        "",
        "");
  }
}
