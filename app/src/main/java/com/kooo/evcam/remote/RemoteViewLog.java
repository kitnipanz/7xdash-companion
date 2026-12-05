package com.kooo.evcam.remote;

import com.kooo.evcam.AppLog;
import com.kooo.evcam.RemoteLog;

import java.util.HashSet;
import java.util.Set;

/**
 * The live view's own trace, a few lines per watch under the tag {@value #TAG}: watch start and stop,
 * whether the cameras could be used, the picture's path, the first picture or none, stills the
 * camera turned down, retries. Sent with the car's live logs ({@link RemoteLog}) so a watch that
 * gave no picture can be read afterwards in car_logs, or on 7x-dash's Car log.
 */
public final class RemoteViewLog {

    public static final String TAG = "RemoteView";

    /** Reasons a still was turned down in this watch: each goes once (the canvas asks every tick). */
    private static final Set<String> refused = new HashSet<>();

    private RemoteViewLog() {
    }

    public static void line(String message) {
        AppLog.i(TAG, message);
        RemoteLog.info(TAG, message);
    }

    /** A new watch: refusals are told again. */
    static synchronized void newWatch() {
        refused.clear();
    }

    /** A still the camera did not take; once per reason and watch. */
    public static void stillRefused(String reason) {
        synchronized (RemoteViewLog.class) {
            if (!refused.add(reason)) {
                return;
            }
        }
        line("still refused: " + reason);
    }
}
