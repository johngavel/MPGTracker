/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;

/**
 * Input payload for creating or updating a {@link Vehicle}.
 *
 * @param nickname required primary identifier ({@code 1..30} chars)
 * @param year optional 4-digit model year
 * @param make optional manufacturer name
 * @param model optional model name
 * @param tankCapacityGallons optional tank capacity in US gallons ({@code 1.0..99.9})
 * @param notes optional notes ({@code <= 250} chars)
 */
public record VehicleDraft(
    String nickname,
    Integer year,
    String make,
    String model,
    BigDecimal tankCapacityGallons,
    String notes) {

  /**
   * Creates a minimal vehicle draft with only a {@code nickname}.
   *
   * @param nickname primary vehicle nickname
   * @return draft instance
   */
  public static VehicleDraft ofNickname(String nickname) {
    return new VehicleDraft(nickname, null, "", "", null, "");
  }
}
