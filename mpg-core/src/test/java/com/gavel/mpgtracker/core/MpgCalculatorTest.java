/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FillUpEstimate;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.MpgCalculator;
import com.gavel.mpgtracker.core.model.TrendMetric;
import com.gavel.mpgtracker.core.model.TrendSeries;
import com.gavel.mpgtracker.core.model.TrendWindow;
import com.gavel.mpgtracker.core.model.VehicleStats;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MpgCalculatorTest {

  private static final Instant T0 = Instant.parse("2026-12-01T12:00:00Z");

  @Test
  @DisplayName("Manual price/gallon auto-appends 9 for 2-decimal inputs and preserves 3-decimal")
  void normalizeManualPricePerGallon_handlesAutoNineAndBounds() {
    assertEquals(new BigDecimal("3.459"), MpgCalculator.normalizeManualPricePerGallon("3.45"));
    assertEquals(new BigDecimal("3.450"), MpgCalculator.normalizeManualPricePerGallon("3.450"));
    assertEquals(new BigDecimal("4.000"), MpgCalculator.normalizeManualPricePerGallon("4"));
    assertEquals(new BigDecimal("3.500"), MpgCalculator.normalizeManualPricePerGallon("3.5"));
    assertEquals(new BigDecimal("99.999"), MpgCalculator.normalizeManualPricePerGallon("99.99"));
    assertThrows(
        IllegalArgumentException.class,
        () -> MpgCalculator.normalizeManualPricePerGallon("100.00"));
    assertThrows(
        IllegalArgumentException.class,
        () -> MpgCalculator.normalizeManualPricePerGallon("3.4591"));
    assertThrows(
        IllegalArgumentException.class, () -> MpgCalculator.normalizeManualPricePerGallon("abc"));
  }

  @Test
  @DisplayName("Auto-linked cost helpers round HALF_UP to exact scales")
  void costHelpers_computeExactLinkedValues() {
    BigDecimal total =
        MpgCalculator.computeTotalCost(new BigDecimal("10.000"), new BigDecimal("3.459"));
    assertEquals(new BigDecimal("34.59"), total);

    BigDecimal ppg =
        MpgCalculator.computePricePerGallon(new BigDecimal("10.000"), new BigDecimal("34.59"));
    assertEquals(new BigDecimal("3.459"), ppg);

    BigDecimal gal = MpgCalculator.computeGallons(new BigDecimal("3.459"), new BigDecimal("34.59"));
    assertEquals(new BigDecimal("10.000"), gal);

    assertThrows(
        IllegalArgumentException.class,
        () -> MpgCalculator.computeTotalCost(new BigDecimal("99.000"), new BigDecimal("20.000")));
    assertThrows(
        IllegalArgumentException.class,
        () -> MpgCalculator.computeGallons(BigDecimal.ZERO, new BigDecimal("34.59")));
  }

  @Test
  @DisplayName("Odometer baseline, delta MPG, and trip mode compute chronologically")
  void computeFillUps_handlesBaselineOdometerAndTrip() {
    List<ComputedFillUp> computed = MpgCalculator.computeFillUps(sampleFillUps());
    assertEquals(3, computed.size());
    assertTrue(computed.get(0).baseline());
    assertNull(computed.get(0).mpg());
    assertFalse(computed.get(1).baseline());
    assertEquals(new BigDecimal("300.0"), computed.get(1).derivedDistanceMiles());
    assertEquals(new BigDecimal("30.0000"), computed.get(1).mpg());
    assertEquals(new BigDecimal("400.0"), computed.get(2).derivedDistanceMiles());
    assertEquals(new BigDecimal("40.0000"), computed.get(2).mpg());
  }

  @Test
  @DisplayName("Weighted stats and trend windows compute deterministic summaries")
  void computeStatsAndTrends_producesDeterministicMetrics() {
    List<ComputedFillUp> computed = MpgCalculator.computeFillUps(sampleFillUps());
    VehicleStats stats = MpgCalculator.computeStats(computed);
    assertEquals(3, stats.fillUpCount());
    assertEquals(2, stats.trackedFillUpCount());
    assertEquals(new BigDecimal("35.0000"), stats.overallAverageMpg());
    assertEquals(new BigDecimal("40.0000"), stats.lastMpg());
    assertEquals(new BigDecimal("5.0000"), stats.lastMpgDelta());
    assertEquals(new BigDecimal("40.0000"), stats.bestMpg());
    assertEquals(new BigDecimal("30.0000"), stats.worstMpg());
    assertEquals(new BigDecimal("700.0"), stats.totalTrackedMiles());
    assertEquals(new BigDecimal("30.000"), stats.totalGallons());
    assertEquals(new BigDecimal("105.27"), stats.totalSpend());

    TrendSeries thisYear =
        MpgCalculator.buildTrendSeries(computed, TrendMetric.MPG, TrendWindow.THIS_YEAR, 2026);
    assertEquals(2, thisYear.points().size());
    assertEquals(new BigDecimal("30.0000"), thisYear.minValue());
    assertEquals(new BigDecimal("35.0000"), thisYear.averageValue());
    assertEquals(new BigDecimal("40.0000"), thisYear.maxValue());

    TrendSeries ppgAll =
        MpgCalculator.buildTrendSeries(
            computed, TrendMetric.PRICE_PER_GALLON, TrendWindow.ALL_TIME, 2026);
    assertEquals(3, ppgAll.points().size());
  }

  @Test
  @DisplayName("Trends average uses weighted totals matching Dashboard and respects preceding date")
  void weightedTrendsAndPrecedingOdometer_workDeterministically() {
    List<FillUp> unequal =
        List.of(
            odometerEntry("b1", LocalDate.of(2026, 12, 1), "10000.0", "3.000", 0),
            odometerEntry("b2", LocalDate.of(2026, 12, 10), "10300.0", "3.000", 60),
            new FillUp(
                "b3",
                "v1",
                LocalDate.of(2026, 12, 20),
                DistanceMode.TRIP,
                null,
                new BigDecimal("100.0"),
                new BigDecimal("5.000"),
                new BigDecimal("4.000"),
                new BigDecimal("20.00"),
                FuelGrade.REGULAR_87,
                "Shell",
                "",
                T0.plusSeconds(120)));
    List<ComputedFillUp> computed = MpgCalculator.computeFillUps(unequal);
    VehicleStats stats = MpgCalculator.computeStats(computed);
    TrendSeries series =
        MpgCalculator.buildTrendSeries(computed, TrendMetric.MPG, TrendWindow.ALL_TIME, 2026);
    assertEquals(stats.overallAverageMpg(), series.averageValue());
    assertEquals(new BigDecimal("26.6667"), series.averageValue());
    assertEquals(
        new BigDecimal("10000.0"),
        MpgCalculator.odometerPrecedingDate(unequal, LocalDate.of(2026, 12, 5)));
  }

  @Test
  @DisplayName("Live preview handles baseline odometer, valid estimate, and invalid odometer")
  void previewEstimate_coversBaselineValidAndInvalid() {
    FillUpDraft baselineDraft =
        new FillUpDraft(
            "v1",
            null,
            DistanceMode.ODOMETER,
            new BigDecimal("12000.0"),
            null,
            new BigDecimal("10.000"),
            new BigDecimal("3.499"),
            null,
            FuelGrade.UNSPECIFIED,
            "",
            "");
    FillUpEstimate baseline = MpgCalculator.previewEstimate(baselineDraft, null);
    assertTrue(baseline.valid());
    assertTrue(baseline.baseline());

    FillUpEstimate valid = MpgCalculator.previewEstimate(baselineDraft, new BigDecimal("11650.0"));
    assertTrue(valid.valid());
    assertFalse(valid.baseline());
    assertEquals(new BigDecimal("35.0000"), valid.mpg());
    assertEquals(new BigDecimal("0.1000"), valid.costPerMile());

    FillUpEstimate invalid =
        MpgCalculator.previewEstimate(baselineDraft, new BigDecimal("12500.0"));
    assertFalse(invalid.valid());
  }

  private static List<FillUp> sampleFillUps() {
    FillUp base = odometerEntry("f1", LocalDate.of(2025, 12, 20), "10000.0", "3.009", 0);
    FillUp second = odometerEntry("f2", LocalDate.of(2026, 1, 10), "10300.0", "3.509", 60);
    FillUp third =
        new FillUp(
            "f3",
            "v1",
            LocalDate.of(2026, 1, 20),
            DistanceMode.TRIP,
            null,
            new BigDecimal("400.0"),
            new BigDecimal("10.000"),
            new BigDecimal("4.009"),
            new BigDecimal("40.09"),
            FuelGrade.PREMIUM_91_93,
            "Costco",
            "Highway",
            T0.plusSeconds(120));
    return List.of(third, base, second);
  }

  private static FillUp odometerEntry(
      String id, LocalDate date, String odo, String ppg, long offsetSeconds) {
    BigDecimal gallons = new BigDecimal("10.000");
    BigDecimal price = new BigDecimal(ppg);
    return new FillUp(
        id,
        "v1",
        date,
        DistanceMode.ODOMETER,
        new BigDecimal(odo),
        null,
        gallons,
        price,
        MpgCalculator.computeTotalCost(gallons, price),
        FuelGrade.REGULAR_87,
        "Shell",
        "",
        T0.plusSeconds(offsetSeconds));
  }
}
