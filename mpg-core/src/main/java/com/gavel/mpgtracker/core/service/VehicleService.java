/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.service;

import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Pure-Java service managing multi-vehicle CRUD, archiving, and active vehicle selection. */
public final class VehicleService {

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a vehicle service backed by {@code repository} and {@code clock}.
   *
   * @param repository local JSON repository
   * @param clock injectable clock for deterministic timestamps
   */
  public VehicleService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Lists all vehicles including archived ones.
   *
   * @return immutable list of all vehicles
   * @throws IOException if storage cannot be read
   */
  public List<Vehicle> listAll() throws IOException {
    return repository.loadVehicles();
  }

  /**
   * Lists all non-archived vehicles shown in the quick vehicle switcher.
   *
   * @return immutable list of active vehicles
   * @throws IOException if storage cannot be read
   */
  public List<Vehicle> listActive() throws IOException {
    return Collections.unmodifiableList(
        repository.loadVehicles().stream().filter(v -> !v.archived()).collect(Collectors.toList()));
  }

  /**
   * Finds a vehicle by its UUID.
   *
   * @param vehicleId vehicle UUID
   * @return matching vehicle if present
   * @throws IOException if storage cannot be read
   */
  public Optional<Vehicle> findById(String vehicleId) throws IOException {
    if (vehicleId == null || vehicleId.isBlank()) {
      return Optional.empty();
    }
    return repository.loadVehicles().stream().filter(v -> v.id().equals(vehicleId)).findFirst();
  }

  /**
   * Resolves the currently active non-archived vehicle, falling back to the first non-archived
   * vehicle if the stored active ID is absent or archived.
   *
   * @return active vehicle, or empty if no non-archived vehicles exist
   * @throws IOException if storage cannot be read
   */
  public Optional<Vehicle> getActiveVehicle() throws IOException {
    List<Vehicle> active = listActive();
    if (active.isEmpty()) {
      return Optional.empty();
    }
    String savedId = repository.loadSettings().activeVehicleId();
    if (savedId != null) {
      for (Vehicle v : active) {
        if (v.id().equals(savedId)) {
          return Optional.of(v);
        }
      }
    }
    return Optional.of(active.get(0));
  }

  /**
   * Sets the active vehicle ID in persisted {@link AppSettings}.
   *
   * @param vehicleId UUID of a non-archived vehicle
   * @return selected vehicle
   * @throws IOException if storage cannot be read or written
   */
  public Vehicle setActiveVehicle(String vehicleId) throws IOException {
    Vehicle target =
        findById(vehicleId)
            .orElseThrow(() -> new IllegalArgumentException("Vehicle not found: " + vehicleId));
    if (target.archived()) {
      throw new IllegalArgumentException("Cannot activate archived vehicle: " + target.nickname());
    }
    AppSettings current = repository.loadSettings();
    repository.saveSettings(current.withActiveVehicleId(target.id()));
    return target;
  }

  /**
   * Creates and persists a new vehicle, activating it automatically when no active vehicle is set.
   *
   * @param draft vehicle input fields
   * @return newly created vehicle
   * @throws IOException if storage cannot be read or written
   */
  public Vehicle addVehicle(VehicleDraft draft) throws IOException {
    Objects.requireNonNull(draft, "draft");
    List<Vehicle> vehicles = new ArrayList<>(repository.loadVehicles());
    Vehicle created =
        new Vehicle(
            UUID.randomUUID().toString(),
            draft.nickname(),
            draft.year(),
            draft.make(),
            draft.model(),
            draft.tankCapacityGallons(),
            draft.notes(),
            false,
            clock.instant());
    requireUniqueNickname(vehicles, created.nickname(), null);
    vehicles.add(created);
    repository.saveVehicles(vehicles);
    ensureActiveSelection(vehicles, created.id());
    return created;
  }

  /**
   * Updates an existing vehicle's editable fields while preserving its ID, archive state, and
   * creation timestamp.
   *
   * @param vehicleId target vehicle UUID
   * @param draft updated vehicle fields
   * @return updated vehicle
   * @throws IOException if storage cannot be read or written
   */
  public Vehicle updateVehicle(String vehicleId, VehicleDraft draft) throws IOException {
    Objects.requireNonNull(draft, "draft");
    List<Vehicle> vehicles = new ArrayList<>(repository.loadVehicles());
    for (int i = 0; i < vehicles.size(); i++) {
      Vehicle existing = vehicles.get(i);
      if (existing.id().equals(vehicleId)) {
        Vehicle updated =
            new Vehicle(
                existing.id(),
                draft.nickname(),
                draft.year(),
                draft.make(),
                draft.model(),
                draft.tankCapacityGallons(),
                draft.notes(),
                existing.archived(),
                existing.createdAt());
        requireUniqueNickname(vehicles, updated.nickname(), existing.id());
        vehicles.set(i, updated);
        repository.saveVehicles(vehicles);
        return updated;
      }
    }
    throw new IllegalArgumentException("Vehicle not found: " + vehicleId);
  }

  private static void requireUniqueNickname(
      List<Vehicle> vehicles, String nickname, String ignoreVehicleId) {
    for (Vehicle existing : vehicles) {
      if (ignoreVehicleId != null && existing.id().equals(ignoreVehicleId)) {
        continue;
      }
      if (existing.nickname().equalsIgnoreCase(nickname)) {
        throw new IllegalArgumentException(
            "A vehicle with nickname \"" + nickname + "\" already exists");
      }
    }
  }

  /**
   * Archives or unarchives a vehicle, selecting the next available active vehicle if the currently
   * active vehicle was archived.
   *
   * @param vehicleId target vehicle UUID
   * @param archived new archive state
   * @return updated vehicle
   * @throws IOException if storage cannot be read or written
   */
  public Vehicle setArchived(String vehicleId, boolean archived) throws IOException {
    List<Vehicle> vehicles = new ArrayList<>(repository.loadVehicles());
    Vehicle updated = null;
    for (int i = 0; i < vehicles.size(); i++) {
      Vehicle existing = vehicles.get(i);
      if (existing.id().equals(vehicleId)) {
        updated =
            new Vehicle(
                existing.id(),
                existing.nickname(),
                existing.year(),
                existing.make(),
                existing.model(),
                existing.tankCapacityGallons(),
                existing.notes(),
                archived,
                existing.createdAt());
        vehicles.set(i, updated);
        break;
      }
    }
    if (updated == null) {
      throw new IllegalArgumentException("Vehicle not found: " + vehicleId);
    }
    repository.saveVehicles(vehicles);
    reconcileActiveVehicle(vehicles);
    return updated;
  }

  /**
   * Counts persisted fill-up entries belonging to {@code vehicleId} for delete confirmation UI.
   *
   * @param vehicleId target vehicle UUID
   * @return fill-up count
   * @throws IOException if storage cannot be read
   */
  public int countFillUpsForVehicle(String vehicleId) throws IOException {
    int count = 0;
    for (FillUp fillUp : repository.loadFillUps()) {
      if (fillUp.vehicleId().equals(vehicleId)) {
        count++;
      }
    }
    return count;
  }

  /**
   * Permanently deletes a vehicle and all of its associated fill-up entries, updating the active
   * vehicle selection if needed.
   *
   * @param vehicleId target vehicle UUID
   * @return number of associated fill-ups removed
   * @throws IOException if storage cannot be read or written
   */
  public int deleteVehicle(String vehicleId) throws IOException {
    List<Vehicle> vehicles = new ArrayList<>(repository.loadVehicles());
    boolean removed = vehicles.removeIf(v -> v.id().equals(vehicleId));
    if (!removed) {
      throw new IllegalArgumentException("Vehicle not found: " + vehicleId);
    }
    List<FillUp> allFillUps = repository.loadFillUps();
    List<FillUp> remainingFillUps = new ArrayList<>(allFillUps.size());
    int deletedFillUps = 0;
    for (FillUp fillUp : allFillUps) {
      if (fillUp.vehicleId().equals(vehicleId)) {
        deletedFillUps++;
      } else {
        remainingFillUps.add(fillUp);
      }
    }
    repository.saveFillUps(remainingFillUps);
    repository.saveVehicles(vehicles);
    reconcileActiveVehicle(vehicles);
    return deletedFillUps;
  }

  private void ensureActiveSelection(List<Vehicle> vehicles, String fallbackId) throws IOException {
    AppSettings settings = repository.loadSettings();
    String currentId = settings.activeVehicleId();
    boolean validCurrent =
        currentId != null
            && vehicles.stream().anyMatch(v -> !v.archived() && v.id().equals(currentId));
    if (!validCurrent) {
      repository.saveSettings(settings.withActiveVehicleId(fallbackId));
    }
  }

  private void reconcileActiveVehicle(List<Vehicle> vehicles) throws IOException {
    AppSettings settings = repository.loadSettings();
    String currentId = settings.activeVehicleId();
    boolean validCurrent =
        currentId != null
            && vehicles.stream().anyMatch(v -> !v.archived() && v.id().equals(currentId));
    if (validCurrent) {
      return;
    }
    String nextId =
        vehicles.stream().filter(v -> !v.archived()).map(Vehicle::id).findFirst().orElse(null);
    repository.saveSettings(settings.withActiveVehicleId(nextId));
  }
}
