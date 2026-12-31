/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.model;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Pure-Java analytics calculator producing {@link VehicleStats} summaries and windowed {@link
 * TrendSeries} datasets from chronologically computed fill-ups.
 */
public final class TrendAnalytics {

  private static final int LAST_10_LIMIT = 10;
  private static final int LAST_25_LIMIT = 25;
  private static final DateTimeFormatter SHORT_DATE_FMT =
      DateTimeFormatter.ofPattern("MMM d", Locale.US);

  private TrendAnalytics() {}

  /**
   * Computes aggregated dashboard statistics for a vehicle's chronological computed fill-ups.
   *
   * @param computed chronological computed fill-ups
   * @return vehicle statistics summary
   */
  public static VehicleStats computeStats(List<ComputedFillUp> computed) {
    if (computed == null || computed.isEmpty()) {
      return VehicleStats.empty();
    }
    BigDecimal totalSpend = BigDecimal.ZERO;
    BigDecimal totalGallons = BigDecimal.ZERO;
    List<ComputedFillUp> tracked = new ArrayList<>();
    for (ComputedFillUp entry : computed) {
      totalSpend = totalSpend.add(entry.fillUp().totalCost());
      totalGallons = totalGallons.add(entry.fillUp().gallons());
      if (!entry.baseline() && entry.mpg() != null) {
        tracked.add(entry);
      }
    }
    BigDecimal avgPpg =
        totalGallons.compareTo(BigDecimal.ZERO) > 0
            ? totalSpend.divide(
                totalGallons, AppConstants.PRICE_PER_GALLON_SCALE, AppConstants.ROUNDING)
            : null;
    BigDecimal scaledSpend =
        totalSpend.setScale(AppConstants.TOTAL_COST_SCALE, AppConstants.ROUNDING);
    BigDecimal scaledGal = totalGallons.setScale(AppConstants.GALLONS_SCALE, AppConstants.ROUNDING);
    if (tracked.isEmpty()) {
      return new VehicleStats(
          computed.size(),
          0,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          avgPpg,
          scaledSpend,
          scaledGal,
          AppConstants.MIN_ODOMETER_MILES);
    }
    return buildTrackedStats(computed.size(), tracked, avgPpg, scaledSpend, scaledGal);
  }

  private static VehicleStats buildTrackedStats(
      int totalCount,
      List<ComputedFillUp> tracked,
      BigDecimal avgPpg,
      BigDecimal scaledSpend,
      BigDecimal scaledGal) {
    TrackedTotals t = accumulateTracked(tracked);
    BigDecimal overallMpg =
        t.miles.divide(t.gallons, AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING);
    BigDecimal lastMpg = tracked.get(tracked.size() - 1).mpg();
    BigDecimal recentMpg = weightedAverageMpg(tracked, AppConstants.RECENT_MPG_WINDOW);
    BigDecimal avgCostPerMile =
        t.cost.compareTo(BigDecimal.ZERO) > 0
            ? t.cost.divide(t.miles, AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING)
            : null;
    return new VehicleStats(
        totalCount,
        tracked.size(),
        lastMpg,
        lastMpg.subtract(overallMpg),
        overallMpg,
        recentMpg,
        t.bestMpg,
        t.worstMpg,
        avgCostPerMile,
        avgPpg,
        scaledSpend,
        scaledGal,
        t.miles.setScale(AppConstants.DISTANCE_SCALE, AppConstants.ROUNDING));
  }

  private static TrackedTotals accumulateTracked(List<ComputedFillUp> tracked) {
    BigDecimal miles = BigDecimal.ZERO;
    BigDecimal gallons = BigDecimal.ZERO;
    BigDecimal cost = BigDecimal.ZERO;
    BigDecimal best = tracked.get(0).mpg();
    BigDecimal worst = tracked.get(0).mpg();
    for (ComputedFillUp item : tracked) {
      miles = miles.add(item.derivedDistanceMiles());
      gallons = gallons.add(item.fillUp().gallons());
      cost = cost.add(item.fillUp().totalCost());
      if (item.mpg().compareTo(best) > 0) {
        best = item.mpg();
      }
      if (item.mpg().compareTo(worst) < 0) {
        worst = item.mpg();
      }
    }
    return new TrackedTotals(miles, gallons, cost, best, worst);
  }

  private static BigDecimal weightedAverageMpg(List<ComputedFillUp> tracked, int windowSize) {
    int start = Math.max(0, tracked.size() - windowSize);
    BigDecimal miles = BigDecimal.ZERO;
    BigDecimal gal = BigDecimal.ZERO;
    for (int i = start; i < tracked.size(); i++) {
      ComputedFillUp item = tracked.get(i);
      miles = miles.add(item.derivedDistanceMiles());
      gal = gal.add(item.fillUp().gallons());
    }
    return miles.divide(gal, AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING);
  }

  /**
   * Builds a windowed chart {@link TrendSeries} for a vehicle's computed fill-ups.
   *
   * @param computed chronological computed fill-ups
   * @param metric metric to plot on the Y-axis
   * @param window window filter
   * @param currentYear calendar year used for {@link TrendWindow#THIS_YEAR}
   * @return trend series with min, average, and max summary values
   */
  public static TrendSeries buildTrendSeries(
      List<ComputedFillUp> computed, TrendMetric metric, TrendWindow window, int currentYear) {
    Objects.requireNonNull(metric, "metric");
    Objects.requireNonNull(window, "window");
    List<WindowItem> filtered = applyWindow(extractItems(computed, metric), window, currentYear);
    if (filtered.isEmpty()) {
      return new TrendSeries(metric, window, List.of(), null, null, null);
    }
    List<TrendPoint> points = new ArrayList<>(filtered.size());
    BigDecimal min = filtered.get(0).point().value();
    BigDecimal max = filtered.get(0).point().value();
    for (WindowItem item : filtered) {
      TrendPoint pt = item.point();
      points.add(pt);
      if (pt.value().compareTo(min) < 0) {
        min = pt.value();
      }
      if (pt.value().compareTo(max) > 0) {
        max = pt.value();
      }
    }
    BigDecimal avg = computeWeightedAverage(filtered, metric);
    return new TrendSeries(metric, window, List.copyOf(points), min, avg, max);
  }

  private static BigDecimal computeWeightedAverage(List<WindowItem> items, TrendMetric metric) {
    BigDecimal numerator = BigDecimal.ZERO;
    BigDecimal denominator = BigDecimal.ZERO;
    for (WindowItem item : items) {
      ComputedFillUp entry = item.entry();
      switch (metric) {
        case MPG -> {
          numerator = numerator.add(entry.derivedDistanceMiles());
          denominator = denominator.add(entry.fillUp().gallons());
        }
        case PRICE_PER_GALLON -> {
          numerator = numerator.add(entry.fillUp().totalCost());
          denominator = denominator.add(entry.fillUp().gallons());
        }
        case COST_PER_MILE -> {
          numerator = numerator.add(entry.fillUp().totalCost());
          denominator = denominator.add(entry.derivedDistanceMiles());
        }
      }
    }
    return denominator.compareTo(BigDecimal.ZERO) > 0
        ? numerator.divide(denominator, AppConstants.DERIVED_METRIC_SCALE, AppConstants.ROUNDING)
        : null;
  }

  private static List<WindowItem> extractItems(List<ComputedFillUp> computed, TrendMetric metric) {
    if (computed == null || computed.isEmpty()) {
      return List.of();
    }
    List<WindowItem> items = new ArrayList<>();
    for (ComputedFillUp entry : computed) {
      BigDecimal val = extractMetricValue(entry, metric);
      if (val != null) {
        TrendPoint pt =
            new TrendPoint(
                entry.fillUp().date(), SHORT_DATE_FMT.format(entry.fillUp().date()), val);
        items.add(new WindowItem(pt, entry));
      }
    }
    return items;
  }

  private static BigDecimal extractMetricValue(ComputedFillUp entry, TrendMetric metric) {
    return switch (metric) {
      case MPG -> entry.mpg();
      case PRICE_PER_GALLON ->
          entry.fillUp().pricePerGallon().compareTo(BigDecimal.ZERO) > 0
              ? entry.fillUp().pricePerGallon()
              : null;
      case COST_PER_MILE -> entry.costPerMile();
    };
  }

  private static List<WindowItem> applyWindow(
      List<WindowItem> items, TrendWindow window, int currentYear) {
    return switch (window) {
      case LAST_10 -> tail(items, LAST_10_LIMIT);
      case LAST_25 -> tail(items, LAST_25_LIMIT);
      case THIS_YEAR ->
          Collections.unmodifiableList(
              items.stream()
                  .filter(i -> i.point().date().getYear() == currentYear)
                  .collect(Collectors.toList()));
      case ALL_TIME -> List.copyOf(items);
    };
  }

  private static List<WindowItem> tail(List<WindowItem> items, int limit) {
    int start = Math.max(0, items.size() - limit);
    return List.copyOf(items.subList(start, items.size()));
  }

  private record WindowItem(TrendPoint point, ComputedFillUp entry) {}

  private record TrackedTotals(
      BigDecimal miles,
      BigDecimal gallons,
      BigDecimal cost,
      BigDecimal bestMpg,
      BigDecimal worstMpg) {}
}
