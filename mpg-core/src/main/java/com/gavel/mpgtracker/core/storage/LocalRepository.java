/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.storage;

import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.SampleItem;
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
   * Loads all persisted {@link SampleItem} entries.
   *
   * @return immutable list of items
   * @throws IOException if storage cannot be read
   */
  public List<SampleItem> loadItems() throws IOException {
    return store.readList(dataDir.resolve(AppConstants.ITEMS_FILE), SampleItem.class);
  }

  /**
   * Atomically persists {@code items} to disk.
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
