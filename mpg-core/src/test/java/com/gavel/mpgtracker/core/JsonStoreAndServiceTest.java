/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.mpgtracker.core.model.AppConstants;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.SampleItem;
import com.gavel.mpgtracker.core.model.ThemeMode;
import com.gavel.mpgtracker.core.service.SampleItemService;
import com.gavel.mpgtracker.core.storage.JsonStore;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import com.gavel.mpgtracker.core.storage.SchemaVersionException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonStoreAndServiceTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC);

  @Test
  @DisplayName("SampleItemService seeds starter items, adds items, and toggles completion")
  void service_seedsAddsAndTogglesItems(@TempDir Path tempDir) throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    SampleItemService service = new SampleItemService(repo, FIXED_CLOCK);

    List<SampleItem> seeded = service.listOrSeedItems();
    assertEquals(3, seeded.size());

    SampleItem added =
        service.addItem("Backlog", "Ship v1.0.0", "Release", LocalDate.of(2027, 1, 1));
    assertFalse(added.completed());
    assertEquals(4, service.listOrSeedItems().size());

    SampleItem toggled = service.toggleCompleted(added.id());
    assertTrue(toggled.completed());
  }

  @Test
  @DisplayName("JsonStore recovers from .bak backup and rejects unsupported future schemaVersion")
  void jsonStore_recoversFromBackupAndRejectsFutureSchema(@TempDir Path tempDir)
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    repo.saveSettings(AppSettings.defaults().withThemeMode(ThemeMode.DARK).withKeepScreenOn(true));
    repo.saveSettings(
        AppSettings.defaults().withThemeMode(ThemeMode.LIGHT).withKeepScreenOn(false));

    Path settingsFile = tempDir.resolve(AppConstants.SETTINGS_FILE);
    Files.writeString(settingsFile, "{corrupt json", StandardCharsets.UTF_8);
    AppSettings recovered = repo.loadSettings();
    assertEquals(ThemeMode.DARK, recovered.themeMode());
    assertTrue(recovered.keepScreenOn());

    assertThrows(
        SchemaVersionException.class,
        () ->
            JsonStore.parseAndValidateSchemaHeader(
                "{\"schemaVersion\":99,\"items\":[]}", "future.json"));
  }
}
