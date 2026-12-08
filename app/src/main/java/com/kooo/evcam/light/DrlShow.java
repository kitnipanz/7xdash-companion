package com.kooo.evcam.light;

import android.content.Context;
import android.os.Binder;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Plays a lamp show ({@link DrlScript.Show}) on the car's front and rear lamps through its light
 * show service, as one of its music shows:
 * <ol>
 *   <li>The three files a music show needs go to {@link #folder} (the service reads any path; it can
 *   read shared storage): the lamp script ({@code show.zip} with {@code 1.bin}), the Stargate panel
 *   file ({@code show.mpsf}) and the sound ({@code show.wav}, silence).</li>
 *   <li>Register, the player, "app in front", our listener (#11), then start (#8) with a light data of
 *   type 4 (music show), source 2 (custom) pointing at the files.</li>
 *   <li>The service sends the script to the lamp controllers in 312-byte parts, readies the sound,
 *   counts down 5 s, then starts sound, lamps and panel together ({@code onStart}).</li>
 * </ol>
 * Every callback of the service goes to {@link DrlLog}, with the time since start, for later.
 * Only one show at a time; {@link #stop} ends it.
 */
public final class DrlShow {

    /** Light data type of a music show, and source "custom" (files, not the app's assets). */
    static final int TYPE_MUSIC_SHOW = 4;
    static final int SOURCE_CUSTOM = 2;
    /** UnityAlign.SCATTER, as the car's own music shows. */
    static final int ALIGN_SCATTER = 2;
    /** After the show should have ended, the link is closed anyway. */
    static final long END_GRACE_MS = 30_000;

    public interface Listener {
        /** On the main thread. {@code startedAt} is the uptime the lamps started, or 0 before that. */
        void onState(String line, boolean playing, long startedAt);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Handler work;
    private static volatile Listener listener;
    private static volatile LightShowLink link;
    private static volatile IBinder player;
    private static volatile Binder callbacks;
    private static volatile DrlScript.Show current;
    private static volatile long startedAt;
    private static volatile long sentAt;
    private static volatile String lastLine = "";
    private static volatile boolean playing;
    private static int generation;
    /** The lamps were started by 7xbox itself ({@link AdaptLamps}), not by the service. */
    private static volatile boolean direct;
    private static volatile Context appContext;
    /** The car's auto position / day light switch before a quick start turned it off; null when not changed. */
    private static volatile Integer autoDrlBefore;
    /** {@code IVehicle} auto position / day light switch, as the light show service sets it. */
    static final int AUTO_POS_DAY_LIGHT = 0x20040E00;
    private static final String PREFS = "drl_show";
    private static final String KEY_QUICK = "quick_start";
    private static final String KEY_WINDOWS = "keep_windows_up";
    /** The running quick start used the lamp-only switch (windows left alone). */
    private static volatile boolean lampsOnly;
    /** Between stopping the service's count down and starting the lamps. */
    static final long HANDOVER_MS = 300;

    /**
     * Quick start: skip the service's 5 s count down. The service loads the lamp script; at its first
     * count down tick 7xbox stops it and starts the lamps itself ({@link AdaptLamps}).
     */
    public static boolean quickStart(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_QUICK, true);
    }

    /**
     * Quick start lights the lamps with the lamp-only switch, so the windows stay up; off, it uses
     * the car's full start, which lowers them as every light show does.
     */
    public static boolean keepWindowsUp(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_WINDOWS, true);
    }

    public static void setKeepWindowsUp(Context context, boolean on) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_WINDOWS, on).apply();
    }

    public static void setQuickStart(Context context, boolean on) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_QUICK, on).apply();
    }

    private DrlShow() {
    }

    public static void setListener(Listener l) {
        listener = l;
        if (l != null) {
            MAIN.post(() -> l.onState(lastLine, playing, startedAt));
        }
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static DrlScript.Show current() {
        return current;
    }

    public static long startedAt() {
        return startedAt;
    }

    private static synchronized Handler work() {
        if (work == null) {
            HandlerThread t = new HandlerThread("drl-show");
            t.start();
            work = new Handler(t.getLooper());
        }
        return work;
    }

    private static void state(String line, boolean nowPlaying) {
        lastLine = line;
        playing = nowPlaying;
        Listener l = listener;
        long at = startedAt;
        MAIN.post(() -> {
            if (l != null) {
                l.onState(line, nowPlaying, at);
            }
        });
    }

    /** Where the show's files go: shared storage, which the light show service may read. */
    public static File folder() {
        return new File(Environment.getExternalStorageDirectory(), "7xDash/drl");
    }

    // ================================================================= play

    public static void play(Context context, DrlScript.Show show) {
        // A show with sound needs the service's player, which starts only at the end of the count down
        play(context, show, quickStart(context) && show.sound == null);
    }

    private static void play(Context context, DrlScript.Show show, boolean quick) {
        Context app = context.getApplicationContext();
        appContext = app;
        DrlLog.attach(app);
        int gen;
        synchronized (DrlShow.class) {
            gen = ++generation;
        }
        // The panel and the player are one: the Stargate stream would fight the show
        if (StargateCurtain.isPlaying() || StargateCurtain.isHolding()) {
            DrlLog.i("show: stopping the Stargate stream first");
            StargateCurtain.stopHold();
            StargateCurtain.stopPlaying();
        }
        current = show;
        startedAt = 0;
        state("Preparing " + show.name + "…", true);
        work().post(() -> {
            endDirect(app, "a new show");
            closeLink("a new show");
            try {
                File[] files = writeFiles(show);
                if (gen != generation) {
                    return;
                }
                LightShowLink l = LightShowLink.open(app);
                link = l;
                l.register();
                IBinder p = l.sub(LightShowLink.MAIN_PLAYER, "player");
                if (p == null) {
                    throw new IllegalStateException("The light show service gave no player");
                }
                player = p;
                LightShowLink.call(p, LightShowLink.PLAYER, LightShowLink.PLAYER_FOREGROUND, "app in front",
                        q -> q.writeInt(1), null);
                Binder cb = new Callbacks(gen, quick, show);
                callbacks = cb;
                try {
                    LightShowLink.call(p, LightShowLink.PLAYER, LightShowLink.PLAYER_LISTEN, "listen",
                            q -> {
                                q.writeString(app.getPackageName());
                                q.writeStrongBinder(cb);
                            }, null);
                } catch (Exception e) {
                    DrlLog.w("show: listener not taken " + e + "; playing without the service's callbacks");
                }
                DrlLog.i(String.format(Locale.US, "show: start %s, %d cues, %d ms, script %d B, panel %d B",
                        show.name, show.cues.size(), show.lengthMs, files[0].length(), files[1].length()));
                sentAt = SystemClock.uptimeMillis();
                LightShowLink.call(p, LightShowLink.PLAYER, LightShowLink.PLAYER_START, "start show",
                        q -> {
                            q.writeInt(1);
                            writeLightData(q, show, files);
                        }, null);
                state(quick ? "Sent: the car loads the lamp script" : "Sent: the car loads the lamp script, then counts down 5 s", true);
                // What the car's own service said about it (logcat, tag LightShow[…]), into drl.log
                long since = System.currentTimeMillis() - 1000;
                work().postDelayed(() -> serviceLog(since, "+12 s"), 12_000);
                work().postDelayed(() -> serviceLog(since + 11_000, "+40 s"), 40_000);
                // Closed after the show, even if the service never says it ended
                long wait = show.lengthMs + END_GRACE_MS + 10_000;
                work().postDelayed(() -> {
                    if (gen == generation && playing && !direct) {
                        DrlLog.w("show: no end from the service after " + wait / 1000 + " s, closing");
                        closeLink("timeout");
                        state("Ended (the service did not say)", false);
                    }
                }, wait);
            } catch (Throwable t) {
                DrlLog.w("show: failed " + android.util.Log.getStackTraceString(t).trim().replace("\n\t", " | "));
                closeLink("failed");
                state("Failed: " + t.getMessage(), false);
            }
        });
    }

    /** Words that mark the light show service's own log lines. */
    private static final String[] SERVICE_WORDS = {
            "LightShow", "FixtureBinarySequence", "MatrixLightShow", "LightController", "lightshow", "RCM"};
    static final int SERVICE_LOG_MAX = 150;

    /**
     * Copies the light show service's logcat lines since {@code sinceMs} into drl.log ("car log: …").
     * Needs READ_LOGS (7xbox asks for it; without it logcat shows only 7xbox's own lines, said once).
     */
    static void serviceLog(long sinceMs, String when) {
        new Thread(() -> {
            String from = new java.text.SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
                    .format(new java.util.Date(sinceMs));
            int me = android.os.Process.myPid();
            int read = 0;
            int foreign = 0;
            int kept = 0;
            try {
                Process proc = Runtime.getRuntime().exec(new String[]{
                        "logcat", "-d", "-v", "threadtime", "-T", from});
                try (java.io.BufferedReader r = new java.io.BufferedReader(
                        new java.io.InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        read++;
                        String[] f = line.trim().split("\\s+", 4);
                        int pid = -1;
                        if (f.length > 2) {
                            try {
                                pid = Integer.parseInt(f[2]);
                            } catch (NumberFormatException ignored) {
                            }
                        }
                        if (pid == me) {
                            continue;
                        }
                        foreign++;
                        boolean ours = false;
                        for (String w : SERVICE_WORDS) {
                            if (line.contains(w)) {
                                ours = true;
                                break;
                            }
                        }
                        if (ours && kept < SERVICE_LOG_MAX) {
                            kept++;
                            DrlLog.i("car log: " + line.trim());
                        }
                    }
                }
                proc.destroy();
                DrlLog.i("car log " + when + ": " + kept + " service lines of " + read + " read"
                        + (foreign == 0 ? " (only 7xbox's own lines: READ_LOGS not given on this car)" : ""));
            } catch (Exception e) {
                DrlLog.w("car log " + when + ": " + e);
            }
        }, "drl-service-log").start();
    }

    /** Stops the show (the lamps go back to the car) and lets go of the service. */
    public static void stop() {
        synchronized (DrlShow.class) {
            generation++;
        }
        work().post(() -> {
            Context app = appContext;
            if (direct && app != null) {
                endDirect(app, "stopped");
                closeLink("stopped");
                state("Stopped", false);
                return;
            }
            IBinder p = player;
            if (p != null) {
                try {
                    LightShowLink.call(p, LightShowLink.PLAYER, LightShowLink.PLAYER_STOP, "stop", q -> { }, null);
                } catch (Exception e) {
                    DrlLog.w("show: stop " + e);
                }
            }
            closeLink("stopped");
            state("Stopped", false);
        });
    }

    // ================================================================= quick start

    /**
     * Work thread. The service has loaded the lamp script and begun its count down: stop it, turn the
     * car's automatic day lights off (as the service does while a show plays), start the lamps.
     * Falls back to a normal play when the car does not take it.
     */
    private static void takeOver(Context app, int gen, DrlScript.Show show) {
        if (gen != generation) {
            return;
        }
        IBinder p = player;
        try {
            if (p != null) {
                LightShowLink.call(p, LightShowLink.PLAYER, LightShowLink.PLAYER_STOP, "stop count down", q -> { }, null);
            }
            android.os.SystemClock.sleep(HANDOVER_MS);
            closeLink("quick start");
            if (gen != generation) {
                return;
            }
            Integer before = com.kooo.evcam.telemetry.CarAmbientLab.value(app, AUTO_POS_DAY_LIGHT);
            String off = com.kooo.evcam.telemetry.CarAmbientLab.write(app, AUTO_POS_DAY_LIGHT, 0);
            if (off == null) {
                autoDrlBefore = before == null ? 1 : before;
            }
            DrlLog.i("show: quick start, auto day lights were " + before + ", off " + (off == null ? "sent" : off));
            boolean windowsUp = keepWindowsUp(app);
            if (windowsUp) {
                AdaptLamps.lampsOnly(app, true);
            } else {
                AdaptLamps.start(app);
            }
            lampsOnly = windowsUp;
            direct = true;
            startedAt = SystemClock.uptimeMillis();
            state("Playing", true);
            long wait = show.lengthMs + 500;
            work().postDelayed(() -> {
                if (gen == generation && direct) {
                    endDirect(app, "finished");
                    state("Finished", false);
                }
            }, wait);
        } catch (Throwable t) {
            DrlLog.w("show: quick start failed " + t + "; playing with the count down");
            restoreAutoDrl(app);
            if (gen == generation) {
                MAIN.post(() -> play(app, show, false));
            }
        }
    }

    /** Work thread. Stops lamps 7xbox started, and gives the automatic day lights back. */
    private static void endDirect(Context app, String why) {
        if (!direct) {
            return;
        }
        direct = false;
        try {
            if (lampsOnly) {
                AdaptLamps.lampsOnly(app, false);
            } else {
                AdaptLamps.stop(app);
            }
        } catch (Throwable t) {
            DrlLog.w("show: lamp stop (" + why + ") " + t);
        }
        restoreAutoDrl(app);
        DrlLog.i("show: lamps stopped (" + why + ")");
    }

    private static void restoreAutoDrl(Context app) {
        Integer before = autoDrlBefore;
        autoDrlBefore = null;
        if (before != null) {
            String failed = com.kooo.evcam.telemetry.CarAmbientLab.write(app, AUTO_POS_DAY_LIGHT, before);
            DrlLog.i("show: auto day lights back to " + before + (failed == null ? "" : " (" + failed + ")"));
        }
    }

    private static void closeLink(String why) {
        IBinder p = player;
        Binder cb = callbacks;
        if (p != null && cb != null) {
            try {
                LightShowLink.call(p, LightShowLink.PLAYER, LightShowLink.PLAYER_UNLISTEN, "unlisten", q -> {
                    q.writeString(link == null ? "" : link.app.getPackageName());
                    q.writeStrongBinder(cb);
                }, null);
            } catch (Exception ignored) {
                // service gone
            }
        }
        callbacks = null;
        player = null;
        LightShowLink l = link;
        link = null;
        if (l != null) {
            DrlLog.i("show: link closed (" + why + ")");
            l.close();
        }
    }

    // ================================================================= files

    /** zip, panel, sound, in that order. */
    static File[] writeFiles(DrlScript.Show show) throws IOException {
        File dir = folder();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Cannot write " + dir + " (storage permission?)");
        }
        byte[] bin = DrlScript.build(show.cues);
        if (bin.length > DrlScript.MAX_BYTES) {
            throw new IOException("Script is " + bin.length + " B; the car takes at most " + DrlScript.MAX_BYTES);
        }
        File zip = new File(dir, "show.zip");
        File panel = new File(dir, "show.mpsf");
        File sound = new File(dir, "show.wav");
        write(zip, DrlScript.zip(bin));
        write(panel, DrlScript.panelFile(show.panelFrames()));
        write(sound, show.sound != null ? show.sound : DrlScript.silence(show.lengthMs));
        // The service runs as another app: it must be able to read them
        for (File f : new File[]{dir, zip, panel, sound}) {
            //noinspection ResultOfMethodCallIgnored
            f.setReadable(true, false);
        }
        DrlLog.i(String.format(Locale.US, "show: files in %s, script %d B (%d steps), first words %s",
                dir, bin.length, bin.length / (DrlScript.GROUPS * 4), firstWords(bin)));
        return new File[]{zip, panel, sound};
    }

    private static String firstWords(byte[] bin) {
        int[] w = DrlScript.words(bin);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length && sb.length() < 300; i++) {
            if (w[i] != DrlScript.HOLD) {
                sb.append(" g").append(i % DrlScript.GROUPS + 1).append(" s").append(i / DrlScript.GROUPS)
                        .append(": ").append(DrlScript.describe(w[i])).append(';');
            }
        }
        return sb.toString();
    }

    private static void write(File f, byte[] data) throws IOException {
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(data);
        }
    }

    /** {@code LightData}, field by field as the service writes it ({@code writeToParcel}). */
    static void writeLightData(Parcel p, DrlScript.Show show, File[] files) {
        long now = System.currentTimeMillis();
        p.writeLong(0L);                       // id
        p.writeString("7xDash " + show.name);  // name
        p.writeInt(TYPE_MUSIC_SHOW);           // type
        p.writeString("");                     // cover
        p.writeByte((byte) 0);                 // new
        p.writeByte((byte) 0);                 // top
        p.writeInt(SOURCE_CUSTOM);             // data source
        p.writeLong(now);                      // created
        p.writeLong(0L);                       // updated
        p.writeInt(1);                         // loop count
        p.writeLongArray(new long[]{show.lengthMs});
        p.writeStringArray(new String[]{files[1].getAbsolutePath()}); // panel file
        p.writeString(files[0].getAbsolutePath());                     // lamp script
        p.writeString(files[2].getAbsolutePath());                     // sound
        p.writeInt(ALIGN_SCATTER);
        p.writeByte((byte) 0);                 // setting
    }

    // ================================================================= the service's callbacks

    /**
     * The reply a listener call needs. The service's proxy reads back what an AIDL stub writes:
     * {@code onFrame} (#8) and {@code onRcmFrame} (#9) read the byte array again with
     * {@code readByteArray(sent)}, which throws "bad array lengths" when the reply has no array of the
     * same length. The service catches only RemoteException, so that kills its start just before
     * it sends the lamp script to the lamps. The LightData calls (#3, #10, #12, #14) read an int
     * flag, then the data when it is not 0: 0 here.
     */
    static void answer(int code, Parcel reply, byte[] echo) {
        reply.writeNoException();
        switch (code) {
            case 8:
            case 9:
                reply.writeByteArray(echo);
                break;
            case 3:
            case 10:
            case 12:
            case 14:
                reply.writeInt(0);
                break;
            default:
                break;
        }
    }

    /** {@code IMatrixLightShowPlayerListener}, by hand: each call logged, the ones that matter acted on. */
    private static final class Callbacks extends Binder {
        private final int gen;
        private final boolean quick;
        private final DrlScript.Show show;
        /** Quick start began: the stop the service then sends is ours. */
        private boolean handingOver;
        private int loggedTenth = -1;
        /**
         * True once our show has begun on the service (track change, script, count down). On start
         * the service first stops what it thinks is playing and tells every listener onStop; that stop
         * is not ours and must not end our show.
         */
        private boolean begun;

        Callbacks(int gen, boolean quick, DrlScript.Show show) {
            this.gen = gen;
            this.quick = quick;
            this.show = show;
        }

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
            if (code == INTERFACE_TRANSACTION) {
                if (reply != null) {
                    reply.writeString(LightShowLink.LISTENER);
                }
                return true;
            }
            String what = null;
            echo = null;
            try {
                data.enforceInterface(LightShowLink.LISTENER);
                what = handle(code, data);
            } catch (Throwable t) {
                what = "#" + code + " (unread: " + t.getClass().getSimpleName() + ")";
            }
            if (what != null) {
                long since = sentAt == 0 ? 0 : SystemClock.uptimeMillis() - sentAt;
                DrlLog.i(String.format(Locale.US, "service: %s (+%.1f s)", what, since / 1000.0));
            }
            if (reply != null && (flags & FLAG_ONEWAY) == 0) {
                answer(code, reply, echo);
            }
            return true;
        }

        /** The array of the last #8 / #9, to send back. */
        private byte[] echo;

        private int readIntOr(Parcel d) {
            try {
                return d.readInt();
            } catch (RuntimeException e) {
                return -1;
            }
        }

        /** What the call says, for the log; null for frames (every 40 ms, not logged). */
        private String handle(int code, Parcel d) {
            boolean mine = gen == generation;
            if (code == 9 || code == 10 || code == 11 || code == 12 || code == 13 || code == 14 || code == 16) {
                begun = true;
            }
            switch (code) {
                case 8: // onFrame(byte[], int, int): the panel, every frame
                    echo = d.createByteArray();
                    return null;
                case 9:
                    byte[] script = d.createByteArray();
                    echo = script;
                    return "lamp script read by the service, " + (script == null ? 0 : script.length) + " B";
                case 10:
                    if (mine) {
                        startedAt = SystemClock.uptimeMillis();
                        state("Playing", true);
                    }
                    return "started";
                case 11:
                    int left = d.readInt();
                    if (mine && quick && !handingOver && left > 0) {
                        handingOver = true;
                        Context app = appContext;
                        if (app != null) {
                            state("Starting…", true);
                            work().post(() -> takeOver(app, gen, show));
                            return "count down " + left + ", quick start";
                        }
                    }
                    if (handingOver) {
                        return "count down " + left;
                    }
                    if (mine) {
                        state("Starting in " + left + " s", true);
                    }
                    return "count down " + left;
                case 13:
                    if (mine) {
                        state("Loading the lamp script into the car…", true);
                    }
                    return "lamp script loading";
                case 14:
                    return "lamp script loaded";
                case 15:
                    if (mine) {
                        state("The car did not take the lamp script", false);
                    }
                    return "lamp script FAILED";
                case 16:
                    // A float: 0–1 or 0–100, not known which; shown as a percent either way
                    float raw = d.readFloat();
                    int progress = Math.round(raw <= 1f ? raw * 100f : raw);
                    if (mine) {
                        state("Loading the lamp script into the car… " + progress + "%", true);
                    }
                    // Up to 300 parts: only every tenth percent goes to the log
                    if (progress / 10 == loggedTenth) {
                        return null;
                    }
                    loggedTenth = progress / 10;
                    return "lamp script loading " + raw;
                case 17:
                    return "lamp controller error " + d.readInt();
                case 2:
                    return "player error " + d.readInt();
                case 3:
                case 4:
                    String reason = code == 4 ? " (source " + readIntOr(d) + ")" : "";
                    if (handingOver) {
                        return (code == 3 ? "play completion" : "stop") + reason + " (quick start handover)";
                    }
                    if (!begun) {
                        return (code == 3 ? "play completion" : "stop") + reason
                                + " of the show before ours, ignored";
                    }
                    if (mine && playing) {
                        work().post(() -> closeLink(code == 3 ? "finished" : "stopped by the car"));
                        state(code == 3 ? "Finished" : "Stopped by the car", false);
                    }
                    return (code == 3 ? "play completion" : "stop") + reason;
                case 5:
                    return "download success";
                case 6:
                    return "download failed";
                case 7:
                    return "preview status " + d.readInt();
                case 12:
                    return "track change";
                case 1:
                    return "seek";
                default:
                    return "callback #" + code;
            }
        }
    }
}
