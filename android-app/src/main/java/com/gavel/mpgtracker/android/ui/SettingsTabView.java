/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.AppSettings;
import com.gavel.mpgtracker.core.model.ThemeMode;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Starter Settings tab managing theme selection, wake lock, and About / Diagnostic Logs. */
public final class SettingsTabView {

  private static final int OUTER_PADDING_DP = 16;
  private static final int CARD_PADDING_DP = 16;
  private static final int SECTION_GAP_DP = 12;
  private static final int HEADING_SP = 17;
  private static final int LABEL_SP = 13;

  private final Context context;
  private final MPGTrackerApp app;
  private final Runnable onSettingsChanged;
  private final ScrollView root;
  private final RadioGroup themeGroup;
  private final RadioButton systemBtn;
  private final RadioButton lightBtn;
  private final RadioButton darkBtn;
  private final MaterialSwitch keepAwakeSwitch;
  private boolean binding;

  public SettingsTabView(
      Context context, MPGTrackerApp app, Runnable onSettingsChanged, Runnable onShowAbout) {
    this.context = context;
    this.app = app;
    this.onSettingsChanged = onSettingsChanged;
    this.root = new ScrollView(context);

    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    int pad = dp(OUTER_PADDING_DP);
    column.setPadding(pad, pad, pad, pad);

    LinearLayout card = createCard();
    card.addView(createHeading(context.getString(R.string.settings_heading)));
    card.addView(createLabel(context.getString(R.string.settings_theme_label)));

    this.themeGroup = new RadioGroup(context);
    this.systemBtn = addThemeRadio(themeGroup, R.string.settings_theme_system);
    this.lightBtn = addThemeRadio(themeGroup, R.string.settings_theme_light);
    this.darkBtn = addThemeRadio(themeGroup, R.string.settings_theme_dark);
    themeGroup.setOnCheckedChangeListener((g, id) -> saveThemeFromRadios());
    card.addView(themeGroup);

    this.keepAwakeSwitch = new MaterialSwitch(context);
    keepAwakeSwitch.setText(R.string.settings_keep_screen_on);
    keepAwakeSwitch.setOnCheckedChangeListener((b, checked) -> saveKeepAwake(checked));
    card.addView(keepAwakeSwitch);

    MaterialButton aboutBtn = new MaterialButton(context);
    aboutBtn.setText(R.string.settings_about_cta);
    aboutBtn.setOnClickListener(v -> onShowAbout.run());
    LinearLayout.LayoutParams btnLp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    btnLp.topMargin = dp(SECTION_GAP_DP);
    card.addView(aboutBtn, btnLp);

    column.addView(card);
    root.addView(column);
  }

  public View view() {
    return root;
  }

  public void render() {
    binding = true;
    try {
      AppSettings current = app.settings();
      switch (current.themeMode()) {
        case LIGHT -> lightBtn.setChecked(true);
        case DARK -> darkBtn.setChecked(true);
        case SYSTEM -> systemBtn.setChecked(true);
      }
      keepAwakeSwitch.setChecked(current.keepScreenOn());
    } finally {
      binding = false;
    }
  }

  private void saveThemeFromRadios() {
    if (binding) {
      return;
    }
    ThemeMode mode =
        lightBtn.isChecked()
            ? ThemeMode.LIGHT
            : darkBtn.isChecked() ? ThemeMode.DARK : ThemeMode.SYSTEM;
    AppSettings current = app.settings();
    app.updateSettings(new AppSettings(mode, current.keepScreenOn(), current.lastActiveTabIndex()));
    onSettingsChanged.run();
  }

  private void saveKeepAwake(boolean keepAwake) {
    if (binding) {
      return;
    }
    AppSettings current = app.settings();
    app.updateSettings(
        new AppSettings(current.themeMode(), keepAwake, current.lastActiveTabIndex()));
    onSettingsChanged.run();
  }

  private RadioButton addThemeRadio(RadioGroup group, int labelRes) {
    RadioButton btn = new RadioButton(context);
    btn.setId(View.generateViewId());
    btn.setText(labelRes);
    btn.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    group.addView(btn);
    return btn;
  }

  private LinearLayout createCard() {
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackgroundResource(R.drawable.bg_card);
    int pad = dp(CARD_PADDING_DP);
    card.setPadding(pad, pad, pad, pad);
    return card;
  }

  private TextView createHeading(String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(HEADING_SP);
    tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
    tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
    return tv;
  }

  private TextView createLabel(String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(LABEL_SP);
    tv.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
    tv.setPadding(0, dp(SECTION_GAP_DP), 0, dp(SECTION_GAP_DP / 2));
    return tv;
  }

  private int dp(int value) {
    return Math.round(value * context.getResources().getDisplayMetrics().density);
  }
}
