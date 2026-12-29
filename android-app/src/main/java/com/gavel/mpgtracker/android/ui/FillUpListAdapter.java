/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.FillUp;
import com.gavel.mpgtracker.core.model.FuelGrade;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Sectioned list adapter grouping fill-ups by Month &amp; Year ({@code REQ-2.3.3}). */
public final class FillUpListAdapter extends BaseAdapter {

  private static final int TYPE_HEADER = 0;
  private static final int TYPE_ITEM = 1;
  private static final int VIEW_TYPE_COUNT = 2;
  private static final DateTimeFormatter MONTH_YEAR_FMT =
      DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US);

  /** Callback invoked when the user taps a fill-up row to edit or delete it. */
  public interface FillUpClickListener {
    /**
     * Handles tap on a computed fill-up row.
     *
     * @param entry tapped fill-up entry
     */
    void onFillUpClicked(ComputedFillUp entry);
  }

  private final Context context;
  private final LayoutInflater inflater;
  private final FillUpClickListener clickListener;
  private final List<Row> rows = new ArrayList<>();

  /**
   * Creates a sectioned adapter for fill-up history rows.
   *
   * @param context Android context
   * @param clickListener row tap callback
   */
  public FillUpListAdapter(Context context, FillUpClickListener clickListener) {
    this.context = context;
    this.inflater = LayoutInflater.from(context);
    this.clickListener = clickListener;
  }

  /**
   * Rebuilds month/year sections from reverse-chronological fill-ups.
   *
   * @param entries newest-first computed fill-ups
   */
  public void setEntries(List<ComputedFillUp> entries) {
    rows.clear();
    Map<String, List<ComputedFillUp>> grouped = new LinkedHashMap<>();
    for (ComputedFillUp entry : entries) {
      String section = MONTH_YEAR_FMT.format(entry.fillUp().date());
      grouped.computeIfAbsent(section, k -> new ArrayList<>()).add(entry);
    }
    for (Map.Entry<String, List<ComputedFillUp>> group : grouped.entrySet()) {
      rows.add(new Row(TYPE_HEADER, group.getKey(), group.getValue().size(), null));
      for (ComputedFillUp entry : group.getValue()) {
        rows.add(new Row(TYPE_ITEM, null, 0, entry));
      }
    }
    notifyDataSetChanged();
  }

  @Override
  public int getCount() {
    return rows.size();
  }

  @Override
  public Object getItem(int position) {
    return rows.get(position);
  }

  @Override
  public long getItemId(int position) {
    return position;
  }

  @Override
  public int getViewTypeCount() {
    return VIEW_TYPE_COUNT;
  }

  @Override
  public int getItemViewType(int position) {
    return rows.get(position).type;
  }

  @Override
  public boolean isEnabled(int position) {
    return rows.get(position).type == TYPE_ITEM;
  }

  @Override
  public View getView(int position, View convertView, ViewGroup parent) {
    Row row = rows.get(position);
    if (row.type == TYPE_HEADER) {
      View view =
          convertView != null
              ? convertView
              : inflater.inflate(R.layout.item_section_header, parent, false);
      ((TextView) view.findViewById(R.id.text_section_title)).setText(row.headerTitle);
      ((TextView) view.findViewById(R.id.text_section_count))
          .setText(String.valueOf(row.headerCount));
      return view;
    }
    View view =
        convertView != null ? convertView : inflater.inflate(R.layout.item_list_row, parent, false);
    bindFillUpRow(view, row.entry);
    return view;
  }

  private void bindFillUpRow(View view, ComputedFillUp entry) {
    FillUp f = entry.fillUp();
    TextView title = view.findViewById(R.id.text_item_title);
    TextView subtitle = view.findViewById(R.id.text_item_subtitle);
    TextView tag = view.findViewById(R.id.text_item_tag);

    String titleText = LogFormWidgets.formatDisplayDate(f.date());
    if (!f.station().isEmpty()) {
      titleText = titleText + " · " + f.station();
    }
    title.setText(titleText);

    StringBuilder sub = new StringBuilder();
    if (entry.derivedDistanceMiles() != null) {
      sub.append(UiHelper.formatMiles(entry.derivedDistanceMiles())).append(" mi · ");
    } else if (f.odometerMiles() != null) {
      sub.append("Odo ").append(UiHelper.formatMiles(f.odometerMiles())).append(" · ");
    }
    sub.append(f.gallons().toPlainString())
        .append(" gal · ")
        .append(UiHelper.formatPpg(f.pricePerGallon()))
        .append("/g · ")
        .append(UiHelper.formatUsd(f.totalCost()));
    if (f.fuelGrade() != FuelGrade.UNSPECIFIED) {
      sub.append(" · ").append(f.fuelGrade().displayLabel());
    }
    subtitle.setText(sub.toString());

    tag.setText(
        entry.baseline()
            ? context.getString(R.string.history_baseline_badge)
            : context.getString(R.string.history_mpg_badge, UiHelper.formatMpg(entry.mpg())));
    view.setOnClickListener(v -> clickListener.onFillUpClicked(entry));
  }

  private record Row(int type, String headerTitle, int headerCount, ComputedFillUp entry) {}
}
