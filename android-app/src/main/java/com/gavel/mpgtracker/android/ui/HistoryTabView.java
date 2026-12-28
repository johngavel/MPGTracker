/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.ComputedFillUp;
import com.gavel.mpgtracker.core.model.Vehicle;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * History tab displaying reverse-chronological month-grouped fill-ups with direct vehicle nickname
 * selection buttons ({@code REQ-2.3.3}).
 */
public final class HistoryTabView {

  private static final int OUTER_PAD_DP = 14;
  private static final int GAP_DP = 8;

  private final Context context;
  private final MPGTrackerApp app;
  private final LinearLayout root;
  private final LinearLayout vehicleButtonsRow;
  private final HorizontalScrollView vehicleButtonsBar;
  private final LinearLayout emptyCard;
  private final ListView listView;
  private final FillUpListAdapter adapter;

  /**
   * Builds the History tab view.
   *
   * @param context Android context
   * @param app application service container
   * @param onDataMutated callback invoked after editing or deleting a fill-up
   */
  public HistoryTabView(Context context, MPGTrackerApp app, Runnable onDataMutated) {
    this.context = context;
    this.app = app;
    this.root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);
    int pad = UiHelper.dp(context, OUTER_PAD_DP);
    root.setPadding(pad, pad, pad, pad);

    this.vehicleButtonsRow = new LinearLayout(context);
    this.vehicleButtonsBar = LogFormWidgets.createVehicleBar(context, vehicleButtonsRow);
    root.addView(vehicleButtonsBar);

    this.emptyCard = UiHelper.createCard(context, GAP_DP);
    emptyCard.addView(
        UiHelper.createHeading(context, context.getString(R.string.history_empty_title)));
    emptyCard.addView(
        UiHelper.createMuted(context, context.getString(R.string.history_empty_subtitle)));
    root.addView(emptyCard);

    this.adapter =
        new FillUpListAdapter(
            context,
            entry ->
                EditFillUpDialog.show(
                    context,
                    app,
                    entry,
                    () -> {
                      render();
                      onDataMutated.run();
                    }));
    this.listView = new ListView(context);
    listView.setDivider(null);
    listView.setDividerHeight(0);
    listView.setAdapter(adapter);
    LinearLayout.LayoutParams listLp =
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
    listLp.topMargin = UiHelper.dp(context, GAP_DP);
    root.addView(listView, listLp);
  }

  /**
   * Returns the root view of this tab.
   *
   * @return tab root view
   */
  public View view() {
    return root;
  }

  /** Re-renders vehicle nickname buttons and fill-up history for the selected vehicle. */
  public void render() {
    try {
      List<Vehicle> activeList = app.vehicleService().listActive();
      Optional<Vehicle> active = app.vehicleService().getActiveVehicle();
      if (active.isEmpty()) {
        vehicleButtonsBar.setVisibility(View.GONE);
        showEmpty();
        return;
      }
      vehicleButtonsBar.setVisibility(View.VISIBLE);
      LogFormWidgets.populateVehicleButtons(
          context, vehicleButtonsRow, activeList, active.get().id(), this::selectVehicle);

      List<ComputedFillUp> entries = app.fillUpService().listHistoryForVehicle(active.get().id());
      if (entries.isEmpty()) {
        showEmpty();
        return;
      }
      emptyCard.setVisibility(View.GONE);
      listView.setVisibility(View.VISIBLE);
      adapter.setEntries(entries);
    } catch (IOException ex) {
      app.logManager().log("ERROR", "HistoryTabView render failed: " + ex.getMessage());
    }
  }

  private void selectVehicle(Vehicle vehicle) {
    try {
      app.vehicleService().setActiveVehicle(vehicle.id());
      render();
    } catch (IOException ex) {
      app.logManager().log("ERROR", "History vehicle switch failed: " + ex.getMessage());
    }
  }

  private void showEmpty() {
    emptyCard.setVisibility(View.VISIBLE);
    listView.setVisibility(View.GONE);
    adapter.setEntries(List.of());
  }
}
