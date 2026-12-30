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
import com.gavel.mpgtracker.core.service.CsvTransferService;
import com.gavel.mpgtracker.core.service.FillUpService;
import com.gavel.mpgtracker.core.service.VehicleService;
import com.gavel.mpgtracker.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;

/** Android Application wiring pure-Java core services, local storage, and diagnostic logs. */
public final class MPGTrackerApp extends Application {

  private Clock clock;
  private LocalRepository repository;
  private VehicleService vehicleService;
  private FillUpService fillUpService;
  private CsvTransferService csvTransferService;
  private DiagnosticLogManager logManager;
  private AppSettings settings;

  @Override
  public void onCreate() {
    super.onCreate();
    this.clock = Clock.systemDefaultZone();
    this.repository = new LocalRepository(AndroidPaths.dataDir(this));
    this.vehicleService = new VehicleService(repository, clock);
    this.fillUpService = new FillUpService(repository, clock);
    this.csvTransferService = new CsvTransferService(repository, clock);
    this.logManager = new DiagnosticLogManager(AndroidPaths.logFile(this), clock);
    this.settings = loadSettingsSafe();
    applyThemeMode(settings.themeMode());
    logManager.log("INFO", "App started v" + BuildInfo.version());
  }

  /**
   * Retrieves the singleton {@link MPGTrackerApp} from any {@link Context}.
   *
   * @param context Android context
   * @return application instance
   */
  public static MPGTrackerApp from(Context context) {
    return (MPGTrackerApp) context.getApplicationContext();
  }

  /**
   * Applies the selected Light/Dark/System Material 3 DayNight mode.
   *
   * @param mode theme preference
   */
  public static void applyThemeMode(ThemeMode mode) {
    int nightMode =
        switch (mode) {
          case LIGHT -> AppCompatDelegate.MODE_NIGHT_NO;
          case DARK -> AppCompatDelegate.MODE_NIGHT_YES;
          case SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        };
    AppCompatDelegate.setDefaultNightMode(nightMode);
  }

  /**
   * Returns the injected application clock.
   *
   * @return application clock
   */
  public Clock clock() {
    return clock;
  }

  /**
   * Returns today's calendar date using the injected application clock.
   *
   * @return current local date
   */
  public LocalDate today() {
    return LocalDate.now(clock);
  }

  /**
   * Returns the multi-vehicle service.
   *
   * @return vehicle service
   */
  public VehicleService vehicleService() {
    return vehicleService;
  }

  /**
   * Returns the fill-up and analytics service.
   *
   * @return fill-up service
   */
  public FillUpService fillUpService() {
    return fillUpService;
  }

  /**
   * Returns the offline CSV export/import service.
   *
   * @return CSV transfer service
   */
  public CsvTransferService csvTransferService() {
    return csvTransferService;
  }

  /**
   * Returns the rotating local diagnostic log manager.
   *
   * @return log manager
   */
  public DiagnosticLogManager logManager() {
    return logManager;
  }

  /**
   * Reloads and returns the latest persisted {@link AppSettings}.
   *
   * @return current settings
   */
  public AppSettings settings() {
    this.settings = loadSettingsSafe();
    return settings;
  }

  /**
   * Persists and applies updated {@link AppSettings}.
   *
   * @param updated new settings
   */
  public void updateSettings(AppSettings updated) {
    this.settings = updated;
    applyThemeMode(updated.themeMode());
    try {
      repository.saveSettings(updated);
    } catch (IOException ex) {
      logManager.log("ERROR", "Failed to save settings: " + ex.getMessage());
    }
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
