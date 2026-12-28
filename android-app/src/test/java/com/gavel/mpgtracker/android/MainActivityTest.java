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
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.fakes.RoboMenuItem;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric UI & smoke tests exercising {@link MainActivity} and all 5 MPG Tracker tabs. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityTest {

  @Test
  public void coldLaunchesOnLogTabAndCyclesAllFiveTabsCleanly() throws IOException {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    assertNotNull(activity);
    assertTrue(BuildInfo.version().contains("+"));

    MPGTrackerApp app = MPGTrackerApp.from(activity);
    Vehicle civic = app.vehicleService().addVehicle(VehicleDraft.ofNickname("Daily Civic"));
    app.fillUpService()
        .addFillUp(
            new FillUpDraft(
                civic.id(),
                LocalDate.of(2026, 12, 20),
                DistanceMode.TRIP,
                null,
                new BigDecimal("330.0"),
                new BigDecimal("10.000"),
                new BigDecimal("3.459"),
                null,
                FuelGrade.REGULAR_87,
                "Shell",
                ""));

    BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
    FrameLayout container = activity.findViewById(R.id.tab_container);
    assertEquals(5, nav.getMenu().size());
    assertEquals(R.id.nav_log, nav.getSelectedItemId());

    for (int id :
        new int[] {
          R.id.nav_dashboard, R.id.nav_history, R.id.nav_trends, R.id.nav_settings, R.id.nav_log
        }) {
      nav.setSelectedItemId(id);
      assertTrue(container.getChildCount() > 0);
    }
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
