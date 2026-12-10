package com.kooo.evcam.settings;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import com.kooo.evcam.recording.RecordingCoordinator;
import com.kooo.evcam.recording.ScreenOffPlan;
import com.kooo.evcam.telemetry.Telemetry;
import com.kooo.evcam.telemetry.VehicleState;

/**
 * The gentle "Support 7xDash" prompt: shows the support dialog by itself at most once every
 * {@link #INTERVAL_DAYS} days. The first launch only starts the clock. "Don't show again" turns
 * the timer off for good; the home heart and the Settings row keep working.
 *
 * <p>Never while the car moves, while recording, or while another window has focus (a dialog or
 * popup). If now is not a good time, the next app open / home resume tries again.</p>
 */
public final class SupportPrompt {

    /** Days between automatic prompts. Change it here. */
    public static final int INTERVAL_DAYS = 7;
    static final long INTERVAL_MS = INTERVAL_DAYS * 24L * 60 * 60 * 1000;

    static final String PREFS = "support_prompt";
    static final String KEY_FIRST_RUN = "first_run_ms";
    static final String KEY_LAST_SHOWN = "last_shown_ms";
    static final String KEY_NEVER = "never";

    private SupportPrompt() {
    }

    /**
     * Pure rule, no Android: is a prompt due now?
     *
     * @param firstRunMs  when the app first checked (0 = never yet)
     * @param lastShownMs when the prompt last showed by itself (0 = never)
     */
    static boolean due(long nowMs, long firstRunMs, long lastShownMs, boolean never) {
        if (never || firstRunMs <= 0) {
            return false;
        }
        long since = Math.max(firstRunMs, lastShownMs);
        return nowMs - since >= INTERVAL_MS;
    }

    /** Pure rule: is this a calm moment for it? */
    static boolean goodMoment(boolean moving, boolean recording, boolean otherWindowUp) {
        return !moving && !recording && !otherWindowUp;
    }

    /** Called when the home screen resumes. Shows the prompt if it is due and the moment is right. */
    public static void maybeShow(Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        SharedPreferences prefs = prefs(activity);
        long now = System.currentTimeMillis();
        long firstRun = prefs.getLong(KEY_FIRST_RUN, 0);
        if (firstRun <= 0 || firstRun > now) {
            // First launch (or the clock went backwards): start counting from now, show nothing
            prefs.edit().putLong(KEY_FIRST_RUN, now).apply();
            return;
        }
        if (!due(now, firstRun, prefs.getLong(KEY_LAST_SHOWN, 0), prefs.getBoolean(KEY_NEVER, false))) {
            return;
        }
        if (!goodMoment(moving(), recording(activity), !activity.hasWindowFocus())) {
            return;
        }
        prefs.edit().putLong(KEY_LAST_SHOWN, now).apply();
        SupportDialog.show(activity, true);
    }

    /** "Don't show again" in the automatic prompt. */
    static void optOut(Context context) {
        prefs(context).edit().putBoolean(KEY_NEVER, true).apply();
    }

    private static boolean moving() {
        try {
            VehicleState v = Telemetry.get().latest();
            return v != null && ScreenOffPlan.driving(v.gear, v.speedKmh);
        } catch (Throwable t) {
            // No vehicle signal: do not risk it
            return true;
        }
    }

    private static boolean recording(Context context) {
        return RecordingCoordinator.get(context).isRecordingOrResuming();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
