package com.kooo.evcam.light;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;

import com.kooo.evcam.telemetry.Telemetry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Paints a {@link StargateAnimation} on the Stargate light curtain through the car's own light
 * show service ({@code com.zeekr.swe.lightshow}). The service is exported with no permission; its
 * AIDL is not public, so the calls are made by hand with the transaction codes below.
 *
 * <p>Setting up: bind, register as a client, get the player, mark the app in front. No car show
 * needs to run first ({@link Act#NONE}); a show started first plays on the same player and fights
 * the dots.
 *
 * <p>The packet, as the car's own Draw and Say hello screens send it:
 * {@code IPlayerInterface.sendMatrixData(byte[1841] dots, 1, count)}, the dots in
 * {@link StargateFrame.Layout#PCM}, {@code 1} the frame count of the packet and {@code count} a
 * number from 1 to 249 that changes when the picture changes. The car's screens send the same
 * frame again every 40 ms and its charging display every 80 ms: the lamps fall back by
 * themselves when nothing comes. So a still picture and an animation are both streamed every
 * {@link #STREAM_MS} while the service stays bound, until {@link #forget}.
 * Any gear: the car's own light show service decides when the curtain may light.
 */
public final class StargateCurtain {

    public static final String PACKAGE = "com.zeekr.swe.lightshow";
    private static final String SERVICE = "com.zeekr.lightshowservice.LightShowService";

    private static final String MAIN = "com.zeekr.lightshow.aidl.IMainLightShow";
    private static final String PLAYER = "com.zeekr.lightshow.aidl.player.IPlayerInterface";
    private static final String DATA = "com.zeekr.lightshow.aidl.light.ILightDataInterface";

    // IMainLightShow
    private static final int MAIN_REGISTER = 1;
    private static final int MAIN_DATA = 4;
    private static final int MAIN_PLAYER = 5;
    // IPlayerInterface
    private static final int PLAYER_STOP = 3;
    /** setAppForeground(boolean) */
    private static final int PLAYER_ENABLE = 4;
    /** sendMatrixData(byte[] dots, int frameCount, int count) */
    private static final int PLAYER_FRAME = 5;
    private static final int PLAYER_START = 8;
    private static final int PLAYER_PREVIEW = 9;
    // ILightDataInterface
    private static final int DATA_SHOWS = 11;
    /** Show types asked for in turn; the first one with a show is used. */
    private static final int[] SHOW_TYPES = {7, 1, 8};

    /** How often {@link #hold} checks the stream is still running. */
    public static final long HOLD_EVERY_MS = 35_000;
    /** How often the current frame is handed over, as the car's own charging display does. */
    static final long STREAM_MS = 80;
    /** Fastest animation frame: one new picture per stream packet. */
    static final long MIN_FRAME_MS = STREAM_MS;
    /** The car's screens count their pictures from 1 to 249, then start at 1 again. */
    private static final int MAX_COUNT = 249;
    /** Logo lamp brightness sent with each frame; 0 as the car's own Draw screen sends. */
    private static final byte LOGO = 0;
    private static final long CONNECT_TIMEOUT_MS = 8_000;

    private static final String PREFS = "stargate_studio";
    private static final String KEY_FRAMES = "painted_frames";
    private static final String KEY_MS = "painted_ms";
    // New keys: the old ones held guesses that crash the car's service, and preview by default
    private static final String KEY_LAYOUT = "wire_layout";
    private static final String KEY_ACT = "act_v2";
    private static final String KEY_AS = "register_as";
    private static final String KEY_PAINTED_AT = "painted_at";

    /** What to do before handing over the dots. */
    public enum Act {
        /** Preview one of the car's shows first. */
        PREVIEW,
        /** Start one of the car's shows first. */
        START,
        /** Only hand over the dots, as the car's own Draw screen does. */
        NONE
    }

    /** The name given to the light show service when registering as its client. */
    public enum As {
        /** 7xDash's own package name. */
        APP,
        /**
         * The package of the app 7xDash runs inside (a container some cars need to run apps at all).
         * The car sees calls coming from that app: a service that checks the name against the caller
         * would turn 7xDash's own name down. The same as {@link #APP} when installed the plain way.
         */
        HOST,
        /** Do not register. */
        SKIP
    }

    public static As registerAs(Context context) {
        try {
            return As.valueOf(prefs(context).getString(KEY_AS, "APP"));
        } catch (IllegalArgumentException e) {
            return As.APP;
        }
    }

    public static void setRegisterAs(Context context, As as) {
        prefs(context).edit().putString(KEY_AS, as.name()).apply();
    }

    /**
     * The package of the app this one runs inside, or null when it is installed the plain way. Told
     * by where its data is kept (a container keeps a guest's files under its own package's folder)
     * and by the process's name.
     */
    public static String hostPackage(Context app) {
        String own = app.getPackageName();
        try {
            String dir = app.getApplicationInfo().dataDir;
            if (dir == null) {
                dir = app.getFilesDir().getParent();
            }
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("^/data/(?:user(?:_de)?/\\d+|data)/([A-Za-z0-9_.]+)").matcher(dir == null ? "" : dir);
            if (m.find() && !m.group(1).equals(own)) {
                return m.group(1);
            }
        } catch (Exception ignored) {
            // the process's name is tried next
        }
        String process = processName();
        if (process != null) {
            String base = process.contains(":") ? process.substring(0, process.indexOf(':')) : process;
            if (base.contains(".") && !base.equals(own)) {
                return base;
            }
        }
        return null;
    }

    private static String processName() {
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader("/proc/self/cmdline"))) {
            String line = r.readLine();
            return line == null ? null : line.replace("\0", "").trim();
        } catch (Exception e) {
            return null;
        }
    }

    /** How this app is seen by the car: user id, the packages of that user, where its data is, its process, its host. */
    private static String runsAs(Context app) {
        String packages;
        try {
            String[] p = app.getPackageManager().getPackagesForUid(android.os.Process.myUid());
            packages = p == null ? "none" : java.util.Arrays.toString(p);
        } catch (Exception e) {
            packages = e.getClass().getSimpleName();
        }
        String host = hostPackage(app);
        return "runs as uid " + android.os.Process.myUid() + " " + packages + ", data " + app.getApplicationInfo().dataDir
                + ", process " + processName() + ", " + (host == null ? "no container" : "inside " + host)
                + ", device " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL;
    }

    /** The name to register with, as chosen; null to skip. */
    private static String registerName(Context app) {
        switch (registerAs(app)) {
            case SKIP:
                return null;
            case HOST:
                String host = hostPackage(app);
                if (host == null) {
                    StargateLog.i("register as host: not in a container, own name used");
                    return app.getPackageName();
                }
                return host;
            case APP:
            default:
                return app.getPackageName();
        }
    }

    public interface Result {
        /** On the main thread. */
        void done(boolean ok, String line);
    }

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static Handler work;

    // Hold (still pictures)
    private static boolean holding;
    private static Context holdContext;
    private static final Runnable HOLD_TICK = new Runnable() {
        @Override
        public void run() {
            if (!holding || holdContext == null) {
                return;
            }
            StargateAnimation a = painted(holdContext);
            if (a == null) {
                stopHold();
                return;
            }
            if (!isPlaying()) {
                Context c = holdContext;
                StargateLog.i("hold: stream not running, starting it again");
                play(c, a.copy(), (ok, line) -> {
                    StargateLog.i("hold: " + line);
                    if (!ok) {
                        alert(c, "Hold: " + line);
                    }
                });
            }
            MAIN_HANDLER.postDelayed(this, HOLD_EVERY_MS);
        }
    };

    // The stream. Each play gets a new generation, each (re)connection a new link; a stream loop
    // whose generation or link changed stops.
    private static volatile int generation;
    private static volatile int link;
    private static ServiceConnection playConnection;
    private static Context playContext;
    private static volatile IBinder livePlayer;
    private static volatile int framesPushed;
    /** The picture number sent with the frame, 1 to {@link #MAX_COUNT}. */
    private static int count;

    private StargateCurtain() {
    }

    public static boolean installed(Context context) {
        try {
            context.getPackageManager().getPackageInfo(PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    // ================================================================= settings

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static StargateFrame.Layout layout(Context context) {
        try {
            return StargateFrame.Layout.valueOf(prefs(context).getString(KEY_LAYOUT, "PCM"));
        } catch (IllegalArgumentException e) {
            return StargateFrame.Layout.PCM;
        }
    }

    public static void setLayout(Context context, StargateFrame.Layout layout) {
        prefs(context).edit().putString(KEY_LAYOUT, layout.name()).apply();
    }

    public static Act act(Context context) {
        try {
            return Act.valueOf(prefs(context).getString(KEY_ACT, "NONE"));
        } catch (IllegalArgumentException e) {
            return Act.NONE;
        }
    }

    public static void setAct(Context context, Act act) {
        prefs(context).edit().putString(KEY_ACT, act.name()).apply();
    }

    /** The last picture or animation sent, or null. */
    public static StargateAnimation painted(Context context) {
        String s = prefs(context).getString(KEY_FRAMES, null);
        return s == null ? null : StargateAnimation.load(s, prefs(context).getInt(KEY_MS, 0));
    }

    public static long paintedAt(Context context) {
        return prefs(context).getLong(KEY_PAINTED_AT, 0);
    }

    // ================================================================= paint

    /**
     * Streams a still picture or an animation to the curtain until {@link #forget} or the next
     * paint. Remembers it as what is on the curtain.
     */
    public static void paint(Context context, StargateAnimation animation, Result result) {
        Context app = context.getApplicationContext();
        StargateLog.attach(app);
        StargateLog.i("send " + (animation.isAnimated()
                ? animation.size() + " frames, " + animation.frameMs + " ms" : "still")
                + " · layout " + layout(app) + ", act " + act(app)
                + ", gear " + Telemetry.get().latest().gear
                + ", service " + (installed(app) ? "installed" : "MISSING"));
        stopPlaying(false);
        StargateAnimation copy = animation.copy();
        Result remember = (ok, line) -> {
            if (!ok) {
                alert(app, line);
            }
            if (ok) {
                prefs(app).edit().putString(KEY_FRAMES, copy.saveFrames()).putInt(KEY_MS, copy.frameMs)
                        .putLong(KEY_PAINTED_AT, System.currentTimeMillis()).apply();
            }
            result.done(ok, line);
        };
        play(app, copy, remember);
    }

    /** Starts the stream of the last picture again, checked every {@link #HOLD_EVERY_MS}, while the app runs. */
    public static void hold(Context context) {
        holdContext = context.getApplicationContext();
        StargateLog.attach(holdContext);
        if (!holding) {
            StargateLog.i("hold on (repaint every " + HOLD_EVERY_MS / 1000 + " s)");
            holding = true;
            MAIN_HANDLER.postDelayed(HOLD_TICK, HOLD_EVERY_MS);
        }
    }

    public static void stopHold() {
        if (holding) {
            StargateLog.i("hold off");
        }
        holding = false;
        MAIN_HANDLER.removeCallbacks(HOLD_TICK);
    }

    public static boolean isHolding() {
        return holding;
    }

    public static boolean isPlaying() {
        return playConnection != null;
    }

    /** Stops holding and playing, and forgets the picture; the car goes back to its own curtain. */
    public static void forget(Context context) {
        StargateLog.attach(context);
        StargateLog.i("stop: curtain back to the car's own");
        stopHold();
        stopPlaying(true);
        prefs(context).edit().remove(KEY_FRAMES).remove(KEY_MS).remove(KEY_PAINTED_AT).apply();
    }

    // ================================================================= errors

    private static final long ALERT_REPEAT_MS = 10_000;
    private static String lastAlert;
    private static long lastAlertAt;

    /**
     * Tells the driver something went wrong, wherever the send came from (page, button, Macro
     * pad, automation). The same line again within {@link #ALERT_REPEAT_MS} is not repeated.
     */
    private static void alert(Context context, String line) {
        Context app = context.getApplicationContext();
        MAIN_HANDLER.post(() -> {
            long now = SystemClock.uptimeMillis();
            if (line.equals(lastAlert) && now - lastAlertAt < ALERT_REPEAT_MS) {
                return;
            }
            lastAlert = line;
            lastAlertAt = now;
            com.kooo.evcam.ui.Notice.makeText(app, app.getString(com.kooo.evcam.R.string.stargate_error_notice, line),
                    android.widget.Toast.LENGTH_LONG).show();
        });
    }

    // ================================================================= threads

    private static synchronized Handler work() {
        if (work == null) {
            HandlerThread thread = new HandlerThread("stargate-curtain");
            thread.start();
            work = new Handler(thread.getLooper());
        }
        return work;
    }

    private static String suffix(Context app, int bytes) {
        return " · " + layout(app).name().toLowerCase(Locale.ROOT) + ", " + bytes + " B";
    }

    private static boolean bind(Context app, Intent intent, ServiceConnection c) {
        try {
            return app.bindService(intent, c, Context.BIND_AUTO_CREATE);
        } catch (Throwable t) {
            StargateLog.w("bindService threw " + t);
            return false;
        }
    }

    private static String describe(Throwable t) {
        StargateLog.w("error: " + android.util.Log.getStackTraceString(t).trim().replace("\n\t", " | "));
        return "Light show service: " + t.getClass().getSimpleName()
                + (t.getMessage() == null ? "" : " " + t.getMessage());
    }

    // ================================================================= animation

    private static void play(Context app, StargateAnimation animation, Result result) {
        int gen = ++generation;
        playContext = app;
        StargateFrame.Layout layout = layout(app);
        List<byte[]> frames = new ArrayList<>(animation.size());
        for (StargateFrame f : animation.frames) {
            frames.add(f.encode(layout, LOGO));
        }
        if (frames.get(0).length != StargateFrame.PCM_BYTES) {
            // The service reads channel 1841 of every frame: a shorter one kills it
            result.done(false, "Format " + layout + " is " + frames.get(0).length + " B; the car needs "
                    + StargateFrame.PCM_BYTES + " B and its light show service stops on anything else");
            return;
        }
        Act act = act(app);
        long frameMs = animation.isAnimated() ? Math.max(MIN_FRAME_MS, animation.frameMs) : 0;
        final boolean[] reported = {false};
        Runnable[] timeout = new Runnable[1];

        java.util.function.BiConsumer<Boolean, String> report = (ok, line) -> MAIN_HANDLER.post(() -> {
            if (reported[0]) {
                return;
            }
            reported[0] = true;
            MAIN_HANDLER.removeCallbacks(timeout[0]);
            StargateLog.i((ok ? "streaming: " : "failed: ") + line);
            if (!ok && gen == generation) {
                stopPlaying(false);
            }
            result.done(ok, line);
        });

        ServiceConnection connection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder main) {
                StargateLog.i("bound " + name.flattenToShortString() + " for streaming");
                work().post(() -> {
                    if (gen != generation) {
                        return;
                    }
                    int myLink = ++link;
                    try {
                        IBinder player = setUp(app, main, act, new String[1]);
                        livePlayer = player;
                        int first = nextCount();
                        push(player, frames.get(0), first, false);
                        watchDeath(app, main, "the first frame was sent");
                        report.accept(true, (frames.size() == 1 ? "Showing a still"
                                : "Playing " + frames.size() + " frames, " + frameMs + " ms each")
                                + ", sent every " + STREAM_MS + " ms" + suffix(app, frames.get(0).length));
                        stream(app, gen, myLink, player, frames, frameMs, SystemClock.uptimeMillis(), 0, first);
                    } catch (Throwable t) {
                        report.accept(false, describe(t));
                    }
                });
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                // The service died; bindService brings it back and onServiceConnected streams again
                link++;
                livePlayer = null;
                StargateLog.w("light show service disconnected while streaming");
                alert(app, "Light show service stopped while streaming");
            }
        };
        playConnection = connection;
        timeout[0] = () -> report.accept(false, "Light show service did not answer");
        if (!bind(app, new Intent().setClassName(PACKAGE, SERVICE), connection)) {
            playConnection = null;
            report.accept(false, "No light show service on this car (" + PACKAGE + ")");
            return;
        }
        MAIN_HANDLER.postDelayed(timeout[0], CONNECT_TIMEOUT_MS);
    }

    /** The next picture number, 1 to {@link #MAX_COUNT}. */
    private static synchronized int nextCount() {
        count = count % MAX_COUNT + 1;
        return count;
    }

    /**
     * Hands over the current frame every {@link #STREAM_MS}: the next frame of an animation when its
     * time has come (with a new picture number), else the same frame again with the same number.
     * Stops when the generation or link changes.
     */
    private static void stream(Context app, int gen, int myLink, IBinder player, List<byte[]> frames,
                               long frameMs, long startedAt, int shown, int shownCount) {
        work().postDelayed(() -> {
            if (gen != generation || myLink != link) {
                return;
            }
            int index = frameMs <= 0 ? 0
                    : (int) (((SystemClock.uptimeMillis() - startedAt) / frameMs) % frames.size());
            int c = index == shown ? shownCount : nextCount();
            try {
                push(player, frames.get(index), c, true);
                framesPushed++;
            } catch (Throwable t) {
                if (!player.isBinderAlive()) {
                    // onServiceDisconnected follows and the stream starts again on reconnecting
                    StargateLog.w("frame not taken, service gone: " + t);
                    return;
                }
                StargateLog.w("frame failed, stopping: " + t);
                alert(app, "Stargate stopped: " + describe(t));
                MAIN_HANDLER.post(() -> {
                    if (gen == generation) {
                        stopPlaying(false);
                    }
                });
                return;
            }
            stream(app, gen, myLink, player, frames, frameMs, startedAt, index, c);
        }, STREAM_MS);
    }

    /** Stops the stream and lets the service go; the car's own curtain comes back by itself. */
    public static void stopPlaying() {
        stopPlaying(true);
    }

    /**
     * Stops the stream and lets the service go. {@code blank} also asks the player to stop, which
     * clears the curtain at once; not when another picture follows straight away.
     */
    private static void stopPlaying(boolean blank) {
        generation++;
        link++;
        ServiceConnection c = playConnection;
        IBinder player = livePlayer;
        playConnection = null;
        livePlayer = null;
        if (c != null) {
            StargateLog.i("stream stopped after " + framesPushed + " packets");
        }
        framesPushed = 0;
        if (blank && player != null) {
            work().post(() -> {
                try {
                    call(player, PLAYER, PLAYER_STOP, "stop", false, p -> {
                    });
                } catch (Throwable t) {
                    StargateLog.w("stop: " + t);
                }
            });
        }
        if (c != null && playContext != null) {
            try {
                playContext.unbindService(c);
            } catch (Throwable ignored) {
            }
        }
    }

    // ================================================================= service deaths

    /** How long after a send the service is watched for dying. */
    static final long WATCH_MS = 5_000;
    /** How long after a death the car's log is read, so the crash report has been written. */
    private static final long CRASH_LOG_DELAY_MS = 1_500;

    /**
     * Logs whether the light show service dies within {@link #WATCH_MS} of {@code what}, and when.
     * The car's service has died about a second into every animation; for a still the app lets go
     * at once and would never see it. A death also pulls the car's own crash lines from the log.
     */
    static void watchDeath(Context app, IBinder main, String what) {
        long t0 = SystemClock.uptimeMillis();
        boolean[] dead = {false};
        IBinder.DeathRecipient recipient = () -> {
            dead[0] = true;
            long ms = SystemClock.uptimeMillis() - t0;
            StargateLog.w("light show service DIED " + ms + " ms after " + what);
            alert(app, "The car's light show service stopped " + ms + " ms after " + what);
            work().postDelayed(() -> crashLines(app, t0), CRASH_LOG_DELAY_MS);
        };
        try {
            main.linkToDeath(recipient, 0);
        } catch (Exception e) {
            StargateLog.w("light show service already gone when " + what + " (" + e + ")");
            work().postDelayed(() -> crashLines(app, t0), CRASH_LOG_DELAY_MS);
            return;
        }
        work().postDelayed(() -> {
            if (dead[0]) {
                return;
            }
            try {
                main.unlinkToDeath(recipient, 0);
            } catch (Exception ignored) {
                // gone meanwhile: the recipient logged it
            }
            StargateLog.i("light show service still alive " + WATCH_MS / 1000 + " s after " + what);
        }, WATCH_MS);
    }

    /**
     * The car's log lines about the light show service and crashes since {@code sinceUptime}
     * (a few seconds before), into the Stargate log and Send logs. Needs the log permission the
     * Stargate lab uses; without it only 7xDash's own lines are visible, and that is said.
     */
    private static void crashLines(Context app, long sinceUptime) {
        java.util.regex.Pattern keep = java.util.regex.Pattern.compile(
                "(?i)lightshow|light_show|AndroidRuntime|FATAL|DEBUG\\s*:|tombstone|crash|ANR in|Process .* has died|died");
        List<String> lines = new ArrayList<>();
        int seen = 0;
        java.lang.Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"logcat", "-d", "-v", "threadtime", "-t", "800"});
            try (java.io.BufferedReader in = new java.io.BufferedReader(
                    new java.io.InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null) {
                    seen++;
                    if (keep.matcher(line).find() && !line.contains("StargateCurtain") && !line.contains("RemoteLog")) {
                        lines.add(line);
                    }
                }
            }
        } catch (Exception e) {
            StargateLog.w("car log not readable: " + e);
            return;
        } finally {
            if (p != null) {
                p.destroy();
            }
        }
        if (lines.isEmpty()) {
            StargateLog.w("car log: no crash lines among the last " + seen
                    + " lines (the log permission may not be given on this car)");
            return;
        }
        int from = Math.max(0, lines.size() - 60);
        StargateLog.w("car log: " + (lines.size() - from) + " crash lines follow");
        for (String l : lines.subList(from, lines.size())) {
            StargateLog.w("car log | " + l);
        }
    }

    // ================================================================= calls

    /** Registers, gets the player, switches it on and runs the act. Returns the player. */
    private static IBinder setUp(Context app, IBinder main, Act act, String[] note) throws Exception {
        // The service's own binder as the client token, then the
        // player and the data interface both before the player is switched on
        StargateLog.i(runsAs(app));
        String name = registerName(app);
        if (name == null) {
            StargateLog.i("register skipped");
        } else {
            StargateLog.i("register as " + name);
            try {
                call(main, MAIN, MAIN_REGISTER, "register", false, p -> {
                    p.writeStrongBinder(main);
                    p.writeString(name);
                });
            } catch (Exception e) {
                // Not needed on every version
                StargateLog.w("register: " + e);
            }
        }
        IBinder player = getBinder(main, MAIN_PLAYER, "player");
        IBinder data = getBinder(main, MAIN_DATA, "data");
        if (player == null) {
            throw new IllegalStateException("no player");
        }
        call(player, PLAYER, PLAYER_ENABLE, "enable", false, p -> p.writeInt(1));
        if (act != Act.NONE) {
            ShowInfo show = data == null ? null : firstShow(data);
            if (show != null) {
                if (act == Act.START) {
                    call(player, PLAYER, PLAYER_START, "start show", false, p -> {
                        p.writeInt(1);
                        show.write(p);
                    });
                } else {
                    call(player, PLAYER, PLAYER_PREVIEW, "preview show", false, p -> {
                        p.writeInt(1);
                        show.write(p);
                        p.writeInt(1);
                    });
                }
                note[0] = "after " + act.name().toLowerCase(Locale.ROOT) + " of \""
                        + (show.name == null ? "#" + show.id : show.name) + "\"";
            } else {
                note[0] = "no car show found to " + act.name().toLowerCase(Locale.ROOT);
                StargateLog.w(note[0]);
                alert(app, "No car light show found to " + act.name().toLowerCase(Locale.ROOT)
                        + "; the curtain may not take the dots");
            }
            StargateLog.i("set up: " + note[0]);
        } else {
            StargateLog.i("set up: act none, dots only");
        }
        return player;
    }

    /** sendMatrixData(dots, 1, count): one frame in the packet, numbered {@code count}. */
    private static void push(IBinder player, byte[] bytes, int count, boolean quiet) throws Exception {
        if (!quiet) {
            StargateLog.i("frame " + StargateLog.bytes(bytes) + ", " + bytes.length + " B, count " + count);
        }
        call(player, PLAYER, PLAYER_FRAME, "frame", quiet, p -> {
            p.writeByteArray(bytes);
            p.writeInt(1);
            p.writeInt(count);
        });
    }

    private interface Writer {
        void write(Parcel p);
    }

    /**
     * One call by hand. Logged with what came back: transact() false means the service did not
     * take the call at all (wrong code or descriptor). Quiet calls (frames 2 onwards) log only
     * when something goes wrong.
     */
    private static void call(IBinder binder, String descriptor, int code, String what, boolean quiet,
                             Writer writer) throws Exception {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        String name = what + " (" + descriptor.substring(descriptor.lastIndexOf('.') + 1) + " #" + code + ")";
        try {
            data.writeInterfaceToken(descriptor);
            writer.write(data);
            int sent = data.dataSize();
            boolean took = binder.transact(code, data, reply, 0);
            try {
                reply.readException();
            } catch (Exception e) {
                StargateLog.w(name + ": service threw " + e);
                throw e;
            }
            if (!took) {
                StargateLog.w(name + ": transact returned false (service did not take it), sent " + sent + " B");
                throw new IllegalStateException(what + " call not taken by the service (#" + code + ")");
            } else if (!quiet) {
                StargateLog.i(name + ": ok, sent " + sent + " B, reply " + reply.dataSize() + " B");
            }
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    private static IBinder getBinder(IBinder main, int code, String what) throws Exception {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(MAIN);
            boolean took = main.transact(code, data, reply, 0);
            reply.readException();
            IBinder b = reply.readStrongBinder();
            String desc = null;
            try {
                desc = b == null ? null : b.getInterfaceDescriptor();
            } catch (Exception ignored) {
                // Only for the log
            }
            StargateLog.i("get " + what + " (IMainLightShow #" + code + "): "
                    + (!took ? "transact returned false" : b == null ? "null" : desc));
            return b;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    private static ShowInfo firstShow(IBinder dataBinder) {
        for (int type : SHOW_TYPES) {
            try {
                List<ShowInfo> shows = shows(dataBinder, type);
                StringBuilder names = new StringBuilder();
                for (ShowInfo s : shows) {
                    names.append(names.length() == 0 ? "" : ", ").append(s.id).append(' ').append(s.name);
                }
                StargateLog.i("shows of type " + type + ": " + shows.size()
                        + (shows.isEmpty() ? "" : " [" + names + "]"));
                if (!shows.isEmpty()) {
                    ShowInfo s = shows.get(0);
                    StargateLog.i("using show id=" + s.id + " name=" + s.name + " type=" + s.type
                            + " path=" + s.path);
                    return s;
                }
            } catch (Exception e) {
                StargateLog.w("shows of type " + type + ": " + e);
            }
        }
        return null;
    }

    private static List<ShowInfo> shows(IBinder dataBinder, int type) throws Exception {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DATA);
            data.writeInt(type);
            dataBinder.transact(DATA_SHOWS, data, reply, 0);
            reply.readException();
            int n = reply.readInt();
            List<ShowInfo> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                if (reply.readInt() != 0) {
                    out.add(ShowInfo.read(reply));
                }
            }
            return out;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /** One of the car's light shows, as the service writes it; passed back unchanged. */
    private static final class ShowInfo {
        long id;
        String name;
        int type;
        String path;
        boolean flagA;
        boolean flagB;
        int intA;
        long longA;
        long longB;
        int intB;
        long[] longs;
        String[] strings;
        String textA;
        String textB;
        int intC;
        boolean flagC;

        static ShowInfo read(Parcel p) {
            ShowInfo s = new ShowInfo();
            s.id = p.readLong();
            s.name = p.readString();
            s.type = p.readInt();
            s.path = p.readString();
            s.flagA = p.readByte() != 0;
            s.flagB = p.readByte() != 0;
            s.intA = p.readInt();
            s.longA = p.readLong();
            s.longB = p.readLong();
            s.intB = p.readInt();
            s.longs = p.createLongArray();
            s.strings = p.createStringArray();
            s.textA = p.readString();
            s.textB = p.readString();
            s.intC = p.readInt();
            s.flagC = p.readByte() != 0;
            return s;
        }

        void write(Parcel p) {
            p.writeLong(id);
            p.writeString(name);
            p.writeInt(type);
            p.writeString(path);
            p.writeByte((byte) (flagA ? 1 : 0));
            p.writeByte((byte) (flagB ? 1 : 0));
            p.writeInt(intA);
            p.writeLong(longA);
            p.writeLong(longB);
            p.writeInt(intB);
            p.writeLongArray(longs);
            p.writeStringArray(strings);
            p.writeString(textA);
            p.writeString(textB);
            p.writeInt(intC);
            p.writeByte((byte) (flagC ? 1 : 0));
        }
    }
}
