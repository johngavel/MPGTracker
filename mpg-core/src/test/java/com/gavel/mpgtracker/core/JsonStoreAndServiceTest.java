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
import com.gavel.mpgtracker.core.model.ThemeMode;
import com.gavel.mpgtracker.core.storage.JsonStore;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import com.gavel.mpgtracker.core.storage.SchemaVersionException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonStoreAndServiceTest {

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

  @Test
  @DisplayName("JsonStore handles 1-char filenames and deleteWithBackup removes primary and .bak")
  void jsonStore_singleCharFilenameAndDeleteWithBackup(@TempDir Path tempDir) throws IOException {
    JsonStore store = new JsonStore();
    Path singleChar = tempDir.resolve("a");
    store.writeObject(singleChar, "first", String.class);
    store.writeObject(singleChar, "second", String.class);
    assertTrue(Files.exists(singleChar));
    assertTrue(Files.exists(tempDir.resolve("a.bak")));
    assertEquals("second", store.readObject(singleChar, String.class, null));

    store.deleteWithBackup(singleChar);
    assertFalse(Files.exists(singleChar));
    assertFalse(Files.exists(tempDir.resolve("a.bak")));
  }

  @Test
  @DisplayName(
      "JsonStore recovers 0-byte file from .bak, preserves .bak on save, and chains suppressed errors")
  void jsonStore_zeroByteRecoveryPreservesBackupAndChainsSuppressedErrors(@TempDir Path tempDir)
      throws IOException {
    LocalRepository repo = new LocalRepository(tempDir);
    repo.saveSettings(AppSettings.defaults().withThemeMode(ThemeMode.DARK).withKeepScreenOn(true));
    repo.saveSettings(
        AppSettings.defaults().withThemeMode(ThemeMode.LIGHT).withKeepScreenOn(false));

    Path settingsFile = tempDir.resolve(AppConstants.SETTINGS_FILE);
    Path backupFile = tempDir.resolve(AppConstants.SETTINGS_FILE + ".bak");
    Files.writeString(settingsFile, "", StandardCharsets.UTF_8);

    AppSettings recovered = repo.loadSettings();
    assertEquals(ThemeMode.DARK, recovered.themeMode());

    repo.saveSettings(
        AppSettings.defaults().withThemeMode(ThemeMode.SYSTEM).withKeepScreenOn(false));
    String backupContent = Files.readString(backupFile, StandardCharsets.UTF_8);
    assertTrue(backupContent.contains("DARK"));

    Files.writeString(settingsFile, "{bad", StandardCharsets.UTF_8);
    Files.writeString(backupFile, "{also-bad", StandardCharsets.UTF_8);
    IOException failure = assertThrows(IOException.class, repo::loadSettings);
    assertEquals(1, failure.getCause().getSuppressed().length);
  }
}
