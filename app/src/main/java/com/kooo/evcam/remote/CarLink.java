package com.kooo.evcam.remote;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * Car side of 7xDash remote watch.
 * Dials {@code /ws/car}, shows a QR from the code the hub sends, and pushes a JPEG
 * only while a phone has an active watch.
 */
public final class CarLink {

    public static final String HTTP = "https://7x-dash.vercel.app";
    public static final String WS = "wss://7xdash-production.up.railway.app";

    /**
     * The hub to dial. Debug builds only: {@code adb shell setprop debug.sevenx.hub ws://10.0.2.2:8787}
     * points the car at a hub on the development machine (an emulator reaches it at 10.0.2.2).
     */
    private static String wsBase() {
        if (com.kooo.evcam.BuildConfig.DEBUG) {
            try {
                Object v = Class.forName("android.os.SystemProperties")
                        .getMethod("get", String.class).invoke(null, "debug.sevenx.hub");
                if (v instanceof String && (((String) v).startsWith("ws://") || ((String) v).startsWith("wss://"))) {
                    return (String) v;
                }
            } catch (Throwable ignored) {
            }
        }
        return WS;
    }

    /** The hub over HTTPS (or HTTP for a debug hub on the development machine). */
    public static String hubHttp() {
        String ws = wsBase();
        return ws.startsWith("wss://") ? "https://" + ws.substring(6) : "http://" + ws.substring(5);
    }

    public interface Ui {
        void onLink(Snapshot snap);
    }

    /**
     * Outside speaker and megaphone volume, set from 7xDash web. {@link #status} is the car's
     * {@code {"t":"speaker",…}} message; {@link #command} runs on the main thread.
     */
    public interface Speaker {
        JSONObject status();

        void command(JSONObject msg);
    }

    /**
     * Whether each camera can be watched now, for 7xDash web: {@link #status} is the car's
     * {@code {"t":"cams","drive":…,"driver":…,"backseat":…}} message. Main thread.
     */
    public interface Cams {
        JSONObject status();
    }

    /** Fired when the phone starts/stops watch or changes camera source. */
    public interface WatchListener {
        void onWatch(boolean watching, String source);

        /**
         * The phone cannot play the live video ({@code {"t":"novideo","reason":…}} from 7xDash web):
         * send stills for the rest of this watch. Main thread.
         */
        default void onNoVideo(String reason) {
        }

        /**
         * A phone joined or lost packets ({@code {"t":"key"}}): the next video frame should be a
         * keyframe so it can start decoding at once. Main thread.
         */
        default void onKeyRequest() {
        }

        /**
         * Retry pressed on 7xDash web ({@code {"t":"retry"}}): look for the cameras again and
         * start the live picture over. Main thread.
         */
        default void onRetry() {
        }
    }

    public static final class Snapshot {
        public final String state;
        public final String code;
        public final String url;
        public final String email;
        public final boolean watching;
        public final String source;

        Snapshot(String state, String code, String url, String email, boolean watching, String source) {
            this.state = state;
            this.code = code;
            this.url = url;
            this.email = email;
            this.watching = watching;
            this.source = source;
        }
    }

    private final Context context;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(10, TimeUnit.SECONDS)
            .build();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService jpegExec = Executors.newSingleThreadExecutor();
    private final AtomicBoolean watching = new AtomicBoolean(false);
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean reconnectPosted = new AtomicBoolean(false);
    private final AtomicInteger generation = new AtomicInteger(0);
    /** Failed dials in a row; the first retry is quick, later ones back off. */
    private final AtomicInteger retries = new AtomicInteger(0);
    private static final long RETRY_FIRST_MS = 500L;
    private static final long RETRY_MAX_MS = 8000L;

    private WebSocket socket;
    private long lastPushMs;
    private String email = "";
    private volatile String source = "drive";
    private String lastCode = "";
    private Ui ui;
    private WatchListener watchListener;
    private volatile Speaker speaker;
    private volatile Cams cams;
    /** The last {@code {"t":"cams",…}} sent, so only a change goes out again. */
    private String lastCams;
    /** The last {@code {"t":"nav",…}} sent, so only a change goes out again. */
    private volatile String lastNav;
    /** Navigation's state changes on its own (the trip, a place from the iPhone): look this often. */
    private static final long NAV_CHECK_MS = 5_000L;
    private final Runnable navCheck = new Runnable() {
        @Override
        public void run() {
            sendNav(socket, false);
            sendCams(socket, false);
            if (running.get()) {
                handler.postDelayed(this, NAV_CHECK_MS);
            }
        }
    };

    /** A QR code lives 10 min on the hub; swap it before then while nobody is linked. */
    private static final long CODE_REFRESH_MS = 8 * 60 * 1000L;
    private final Runnable codeRefresh = new Runnable() {
        @Override
        public void run() {
            if (running.get() && email.isEmpty()) {
                refreshCode();
            }
            armCodeRefresh();
        }
    };

    private final Runnable reconnect = new Runnable() {
        @Override
        public void run() {
            reconnectPosted.set(false);
            if (running.get()) {
                dial();
            }
        }
    };

    public CarLink(Context context) {
        this.context = context.getApplicationContext();
    }

    public void setUi(Ui ui) {
        this.ui = ui;
    }

    public void setWatchListener(WatchListener listener) {
        this.watchListener = listener;
    }

    public void setCams(Cams cams) {
        this.cams = cams;
    }

    /**
     * Tells the hub which cameras can be watched now. Only when it changed, unless {@code force}.
     * Main thread.
     */
    private void sendCams(WebSocket ws, boolean force) {
        Cams current = cams;
        if (current == null || ws == null) {
            return;
        }
        try {
            JSONObject msg = current.status();
            if (msg == null) {
                return;
            }
            msg.put("t", "cams");
            String text = msg.toString();
            if (force || !text.equals(lastCams)) {
                lastCams = text;
                ws.send(text);
            }
        } catch (Exception ignored) {
        }
    }

    public void setSpeaker(Speaker speaker) {
        this.speaker = speaker;
        sendSpeaker();
    }

    /** Tells the hub the speaker state now (on, volumes). Safe from any thread. */
    public void sendSpeaker() {
        sendSpeaker(socket);
    }

    private void sendSpeaker(WebSocket ws) {
        Speaker current = speaker;
        if (current == null || ws == null) {
            return;
        }
        try {
            JSONObject msg = current.status();
            if (msg != null) {
                msg.put("t", "speaker");
                ws.send(msg.toString());
            }
        } catch (Exception ignored) {
        }
    }

    public void start() {
        running.set(true);
        dial();
        armCodeRefresh();
        handler.removeCallbacks(navCheck);
        handler.postDelayed(navCheck, NAV_CHECK_MS);
    }

    /**
     * Tells the hub Navigation's state: whether it takes places from the web, where it is
     * going, the trip, how the last place went. Only when it changed, unless {@code force}.
     */
    private void sendNav(WebSocket ws, boolean force) {
        if (ws == null) {
            return;
        }
        try {
            String msg = com.kooo.evcam.nav.NavRemote.status(context).toString();
            if (force || !msg.equals(lastNav)) {
                lastNav = msg;
                ws.send(msg);
            }
        } catch (Exception ignored) {
        }
    }

    /** Ask the hub for a new QR code. The old one stops working. */
    public void refreshCode() {
        WebSocket ws = socket;
        if (ws == null) {
            return;
        }
        try {
            JSONObject msg = new JSONObject();
            msg.put("t", "code");
            ws.send(msg.toString());
        } catch (Exception ignored) {
        }
    }

    private void armCodeRefresh() {
        handler.removeCallbacks(codeRefresh);
        if (running.get()) {
            handler.postDelayed(codeRefresh, CODE_REFRESH_MS);
        }
    }

    public void stop() {
        running.set(false);
        generation.incrementAndGet();
        handler.removeCallbacks(reconnect);
        handler.removeCallbacks(codeRefresh);
        handler.removeCallbacks(navCheck);
        reconnectPosted.set(false);
        watching.set(false);
        WebSocket ws = socket;
        socket = null;
        if (ws != null) {
            ws.close(1000, "stop");
        }
        jpegExec.shutdown();
    }

    public boolean isWatching() {
        return watching.get();
    }

    /** What the phone asked to see: drive, ch1–ch4, driver, backseat. */
    public String watchSource() {
        return source;
    }

    public void pushPreview(Bitmap frame) {
        if (!watching.get() || frame == null) {
            if (frame != null) {
                frame.recycle();
            }
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastPushMs < 350) {
            frame.recycle();
            return;
        }
        lastPushMs = now;
        if (jpegExec.isShutdown()) {
            frame.recycle();
            return;
        }
        jpegExec.execute(() -> {
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
                if (!frame.compress(Bitmap.CompressFormat.JPEG, 55, out)) {
                    return;
                }
                WebSocket ws = socket;
                if (ws != null && watching.get() && ws.queueSize() <= JPEG_BACKLOG_BYTES) {
                    ws.send(ByteString.of(out.toByteArray()));
                }
            } finally {
                frame.recycle();
            }
        });
    }

    /**
     * Above this much unsent uplink a still is skipped: the next one is newer anyway. Without the
     * limit a slow uplink queues stills until OkHttp (16 MB cap) closes the socket and the watch drops.
     */
    private static final long JPEG_BACKLOG_BYTES = 256 * 1024;

    /** Above this much unsent uplink, video deltas are dropped until the next keyframe. */
    private static final long VIDEO_BACKLOG_BYTES = 768 * 1024;
    private volatile boolean videoNeedKey;

    /**
     * One H.264 packet (see {@link RemoteStream#frame}). Order matters, so nothing is
     * coalesced; when the uplink backs up, deltas are dropped until a keyframe fits.
     *
     * @return false when the packet was dropped
     */
    public boolean pushVideo(byte[] packet, boolean key) {
        if (!watching.get() || packet == null || packet.length == 0) {
            return true;
        }
        WebSocket ws = socket;
        if (ws == null) {
            return true;
        }
        if (ws.queueSize() > VIDEO_BACKLOG_BYTES) {
            videoNeedKey = true;
            return false;
        }
        if (videoNeedKey && !key) {
            return false;
        }
        videoNeedKey = false;
        ws.send(ByteString.of(packet));
        return true;
    }

    /** Already a JPEG. Caller owns the array. */
    public void pushJpeg(byte[] jpeg) {
        if (!watching.get() || jpeg == null || jpeg.length == 0) {
            return;
        }
        WebSocket ws = socket;
        if (ws != null && ws.queueSize() <= JPEG_BACKLOG_BYTES) {
            ws.send(ByteString.of(jpeg));
        }
    }

    /**
     * Where did I park ({@code {"t":"park",…}}). Underground there is often no signal, so the
     * newest one waits here and goes out on every hello until the hub says {@code parked}.
     */
    private volatile String pendingPark;

    public void sendPark(String json) {
        pendingPark = json;
        flushPark();
    }

    private void flushPark() {
        String json = pendingPark;
        WebSocket ws = socket;
        if (json != null && ws != null && !email.isEmpty()) {
            ws.send(json);
        }
    }

    private void dial() {
        int gen = generation.incrementAndGet();
        WebSocket old = socket;
        if (old != null) {
            old.cancel();
        }
        publish("CONNECTING", "", email);
        Request req = new Request.Builder().url(wsBase() + "/ws/car").build();
        socket = client.newWebSocket(req, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                if (gen != generation.get()) {
                    return;
                }
                try {
                    JSONObject hello = new JSONObject();
                    hello.put("t", "hello");
                    hello.put("device", deviceId());
                    webSocket.send(hello.toString());
                } catch (Exception ignored) {
                }
                retries.set(0);
                publish("ONLINE", "", email);
                sendSpeaker(webSocket);
                sendNav(webSocket, true);
                handler.post(() -> sendCams(webSocket, true));
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                if (gen != generation.get()) {
                    return;
                }
                try {
                    JSONObject j = new JSONObject(text);
                    String type = j.optString("t");
                    if ("hello".equals(type)) {
                        email = j.optString("email");
                        boolean wasWatching = watching.get();
                        String prevSource = source;
                        watching.set(j.optBoolean("watch", false));
                        source = norm(j.optString("source", source));
                        if (watching.get()) {
                            lastPushMs = 0L;
                        }
                        publish("ONLINE", j.optString("code"), email);
                        notifyWatch(wasWatching, prevSource);
                        flushPark();
                    } else if ("parked".equals(type)) {
                        String sent = pendingPark;
                        if (sent != null && j.optLong("at") == new JSONObject(sent).optLong("at")) {
                            pendingPark = null;
                        }
                    } else if ("code".equals(type)) {
                        publish("ONLINE", j.optString("code"), email);
                        handler.post(CarLink.this::armCodeRefresh);
                    } else if ("linked".equals(type)) {
                        email = j.optString("email", email);
                        publish("LINKED", "", email);
                        flushPark();
                    } else if ("unlinked".equals(type)) {
                        email = "";
                        boolean wasWatching = watching.get();
                        String prevSource = source;
                        watching.set(false);
                        publish("ONLINE", j.optString("code"), "");
                        notifyWatch(wasWatching, prevSource);
                    } else if ("watch".equals(type)) {
                        boolean wasWatching = watching.get();
                        String prevSource = source;
                        source = norm(j.optString("source", "drive"));
                        watching.set(true);
                        lastPushMs = 0L;
                        publish("ONLINE", "", email);
                        notifyWatch(wasWatching, prevSource);
                    } else if ("speaker".equals(type)) {
                        Speaker current = speaker;
                        if (current != null) {
                            handler.post(() -> current.command(j));
                        }
                    } else if ("novideo".equals(type)) {
                        WatchListener listener = watchListener;
                        String reason = j.optString("reason");
                        if (listener != null) {
                            handler.post(() -> listener.onNoVideo(reason));
                        }
                    } else if ("key".equals(type)) {
                        WatchListener listener = watchListener;
                        if (listener != null) {
                            handler.post(listener::onKeyRequest);
                        }
                    } else if ("retry".equals(type)) {
                        RemoteViewLog.line("retry asked (Retry button or the hub)");
                        WatchListener listener = watchListener;
                        if (listener != null) {
                            handler.post(() -> {
                                listener.onRetry();
                                sendCams(socket, true);
                            });
                        }
                    } else if ("volume".equals(type)) {
                        // The car's main volume, one step per tap on 7xDash web
                        int step = j.optInt("step");
                        if (step == 1 || step == -1) {
                            com.kooo.evcam.audio.CarVolume.step(context, step);
                            com.kooo.evcam.analytics.Analytics.event("remote",
                                    "command", step > 0 ? "volume_up" : "volume_down");
                            com.kooo.evcam.blackbox.BlackBox.note("car-link: volume " + (step > 0 ? "up" : "down"));
                        }
                    } else if ("place".equals(type)) {
                        // Navigation: a link or a place name typed on 7xDash web
                        String place = j.optString("text");
                        handler.post(() -> com.kooo.evcam.nav.NavRemote.place(context, place,
                                () -> sendNav(socket, true)));
                        com.kooo.evcam.analytics.Analytics.event("remote", "command", "place");
                        com.kooo.evcam.blackbox.BlackBox.note("car-link: place from the web");
                    } else if ("cfg".equals(type)) {
                        // Light Studio from 7xDash web; only the linked account's page reaches here
                        if (!email.isEmpty()) {
                            RemoteSettings.handle(context, j, answer -> {
                                WebSocket ws = socket;
                                if (ws != null) {
                                    ws.send(answer);
                                }
                            });
                        }
                    } else if ("idle".equals(type)) {
                        boolean wasWatching = watching.get();
                        String prevSource = source;
                        watching.set(false);
                        publish("ONLINE", "", email);
                        notifyWatch(wasWatching, prevSource);
                    }
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                if (gen != generation.get()) {
                    return;
                }
                dropWatch();
                publish("OFFLINE " + code, "", email);
                scheduleReconnect();
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                if (gen != generation.get()) {
                    return;
                }
                dropWatch();
                String msg = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                publish("FAIL " + msg, "", email);
                scheduleReconnect();
            }
        });
    }

    private void publish(String state, String code, String mail) {
        if (code != null && !code.trim().isEmpty()) {
            lastCode = code.trim().toUpperCase();
        }
        String url = lastCode.isEmpty() ? "" : HTTP + "/link?c=" + lastCode;
        Snapshot snap = new Snapshot(state, lastCode, url, mail == null ? "" : mail, watching.get(), source);
        Ui target = ui;
        if (target == null) {
            return;
        }
        handler.post(() -> {
            if (ui != null) {
                ui.onLink(snap);
            }
        });
    }

    private void scheduleReconnect() {
        if (!running.get()) {
            return;
        }
        if (!reconnectPosted.compareAndSet(false, true)) {
            return;
        }
        int n = Math.min(retries.getAndIncrement(), 4);
        handler.postDelayed(reconnect, Math.min(RETRY_FIRST_MS << n, RETRY_MAX_MS));
    }

    /** Link dropped: nobody is watching any more. Tell the listener so it lets the cameras go. */
    private void dropWatch() {
        boolean wasWatching = watching.getAndSet(false);
        notifyWatch(wasWatching, source);
    }

    private void notifyWatch(boolean wasWatching, String prevSource) {
        boolean now = watching.get();
        String src = source;
        if (now == wasWatching && src.equals(prevSource == null ? "" : prevSource)) {
            return;
        }
        WatchListener listener = watchListener;
        if (listener == null) {
            return;
        }
        handler.post(() -> listener.onWatch(now, src));
    }

    private String deviceId() {
        String aid = "";
        try {
            aid = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        } catch (Exception ignored) {
        }
        String model = (Build.MANUFACTURER + "_" + Build.MODEL).replace(' ', '_');
        if (aid == null || aid.isEmpty()) {
            return model;
        }
        return model + "_" + aid;
    }

    /** Same whitelist as the hub / web client. */
    public static String normalizeSource(String raw) {
        String s = raw == null ? "" : raw.trim().toLowerCase();
        if ("drive".equals(s) || "driver".equals(s) || "backseat".equals(s)
                || "ch1".equals(s) || "ch2".equals(s) || "ch3".equals(s) || "ch4".equals(s)) {
            return s;
        }
        return "drive";
    }

    private static String norm(String raw) {
        return normalizeSource(raw);
    }
}
