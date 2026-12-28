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
 * @param lastActiveTabIndex last selected bottom-navigation tab index
 */
public record AppSettings(ThemeMode themeMode, boolean keepScreenOn, int lastActiveTabIndex) {

  /** Normalizes null theme modes and negative tab indices. */
  public AppSettings {
    themeMode = themeMode == null ? ThemeMode.SYSTEM : themeMode;
    lastActiveTabIndex = Math.max(0, lastActiveTabIndex);
  }

  /**
   * Returns default application settings for a fresh install.
   *
   * @return default settings instance
   */
  public static AppSettings defaults() {
    return new AppSettings(ThemeMode.SYSTEM, false, 0);
  }
}
