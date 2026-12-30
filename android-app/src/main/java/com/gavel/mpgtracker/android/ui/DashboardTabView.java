/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleStats;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Dashboard tab displaying a dedicated summary card for every active vehicle ({@code REQ-2.4.1}).
 */
public final class DashboardTabView {

  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 10;
  private static final int SMALL_GAP_DP = 6;
  private static final int HERO_VALUE_SP = 24;
  private static final int METRIC_VALUE_SP = 15;

  private final Context context;
  private final MPGTrackerApp app;
  private final ScrollView root;
  private final LinearLayout column;

  /**
   * Builds the Dashboard tab view.
   *
   * @param context Android context
   * @param app application service container
   */
  public DashboardTabView(Context context, MPGTrackerApp app) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);
    this.column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, OUTER_PAD_DP);
    column.setPadding(pad, pad, pad, pad);
    root.addView(column);
  }

  /**
   * Returns the root view of this tab.
   *
   * @return tab root view
   */
  public View view() {
    return root;
  }

  /** Re-renders one summary card per active vehicle. */
  public void render() {
    column.removeAllViews();
    try {
      List<Vehicle> vehicles = app.vehicleService().listActive();
      if (vehicles.isEmpty()) {
        addEmptyState();
        return;
      }
      Map<String, VehicleStats> statsByVehicle = app.fillUpService().statsByVehicle();
      for (int i = 0; i < vehicles.size(); i++) {
        Vehicle vehicle = vehicles.get(i);
        VehicleStats stats = statsByVehicle.getOrDefault(vehicle.id(), VehicleStats.empty());
        column.addView(buildVehicleCard(vehicle, stats, i == 0 ? 0 : GAP_DP));
      }
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Dashboard render failed: " + ex.getMessage());
    }
  }

  private void addEmptyState() {
    LinearLayout card = UiHelper.createCard(context, 0);
    card.addView(
        UiHelper.createHeading(context, context.getString(R.string.dashboard_empty_title)));
    card.addView(
        UiHelper.createMuted(context, context.getString(R.string.dashboard_empty_subtitle)));
    column.addView(card);
  }

  private LinearLayout buildVehicleCard(Vehicle vehicle, VehicleStats stats, int topMarginDp) {
    LinearLayout card = UiHelper.createCard(context, topMarginDp);
    card.addView(UiHelper.createHeading(context, vehicle.nickname()));
    String secondary = vehicle.secondaryDescription();
    if (!secondary.isEmpty()) {
      card.addView(UiHelper.createMuted(context, secondary));
    }
    if (stats.fillUpCount() == 0) {
      card.addView(
          UiHelper.createMuted(
              context, context.getString(R.string.log_summary_empty, vehicle.nickname())));
      return card;
    }
    if (stats.trackedFillUpCount() == 0) {
      card.addView(
          UiHelper.createMuted(context, context.getString(R.string.dashboard_baseline_status)));
      addTotalsFooter(card, stats);
      return card;
    }

    card.addView(
        UiHelper.createMuted(context, context.getString(R.string.dashboard_last_fillup_label)));
    TextView hero = new TextView(context);
    hero.setText(
        context.getString(R.string.history_mpg_badge, UiHelper.formatMpg(stats.lastMpg())));
    hero.setTextSize(HERO_VALUE_SP);
    hero.setTextColor(ContextCompat.getColor(context, R.color.accent_text));
    hero.setTypeface(hero.getTypeface(), Typeface.BOLD);
    card.addView(hero);

    String delta =
        UiHelper.formatDisplayedMpgDelta(context, stats.lastMpg(), stats.overallAverageMpg());
    if (!delta.isEmpty()) {
      card.addView(UiHelper.createMuted(context, delta));
    }
    addStatsGrid(card, stats);
    addTotalsFooter(card, stats);
    return card;
  }

  private void addStatsGrid(LinearLayout card, VehicleStats stats) {
    card.addView(
        buildMetricRow(
            R.string.dashboard_overall_mpg_label,
            context.getString(
                R.string.history_mpg_badge, UiHelper.formatMpg(stats.overallAverageMpg())),
            R.string.dashboard_recent_mpg_label,
            context.getString(
                R.string.history_mpg_badge, UiHelper.formatMpg(stats.recentAverageMpg()))));
    String cpmDisplay =
        stats.averageCostPerMile() == null
            ? "—"
            : context.getString(
                R.string.dashboard_cost_mile_value,
                UiHelper.formatCostPerMile(stats.averageCostPerMile()));
    card.addView(
        buildMetricRow(
            R.string.dashboard_best_worst_label,
            UiHelper.formatMpg(stats.bestMpg()) + " / " + UiHelper.formatMpg(stats.worstMpg()),
            R.string.dashboard_cost_mile_label,
            cpmDisplay));
  }

  private void addTotalsFooter(LinearLayout card, VehicleStats stats) {
    TextView ppg =
        UiHelper.createMuted(
            context,
            context.getString(R.string.dashboard_avg_ppg_label)
                + ": "
                + UiHelper.formatPpg(stats.averagePricePerGallon()));
    ppg.setPadding(0, UiHelper.dp(context, SMALL_GAP_DP), 0, 0);
    card.addView(ppg);
    card.addView(
        UiHelper.createMuted(
            context,
            context
                .getResources()
                .getQuantityString(
                    R.plurals.dashboard_totals_body,
                    stats.fillUpCount(),
                    stats.fillUpCount(),
                    UiHelper.formatMiles(stats.totalTrackedMiles()),
                    stats.totalGallons().toPlainString(),
                    UiHelper.formatUsd(stats.totalSpend()))));
  }

  private LinearLayout buildMetricRow(
      int leftLabelRes, String leftVal, int rightLabelRes, String rightVal) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rowLp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    rowLp.topMargin = UiHelper.dp(context, SMALL_GAP_DP);
    row.setLayoutParams(rowLp);

    row.addView(
        buildMetricCell(leftLabelRes, leftVal),
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    row.addView(
        buildMetricCell(rightLabelRes, rightVal),
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    return row;
  }

  private LinearLayout buildMetricCell(int labelRes, String value) {
    LinearLayout cell = new LinearLayout(context);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.addView(UiHelper.createMuted(context, context.getString(labelRes)));
    TextView val = new TextView(context);
    val.setText(value);
    val.setTextSize(METRIC_VALUE_SP);
    val.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    val.setTypeface(val.getTypeface(), Typeface.BOLD);
    cell.addView(val);
    return cell;
  }
}
