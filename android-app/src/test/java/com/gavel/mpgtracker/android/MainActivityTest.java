/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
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
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.fakes.RoboMenuItem;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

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
  public void aboutMenuOpensDialogWithVersionInfo() throws InterruptedException {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    assertTrue(activity.onOptionsItemSelected(new RoboMenuItem(R.id.menu_about)));
    Dialog aboutDialog = awaitLatestDialogWithText("License: MIT");
    assertNotNull(aboutDialog);
    assertFalse(containsText(aboutDialog.getWindow().getDecorView(), "App started"));
    assertTrue(MPGTrackerApp.from(activity).logManager().readAll().contains("App started"));
    ((androidx.appcompat.app.AlertDialog) aboutDialog)
        .getButton(DialogInterface.BUTTON_NEUTRAL)
        .performClick();
    Dialog licensesDialog = awaitLatestDialogWithText("Apache License");
    assertNotNull(licensesDialog);
    View ossView = licensesDialog.getWindow().getDecorView();
    assertTrue(containsText(ossView, "androidx.appcompat:appcompat"));
    assertFalse(containsText(ossView, "robolectric"));
    licensesDialog.dismiss();
  }

  @Test
  public void logTabDerivesGallonsFromPriceAndTotalAndSavesCleanly() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    Vehicle civic = app.vehicleService().addVehicle(VehicleDraft.ofNickname("Daily Civic"));

    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    View root = activity.findViewById(R.id.tab_container);
    EditText trip = findEditTextByHint(root, activity.getString(R.string.log_trip_hint));
    EditText gal = findEditTextByHint(root, activity.getString(R.string.log_gallons_hint));
    EditText ppg = findEditTextByHint(root, activity.getString(R.string.log_ppg_hint));
    EditText total = findEditTextByHint(root, activity.getString(R.string.log_total_hint));
    Button saveBtn = findButtonByText(root, activity.getString(R.string.log_save_cta));

    trip.setText("320.5");
    ppg.setText("3.459");
    total.setText("34.59");
    assertEquals("10.000", gal.getText().toString());

    saveBtn.performClick();
    assertEquals(1, app.fillUpService().listComputedForVehicle(civic.id()).size());
    assertEquals("", trip.getText().toString());
    assertEquals("", gal.getText().toString());
  }

  @Test
  public void logTabInputFiltersEnforceDigitScope() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    app.vehicleService().addVehicle(VehicleDraft.ofNickname("Filter Car"));

    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    View root = activity.findViewById(R.id.tab_container);
    EditText trip = findEditTextByHint(root, activity.getString(R.string.log_trip_hint));
    EditText gal = findEditTextByHint(root, activity.getString(R.string.log_gallons_hint));

    trip.setText("1234.5");
    assertEquals("", trip.getText().toString());
    trip.setText("321.5");
    assertEquals("321.5", trip.getText().toString());

    gal.setText("12.3456");
    assertEquals("", gal.getText().toString());
    gal.setText("12.345");
    assertEquals("12.345", gal.getText().toString());
  }

  @Test
  public void logTabClearsAndReDerivesFuelAndPreservesEditOrderOnRotation() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    app.vehicleService().addVehicle(VehicleDraft.ofNickname("Daily Civic"));

    ActivityController<MainActivity> first =
        Robolectric.buildActivity(MainActivity.class).create().start().resume();
    MainActivity act1 = first.get();
    View root1 = act1.findViewById(R.id.tab_container);
    EditText gal1 = findEditTextByHint(root1, act1.getString(R.string.log_gallons_hint));
    EditText ppg1 = findEditTextByHint(root1, act1.getString(R.string.log_ppg_hint));
    EditText tot1 = findEditTextByHint(root1, act1.getString(R.string.log_total_hint));

    ppg1.setText("3.459");
    tot1.setText("34.59");
    assertEquals("10.000", gal1.getText().toString());
    ppg1.setText("");
    gal1.setText("12.000");
    assertEquals("34.59", tot1.getText().toString());
    assertEquals("2.883", ppg1.getText().toString());

    Bundle saved = new Bundle();
    first.saveInstanceState(saved).pause().stop().destroy();
    MainActivity act2 =
        Robolectric.buildActivity(MainActivity.class).create(saved).start().resume().get();
    View root2 = act2.findViewById(R.id.tab_container);
    EditText gal2 = findEditTextByHint(root2, act2.getString(R.string.log_gallons_hint));
    EditText ppg2 = findEditTextByHint(root2, act2.getString(R.string.log_ppg_hint));
    gal2.setText("10.000");
    assertEquals("3.459", ppg2.getText().toString());
  }

  @Test
  public void rotationPreservesSelectedTabAndLogDraft() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    app.vehicleService().addVehicle(VehicleDraft.ofNickname("Daily Civic"));
    Vehicle truck = app.vehicleService().addVehicle(VehicleDraft.ofNickname("Work Truck"));

    ActivityController<MainActivity> first =
        Robolectric.buildActivity(MainActivity.class).create().start().resume();
    MainActivity act1 = first.get();
    View root1 = act1.findViewById(R.id.tab_container);
    findButtonByText(root1, "Work Truck").performClick();
    assertEquals(truck.id(), app.vehicleService().getActiveVehicle().orElseThrow().id());

    EditText trip1 = findEditTextByHint(root1, act1.getString(R.string.log_trip_hint));
    trip1.setText("250.5");
    ((BottomNavigationView) act1.findViewById(R.id.bottom_navigation))
        .setSelectedItemId(R.id.nav_trends);

    Bundle saved = new Bundle();
    first.saveInstanceState(saved).pause().stop().destroy();

    MainActivity act2 =
        Robolectric.buildActivity(MainActivity.class).create(saved).start().resume().get();
    BottomNavigationView nav2 = act2.findViewById(R.id.bottom_navigation);
    assertEquals(R.id.nav_trends, nav2.getSelectedItemId());
    nav2.setSelectedItemId(R.id.nav_log);
    EditText trip2 =
        findEditTextByHint(
            act2.findViewById(R.id.tab_container), act2.getString(R.string.log_trip_hint));
    assertEquals("250.5", trip2.getText().toString());
  }

  @Test
  public void dashboardDisplaysBaselineStatusWithoutEmptyMpgHero() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    Vehicle baseCar = app.vehicleService().addVehicle(VehicleDraft.ofNickname("Baseline Car"));
    app.fillUpService()
        .addFillUp(
            new FillUpDraft(
                baseCar.id(),
                LocalDate.of(2026, 12, 20),
                DistanceMode.ODOMETER,
                new BigDecimal("10000.0"),
                null,
                new BigDecimal("10.000"),
                new BigDecimal("3.459"),
                null,
                FuelGrade.REGULAR_87,
                "Shell",
                ""));

    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    ((BottomNavigationView) activity.findViewById(R.id.bottom_navigation))
        .setSelectedItemId(R.id.nav_dashboard);
    View root = activity.findViewById(R.id.tab_container);
    assertTrue(containsText(root, activity.getString(R.string.dashboard_baseline_status)));
  }

  private static Dialog awaitLatestDialogWithText(String needle) throws InterruptedException {
    for (int i = 0; i < 40; i++) {
      ShadowLooper.idleMainLooper();
      Dialog d = ShadowDialog.getLatestDialog();
      if (d != null && d.isShowing() && containsText(d.getWindow().getDecorView(), needle)) {
        return d;
      }
      Thread.sleep(50);
    }
    return null;
  }

  private static boolean containsText(View root, String target) {
    if (root instanceof android.widget.TextView tv
        && tv.getText() != null
        && tv.getText().toString().contains(target)) {
      return true;
    }
    if (root instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        if (containsText(group.getChildAt(i), target)) {
          return true;
        }
      }
    }
    return false;
  }

  private static EditText findEditTextByHint(View root, String hint) {
    if (root instanceof EditText et && et.getHint() != null && hint.contentEquals(et.getHint())) {
      return et;
    }
    if (root instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        EditText found = findEditTextByHint(group.getChildAt(i), hint);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static Button findButtonByText(View root, String label) {
    if (root instanceof Button btn && label.contentEquals(btn.getText())) {
      return btn;
    }
    if (root instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        Button found = findButtonByText(group.getChildAt(i), label);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
