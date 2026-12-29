/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

/**
 * Local application preferences persisted offline.
 *
 * @param themeMode selected Light/Dark/System UI theme
 * @param keepScreenOn whether to keep the Android display awake while active
 * @param activeVehicleId UUID of the currently selected vehicle (nullable)
 * @param lastDistanceMode remembered distance input mode for startup quick entry
 */
public record AppSettings(
    ThemeMode themeMode,
    boolean keepScreenOn,
    String activeVehicleId,
    DistanceMode lastDistanceMode) {

  /** Normalizes null defaults. */
  public AppSettings {
    themeMode = themeMode == null ? ThemeMode.SYSTEM : themeMode;
    activeVehicleId =
        activeVehicleId == null || activeVehicleId.isBlank() ? null : activeVehicleId.trim();
    lastDistanceMode = lastDistanceMode == null ? DistanceMode.TRIP : lastDistanceMode;
  }

  /**
   * Returns default application settings for a fresh install.
   *
   * @return default settings instance
   */
  public static AppSettings defaults() {
    return new AppSettings(ThemeMode.SYSTEM, false, null, DistanceMode.TRIP);
  }

  /**
   * Returns a copy with an updated {@link ThemeMode}.
   *
   * @param updated new theme mode
   * @return updated settings
   */
  public AppSettings withThemeMode(ThemeMode updated) {
    return new AppSettings(updated, keepScreenOn, activeVehicleId, lastDistanceMode);
  }

  /**
   * Returns a copy with an updated wake-lock preference.
   *
   * @param updated new keep-screen-on flag
   * @return updated settings
   */
  public AppSettings withKeepScreenOn(boolean updated) {
    return new AppSettings(themeMode, updated, activeVehicleId, lastDistanceMode);
  }

  /**
   * Returns a copy with an updated active vehicle ID.
   *
   * @param updated vehicle UUID or null
   * @return updated settings
   */
  public AppSettings withActiveVehicleId(String updated) {
    return new AppSettings(themeMode, keepScreenOn, updated, lastDistanceMode);
  }

  /**
   * Returns a copy with an updated remembered distance mode.
   *
   * @param updated distance mode
   * @return updated settings
   */
  public AppSettings withLastDistanceMode(DistanceMode updated) {
    return new AppSettings(themeMode, keepScreenOn, activeVehicleId, updated);
  }
}
