/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.storage;

import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.SampleItem;
import com.gavel.mpgtracker.core.model.Vehicle;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Local file-backed repository managing versioned JSON files under the app data directory. */
public final class LocalRepository {

  private final Path dataDir;
  private final JsonStore store;

  /**
   * Creates a repository rooted at {@code dataDir}.
   *
   * @param dataDir directory containing local JSON files
   */
  public LocalRepository(Path dataDir) {
    this.dataDir = Objects.requireNonNull(dataDir, "dataDir");
    this.store = new JsonStore();
  }

  /**
   * Loads all persisted {@link Vehicle} profiles.
   *
   * @return immutable list of vehicles
   * @throws IOException if storage cannot be read
   */
  public List<Vehicle> loadVehicles() throws IOException {
    return store.readList(dataDir.resolve(AppConstants.VEHICLES_FILE), Vehicle.class);
  }

  /**
   * Atomically persists {@code vehicles} to disk.
   *
   * @param vehicles vehicles to save
   * @throws IOException if storage cannot be written
   */
  public void saveVehicles(List<Vehicle> vehicles) throws IOException {
    store.writeList(dataDir.resolve(AppConstants.VEHICLES_FILE), vehicles, Vehicle.class);
  }

  /**
   * Loads all persisted {@link FillUp} entries.
   *
   * @return immutable list of fill-ups
   * @throws IOException if storage cannot be read
   */
  public List<FillUp> loadFillUps() throws IOException {
    return store.readList(dataDir.resolve(AppConstants.FILLUPS_FILE), FillUp.class);
  }

  /**
   * Atomically persists {@code fillUps} to disk.
   *
   * @param fillUps fill-ups to save
   * @throws IOException if storage cannot be written
   */
  public void saveFillUps(List<FillUp> fillUps) throws IOException {
    store.writeList(dataDir.resolve(AppConstants.FILLUPS_FILE), fillUps, FillUp.class);
  }

  /**
   * Loads all persisted starter {@link SampleItem} entries.
   *
   * @return immutable list of items
   * @throws IOException if storage cannot be read
   */
  public List<SampleItem> loadItems() throws IOException {
    return store.readList(dataDir.resolve(AppConstants.ITEMS_FILE), SampleItem.class);
  }

  /**
   * Atomically persists starter {@code items} to disk.
   *
   * @param items items to save
   * @throws IOException if storage cannot be written
   */
  public void saveItems(List<SampleItem> items) throws IOException {
    store.writeList(dataDir.resolve(AppConstants.ITEMS_FILE), items, SampleItem.class);
  }

  /**
   * Loads local {@link AppSettings}, returning defaults when no file exists yet.
   *
   * @return persisted or default settings
   * @throws IOException if storage cannot be read
   */
  public AppSettings loadSettings() throws IOException {
    return store.readObject(
        dataDir.resolve(AppConstants.SETTINGS_FILE), AppSettings.class, AppSettings.defaults());
  }

  /**
   * Atomically persists {@code settings} to disk.
   *
   * @param settings settings to save
   * @throws IOException if storage cannot be written
   */
  public void saveSettings(AppSettings settings) throws IOException {
    Objects.requireNonNull(settings, "settings");
    store.writeObject(dataDir.resolve(AppConstants.SETTINGS_FILE), settings, AppSettings.class);
  }
}
