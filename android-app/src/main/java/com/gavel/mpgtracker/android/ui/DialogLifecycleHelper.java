/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.android.ui;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.app.AlertDialog;
import com.gavel.mpgtracker.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Tracks dialogs per {@link Activity} to prevent WindowLeaked on destroy and guard validation. */
public final class DialogLifecycleHelper {

  private static final float DISABLED_ALPHA = 0.45f;
  private static final Map<Activity, Set<AlertDialog>> ACTIVE = new WeakHashMap<>();
  private static final Map<Activity, Supplier<Bundle>> DRAFTS = new WeakHashMap<>();

  private DialogLifecycleHelper() {}

  /**
   * Shows {@code dialog} if the host {@link Activity} is alive, tracking it for cleanup.
   *
   * @param context host activity context
   * @param dialog alert dialog to display
   * @return the dialog instance
   */
  public static AlertDialog showTracked(Context context, AlertDialog dialog) {
    return showTracked(context, dialog, null);
  }

  /**
   * Shows {@code dialog} if the host {@link Activity} is alive, tracking it and an optional state
   * draft supplier across configuration changes.
   *
   * @param context host activity context
   * @param dialog alert dialog to display
   * @param draftSupplier optional supplier capturing unsaved dialog state
   * @return the dialog instance
   */
  public static AlertDialog showTracked(
      Context context, AlertDialog dialog, Supplier<Bundle> draftSupplier) {
    Activity host = findActivity(context);
    if (isHostUnavailable(host)) {
      return dialog;
    }
    Set<AlertDialog> set =
        ACTIVE.computeIfAbsent(host, k -> Collections.newSetFromMap(new WeakHashMap<>()));
    set.add(dialog);
    if (draftSupplier != null) {
      DRAFTS.put(host, draftSupplier);
    }
    dialog.setOnDismissListener(
        d -> {
          set.remove(dialog);
          if (draftSupplier != null) {
            DRAFTS.remove(host, draftSupplier);
          }
        });
    dialog.show();
    return dialog;
  }

  /**
   * Captures the active dialog's draft {@link Bundle} for {@code activity}, if any.
   *
   * @param activity host activity
   * @return captured draft bundle or {@code null}
   */
  public static Bundle captureActiveDraft(Activity activity) {
    if (activity == null) {
      return null;
    }
    Supplier<Bundle> supplier = DRAFTS.get(activity);
    return supplier != null ? supplier.get() : null;
  }

  /**
   * Shows {@code dialog} and wires its positive button to dismiss only when {@code onPositive}
   * returns {@code true}.
   *
   * @param context host activity context
   * @param dialog alert dialog to display
   * @param onPositive validation callback invoked on positive click
   * @return the dialog instance
   */
  public static AlertDialog showValidated(
      Context context, AlertDialog dialog, BooleanSupplier onPositive) {
    Activity host = findActivity(context);
    if (isHostUnavailable(host)) {
      return dialog;
    }
    showTracked(context, dialog);
    Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
    if (positive != null) {
      positive.setOnClickListener(
          v -> {
            if (onPositive.getAsBoolean()) {
              dialog.dismiss();
            }
          });
    }
    return dialog;
  }

  /**
   * Shows a confirmation dialog for destructive delete actions.
   *
   * @param context host activity context
   * @param title dialog title
   * @param message confirmation prompt
   * @param onConfirm action executed when confirmed
   * @return the created alert dialog
   */
  public static AlertDialog confirmDelete(
      Context context, String title, String message, Runnable onConfirm) {
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete, (d, w) -> onConfirm.run())
            .create();
    return showTracked(context, dialog);
  }

  /**
   * Shows an error dialog with an OK button.
   *
   * @param context host activity context
   * @param title dialog title
   * @param message error details
   * @return the created alert dialog
   */
  public static AlertDialog showError(Context context, String title, String message) {
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.action_ok, null)
            .create();
    return showTracked(context, dialog);
  }

  /**
   * Dismisses all tracked dialogs for {@code activity} and clears any draft supplier.
   *
   * @param activity host activity
   */
  public static void dismissAll(Activity activity) {
    if (activity == null) {
      return;
    }
    DRAFTS.remove(activity);
    Set<AlertDialog> set = ACTIVE.remove(activity);
    if (set == null) {
      return;
    }
    for (AlertDialog d : set) {
      if (d != null && d.isShowing()) {
        d.dismiss();
      }
    }
  }

  /**
   * Updates enabled state and dims disabled views consistently.
   *
   * @param view target view
   * @param enabled whether the view is enabled
   */
  public static void setEnabledDimmed(View view, boolean enabled) {
    view.setEnabled(enabled);
    view.setAlpha(enabled ? 1.0f : DISABLED_ALPHA);
  }

  private static boolean isHostUnavailable(Activity host) {
    return host == null || host.isFinishing() || host.isDestroyed();
  }

  private static Activity findActivity(Context context) {
    Context cur = context;
    while (cur instanceof ContextWrapper wrapper) {
      if (cur instanceof Activity act) {
        return act;
      }
      cur = wrapper.getBaseContext();
    }
    return null;
  }
}
