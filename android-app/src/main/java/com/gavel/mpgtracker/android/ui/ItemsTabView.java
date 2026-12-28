/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.SampleItem;
import com.google.android.material.button.MaterialButton;
import java.io.IOException;
import java.util.List;

/** Starter Items tab displaying sectioned cards in a RecyclerView plus an add-item action. */
public final class ItemsTabView {

  private static final int OUTER_PADDING_DP = 14;
  private static final int LIST_GAP_DP = 8;
  private static final int TITLE_SP = 16;
  private static final int SUBTITLE_SP = 13;

  private final Context context;
  private final MPGTrackerApp app;
  private final LinearLayout root;
  private final RecyclerView recyclerView;
  private final LinearLayout emptyView;
  private final SectionListAdapter adapter;
  private int addedCounter;

  public ItemsTabView(Context context, MPGTrackerApp app) {
    this.context = context;
    this.app = app;
    this.root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);
    int pad = dp(OUTER_PADDING_DP);
    root.setPadding(pad, pad, pad, pad);

    MaterialButton addButton = new MaterialButton(context);
    addButton.setText(R.string.items_add_cta);
    addButton.setOnClickListener(v -> addSampleItem());
    root.addView(
        addButton,
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    this.adapter = new SectionListAdapter(this::toggleItem);
    this.recyclerView = new RecyclerView(context);
    recyclerView.setLayoutManager(new LinearLayoutManager(context));
    recyclerView.setAdapter(adapter);
    LinearLayout.LayoutParams listLp =
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
    listLp.topMargin = dp(LIST_GAP_DP);
    root.addView(recyclerView, listLp);

    this.emptyView = buildEmptyView();
    root.addView(
        emptyView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f));
  }

  public View view() {
    return root;
  }

  public void render() {
    try {
      List<SampleItem> items = app.itemService().listOrSeedItems();
      adapter.submitItems(items);
      boolean empty = items.isEmpty();
      emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
      recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Failed to load items: " + ex.getMessage());
    }
  }

  private void addSampleItem() {
    addedCounter++;
    try {
      app.itemService()
          .addItem(
              context.getString(R.string.items_new_section),
              context.getString(R.string.items_new_title, addedCounter),
              context.getString(R.string.items_new_tag),
              null);
      render();
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Failed to add item: " + ex.getMessage());
    }
  }

  private void toggleItem(SampleItem item) {
    try {
      app.itemService().toggleCompleted(item.id());
      render();
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Failed to toggle item: " + ex.getMessage());
    }
  }

  private LinearLayout buildEmptyView() {
    LinearLayout container = new LinearLayout(context);
    container.setOrientation(LinearLayout.VERTICAL);
    container.setGravity(Gravity.CENTER);
    container.setVisibility(View.GONE);

    TextView title = new TextView(context);
    title.setText(R.string.items_empty_title);
    title.setTextSize(TITLE_SP);
    title.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
    container.addView(title);

    TextView subtitle = new TextView(context);
    subtitle.setText(R.string.items_empty_subtitle);
    subtitle.setTextSize(SUBTITLE_SP);
    subtitle.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
    container.addView(subtitle);
    return container;
  }

  private int dp(int value) {
    return Math.round(value * context.getResources().getDisplayMetrics().density);
  }
}
