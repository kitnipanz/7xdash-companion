package com.kooo.evcam.remote;

import android.content.Context;

import com.kooo.evcam.AppLog;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Remote settings: what the 7xDash web page asks of the car over the Car Link, and the car's
 * answers. 7xDash takes Light Studio only (Stargate designs and DRL patterns); 7xbox takes more.
 *
 * <p>A request is {@code {"t":"cfg","id":N,"op":"stargate.get",…}}; the answer goes back with the
 * same {@code id} and {@code op}, {@code "ok":true} and what was asked for, or {@code "ok":false}
 * and {@code "error"}. The hub only passes them on, and only between a car and the account it is
 * linked to.</p>
 *
 * <p>One request at a time, off the main thread.</p>
 */
public final class RemoteSettings {

    private static final String TAG = "RemoteSettings";

    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();

    private RemoteSettings() {
    }

    /** {@code answer} gets the reply, on the worker thread. */
    static void handle(Context context, JSONObject req, Consumer<String> answer) {
        WORK.execute(() -> {
            String op = req.optString("op");
            JSONObject out;
            try {
                out = run(context.getApplicationContext(), op, req);
                out.put("ok", true);
            } catch (Throwable error) {
                AppLog.w(TAG, "remote settings " + op + ": " + error);
                out = new JSONObject();
                try {
                    out.put("ok", false);
                    out.put("error", error.getMessage() == null ? error.toString() : error.getMessage());
                } catch (Exception ignored) {
                    // an empty answer still ends the page's wait
                }
            }
            try {
                out.put("t", "cfg");
                out.put("id", req.opt("id"));
                out.put("op", op);
            } catch (Exception ignored) {
                // as above
            }
            answer.accept(out.toString());
        });
    }

    private static JSONObject run(Context context, String op, JSONObject req) throws Exception {
        if (op.startsWith("stargate.")) {
            return com.kooo.evcam.light.LightRemote.stargate(context, op, req);
        }
        if (op.startsWith("drl.")) {
            return com.kooo.evcam.light.LightRemote.drl(context, op, req);
        }
        throw new IllegalArgumentException("7xDash does not have this setting; it needs 7xbox");
    }
}
