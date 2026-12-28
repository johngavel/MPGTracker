/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Shared domain constants, schema version, and input bounds for the core module. */
public final class AppConstants {

  /** Current persisted JSON schema version supported by this release. */
  public static final int SCHEMA_VERSION = 1;

  /** Standard rounding mode used for all fuel, currency, and MPG calculations. */
  public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

  /** Decimal scale for odometer and trip distance miles ({@code XXXXXX.X} / {@code XXX.X}). */
  public static final int DISTANCE_SCALE = 1;

  /** Decimal scale for fuel volume in US gallons ({@code XX.XXX}). */
  public static final int GALLONS_SCALE = 3;

  /** Decimal scale for fuel price per gallon in USD ({@code XX.XX9}). */
  public static final int PRICE_PER_GALLON_SCALE = 3;

  /** Decimal scale for total fill-up cost in USD ({@code XXX.XX}). */
  public static final int TOTAL_COST_SCALE = 2;

  /** Internal precision scale for derived MPG and cost-per-mile values. */
  public static final int DERIVED_METRIC_SCALE = 4;

  /** Display scale for MPG values ({@code XX.X}). */
  public static final int MPG_DISPLAY_SCALE = 1;

  /** Display scale for cost-per-mile values ({@code $X.XX}). */
  public static final int COST_PER_MILE_DISPLAY_SCALE = 2;

  /** Number of recent tracked fill-ups included in rolling average MPG. */
  public static final int RECENT_MPG_WINDOW = 5;

  /** Minimum odometer reading in miles. */
  public static final BigDecimal MIN_ODOMETER_MILES = new BigDecimal("0.0");

  /** Maximum odometer reading in miles ({@code XXXXXX.X}). */
  public static final BigDecimal MAX_ODOMETER_MILES = new BigDecimal("999999.9");

  /** Minimum trip distance in miles ({@code XXX.X}). */
  public static final BigDecimal MIN_TRIP_MILES = new BigDecimal("0.1");

  /** Maximum trip distance in miles ({@code XXX.X}). */
  public static final BigDecimal MAX_TRIP_MILES = new BigDecimal("999.9");

  /** Minimum fuel volume in US gallons ({@code XX.XXX}). */
  public static final BigDecimal MIN_GALLONS = new BigDecimal("0.001");

  /** Maximum fuel volume in US gallons ({@code XX.XXX}). */
  public static final BigDecimal MAX_GALLONS = new BigDecimal("99.999");

  /** Minimum price per gallon in USD. */
  public static final BigDecimal MIN_PRICE_PER_GALLON = new BigDecimal("0.000");

  /** Maximum price per gallon in USD ({@code XX.XX9}). */
  public static final BigDecimal MAX_PRICE_PER_GALLON = new BigDecimal("99.999");

  /** Minimum total fill-up cost in USD. */
  public static final BigDecimal MIN_TOTAL_COST = new BigDecimal("0.00");

  /** Maximum total fill-up cost in USD ({@code XXX.XX}). */
  public static final BigDecimal MAX_TOTAL_COST = new BigDecimal("999.99");

  /** Minimum optional vehicle tank capacity in US gallons. */
  public static final BigDecimal MIN_TANK_CAPACITY = new BigDecimal("1.0");

  /** Maximum optional vehicle tank capacity in US gallons ({@code XX.X}). */
  public static final BigDecimal MAX_TANK_CAPACITY = new BigDecimal("99.9");

  /** Minimum allowed optional vehicle model year. */
  public static final int MIN_VEHICLE_YEAR = 1900;

  /** Maximum allowed optional vehicle model year. */
  public static final int MAX_VEHICLE_YEAR = 2100;

  /** Earliest allowed fill-up date. */
  public static final LocalDate MIN_FILLUP_DATE = LocalDate.of(1970, 1, 1);

  /** Maximum character length for vehicle nicknames. */
  public static final int MAX_NICKNAME_LENGTH = 30;

  /** Maximum character length for vehicle make/model and station names. */
  public static final int MAX_SHORT_TEXT_LENGTH = 50;

  /** Maximum character length for vehicle and fill-up notes. */
  public static final int MAX_NOTE_LENGTH = 250;

  /** Maximum character length for legacy starter titles. */
  public static final int MAX_TITLE_LENGTH = 200;

  /** Default file name for persisted vehicles. */
  public static final String VEHICLES_FILE = "vehicles.json";

  /** Default file name for persisted fill-ups. */
  public static final String FILLUPS_FILE = "fillups.json";

  /** Default file name for persisted starter sample items (removed in Phase 3). */
  public static final String ITEMS_FILE = "items.json";

  /** Default file name for persisted application settings. */
  public static final String SETTINGS_FILE = "app-settings.json";

  private AppConstants() {}
}
