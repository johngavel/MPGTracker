/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.app;

import android.content.Context;
import java.nio.file.Path;

/** Resolves app-private local data and diagnostic log paths on Android. */
public final class AndroidPaths {

  private static final String DATA_DIR_NAME = "mpgtracker";
  private static final String LOGS_DIR_NAME = "logs";
  private static final String LOG_FILE_NAME = "mpgtracker.log";

  private AndroidPaths() {}

  /**
   * Returns the app-private directory for persisted JSON stores.
   *
   * @param context Android context
   * @return data directory path
   */
  public static Path dataDir(Context context) {
    return context.getFilesDir().toPath().resolve(DATA_DIR_NAME);
  }

  /**
   * Returns the rotating diagnostic log file path.
   *
   * @param context Android context
   * @return log file path
   */
  public static Path logFile(Context context) {
    return dataDir(context).resolve(LOGS_DIR_NAME).resolve(LOG_FILE_NAME);
  }
}
