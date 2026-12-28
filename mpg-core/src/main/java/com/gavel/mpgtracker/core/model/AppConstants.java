/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

/** Shared domain constants, schema version, and input bounds for the core module. */
public final class AppConstants {

  /** Current persisted JSON schema version supported by this release. */
  public static final int SCHEMA_VERSION = 1;

  /** Maximum character length for single-line titles and labels. */
  public static final int MAX_TITLE_LENGTH = 200;

  /** Maximum character length for free-form notes. */
  public static final int MAX_NOTE_LENGTH = 500;

  /** Default file name for persisted sample items. */
  public static final String ITEMS_FILE = "items.json";

  /** Default file name for persisted application settings. */
  public static final String SETTINGS_FILE = "app-settings.json";

  private AppConstants() {}
}
