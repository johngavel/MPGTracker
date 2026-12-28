/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.service;

import com.gavel.mpgtracker.core.model.SampleItem;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Starter pure-Java service demonstrating CRUD, defensive copies, and deterministic Clock use. */
public final class SampleItemService {

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a service backed by {@code repository} and {@code clock}.
   *
   * @param repository local JSON repository
   * @param clock injectable clock for deterministic timestamps
   */
  public SampleItemService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Lists all stored items, seeding starter showcase entries on a brand-new empty store.
   *
   * @return immutable list of items
   * @throws IOException if reading or seeding storage fails
   */
  public List<SampleItem> listOrSeedItems() throws IOException {
    List<SampleItem> existing = repository.loadItems();
    if (!existing.isEmpty()) {
      return List.copyOf(existing);
    }
    List<SampleItem> seeded = createStarterItems();
    repository.saveItems(seeded);
    return seeded;
  }

  /**
   * Adds a new item and persists the updated list atomically.
   *
   * @param section grouping section name
   * @param title item title
   * @param tag short pill tag
   * @param dueDate optional target date
   * @return newly created {@link SampleItem}
   * @throws IOException if saving fails
   */
  public SampleItem addItem(String section, String title, String tag, LocalDate dueDate)
      throws IOException {
    List<SampleItem> current = new ArrayList<>(repository.loadItems());
    SampleItem item =
        new SampleItem(
            UUID.randomUUID().toString(), section, title, tag, dueDate, false, clock.instant());
    current.add(item);
    repository.saveItems(current);
    return item;
  }

  /**
   * Toggles the completion flag for the item matching {@code id}.
   *
   * @param id item identifier
   * @return updated {@link SampleItem}
   * @throws IOException if persistence fails
   */
  public SampleItem toggleCompleted(String id) throws IOException {
    Objects.requireNonNull(id, "id");
    List<SampleItem> current = new ArrayList<>(repository.loadItems());
    Instant now = clock.instant();
    for (int i = 0; i < current.size(); i++) {
      SampleItem item = current.get(i);
      if (item.id().equals(id)) {
        SampleItem updated = item.toggled(now);
        current.set(i, updated);
        repository.saveItems(current);
        return updated;
      }
    }
    throw new IllegalArgumentException("Unknown item id: " + id);
  }

  private List<SampleItem> createStarterItems() {
    Instant now = clock.instant();
    LocalDate today = LocalDate.now(clock);
    return List.of(
        new SampleItem(
            "seed-1",
            "Getting Started",
            "Run ./init-project.sh to customize package & app name",
            "Setup",
            today,
            false,
            now),
        new SampleItem(
            "seed-2",
            "Getting Started",
            "Define domain specs in docs/REQUIREMENTS.md",
            "Docs",
            today.plusDays(2),
            false,
            now),
        new SampleItem(
            "seed-3",
            "Quality & UI",
            "Preview 1080x2400 PNG mockups in android-app/build/mockups/",
            "UI",
            null,
            true,
            now));
  }
}
