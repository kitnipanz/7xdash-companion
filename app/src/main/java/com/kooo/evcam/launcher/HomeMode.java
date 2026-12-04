package com.kooo.evcam.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import androidx.annotation.Nullable;

import com.kooo.evcam.AppLog;

import java.util.List;

/**
 * Whether the car's Home button can open the 7xDash home screen (beta).
 *
 * <p>The home screen answers the Home button through {@code launcher.HomeScreenAlias}, which the manifest
 * declares switched off. Only switching it on here makes Android offer 7xDash as a home app, so people
 * without the beta never see a "which home app" question. Switching it off hands the Home button back to
 * the Zeekr home screen.</p>
 */
public final class HomeMode {

    private static final String TAG = "HomeMode";
    private static final String ALIAS = "com.kooo.evcam.launcher.HomeScreenAlias";

    private HomeMode() {
    }

    private static ComponentName alias(Context context) {
        return new ComponentName(context.getPackageName(), ALIAS);
    }

    public static boolean isOn(Context context) {
        return context.getPackageManager().getComponentEnabledSetting(alias(context))
                == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    public static void set(Context context, boolean on) {
        if (on == isOn(context)) {
            return;
        }
        context.getPackageManager().setComponentEnabledSetting(alias(context),
                on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                PackageManager.DONT_KILL_APP);
        AppLog.d(TAG, "Home button opens 7xDash: " + on);
    }

    /** Beta features were switched: without them the Home button goes back to Zeekr. */
    public static void betaChanged(Context context, boolean betaOn) {
        if (!betaOn) {
            set(context, false);
        }
    }

    private static Intent homeIntent() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    }

    /** Presses Home for the person: with 7xDash just switched on, Android asks which home app to use. */
    public static void pressHome(Context context) {
        context.startActivity(homeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** True when the Home button opens 7xDash without asking. */
    public static boolean isDefault(Context context) {
        ResolveInfo info = context.getPackageManager().resolveActivity(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && info.activityInfo != null
                && context.getPackageName().equals(info.activityInfo.packageName);
    }

    /** The car's own home screen (the first home app that is not 7xDash), or null when none is found. */
    @Nullable
    public static Intent stockHome(Context context) {
        List<ResolveInfo> homes = context.getPackageManager().queryIntentActivities(homeIntent(), 0);
        for (ResolveInfo info : homes) {
            if (info.activityInfo == null || context.getPackageName().equals(info.activityInfo.packageName)) {
                continue;
            }
            // Android's fallback home only shows while the device starts
            if ("com.android.settings".equals(info.activityInfo.packageName)) {
                continue;
            }
            return homeIntent()
                    .setComponent(new ComponentName(info.activityInfo.packageName, info.activityInfo.name))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return null;
    }
}
