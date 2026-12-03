package com.kooo.evcam;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Sends this car's logs to the 7xDash hub as they happen, unless the driver turned off
 * Settings → Send logs to 7xDash (on by default). The hub keeps them in Firestore per car
 * ({@code car_logs/<device id>/lines}) for 14 days.
 *
 * <p>What goes: warnings and errors with their stack traces (the same ones {@code warnings.log}
 * keeps, so a message repeating every frame goes once a minute), the lines of features being tried
 * on the car ({@link #info}), and a crash with its full stack trace. Lines wait in memory and go
 * together every {@link #FLUSH_MS}; a crash is saved to a file and sent on the next start.
 */
public final class RemoteLog {

    private static final String TAG = "RemoteLog";
    private static final String PREFS = "remote_log";
    private static final String KEY_ON = "on";
    /** On unless the driver turned it off. */
    static final boolean DEFAULT_ON = true;
    private static final String PENDING_FILE = "remote-log-pending.json";

    static final long FLUSH_MS = 5_000;
    private static final int MAX_QUEUE = 1000;
    private static final int MAX_BATCH = 200;
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private static volatile Context app;
    private static volatile boolean on;
    private static final List<JSONObject> QUEUE = new ArrayList<>();
    private static Handler sender;
    private static boolean flushBooked;
    private static OkHttpClient client;

    private RemoteLog() {
    }

    /** From {@link AppLog#init}: remembers the setting and sends a crash left from last time. */
    static void init(Context context) {
        app = context.getApplicationContext();
        on = prefs(app).getBoolean(KEY_ON, DEFAULT_ON);
        if (on) {
            sender().post(RemoteLog::sendPending);
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context context) {
        return prefs(context).getBoolean(KEY_ON, DEFAULT_ON);
    }

    public static void setEnabled(Context context, boolean value) {
        app = context.getApplicationContext();
        prefs(context).edit().putBoolean(KEY_ON, value).apply();
        on = value;
        if (value) {
            info(TAG, "sending logs on (" + BuildConfig.VERSION_NAME + ", " + Build.DISPLAY + ")");
        } else {
            synchronized (QUEUE) {
                QUEUE.clear();
            }
        }
    }

    /** The id this car's logs are kept under: the same one remote watch uses. */
    public static String deviceId(Context context) {
        String aid = "";
        try {
            aid = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        } catch (Exception ignored) {
        }
        String model = (Build.MANUFACTURER + "_" + Build.MODEL).replace(' ', '_');
        return aid == null || aid.isEmpty() ? model : model + "_" + aid;
    }

    /** A line worth sending even though it is not a warning (what a feature on trial did). */
    public static void info(String tag, String message) {
        add("I", tag, message);
    }

    /** From AppLog: a warning or error that passed its once-a-minute check. */
    static void warning(int level, String tag, String message) {
        if ("CRASH".equals(tag)) {
            // The crash handler's own line; crash() sends it, once, even when it repeats
            return;
        }
        add(level >= Log.ERROR ? "E" : "W", tag, message);
    }

    private static void add(String lv, String tag, String message) {
        if (!on || app == null) {
            return;
        }
        JSONObject line = line(lv, tag, message);
        if (line == null) {
            return;
        }
        synchronized (QUEUE) {
            QUEUE.add(line);
            if (QUEUE.size() > MAX_QUEUE) {
                QUEUE.subList(0, QUEUE.size() - MAX_QUEUE).clear();
            }
            if (flushBooked) {
                return;
            }
            flushBooked = true;
        }
        sender().postDelayed(RemoteLog::flush, FLUSH_MS);
    }

    private static JSONObject line(String lv, String tag, String message) {
        try {
            return new JSONObject()
                    .put("at", System.currentTimeMillis())
                    .put("lv", lv)
                    .put("tag", tag == null ? "" : tag)
                    .put("msg", message == null ? "" : message);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * From the crash handler: the crash and the lines still waiting go to a file, sent on the next
     * start (the process is about to die; no time for the network).
     */
    static void crash(Thread thread, Throwable t) {
        Context c = app;
        if (!on || c == null) {
            return;
        }
        try {
            JSONArray all = new JSONArray();
            synchronized (QUEUE) {
                for (JSONObject l : QUEUE) {
                    all.put(l);
                }
                QUEUE.clear();
            }
            all.put(line("E", "CRASH", "Crash on thread " + thread.getName() + "\n"
                    + Log.getStackTraceString(t)));
            java.nio.file.Files.write(new File(c.getFilesDir(), PENDING_FILE).toPath(),
                    all.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable e) {
            Log.w(TAG, "crash not saved: " + e);
        }
    }

    private static synchronized Handler sender() {
        if (sender == null) {
            HandlerThread thread = new HandlerThread("remote-log");
            thread.start();
            sender = new Handler(thread.getLooper());
        }
        return sender;
    }

    private static synchronized OkHttpClient client() {
        if (client == null) {
            client = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build();
        }
        return client;
    }

    /** On the sender thread: everything waiting, in batches; what fails waits for the next try. */
    private static void flush() {
        List<JSONObject> batch;
        synchronized (QUEUE) {
            flushBooked = false;
            if (!on || QUEUE.isEmpty()) {
                return;
            }
            batch = new ArrayList<>(QUEUE.subList(0, Math.min(MAX_BATCH, QUEUE.size())));
            QUEUE.subList(0, batch.size()).clear();
        }
        JSONArray lines = new JSONArray();
        for (JSONObject l : batch) {
            lines.put(l);
        }
        if (!post(lines)) {
            synchronized (QUEUE) {
                QUEUE.addAll(0, batch);
                if (QUEUE.size() > MAX_QUEUE) {
                    QUEUE.subList(MAX_QUEUE, QUEUE.size()).clear();
                }
            }
            // Offline (tunnel, no 4G): try again in a while rather than every few seconds
            book(30_000);
            return;
        }
        synchronized (QUEUE) {
            if (QUEUE.isEmpty()) {
                return;
            }
        }
        book(1_000);
    }

    private static void book(long delay) {
        synchronized (QUEUE) {
            if (flushBooked) {
                return;
            }
            flushBooked = true;
        }
        sender().postDelayed(RemoteLog::flush, delay);
    }

    private static void sendPending() {
        Context c = app;
        if (c == null) {
            return;
        }
        File f = new File(c.getFilesDir(), PENDING_FILE);
        if (!f.isFile()) {
            return;
        }
        try {
            JSONArray lines = new JSONArray(new String(java.nio.file.Files.readAllBytes(f.toPath()),
                    StandardCharsets.UTF_8));
            if (post(lines)) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        } catch (Exception e) {
            Log.w(TAG, "pending crash: " + e);
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    private static boolean post(JSONArray lines) {
        Context c = app;
        if (c == null) {
            return false;
        }
        try {
            JSONObject body = new JSONObject()
                    .put("device", deviceId(c))
                    .put("version", BuildConfig.VERSION_NAME)
                    .put("lines", lines);
            Request req = new Request.Builder()
                    .url(com.kooo.evcam.remote.CarLink.hubHttp() + "/api/carlog")
                    .post(RequestBody.create(body.toString(), JSON))
                    .build();
            try (Response res = client().newCall(req).execute()) {
                // 4xx: the hub will never take this batch (bad or too many); drop it, do not loop
                return res.isSuccessful() || (res.code() >= 400 && res.code() < 500);
            }
        } catch (Exception e) {
            // Logged with Log, not AppLog: a failed send must not queue another line to send
            Log.w(TAG, "send failed: " + e);
            return false;
        }
    }
}
