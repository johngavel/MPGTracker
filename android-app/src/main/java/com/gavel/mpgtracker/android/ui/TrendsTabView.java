/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Trends tab displaying either a single overlaid multi-vehicle comparison chart (when {@code All}
 * is selected) or an individual vehicle's trend chart ({@code REQ-2.4.2}).
 */
public final class TrendsTabView {

  private static final String STATE_VEHICLE = "trends_vehicle";
  private static final String STATE_METRIC = "trends_metric";
  private static final String STATE_WINDOW = "trends_window";
  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 8;
  private static final int CHIP_PAD_DP = 4;
  private static final int STROKE_DP = 1;
  private static final int MIN_TOUCH_DP = 48;
  private static final int LEGEND_SP = 12;
  private static final int[] SERIES_COLOR_RES = {
    R.color.chart_series_0,
    R.color.chart_series_1,
    R.color.chart_series_2,
    R.color.chart_series_3,
    R.color.chart_series_4,
    R.color.chart_series_5
  };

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

  /**
   * Saves selected Trends filters across configuration changes.
   *
   * @param outState activity state bundle
   */
  public void saveState(Bundle outState) {
    outState.putString(STATE_VEHICLE, selectedVehicleId);
    outState.putString(STATE_METRIC, selectedMetric.name());
    outState.putString(STATE_WINDOW, selectedWindow.name());
  }

  /**
   * Restores selected Trends filters after configuration changes.
   *
   * @param savedState activity state bundle
   */
  public void restoreState(Bundle savedState) {
    if (savedState == null) {
      return;
    }
    selectedVehicleId = savedState.getString(STATE_VEHICLE, null);
    String metricName = savedState.getString(STATE_METRIC, null);
    if (metricName != null) {
      selectedMetric = TrendMetric.valueOf(metricName);
    }
    String windowName = savedState.getString(STATE_WINDOW, null);
    if (windowName != null) {
      selectedWindow = TrendWindow.valueOf(windowName);
    }
  }

  /** Re-renders vehicle/metric/window filter buttons and the overlaid or filtered chart card. */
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
      List<TrendChartView.SeriesEntry> plotted = collectPlottableSeries(vehicles);
      if (plotted.isEmpty()) {
        addEmptyCard();
      } else {
        addChartCard(plotted);
      }
    } catch (IOException ex) {
      app.logManager().log("ERROR", "TrendsTabView render failed: " + ex.getMessage());
    }
  }

  private List<TrendChartView.SeriesEntry> collectPlottableSeries(List<Vehicle> vehicles)
      throws IOException {
    Map<String, TrendSeries> seriesByVehicle =
        app.fillUpService().trendsByVehicle(selectedMetric, selectedWindow);
    List<TrendChartView.SeriesEntry> result = new ArrayList<>();
    for (int i = 0; i < vehicles.size(); i++) {
      Vehicle vehicle = vehicles.get(i);
      if (selectedVehicleId != null && !vehicle.id().equals(selectedVehicleId)) {
        continue;
      }
      TrendSeries series = seriesByVehicle.get(vehicle.id());
      if (series != null && series.points().size() >= 2) {
        result.add(new TrendChartView.SeriesEntry(vehicle.nickname(), series, colorForIndex(i)));
      }
    }
    return result;
  }

  private void addChartCard(List<TrendChartView.SeriesEntry> plotted) {
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    if (plotted.size() == 1) {
      TrendChartView.SeriesEntry single = plotted.get(0);
      card.addView(UiHelper.createHeading(context, single.label()));
      card.addView(
          UiHelper.createMuted(
              context,
              context.getString(
                  R.string.trends_summary,
                  formatMetric(single.series().minValue()),
                  formatMetric(single.series().averageValue()),
                  formatMetric(single.series().maxValue()))));
    } else {
      for (TrendChartView.SeriesEntry entry : plotted) {
        card.addView(buildLegendRow(entry));
      }
    }
    TrendChartView chart = new TrendChartView(context);
    chart.setSeriesEntries(plotted);
    card.addView(chart);
    chartsContainer.addView(card);
  }

  private TextView buildLegendRow(TrendChartView.SeriesEntry entry) {
    TextView tv = new TextView(context);
    tv.setText(
        context.getString(
            R.string.trends_legend_item,
            entry.label(),
            formatMetric(entry.series().averageValue()),
            formatCompactNumber(entry.series().minValue()),
            formatCompactNumber(entry.series().maxValue())));
    tv.setTextSize(LEGEND_SP);
    tv.setTextColor(entry.color());
    tv.setTypeface(tv.getTypeface(), Typeface.BOLD);
    tv.setPadding(0, 0, 0, UiHelper.dp(context, CHIP_PAD_DP));
    return tv;
  }

  private String formatCompactNumber(BigDecimal value) {
    return switch (selectedMetric) {
      case MPG -> UiHelper.formatMpg(value);
      case PRICE_PER_GALLON -> UiHelper.formatPpg(value);
      case COST_PER_MILE -> UiHelper.formatCostPerMile(value);
    };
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
    TrendMetric[] metrics = TrendMetric.values();
    for (int i = 0; i < metrics.length; i++) {
      TrendMetric metric = metrics[i];
      MaterialButton btn = createPillButton(metric.displayLabel(), metric == selectedMetric);
      btn.setOnClickListener(
          v -> {
            selectedMetric = metric;
            render();
          });
      metricRow.addView(btn, equalWeightLp(i == metrics.length - 1));
    }
  }

  private void renderWindowButtons() {
    windowRow.removeAllViews();
    TrendWindow[] windows = TrendWindow.values();
    for (int i = 0; i < windows.length; i++) {
      TrendWindow window = windows[i];
      MaterialButton btn = createPillButton(window.displayLabel(), window == selectedWindow);
      btn.setOnClickListener(
          v -> {
            selectedWindow = window;
            render();
          });
      windowRow.addView(btn, equalWeightLp(i == windows.length - 1));
    }
  }

  private void addEmptyCard() {
    LinearLayout card = UiHelper.createCard(context, GAP_DP);
    card.addView(UiHelper.createHeading(context, context.getString(R.string.trends_empty_title)));
    card.addView(UiHelper.createMuted(context, context.getString(R.string.trends_empty_subtitle)));
    chartsContainer.addView(card);
  }

  private int colorForIndex(int index) {
    int colorRes = SERIES_COLOR_RES[index % SERIES_COLOR_RES.length];
    return ContextCompat.getColor(context, colorRes);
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

  private LinearLayout.LayoutParams equalWeightLp(boolean isLast) {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    if (!isLast) {
      lp.rightMargin = UiHelper.dp(context, CHIP_PAD_DP);
    }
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
