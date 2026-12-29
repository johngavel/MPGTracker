/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VehicleServiceTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC);

  @Test
  @DisplayName("VehicleService manages nickname CRUD and active switching")
  void vehicleService_crudAndSwitching(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);

    Vehicle civic =
        vehicles.addVehicle(
            new VehicleDraft(
                "Daily Civic", 2022, "Honda", "Civic", new BigDecimal("12.4"), "Commuter"));
    assertEquals("Daily Civic", civic.nickname());
    assertEquals("2022 Honda Civic", civic.secondaryDescription());
    assertEquals(civic.id(), vehicles.getActiveVehicle().orElseThrow().id());

    Vehicle truck = vehicles.addVehicle(VehicleDraft.ofNickname("Work Truck"));
    vehicles.setActiveVehicle(truck.id());
    assertEquals(truck.id(), vehicles.getActiveVehicle().orElseThrow().id());

    Vehicle renamed =
        vehicles.updateVehicle(
            truck.id(), new VehicleDraft("Red Truck", 2020, "Ford", "F-150", null, ""));
    assertEquals("Red Truck", renamed.nickname());
  }

  @Test
  @DisplayName("VehicleService handles archive fallback and cascade fill-up deletion")
  void vehicleService_archiveAndDelete(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);
    FillUpService fillUps = new FillUpService(repo, FIXED_CLOCK);

    Vehicle civic = vehicles.addVehicle(VehicleDraft.ofNickname("Daily Civic"));
    Vehicle truck = vehicles.addVehicle(VehicleDraft.ofNickname("Work Truck"));
    vehicles.setActiveVehicle(truck.id());
    fillUps.addFillUp(
        new FillUpDraft(
            truck.id(),
            LocalDate.of(2026, 12, 27),
            DistanceMode.TRIP,
            null,
            new BigDecimal("320.5"),
            new BigDecimal("16.025"),
            new BigDecimal("3.459"),
            null,
            FuelGrade.REGULAR_87,
            "Shell",
            ""));
    assertEquals(1, vehicles.countFillUpsForVehicle(truck.id()));

    vehicles.setArchived(truck.id(), true);
    assertEquals(civic.id(), vehicles.getActiveVehicle().orElseThrow().id());
    assertThrows(IllegalArgumentException.class, () -> vehicles.setActiveVehicle(truck.id()));

    assertEquals(1, vehicles.deleteVehicle(truck.id()));
    assertEquals(0, vehicles.countFillUpsForVehicle(truck.id()));
    vehicles.deleteVehicle(civic.id());
    assertTrue(vehicles.getActiveVehicle().isEmpty());
  }

  @Test
  @DisplayName("Vehicle enforces nickname length and optional field bounds")
  void vehicle_validatesBounds(@TempDir Path tempDir) {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);

    assertThrows(
        IllegalArgumentException.class, () -> vehicles.addVehicle(VehicleDraft.ofNickname("   ")));
    assertThrows(
        IllegalArgumentException.class,
        () -> vehicles.addVehicle(VehicleDraft.ofNickname("A".repeat(31))));
    assertThrows(
        IllegalArgumentException.class,
        () -> vehicles.addVehicle(new VehicleDraft("Valid", 1899, "", "", null, "")));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            vehicles.addVehicle(
                new VehicleDraft("Valid", 2024, "", "", new BigDecimal("100.0"), "")));
  }

  @Test
  @DisplayName("VehicleService rejects duplicate nicknames case-insensitively including archived")
  void vehicleService_rejectsDuplicateNicknames(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    VehicleService vehicles = new VehicleService(repo, FIXED_CLOCK);

    Vehicle civic = vehicles.addVehicle(VehicleDraft.ofNickname("Daily Civic"));
    assertThrows(
        IllegalArgumentException.class,
        () -> vehicles.addVehicle(VehicleDraft.ofNickname("daily civic")));

    vehicles.setArchived(civic.id(), true);
    assertThrows(
        IllegalArgumentException.class,
        () -> vehicles.addVehicle(VehicleDraft.ofNickname("DAILY CIVIC")));

    Vehicle truck = vehicles.addVehicle(VehicleDraft.ofNickname("Work Truck"));
    assertThrows(
        IllegalArgumentException.class,
        () -> vehicles.updateVehicle(truck.id(), VehicleDraft.ofNickname("Daily Civic")));
  }
}
