/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.TrendMetric;
import com.gavel.mpgtracker.core.model.TrendSeries;
import com.gavel.mpgtracker.core.model.TrendWindow;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.google.android.material.button.MaterialButton;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * Trends tab displaying separate offline MPG/cost charts per vehicle with vehicle, metric, and
 * window filters ({@code REQ-2.4.2}).
 */
public final class TrendsTabView {

  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 8;
  private static final int CHIP_PAD_DP = 4;
  private static final int STROKE_DP = 1;
  private static final int MIN_TOUCH_DP = 48;

  private final Context context;
  private final MPGTrackerApp app;
  private final ScrollView root;
  private final LinearLayout vehicleFilterRow;
  private final LinearLayout metricRow;
  private final LinearLayout windowRow;
  private final LinearLayout chartsContainer;
  private String selectedVehicleId;
  private TrendMetric selectedMetric = TrendMetric.MPG;
  private TrendWindow selectedWindow = TrendWindow.LAST_10;

  /**
   * Builds the Trends tab view.
   *
   * @param context Android context
   * @param app application service container
   */
  public TrendsTabView(Context context, MPGTrackerApp app) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);

    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, OUTER_PAD_DP);
    column.setPadding(pad, pad, pad, pad);

    this.vehicleFilterRow = new LinearLayout(context);
    HorizontalScrollView vehicleScroll = LogFormWidgets.createVehicleBar(context, vehicleFilterRow);
    column.addView(vehicleScroll);

    this.metricRow = createHorizontalRow(GAP_DP / 2);
    this.windowRow = createHorizontalRow(GAP_DP / 2);
    this.chartsContainer = new LinearLayout(context);
    chartsContainer.setOrientation(LinearLayout.VERTICAL);
    column.addView(metricRow);
    column.addView(windowRow);
    column.addView(chartsContainer);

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

  /** Re-renders vehicle filter buttons, metric/window filters, and per-vehicle chart cards. */
  public void render() {
    chartsContainer.removeAllViews();
    renderMetricButtons();
    renderWindowButtons();
    try {
      List<Vehicle> vehicles = app.vehicleService().listActive();
      if (selectedVehicleId != null
          && vehicles.stream().noneMatch(v -> v.id().equals(selectedVehicleId))) {
        selectedVehicleId = null;
      }
      renderVehicleFilterButtons(vehicles);
      if (vehicles.isEmpty()) {
        addEmptyCard(null);
        return;
      }
      for (Vehicle vehicle : vehicles) {
        if (selectedVehicleId == null || vehicle.id().equals(selectedVehicleId)) {
          addVehicleTrendCard(vehicle);
        }
      }
    } catch (IOException ex) {
      app.logManager().log("ERROR", "TrendsTabView render failed: " + ex.getMessage());
    }
  }

  private void renderVehicleFilterButtons(List<Vehicle> vehicles) {
    vehicleFilterRow.removeAllViews();
    MaterialButton allBtn =
        createPillButton(context.getString(R.string.trends_filter_all), selectedVehicleId == null);
    allBtn.setOnClickListener(
        v -> {
          selectedVehicleId = null;
          render();
        });
    vehicleFilterRow.addView(allBtn, wrapRightMarginLp());

    for (Vehicle vehicle : vehicles) {
      boolean active = vehicle.id().equals(selectedVehicleId);
      MaterialButton btn = createPillButton(vehicle.nickname(), active);
      btn.setOnClickListener(
          v -> {
            selectedVehicleId = vehicle.id();
            render();
          });
      vehicleFilterRow.addView(btn, wrapRightMarginLp());
    }
  }

  private void renderMetricButtons() {
    metricRow.removeAllViews();
    for (TrendMetric metric : TrendMetric.values()) {
      MaterialButton btn = createPillButton(metric.displayLabel(), metric == selectedMetric);
      btn.setOnClickListener(
          v -> {
            selectedMetric = metric;
            render();
          });
      metricRow.addView(btn, equalWeightLp());
    }
  }

  private void renderWindowButtons() {
    windowRow.removeAllViews();
    for (TrendWindow window : TrendWindow.values()) {
      MaterialButton btn = createPillButton(window.displayLabel(), window == selectedWindow);
      btn.setOnClickListener(
          v -> {
            selectedWindow = window;
            render();
          });
      windowRow.addView(btn, equalWeightLp());
    }
  }

  private void addVehicleTrendCard(Vehicle vehicle) throws IOException {
    TrendSeries series =
        app.fillUpService().trendForVehicle(vehicle.id(), selectedMetric, selectedWindow);
    if (series.points().size() < 2) {
      addEmptyCard(vehicle.nickname());
      return;
    }
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    card.addView(UiHelper.createHeading(context, vehicle.nickname()));
    card.addView(
        UiHelper.createMuted(
            context,
            context.getString(
                R.string.trends_summary,
                formatMetric(series.minValue()),
                formatMetric(series.averageValue()),
                formatMetric(series.maxValue()))));
    TrendChartView chart = new TrendChartView(context);
    chart.setSeries(series);
    card.addView(chart);
    chartsContainer.addView(card);
  }

  private void addEmptyCard(String vehicleNickname) {
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    String heading =
        vehicleNickname == null
            ? context.getString(R.string.trends_empty_title)
            : vehicleNickname + " · " + context.getString(R.string.trends_empty_title);
    card.addView(UiHelper.createHeading(context, heading));
    card.addView(UiHelper.createMuted(context, context.getString(R.string.trends_empty_subtitle)));
    chartsContainer.addView(card);
  }

  private LinearLayout createHorizontalRow(int topMarginDp) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = UiHelper.dp(context, topMarginDp);
    row.setLayoutParams(lp);
    return row;
  }

  private MaterialButton createPillButton(String label, boolean selected) {
    int accent = ContextCompat.getColor(context, R.color.accent);
    int cardBg = ContextCompat.getColor(context, R.color.card_bg);
    int border = ContextCompat.getColor(context, R.color.card_border);
    int textPrimary = ContextCompat.getColor(context, R.color.text_primary);

    MaterialButton btn = new MaterialButton(context);
    btn.setText(label);
    btn.setSelected(selected);
    btn.setMinHeight(UiHelper.dp(context, MIN_TOUCH_DP));
    btn.setBackgroundTintList(ColorStateList.valueOf(selected ? accent : cardBg));
    btn.setTextColor(selected ? Color.WHITE : textPrimary);
    btn.setStrokeColor(ColorStateList.valueOf(selected ? accent : border));
    btn.setStrokeWidth(UiHelper.dp(context, STROKE_DP));
    btn.setPadding(UiHelper.dp(context, CHIP_PAD_DP), 0, UiHelper.dp(context, CHIP_PAD_DP), 0);
    return btn;
  }

  private LinearLayout.LayoutParams wrapRightMarginLp() {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.rightMargin = UiHelper.dp(context, GAP_DP);
    return lp;
  }

  private LinearLayout.LayoutParams equalWeightLp() {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    lp.rightMargin = UiHelper.dp(context, CHIP_PAD_DP);
    return lp;
  }

  private String formatMetric(BigDecimal value) {
    return switch (selectedMetric) {
      case MPG -> UiHelper.formatMpg(value) + " MPG";
      case PRICE_PER_GALLON -> UiHelper.formatPpg(value);
      case COST_PER_MILE -> UiHelper.formatCostPerMile(value) + "/mi";
    };
  }
}
