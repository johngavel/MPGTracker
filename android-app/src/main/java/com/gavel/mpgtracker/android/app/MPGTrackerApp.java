/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.app;

import android.app.Application;
import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;
import com.gavel.mpgtracker.core.BuildInfo;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.ThemeMode;
import com.gavel.mpgtracker.core.service.SampleItemService;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;

/** Android Application wiring pure-Java core services, local storage, and diagnostic logs. */
public final class MPGTrackerApp extends Application {

  private LocalRepository repository;
  private SampleItemService itemService;
  private DiagnosticLogManager logManager;
  private AppSettings settings;

  @Override
  public void onCreate() {
    super.onCreate();
    this.repository = new LocalRepository(AndroidPaths.dataDir(this));
    this.itemService = new SampleItemService(repository, Clock.systemUTC());
    this.logManager = new DiagnosticLogManager(AndroidPaths.logFile(this));
    this.settings = loadSettingsSafe();
    applyThemeMode(settings.themeMode());
    logManager.log("INFO", "App started v" + BuildInfo.version());
  }

  public static MPGTrackerApp from(Context context) {
    return (MPGTrackerApp) context.getApplicationContext();
  }

  public static void applyThemeMode(ThemeMode mode) {
    int nightMode =
        switch (mode) {
          case LIGHT -> AppCompatDelegate.MODE_NIGHT_NO;
          case DARK -> AppCompatDelegate.MODE_NIGHT_YES;
          case SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        };
    AppCompatDelegate.setDefaultNightMode(nightMode);
  }

  public SampleItemService itemService() {
    return itemService;
  }

  public DiagnosticLogManager logManager() {
    return logManager;
  }

  public AppSettings settings() {
    return settings;
  }

  public void updateSettings(AppSettings updated) {
    this.settings = updated;
    applyThemeMode(updated.themeMode());
    try {
      repository.saveSettings(updated);
    } catch (IOException ex) {
      logManager.log("ERROR", "Failed to save settings: " + ex.getMessage());
    }
  }

  public void recordLastTabIndex(int tabIndex) {
    if (settings.lastActiveTabIndex() == tabIndex) {
      return;
    }
    updateSettings(new AppSettings(settings.themeMode(), settings.keepScreenOn(), tabIndex));
  }

  private AppSettings loadSettingsSafe() {
    try {
      return repository.loadSettings();
    } catch (IOException ex) {
      logManager.log("WARN", "Falling back to default settings: " + ex.getMessage());
      return AppSettings.defaults();
    }
  }
}
