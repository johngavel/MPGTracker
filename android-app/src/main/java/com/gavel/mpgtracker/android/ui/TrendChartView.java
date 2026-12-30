/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.TrendMetric;
import com.gavel.mpgtracker.core.model.TrendPoint;
import com.gavel.mpgtracker.core.model.TrendSeries;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Offline custom Canvas line chart supporting single-vehicle trends (with dashed average line) and
 * multi-vehicle overlaid comparisons on a shared date timeline ({@code REQ-2.4.2}).
 */
public final class TrendChartView extends View {

  private static final int CHART_HEIGHT_DP = 240;
  private static final int LEFT_PAD_DP = 52;
  private static final int RIGHT_PAD_DP = 16;
  private static final int TOP_PAD_DP = 18;
  private static final int BOTTOM_PAD_DP = 28;
  private static final float LINE_STROKE_DP = 2.5f;
  private static final float POINT_RADIUS_DP = 4f;
  private static final float DASH_PX = 10f;
  private static final float TEXT_SP = 11f;
  private static final float LABEL_LEFT_PX = 4f;
  private static final float LABEL_BOTTOM_PX = 6f;
  private static final float MIN_RANGE = 0.01f;
  private static final float RANGE_PADDING_RATIO = 0.1f;
  private static final DateTimeFormatter SHORT_DATE_FMT =
      DateTimeFormatter.ofPattern("MMM d", Locale.US);

  /**
   * Single vehicle's series and assigned stroke/point color.
   *
   * @param label vehicle nickname
   * @param series plottable trend series
   * @param color ARGB line and marker color
   */
  public record SeriesEntry(String label, TrendSeries series, int color) {}

  private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint avgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path linePath = new Path();
  private final ChartBounds bounds = new ChartBounds();
  private List<SeriesEntry> entries = List.of();
  private String minYText = "";
  private String maxYText = "";
  private String firstDateText = "";
  private String lastDateText = "";
  private float dataYMin;
  private float dataYMax;
  private long minEpochDay;
  private long maxEpochDay;

  /**
   * Creates a Canvas-backed trend chart view.
   *
   * @param context Android context
   */
  public TrendChartView(Context context) {
    super(context);
    float density = context.getResources().getDisplayMetrics().density;
    int muted = ContextCompat.getColor(context, R.color.text_muted);
    int border = ContextCompat.getColor(context, R.color.card_border);

    linePaint.setStyle(Paint.Style.STROKE);
    linePaint.setStrokeWidth(LINE_STROKE_DP * density);
    pointPaint.setStyle(Paint.Style.FILL);

    avgPaint.setStyle(Paint.Style.STROKE);
    avgPaint.setStrokeWidth(density);
    avgPaint.setColor(muted);
    avgPaint.setPathEffect(new DashPathEffect(new float[] {DASH_PX, DASH_PX}, 0f));

    gridPaint.setStyle(Paint.Style.STROKE);
    gridPaint.setStrokeWidth(density);
    gridPaint.setColor(border);

    labelPaint.setColor(muted);
    labelPaint.setTextSize(TEXT_SP * density);
  }

  /**
   * Updates the chart with one or more overlaid vehicle series and precomputes axis ranges.
   *
   * @param seriesEntries plottable vehicle series list
   */
  public void setSeriesEntries(List<SeriesEntry> seriesEntries) {
    this.entries = seriesEntries == null ? List.of() : List.copyOf(seriesEntries);
    precomputeRanges();
    if (entries.isEmpty()) {
      setContentDescription(null);
    } else {
      StringBuilder labels = new StringBuilder();
      for (int i = 0; i < entries.size(); i++) {
        if (i > 0) {
          labels.append(", ");
        }
        labels.append(entries.get(i).label());
      }
      setContentDescription(
          getContext()
              .getString(
                  R.string.trends_chart_content_desc,
                  entries.get(0).series().metric().displayLabel(),
                  labels.toString()));
    }
    invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    int desiredH = UiHelper.dp(getContext(), CHART_HEIGHT_DP);
    int w = resolveSize(getSuggestedMinimumWidth(), widthMeasureSpec);
    int h = resolveSize(desiredH, heightMeasureSpec);
    setMeasuredDimension(w, h);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    if (entries.isEmpty()) {
      return;
    }
    float left = UiHelper.dp(getContext(), LEFT_PAD_DP);
    float right = getWidth() - UiHelper.dp(getContext(), RIGHT_PAD_DP);
    float top = UiHelper.dp(getContext(), TOP_PAD_DP);
    float bottom = getHeight() - UiHelper.dp(getContext(), BOTTOM_PAD_DP);
    if (right <= left || bottom <= top) {
      return;
    }
    bounds.setX(left, right);
    bounds.setY(top, bottom, dataYMin, dataYMax);

    drawGridAndLabels(canvas);
    if (entries.size() == 1) {
      drawSingleAverageLine(canvas, entries.get(0).series());
    }
    for (SeriesEntry entry : entries) {
      drawSeries(canvas, entry);
    }
  }

  private void precomputeRanges() {
    if (entries.isEmpty()) {
      return;
    }
    float minVal = Float.MAX_VALUE;
    float maxVal = -Float.MAX_VALUE;
    long minDay = Long.MAX_VALUE;
    long maxDay = Long.MIN_VALUE;
    for (SeriesEntry entry : entries) {
      for (TrendPoint pt : entry.series().points()) {
        float v = pt.value().floatValue();
        minVal = Math.min(minVal, v);
        maxVal = Math.max(maxVal, v);
        long day = pt.date().toEpochDay();
        minDay = Math.min(minDay, day);
        maxDay = Math.max(maxDay, day);
      }
    }
    float span = Math.max(MIN_RANGE, maxVal - minVal);
    this.dataYMin = Math.max(0f, minVal - span * RANGE_PADDING_RATIO);
    this.dataYMax = maxVal + span * RANGE_PADDING_RATIO;
    this.minEpochDay = minDay;
    this.maxEpochDay = maxDay;
    TrendMetric metric = entries.get(0).series().metric();
    this.minYText = formatAxisValue(dataYMin, metric);
    this.maxYText = formatAxisValue(dataYMax, metric);
    this.firstDateText = SHORT_DATE_FMT.format(LocalDate.ofEpochDay(minDay));
    this.lastDateText = SHORT_DATE_FMT.format(LocalDate.ofEpochDay(maxDay));
  }

  private void drawGridAndLabels(Canvas canvas) {
    canvas.drawLine(bounds.left, bounds.top, bounds.right, bounds.top, gridPaint);
    canvas.drawLine(bounds.left, bounds.bottom, bounds.right, bounds.bottom, gridPaint);
    canvas.drawText(
        maxYText, LABEL_LEFT_PX, bounds.top + labelPaint.getTextSize() / 2f, labelPaint);
    canvas.drawText(minYText, LABEL_LEFT_PX, bounds.bottom, labelPaint);

    float xLabelY = getHeight() - LABEL_BOTTOM_PX;
    canvas.drawText(firstDateText, bounds.left, xLabelY, labelPaint);
    float lastW = labelPaint.measureText(lastDateText);
    canvas.drawText(lastDateText, Math.max(bounds.left, bounds.right - lastW), xLabelY, labelPaint);
  }

  private void drawSingleAverageLine(Canvas canvas, TrendSeries series) {
    if (series.averageValue() == null) {
      return;
    }
    float avgY = bounds.mapY(series.averageValue().floatValue());
    canvas.drawLine(bounds.left, avgY, bounds.right, avgY, avgPaint);
  }

  private void drawSeries(Canvas canvas, SeriesEntry entry) {
    List<TrendPoint> pts = entry.series().points();
    if (pts.size() < 2) {
      return;
    }
    linePaint.setColor(entry.color());
    pointPaint.setColor(entry.color());
    float radius = POINT_RADIUS_DP * getResources().getDisplayMetrics().density;
    linePath.reset();
    for (int i = 0; i < pts.size(); i++) {
      float x = mapX(pts.get(i).date(), i, pts.size());
      float y = bounds.mapY(pts.get(i).value().floatValue());
      if (i == 0) {
        linePath.moveTo(x, y);
      } else {
        linePath.lineTo(x, y);
      }
    }
    canvas.drawPath(linePath, linePaint);
    for (int i = 0; i < pts.size(); i++) {
      float x = mapX(pts.get(i).date(), i, pts.size());
      float y = bounds.mapY(pts.get(i).value().floatValue());
      canvas.drawCircle(x, y, radius, pointPaint);
    }
  }

  private float mapX(LocalDate date, int index, int count) {
    long daySpan = maxEpochDay - minEpochDay;
    if (daySpan <= 0) {
      int denom = Math.max(1, count - 1);
      return bounds.left + ((bounds.right - bounds.left) * index) / denom;
    }
    float fraction = (float) (date.toEpochDay() - minEpochDay) / (float) daySpan;
    return bounds.left + fraction * (bounds.right - bounds.left);
  }

  private static String formatAxisValue(float value, TrendMetric metric) {
    BigDecimal bd = BigDecimal.valueOf(value);
    return switch (metric) {
      case MPG -> UiHelper.formatMpg(bd);
      case PRICE_PER_GALLON -> UiHelper.formatPpg(bd);
      case COST_PER_MILE -> UiHelper.formatCostPerMile(bd);
    };
  }

  private static final class ChartBounds {
    float left;
    float right;
    float top;
    float bottom;
    float yMin;
    float yMax;

    void setX(float leftVal, float rightVal) {
      this.left = leftVal;
      this.right = rightVal;
    }

    void setY(float topVal, float bottomVal, float yMinVal, float yMaxVal) {
      this.top = topVal;
      this.bottom = bottomVal;
      this.yMin = yMinVal;
      this.yMax = yMaxVal;
    }

    float mapY(float value) {
      float fraction = (value - yMin) / Math.max(MIN_RANGE, yMax - yMin);
      return bottom - fraction * (bottom - top);
    }
  }
}
