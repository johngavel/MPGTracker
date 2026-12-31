/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.gavel.mpgtracker.android.MainActivity;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.model.DistanceMode;
import com.gavel.mpgtracker.core.model.FillUpDraft;
import com.gavel.mpgtracker.core.model.FuelGrade;
import com.gavel.mpgtracker.core.model.Vehicle;
import com.gavel.mpgtracker.core.model.VehicleDraft;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.fakes.RoboMenuItem;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/**
 * Headless XML-to-PNG layout mockup generator using Robolectric Native Graphics (Skia).
 *
 * <p>Renders the main XML layouts and all 5 populated {@link MainActivity} tabs at 1080x2400
 * (xxhdpi phone) into {@code android-app/build/mockups/} for quick visual preview in VS Code.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h800dp-xxhdpi")
public class UiMockupTest {

  private static final int PHONE_WIDTH_PX = 1080;
  private static final int PHONE_HEIGHT_PX = 2400;
  private static final int PNG_QUALITY = 100;

  @Test
  public void renderXmlLayoutMockups() throws IOException {
    Context themedContext =
        new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_MPGTracker);
    LayoutInflater inflater = LayoutInflater.from(themedContext);
    int backgroundColor = ContextCompat.getColor(themedContext, R.color.canvas_bg);

    View mainXml = inflater.inflate(R.layout.activity_main, null, false);
    assertValidPng(renderFixedPhonePng(mainXml, backgroundColor, "activity_main.png"));

    View headerXml = inflater.inflate(R.layout.item_section_header, null, false);
    ((TextView) headerXml.findViewById(R.id.text_section_title)).setText("December 2026");
    ((TextView) headerXml.findViewById(R.id.text_section_count)).setText("3");
    assertValidPng(renderWrappedWidthPng(headerXml, backgroundColor, "item_section_header.png"));

    View rowXml = inflater.inflate(R.layout.item_list_row, null, false);
    ((TextView) rowXml.findViewById(R.id.text_item_title)).setText("Dec 27, 2026 · Costco");
    ((TextView) rowXml.findViewById(R.id.text_item_subtitle))
        .setText("342.0 mi · 10.250 gal · $3.459/g · $35.45");
    ((TextView) rowXml.findViewById(R.id.text_item_tag)).setText("33.4 MPG");
    assertValidPng(renderWrappedWidthPng(rowXml, backgroundColor, "item_list_row.png"));
  }

  @Test
  public void renderAllMainActivityTabsMockups() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    seedDemoData(app);

    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      View contentRoot = activity.findViewById(android.R.id.content);
      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      int backgroundColor = ContextCompat.getColor(activity, R.color.canvas_bg);

      captureTab(nav, R.id.nav_log, contentRoot, backgroundColor, "tab_log.png");
      captureLogMoreDetails(activity, contentRoot, backgroundColor);
      captureTab(nav, R.id.nav_dashboard, contentRoot, backgroundColor, "tab_dashboard.png");
      captureTab(nav, R.id.nav_history, contentRoot, backgroundColor, "tab_history.png");
      captureTab(nav, R.id.nav_trends, contentRoot, backgroundColor, "tab_trends.png");
      captureTab(nav, R.id.nav_settings, contentRoot, backgroundColor, "tab_settings.png");
      captureAboutDialog(activity, backgroundColor);
    } finally {
      controller.pause().stop().destroy();
    }
  }

  @Test
  @Config(sdk = 34, qualifiers = "w360dp-h800dp-night-xxhdpi")
  public void renderDarkModeTabMockups() throws IOException {
    MPGTrackerApp app = MPGTrackerApp.from(RuntimeEnvironment.getApplication());
    seedDemoData(app);

    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    try {
      MainActivity activity = controller.get();
      View contentRoot = activity.findViewById(android.R.id.content);
      BottomNavigationView nav = activity.findViewById(R.id.bottom_navigation);
      int backgroundColor = ContextCompat.getColor(activity, R.color.canvas_bg);

      captureTab(nav, R.id.nav_log, contentRoot, backgroundColor, "tab_log_dark.png");
      captureTab(nav, R.id.nav_dashboard, contentRoot, backgroundColor, "tab_dashboard_dark.png");
      captureTab(nav, R.id.nav_history, contentRoot, backgroundColor, "tab_history_dark.png");
      captureTab(nav, R.id.nav_trends, contentRoot, backgroundColor, "tab_trends_dark.png");
      captureTab(nav, R.id.nav_settings, contentRoot, backgroundColor, "tab_settings_dark.png");
    } finally {
      controller.pause().stop().destroy();
    }
  }

  private static void seedDemoData(MPGTrackerApp app) throws IOException {
    if (!app.vehicleService().listAll().isEmpty()) {
      return;
    }
    Vehicle civic =
        app.vehicleService()
            .addVehicle(
                new VehicleDraft(
                    "Daily Civic", 2022, "Honda", "Civic", new BigDecimal("12.4"), "Commuter"));
    Vehicle truck = app.vehicleService().addVehicle(VehicleDraft.ofNickname("Work Truck"));

    app.fillUpService()
        .addFillUp(
            demoOdometer(civic.id(), LocalDate.of(2026, 12, 1), "42000.0", "10.500", "3.399"));
    app.fillUpService()
        .addFillUp(
            demoOdometer(civic.id(), LocalDate.of(2026, 12, 10), "42336.0", "10.500", "3.459"));
    app.fillUpService()
        .addFillUp(
            demoOdometer(civic.id(), LocalDate.of(2026, 12, 18), "42696.0", "10.200", "3.519"));
    app.fillUpService()
        .addFillUp(demoTrip(truck.id(), LocalDate.of(2026, 12, 5), "280.0", "15.500", "3.399"));
    app.fillUpService()
        .addFillUp(demoTrip(truck.id(), LocalDate.of(2026, 12, 19), "305.0", "16.000", "3.499"));
    app.fillUpService()
        .addFillUp(demoTrip(civic.id(), LocalDate.of(2026, 12, 27), "352.0", "10.100", "3.429"));
  }

  private static FillUpDraft demoTrip(
      String vehicleId, LocalDate date, String trip, String gal, String ppg) {
    return new FillUpDraft(
        vehicleId,
        date,
        DistanceMode.TRIP,
        null,
        new BigDecimal(trip),
        new BigDecimal(gal),
        new BigDecimal(ppg),
        null,
        FuelGrade.REGULAR_87,
        "Costco",
        "");
  }

  private static FillUpDraft demoOdometer(
      String vehicleId, LocalDate date, String odo, String gal, String ppg) {
    return new FillUpDraft(
        vehicleId,
        date,
        DistanceMode.ODOMETER,
        new BigDecimal(odo),
        null,
        new BigDecimal(gal),
        new BigDecimal(ppg),
        null,
        FuelGrade.REGULAR_87,
        "Costco",
        "");
  }

  private static void captureAboutDialog(MainActivity activity, int backgroundColor)
      throws IOException {
    activity.onOptionsItemSelected(new RoboMenuItem(R.id.menu_about));
    for (int i = 0; i < 40; i++) {
      ShadowLooper.idleMainLooper();
      Dialog d = ShadowDialog.getLatestDialog();
      if (d != null && d.isShowing()) {
        View decor = d.getWindow().getDecorView();
        assertValidPng(renderFixedPhonePng(decor, backgroundColor, "dialog_about.png"));
        d.dismiss();
        break;
      }
      try {
        Thread.sleep(25);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    }
  }

  private static void captureLogMoreDetails(
      MainActivity activity, View contentRoot, int backgroundColor) throws IOException {
    String moreLabel = activity.getString(R.string.log_more_details_show);
    Button moreBtn = findButtonByText(contentRoot, moreLabel);
    assertTrue("Expected More details button on Log tab", moreBtn != null);
    moreBtn.performClick();
    ShadowLooper.idleMainLooper();
    assertValidPng(renderFixedPhonePng(contentRoot, backgroundColor, "tab_log_more_details.png"));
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

  private static void captureTab(
      BottomNavigationView nav, int menuId, View contentRoot, int backgroundColor, String fileName)
      throws IOException {
    nav.setSelectedItemId(menuId);
    ShadowLooper.idleMainLooper();
    assertValidPng(renderFixedPhonePng(contentRoot, backgroundColor, fileName));
  }

  private static Path renderFixedPhonePng(View view, int backgroundColor, String fileName)
      throws IOException {
    ShadowLooper.idleMainLooper();
    int widthSpec = View.MeasureSpec.makeMeasureSpec(PHONE_WIDTH_PX, View.MeasureSpec.EXACTLY);
    int heightSpec = View.MeasureSpec.makeMeasureSpec(PHONE_HEIGHT_PX, View.MeasureSpec.EXACTLY);
    view.measure(widthSpec, heightSpec);
    view.layout(0, 0, PHONE_WIDTH_PX, PHONE_HEIGHT_PX);
    ShadowLooper.idleMainLooper();
    return drawAndWritePng(view, PHONE_WIDTH_PX, PHONE_HEIGHT_PX, backgroundColor, fileName);
  }

  private static Path renderWrappedWidthPng(View view, int backgroundColor, String fileName)
      throws IOException {
    ShadowLooper.idleMainLooper();
    int widthSpec = View.MeasureSpec.makeMeasureSpec(PHONE_WIDTH_PX, View.MeasureSpec.EXACTLY);
    int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
    view.measure(widthSpec, heightSpec);
    int measuredHeight = Math.max(1, view.getMeasuredHeight());
    view.layout(0, 0, PHONE_WIDTH_PX, measuredHeight);
    ShadowLooper.idleMainLooper();
    return drawAndWritePng(view, PHONE_WIDTH_PX, measuredHeight, backgroundColor, fileName);
  }

  private static Path drawAndWritePng(
      View view, int widthPx, int heightPx, int backgroundColor, String fileName)
      throws IOException {
    Path mockupDir = resolveMockupDir();
    Files.createDirectories(mockupDir);
    Path outFile = mockupDir.resolve(fileName);

    Bitmap bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888);
    try {
      Canvas canvas = new Canvas(bitmap);
      canvas.drawColor(backgroundColor);
      view.draw(canvas);
      assertEquals(widthPx, bitmap.getWidth());
      assertEquals(heightPx, bitmap.getHeight());
      try (OutputStream out = Files.newOutputStream(outFile)) {
        assertTrue(
            "Failed to compress PNG: " + fileName,
            bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out));
      }
    } finally {
      bitmap.recycle();
    }
    return outFile;
  }

  private static Path resolveMockupDir() {
    Path cwd = Paths.get("").toAbsolutePath().normalize();
    Path nestedAndroidApp = cwd.resolve("android-app");
    if (Files.isDirectory(nestedAndroidApp)) {
      return nestedAndroidApp.resolve("build").resolve("mockups");
    }
    return cwd.resolve("build").resolve("mockups");
  }

  private static void assertValidPng(Path pngPath) throws IOException {
    assertTrue("Expected PNG file to exist: " + pngPath, Files.isRegularFile(pngPath));
    byte[] bytes = Files.readAllBytes(pngPath);
    assertTrue("Expected non-empty PNG file: " + pngPath, bytes.length > 100);
    assertEquals((byte) 0x89, bytes[0]);
    assertEquals((byte) 'P', bytes[1]);
    assertEquals((byte) 'N', bytes[2]);
    assertEquals((byte) 'G', bytes[3]);
  }
}
