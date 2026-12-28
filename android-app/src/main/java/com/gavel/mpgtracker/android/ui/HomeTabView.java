/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.BuildInfo;
import com.gavel.mpgtracker.core.model.SampleItem;
import com.google.android.material.button.MaterialButton;
import java.io.IOException;
import java.util.List;

/** Starter Home tab displaying a welcome card and offline storage status summary. */
public final class HomeTabView {

  private static final int OUTER_PADDING_DP = 16;
  private static final int CARD_PADDING_DP = 16;
  private static final int CARD_GAP_DP = 12;
  private static final int EMBLEM_SIZE_DP = 44;
  private static final int HEADING_SP = 18;
  private static final int BODY_SP = 14;

  private final Context context;
  private final MPGTrackerApp app;
  private final ScrollView root;
  private final TextView statusText;

  public HomeTabView(Context context, MPGTrackerApp app, Runnable onOpenItems) {
    this.context = context;
    this.app = app;
    this.root = new ScrollView(context);
    LinearLayout column = buildColumn();
    column.addView(buildHeroCard(onOpenItems));
    this.statusText = createBodyText("");
    column.addView(buildStatusCard(statusText));
    root.addView(column);
  }

  public View view() {
    return root;
  }

  public void render() {
    int total = 0;
    int completed = 0;
    try {
      List<SampleItem> items = app.itemService().listOrSeedItems();
      total = items.size();
      for (SampleItem item : items) {
        if (item.completed()) {
          completed++;
        }
      }
    } catch (IOException ex) {
      app.logManager().log("ERROR", "Unable to load items for Home tab: " + ex.getMessage());
    }
    statusText.setText(
        context
            .getResources()
            .getQuantityString(
                R.plurals.home_status_summary, total, BuildInfo.version(), total, completed));
  }

  private LinearLayout buildColumn() {
    LinearLayout col = new LinearLayout(context);
    col.setOrientation(LinearLayout.VERTICAL);
    int pad = dp(OUTER_PADDING_DP);
    col.setPadding(pad, pad, pad, pad);
    return col;
  }

  private LinearLayout buildHeroCard(Runnable onOpenItems) {
    LinearLayout card = createCard();
    ImageView emblem = new ImageView(context);
    emblem.setImageResource(R.drawable.ic_brand_emblem);
    emblem.setContentDescription(context.getString(R.string.app_name));
    LinearLayout.LayoutParams iconLp =
        new LinearLayout.LayoutParams(dp(EMBLEM_SIZE_DP), dp(EMBLEM_SIZE_DP));
    iconLp.bottomMargin = dp(CARD_GAP_DP);
    card.addView(emblem, iconLp);

    card.addView(createHeadingText(context.getString(R.string.home_heading)));
    TextView sub = createBodyText(context.getString(R.string.home_subtitle));
    LinearLayout.LayoutParams subLp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    subLp.topMargin = dp(CARD_GAP_DP / 2);
    subLp.bottomMargin = dp(CARD_GAP_DP);
    card.addView(sub, subLp);

    MaterialButton cta = new MaterialButton(context);
    cta.setText(R.string.home_cta_items);
    cta.setOnClickListener(v -> onOpenItems.run());
    card.addView(
        cta,
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return card;
  }

  private LinearLayout buildStatusCard(TextView body) {
    LinearLayout card = createCard();
    LinearLayout.LayoutParams cardLp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    cardLp.topMargin = dp(CARD_GAP_DP);
    card.setLayoutParams(cardLp);
    card.addView(createHeadingText(context.getString(R.string.home_card_status_title)));
    LinearLayout.LayoutParams bodyLp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    bodyLp.topMargin = dp(CARD_GAP_DP / 2);
    card.addView(body, bodyLp);
    return card;
  }

  private LinearLayout createCard() {
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setGravity(Gravity.START);
    card.setBackgroundResource(R.drawable.bg_card);
    int pad = dp(CARD_PADDING_DP);
    card.setPadding(pad, pad, pad, pad);
    return card;
  }

  private TextView createHeadingText(String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(HEADING_SP);
    tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
    return tv;
  }

  private TextView createBodyText(String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(BODY_SP);
    tv.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
    return tv;
  }

  private int dp(int value) {
    return Math.round(value * context.getResources().getDisplayMetrics().density);
  }
}
