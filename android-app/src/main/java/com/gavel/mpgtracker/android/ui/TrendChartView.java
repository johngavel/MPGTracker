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
import java.util.List;

/** Offline custom Canvas line chart for MPG and fuel cost trends ({@code REQ-2.4.2}). */
public final class TrendChartView extends View {

  private static final int CHART_HEIGHT_DP = 220;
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

  private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint avgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path linePath = new Path();
  private final ChartBounds bounds = new ChartBounds();
  private TrendSeries series;

  /**
   * Creates a Canvas-backed trend chart view.
   *
   * @param context Android context
   */
  public TrendChartView(Context context) {
    super(context);
    float density = context.getResources().getDisplayMetrics().density;
    int accent = ContextCompat.getColor(context, R.color.accent);
    int muted = ContextCompat.getColor(context, R.color.text_muted);
    int border = ContextCompat.getColor(context, R.color.card_border);

    linePaint.setStyle(Paint.Style.STROKE);
    linePaint.setStrokeWidth(LINE_STROKE_DP * density);
    linePaint.setColor(accent);

    pointPaint.setStyle(Paint.Style.FILL);
    pointPaint.setColor(accent);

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
   * Updates the displayed trend series and requests a redraw.
   *
   * @param series new trend series (nullable)
   */
  public void setSeries(TrendSeries series) {
    this.series = series;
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
    if (series == null || series.points().size() < 2) {
      return;
    }
    List<TrendPoint> pts = series.points();
    float left = UiHelper.dp(getContext(), LEFT_PAD_DP);
    float right = getWidth() - UiHelper.dp(getContext(), RIGHT_PAD_DP);
    float top = UiHelper.dp(getContext(), TOP_PAD_DP);
    float bottom = getHeight() - UiHelper.dp(getContext(), BOTTOM_PAD_DP);
    if (right <= left || bottom <= top) {
      return;
    }
    float minVal = series.minValue().floatValue();
    float maxVal = series.maxValue().floatValue();
    float span = Math.max(MIN_RANGE, maxVal - minVal);
    bounds.setX(left, right);
    bounds.setY(
        top,
        bottom,
        Math.max(0f, minVal - span * RANGE_PADDING_RATIO),
        maxVal + span * RANGE_PADDING_RATIO);

    drawGridAndLabels(canvas, bounds, pts);
    drawAverageLine(canvas, bounds);
    drawSeriesPath(canvas, bounds, pts);
  }

  private void drawGridAndLabels(Canvas canvas, ChartBounds b, List<TrendPoint> pts) {
    canvas.drawLine(b.left, b.top, b.right, b.top, gridPaint);
    canvas.drawLine(b.left, b.bottom, b.right, b.bottom, gridPaint);
    canvas.drawText(
        formatAxisValue(b.yMax), LABEL_LEFT_PX, b.top + labelPaint.getTextSize() / 2f, labelPaint);
    canvas.drawText(formatAxisValue(b.yMin), LABEL_LEFT_PX, b.bottom, labelPaint);

    String firstLabel = pts.get(0).label();
    String lastLabel = pts.get(pts.size() - 1).label();
    float xLabelY = getHeight() - LABEL_BOTTOM_PX;
    canvas.drawText(firstLabel, b.left, xLabelY, labelPaint);
    float lastW = labelPaint.measureText(lastLabel);
    canvas.drawText(lastLabel, Math.max(b.left, b.right - lastW), xLabelY, labelPaint);
  }

  private void drawAverageLine(Canvas canvas, ChartBounds b) {
    if (series.averageValue() == null) {
      return;
    }
    float avgY = b.mapY(series.averageValue().floatValue());
    canvas.drawLine(b.left, avgY, b.right, avgY, avgPaint);
  }

  private void drawSeriesPath(Canvas canvas, ChartBounds b, List<TrendPoint> pts) {
    float radius = POINT_RADIUS_DP * getResources().getDisplayMetrics().density;
    linePath.reset();
    int lastIdx = pts.size() - 1;
    for (int i = 0; i < pts.size(); i++) {
      float x = b.left + ((b.right - b.left) * i) / lastIdx;
      float y = b.mapY(pts.get(i).value().floatValue());
      if (i == 0) {
        linePath.moveTo(x, y);
      } else {
        linePath.lineTo(x, y);
      }
    }
    canvas.drawPath(linePath, linePaint);
    for (int i = 0; i < pts.size(); i++) {
      float x = b.left + ((b.right - b.left) * i) / lastIdx;
      float y = b.mapY(pts.get(i).value().floatValue());
      canvas.drawCircle(x, y, radius, pointPaint);
    }
  }

  private String formatAxisValue(float value) {
    BigDecimal bd = BigDecimal.valueOf(value);
    TrendMetric metric = series.metric();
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
