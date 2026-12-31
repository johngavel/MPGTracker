/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AlertDialog;
import com.gavel.mpgtracker.android.ui.DialogLifecycleHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

/** Unit tests for {@link DialogLifecycleHelper} host guards, validation, drafts, and cleanup. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DialogLifecycleHelperTest {

  @Test
  public void guardsNonActivityFinishedHostAndCapturesDrafts() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();

    AlertDialog nonActivity =
        DialogLifecycleHelper.showTracked(
            activity.getApplicationContext(),
            new MaterialAlertDialogBuilder(activity).setTitle("Ignored").create());
    assertFalse(nonActivity.isShowing());

    Bundle draft = new Bundle();
    draft.putString("key", "val");
    AlertDialog tracked =
        DialogLifecycleHelper.showTracked(
            activity,
            new MaterialAlertDialogBuilder(activity).setTitle("Draft").create(),
            () -> draft);
    assertTrue(tracked.isShowing());
    assertEquals("val", DialogLifecycleHelper.captureActiveDraft(activity).getString("key"));
    tracked.dismiss();
    ShadowLooper.idleMainLooper();
    assertNull(DialogLifecycleHelper.captureActiveDraft(activity));

    activity.finish();
    AlertDialog finished =
        DialogLifecycleHelper.showTracked(
            activity, new MaterialAlertDialogBuilder(activity).setTitle("AfterFinish").create());
    assertFalse(finished.isShowing());
  }

  @Test
  public void validatesPositiveButtonConfirmsDeleteDismissesAllAndDimsViews() {
    MainActivity activity =
        Robolectric.buildActivity(MainActivity.class).create().start().resume().get();

    AtomicBoolean allowDismiss = new AtomicBoolean(false);
    AlertDialog validated =
        DialogLifecycleHelper.showValidated(
            activity,
            new MaterialAlertDialogBuilder(activity)
                .setTitle("Validate")
                .setPositiveButton("OK", null)
                .create(),
            allowDismiss::get);
    validated.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertTrue(validated.isShowing());
    allowDismiss.set(true);
    validated.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertFalse(validated.isShowing());

    AtomicBoolean confirmed = new AtomicBoolean(false);
    AlertDialog deleteDlg =
        DialogLifecycleHelper.confirmDelete(
            activity, "Delete", "Delete item?", () -> confirmed.set(true));
    deleteDlg.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertTrue(confirmed.get());

    AlertDialog errorDlg = DialogLifecycleHelper.showError(activity, "Error", "Something failed");
    assertTrue(errorDlg.isShowing());
    DialogLifecycleHelper.dismissAll(activity);
    ShadowLooper.idleMainLooper();
    assertFalse(errorDlg.isShowing());

    View v = new View(activity);
    DialogLifecycleHelper.setEnabledDimmed(v, false);
    assertFalse(v.isEnabled());
    DialogLifecycleHelper.setEnabledDimmed(v, true);
    assertTrue(v.isEnabled());
  }
}
