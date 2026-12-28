/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.core.model.SampleItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Multi-view-type ListAdapter binding reusable section headers and item card rows via DiffUtil. */
public final class SectionListAdapter
    extends ListAdapter<SectionListAdapter.ListEntry, RecyclerView.ViewHolder> {

  private static final int TYPE_HEADER = 0;
  private static final int TYPE_ROW = 1;

  /** Callback invoked when a user taps the completion button on a row. */
  public interface OnItemToggleListener {
    void onToggle(SampleItem item);
  }

  record ListEntry(String sectionTitle, int sectionCount, SampleItem item) {
    static ListEntry header(String title, int count) {
      return new ListEntry(title, count, null);
    }

    static ListEntry row(SampleItem item) {
      return new ListEntry(null, 0, item);
    }

    boolean isHeader() {
      return item == null;
    }
  }

  private static final DiffUtil.ItemCallback<ListEntry> DIFF_CALLBACK =
      new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull ListEntry oldEntry, @NonNull ListEntry newEntry) {
          if (oldEntry.isHeader() && newEntry.isHeader()) {
            return oldEntry.sectionTitle().equals(newEntry.sectionTitle());
          }
          if (!oldEntry.isHeader() && !newEntry.isHeader()) {
            return oldEntry.item().id().equals(newEntry.item().id());
          }
          return false;
        }

        @Override
        public boolean areContentsTheSame(
            @NonNull ListEntry oldEntry, @NonNull ListEntry newEntry) {
          return oldEntry.equals(newEntry);
        }
      };

  private final OnItemToggleListener toggleListener;

  public SectionListAdapter(OnItemToggleListener toggleListener) {
    super(DIFF_CALLBACK);
    this.toggleListener = toggleListener;
  }

  public void submitItems(List<SampleItem> items) {
    List<ListEntry> entries = new ArrayList<>();
    Map<String, List<SampleItem>> grouped = new LinkedHashMap<>();
    for (SampleItem item : items) {
      grouped.computeIfAbsent(item.section(), k -> new ArrayList<>()).add(item);
    }
    for (Map.Entry<String, List<SampleItem>> section : grouped.entrySet()) {
      entries.add(ListEntry.header(section.getKey(), section.getValue().size()));
      for (SampleItem item : section.getValue()) {
        entries.add(ListEntry.row(item));
      }
    }
    submitList(entries);
  }

  @Override
  public int getItemViewType(int position) {
    return getItem(position).isHeader() ? TYPE_HEADER : TYPE_ROW;
  }

  @NonNull
  @Override
  public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    LayoutInflater inflater = LayoutInflater.from(parent.getContext());
    if (viewType == TYPE_HEADER) {
      View view = inflater.inflate(R.layout.item_section_header, parent, false);
      return new HeaderHolder(view);
    }
    View view = inflater.inflate(R.layout.item_list_row, parent, false);
    return new RowHolder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
    ListEntry entry = getItem(position);
    if (holder instanceof HeaderHolder header && entry.isHeader()) {
      header.title.setText(entry.sectionTitle());
      header.count.setText(String.valueOf(entry.sectionCount()));
      return;
    }
    if (holder instanceof RowHolder row && !entry.isHeader()) {
      bindRow(row, entry.item());
    }
  }

  private void bindRow(RowHolder row, SampleItem item) {
    Context ctx = row.itemView.getContext();
    row.title.setText(item.title());
    row.subtitle.setText(formatSubtitle(ctx, item));
    row.tag.setText(item.tag());
    styleTagPill(ctx, row.tag, item.completed());
    row.toggle.setImageResource(
        item.completed() ? R.drawable.ic_check_filled : R.drawable.ic_check_circle);
    row.toggle.setOnClickListener(v -> toggleListener.onToggle(item));
  }

  private static String formatSubtitle(Context ctx, SampleItem item) {
    if (item.completed()) {
      return ctx.getString(R.string.items_status_done);
    }
    if (item.dueDate() != null) {
      return ctx.getString(R.string.items_status_due, item.dueDate().toString());
    }
    return ctx.getString(R.string.items_status_undated);
  }

  private static void styleTagPill(Context ctx, TextView tagView, boolean completed) {
    if (completed) {
      GradientDrawable pill = new GradientDrawable();
      pill.setColor(ContextCompat.getColor(ctx, R.color.success_bg));
      pill.setCornerRadius(ctx.getResources().getDimension(R.dimen.pill_corner));
      tagView.setBackground(pill);
      tagView.setTextColor(ContextCompat.getColor(ctx, R.color.success_fg));
    } else {
      tagView.setBackgroundResource(R.drawable.bg_pill);
      tagView.setTextColor(ContextCompat.getColor(ctx, R.color.chip_fg));
    }
  }

  private static final class HeaderHolder extends RecyclerView.ViewHolder {
    final TextView title;
    final TextView count;

    HeaderHolder(View itemView) {
      super(itemView);
      this.title = itemView.findViewById(R.id.text_section_title);
      this.count = itemView.findViewById(R.id.text_section_count);
    }
  }

  private static final class RowHolder extends RecyclerView.ViewHolder {
    final ImageButton toggle;
    final TextView title;
    final TextView subtitle;
    final TextView tag;

    RowHolder(View itemView) {
      super(itemView);
      this.toggle = itemView.findViewById(R.id.button_toggle_item);
      this.title = itemView.findViewById(R.id.text_item_title);
      this.subtitle = itemView.findViewById(R.id.text_item_subtitle);
      this.tag = itemView.findViewById(R.id.text_item_tag);
    }
  }
}
