/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.widget.FrameLayout;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.BuildInfo;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.fakes.RoboMenuItem;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric UI & smoke tests exercising {@link MainActivity} and starter tabs. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityTest {

  @Test
  public void launchesAndCyclesAllStarterTabsCleanly() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    assertNotNull(activity);
    assertTrue(BuildInfo.version().contains("+"));

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    FrameLayout container = activity.findViewById(R.id.tab_container);
    assertNotNull(nav);
    assertNotNull(container);
    assertEquals(3, nav.getMenu().size());

    nav.setSelectedItemId(R.id.nav_items);
    assertTrue(container.getChildCount() > 0);
    nav.setSelectedItemId(R.id.nav_settings);
    assertTrue(container.getChildCount() > 0);
    nav.setSelectedItemId(R.id.nav_home);
    assertTrue(container.getChildCount() > 0);
  }

  @Test
  public void aboutMenuOpensDialogWithDiagnosticLogs() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    assertTrue(activity.onOptionsItemSelected(new RoboMenuItem(R.id.menu_about)));
    Dialog dialog = ShadowDialog.getLatestDialog();
    assertNotNull(dialog);
    assertTrue(MPGTrackerApp.from(activity).logManager().readAll().contains("App started"));
    dialog.dismiss();
  }
}
