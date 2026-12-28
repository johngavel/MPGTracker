/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuildInfoTest {

  @Test
  @DisplayName("BuildInfo exposes non-empty semantic version + build number")
  void version_containsAppVersionAndBuildNumber() {
    String version = BuildInfo.version();
    assertFalse(version.isBlank());
    assertTrue(version.contains("+"), "Expected version+build format but got: " + version);
  }
}
