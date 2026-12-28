/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.android.ui.HomeTabView;
import com.gavel.mpgtracker.android.ui.ItemsTabView;
import com.gavel.mpgtracker.android.ui.SettingsTabView;
import com.gavel.mpgtracker.core.BuildInfo;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Single-activity host coordinating bottom-navigation tabs, wake lock, and toolbar actions. */
public class MainActivity extends AppCompatActivity {

  private static final String STATE_TAB_INDEX = "tab_index";
  private static final int TAB_HOME = 0;
  private static final int TAB_ITEMS = 1;
  private static final int TAB_SETTINGS = 2;
  private static final int[] NAV_IDS = {R.id.nav_home, R.id.nav_items, R.id.nav_settings};

  private MPGTrackerApp app;
  private FrameLayout tabContainer;
  private BottomNavigationView bottomNav;
  private HomeTabView homeTab;
  private ItemsTabView itemsTab;
  private SettingsTabView settingsTab;
  private int currentTabIndex = TAB_HOME;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    this.app = MPGTrackerApp.from(this);

    MaterialToolbar toolbar = findViewById(R.id.toolbar);
    setSupportActionBar(toolbar);
    this.tabContainer = findViewById(R.id.tab_container);
    this.bottomNav = findViewById(R.id.bottom_navigation);

    initTabs();
    applyKeepScreenOn();

    int initialIndex =
        savedInstanceState != null
            ? savedInstanceState.getInt(STATE_TAB_INDEX, TAB_HOME)
            : app.settings().lastActiveTabIndex();
    bottomNav.setOnItemSelectedListener(
        item -> {
          selectTabByMenuId(item.getItemId());
          return true;
        });
    bottomNav.setSelectedItemId(NAV_IDS[Math.max(TAB_HOME, Math.min(TAB_SETTINGS, initialIndex))]);
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putInt(STATE_TAB_INDEX, currentTabIndex);
  }

  @Override
  public boolean onCreateOptionsMenu(Menu menu) {
    getMenuInflater().inflate(R.menu.main_menu, menu);
    return true;
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    if (item.getItemId() == R.id.menu_about) {
      showAboutDialog();
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  private void initTabs() {
    this.homeTab = new HomeTabView(this, app, () -> bottomNav.setSelectedItemId(R.id.nav_items));
    this.itemsTab = new ItemsTabView(this, app);
    this.settingsTab =
        new SettingsTabView(this, app, this::applyKeepScreenOn, this::showAboutDialog);
  }

  private void selectTabByMenuId(int menuId) {
    int index = findNavIndex(menuId);
    currentTabIndex = index;
    app.recordLastTabIndex(index);
    tabContainer.removeAllViews();
    switch (index) {
      case TAB_ITEMS -> {
        itemsTab.render();
        tabContainer.addView(itemsTab.view());
      }
      case TAB_SETTINGS -> {
        settingsTab.render();
        tabContainer.addView(settingsTab.view());
      }
      default -> {
        homeTab.render();
        tabContainer.addView(homeTab.view());
      }
    }
  }

  private int findNavIndex(int menuId) {
    for (int i = 0; i < NAV_IDS.length; i++) {
      if (NAV_IDS[i] == menuId) {
        return i;
      }
    }
    return TAB_HOME;
  }

  private void applyKeepScreenOn() {
    if (app.settings().keepScreenOn()) {
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    } else {
      getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
  }

  private void showAboutDialog() {
    String body = getString(R.string.about_body, BuildInfo.version(), app.logManager().readAll());
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.app_name)
        .setMessage(body)
        .setPositiveButton(R.string.about_close, null)
        .show();
  }
}
