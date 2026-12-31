/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.gavel.mpgtracker.R;
import com.gavel.mpgtracker.android.app.MPGTrackerApp;
import com.gavel.mpgtracker.core.BuildInfo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Presents the About dialog and off-thread Open-Source Licenses viewer. */
public final class AboutDialogHelper {

  private static final int DIALOG_PADDING_DP = 16;
  private static final int LICENSE_TEXT_SP = 12;
  private static final int IO_BUFFER_SIZE = 4096;

  private AboutDialogHelper() {}

  /**
   * Displays the About dialog with app version, MIT license, and Open-Source Licenses button.
   *
   * @param activity host activity
   * @param app application service container
   */
  public static void showAbout(Activity activity, MPGTrackerApp app) {
    String body = activity.getString(R.string.about_body, BuildInfo.version());
    DialogLifecycleHelper.showTracked(
        activity,
        new MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.app_name)
            .setMessage(body)
            .setNeutralButton(R.string.about_licenses_cta, (d, w) -> showLicenses(activity, app))
            .setPositiveButton(R.string.about_close, null)
            .create());
  }

  private static void showLicenses(Activity activity, MPGTrackerApp app) {
    app.runIo(
        () -> {
          String notices = readBundledNotices(activity, app);
          app.runOnMain(() -> displayNotices(activity, notices));
        });
  }

  private static void displayNotices(Activity activity, String notices) {
    if (activity.isFinishing() || activity.isDestroyed()) {
      return;
    }
    ScrollView scroll = new ScrollView(activity);
    TextView tv = new TextView(activity);
    int pad =
        Math.round(
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                DIALOG_PADDING_DP,
                activity.getResources().getDisplayMetrics()));
    tv.setPadding(pad, pad, pad, pad);
    tv.setText(notices);
    tv.setTypeface(Typeface.MONOSPACE);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, LICENSE_TEXT_SP);
    tv.setTextIsSelectable(true);
    scroll.addView(tv);
    DialogLifecycleHelper.showTracked(
        activity,
        new MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.about_licenses_title)
            .setView(scroll)
            .setNeutralButton(R.string.about_copy, (d, w) -> copyText(activity, notices))
            .setPositiveButton(R.string.about_close, null)
            .create());
  }

  private static void copyText(Activity activity, String text) {
    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
    if (cm != null) {
      cm.setPrimaryClip(
          ClipData.newPlainText(activity.getString(R.string.about_licenses_title), text));
      Toast.makeText(activity, R.string.about_copied, Toast.LENGTH_SHORT).show();
    }
  }

  private static String readBundledNotices(Activity activity, MPGTrackerApp app) {
    try (InputStream in = activity.getAssets().open("third_party_notices.txt");
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] buf = new byte[IO_BUFFER_SIZE];
      int read;
      while ((read = in.read(buf)) != -1) {
        out.write(buf, 0, read);
      }
      return out.toString(StandardCharsets.UTF_8.name());
    } catch (IOException ex) {
      app.logManager().log("WARN", "Unable to read third_party_notices.txt: " + ex.getMessage());
      return activity.getString(R.string.about_licenses_error);
    }
  }
}
