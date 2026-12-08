package com.kooo.evcam.light;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Light Studio on 7xDash web: the Stargate designs and DRL patterns saved on the car, the car's
 * ready-made ones, and playing, saving and deleting them from the page (Remote settings ops
 * {@code stargate.*} and {@code drl.*}).
 *
 * <p>A Stargate frame travels as 460 hex characters: the 230 × 8 dots row by row from the top
 * left ({@code y * 230 + x}), four dots a character, the first dot in the top bit. A DRL pattern
 * travels as {@link DrlPattern#toJson}. Both are the same in the files the page saves, so a file
 * from one car plays on any.</p>
 *
 * <p>A saved design or pattern is named by {@code design} (its id on the car): {@code id} is the
 * request's own number, which the answer carries back.</p>
 *
 * <p>The car's own rules stay: a DRL show plays only in P ({@link #parked}); a pattern too
 * long for the lamps is refused. What comes in is checked as on the car: sizes clamped, unknown
 * effects dropped.</p>
 */
public final class LightRemote {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Hex characters in one frame. */
    static final int FRAME_HEX = StargateFrame.WIDTH * StargateFrame.HEIGHT / 4;
    private static final int MAX_NAME = 40;
    private static final int MAX_TEXT = 200;

    private LightRemote() {
    }

    // ================================================================= Stargate

    public static JSONObject stargate(Context context, String op, JSONObject req) throws Exception {
        switch (op) {
            case "stargate.get": {
                JSONObject out = new JSONObject();
                JSONArray mine = new JSONArray();
                for (StargateDesigns.Saved s : StargateDesigns.list(context)) {
                    mine.put(summary(s.animation).put("id", String.valueOf(s.id)).put("name", s.name));
                }
                JSONArray ready = new JSONArray();
                for (String key : StargateUi.READY_MADE.clone()) {
                    StargateAnimation a = StargatePick.resolve(context, key);
                    if (a != null) {
                        ready.put(summary(a).put("key", key).put("name", StargatePick.name(context, key)));
                    }
                }
                return out.put("designs", mine).put("readyMade", ready)
                        .put("playing", StargateCurtain.isPlaying())
                        .put("width", StargateFrame.WIDTH).put("height", StargateFrame.HEIGHT)
                        .put("logoFrom", StargateFrame.LOGO_FROM).put("logoTo", StargateFrame.LOGO_TO)
                        .put("maxFrames", StargateAnimation.MAX_FRAMES);
            }
            case "stargate.load": {
                StargateAnimation a = stargateOf(context, req, false);
                String name = req.has("design") ? nameOf(context, req) : StargatePick.name(context, req.optString("key"));
                return full(a).put("name", name == null ? "" : name);
            }
            case "stargate.save": {
                StargateAnimation a = framesOf(req);
                String name = clip(req.optString("name"), "Design");
                long id = parseId(req.optString("design", ""));
                if (id == 0 || !StargateDesigns.update(context, id, name, a)) {
                    id = StargateDesigns.save(context, name, a);
                }
                com.kooo.evcam.blackbox.BlackBox.note("car-link: Stargate design saved from the web");
                return new JSONObject().put("design", String.valueOf(id));
            }
            case "stargate.delete":
                StargateDesigns.delete(context, parseId(req.optString("design", "")));
                return new JSONObject();
            case "stargate.play": {
                StargateAnimation a = stargateOf(context, req, true);
                com.kooo.evcam.blackbox.BlackBox.note("car-link: Stargate played from the web");
                Context app = context.getApplicationContext();
                MAIN.post(() -> StargateCurtain.paint(app, a, (ok, line) -> {
                }));
                return new JSONObject().put("frames", a.size()).put("ms", a.frameMs);
            }
            case "stargate.stop": {
                Context app = context.getApplicationContext();
                MAIN.post(() -> StargateCurtain.forget(app));
                return new JSONObject();
            }
            case "stargate.text": {
                // The car's own letters, so a message looks as it does on the car
                String text = req.optString("text", "");
                if (text.length() > MAX_TEXT) {
                    text = text.substring(0, MAX_TEXT);
                }
                int size = Math.max(StargateFrame.MIN_SIZE, Math.min(StargateFrame.MAX_SIZE, req.optInt("size", 1)));
                int ms = speed(req.optInt("ms", StargateAnimation.DEFAULT_MS));
                StargateAnimation a = req.optBoolean("scroll")
                        ? StargateAnimation.scroll(text, size, ms)
                        : StargateAnimation.still(StargateFrame.text(text, size));
                return full(a);
            }
            default:
                throw new IllegalArgumentException("this 7xbox does not know \"" + op + "\"");
        }
    }

    private static String nameOf(Context context, JSONObject req) {
        StargateDesigns.Saved s = StargateDesigns.get(context, parseId(req.optString("design", "")));
        return s == null ? null : s.name;
    }

    /** A saved design ({@code id}), a ready-made one ({@code key}) or, when allowed, frames sent along. */
    private static StargateAnimation stargateOf(Context context, JSONObject req, boolean inline) throws JSONException {
        if (inline && req.has("frames")) {
            return framesOf(req);
        }
        StargateAnimation a = null;
        if (req.has("design")) {
            StargateDesigns.Saved s = StargateDesigns.get(context, parseId(req.optString("design", "")));
            a = s == null ? null : s.animation;
        } else if (req.has("key")) {
            a = StargatePick.resolve(context, req.optString("key"));
        }
        if (a == null) {
            throw new IllegalArgumentException("That design is no longer on the car");
        }
        return a;
    }

    static StargateAnimation framesOf(JSONObject req) throws JSONException {
        JSONArray list = req.optJSONArray("frames");
        if (list == null || list.length() == 0) {
            throw new IllegalArgumentException("No frames");
        }
        if (list.length() > StargateAnimation.MAX_FRAMES) {
            throw new IllegalArgumentException("Too many frames (" + list.length() + "), the most is "
                    + StargateAnimation.MAX_FRAMES);
        }
        List<StargateFrame> frames = new ArrayList<>(list.length());
        for (int i = 0; i < list.length(); i++) {
            frames.add(fromHex(list.getString(i)));
        }
        return new StargateAnimation(frames, speed(req.optInt("ms", StargateAnimation.DEFAULT_MS)));
    }

    /** 40 ms (the car's own stream) to 5 s a frame. */
    private static int speed(int ms) {
        return Math.max(40, Math.min(5000, ms));
    }

    private static JSONObject summary(StargateAnimation a) throws JSONException {
        return new JSONObject().put("ms", a.frameMs).put("count", a.size()).put("first", toHex(a.frames.get(0)));
    }

    private static JSONObject full(StargateAnimation a) throws JSONException {
        JSONArray frames = new JSONArray();
        for (StargateFrame f : a.frames) {
            frames.put(toHex(f));
        }
        return new JSONObject().put("ms", a.frameMs).put("frames", frames);
    }

    static String toHex(StargateFrame f) {
        StringBuilder sb = new StringBuilder(FRAME_HEX);
        for (int i = 0; i < FRAME_HEX; i++) {
            int v = 0;
            for (int b = 0; b < 4; b++) {
                int dot = i * 4 + b;
                if (f.get(dot % StargateFrame.WIDTH, dot / StargateFrame.WIDTH)) {
                    v |= 8 >> b;
                }
            }
            sb.append(Character.forDigit(v, 16));
        }
        return sb.toString();
    }

    static StargateFrame fromHex(String hex) {
        if (hex == null || hex.length() != FRAME_HEX) {
            throw new IllegalArgumentException("A frame is not " + FRAME_HEX + " hex characters");
        }
        StargateFrame f = new StargateFrame();
        for (int i = 0; i < FRAME_HEX; i++) {
            int v = Character.digit(hex.charAt(i), 16);
            if (v < 0) {
                throw new IllegalArgumentException("A frame has a character that is not hex");
            }
            for (int b = 0; b < 4; b++) {
                if ((v & (8 >> b)) != 0) {
                    int dot = i * 4 + b;
                    f.set(dot % StargateFrame.WIDTH, dot / StargateFrame.WIDTH, true);
                }
            }
        }
        return f;
    }

    // ================================================================= DRL

    /** In P (or no gear known yet): DRL shows play only then. */
    static boolean parked() {
        String gear = null;
        try {
            gear = com.kooo.evcam.telemetry.Telemetry.get().latest().gear;
        } catch (Throwable ignored) {
            // No telemetry yet
        }
        return gear == null || gear.trim().isEmpty() || gear.trim().toUpperCase(java.util.Locale.ROOT).startsWith("P");
    }

    public static JSONObject drl(Context context, String op, JSONObject req) throws Exception {
        switch (op) {
            case "drl.get": {
                JSONArray mine = new JSONArray();
                for (DrlPatterns.Saved s : DrlPatterns.list(context)) {
                    mine.put(new JSONObject().put("id", String.valueOf(s.id)).put("pattern", s.pattern.toJson()));
                }
                JSONArray ready = new JSONArray();
                for (String key : DrlPattern.READY_MADE) {
                    DrlPattern p = DrlPattern.readyMade(key);
                    if (p != null) {
                        ready.put(new JSONObject().put("key", key).put("pattern", p.toJson()));
                    }
                }
                JSONArray zones = new JSONArray();
                for (DrlPattern.Zone z : DrlPattern.Zone.values()) {
                    zones.put(new JSONObject().put("key", z.name()).put("label", z.label).put("strip", z.strip));
                }
                JSONArray effects = new JSONArray();
                for (DrlScript.Effect e : DrlScript.Effect.values()) {
                    if (e != DrlScript.Effect.OFF) {
                        effects.put(new JSONObject().put("code", e.code).put("key", e.name()).put("strip", e.needsStrip()));
                    }
                }
                return new JSONObject().put("patterns", mine).put("readyMade", ready)
                        .put("zones", zones).put("effects", effects)
                        .put("playing", DrlShow.isPlaying())
                        .put("parked", parked())
                        .put("quickStart", DrlShow.quickStart(context))
                        .put("maxBytes", DrlScript.MAX_BYTES);
            }
            case "drl.check": {
                DrlPattern p = patternOf(context, req);
                return check(p);
            }
            case "drl.save": {
                DrlPattern p = patternOf(context, req);
                long id = parseId(req.optString("design", ""));
                if (id == 0 || !DrlPatterns.update(context, id, p)) {
                    id = DrlPatterns.save(context, p);
                }
                com.kooo.evcam.blackbox.BlackBox.note("car-link: DRL pattern saved from the web");
                return new JSONObject().put("design", String.valueOf(id));
            }
            case "drl.delete":
                DrlPatterns.delete(context, parseId(req.optString("design", "")));
                return new JSONObject();
            case "drl.play": {
                DrlPattern p = patternOf(context, req);
                if (!parked()) {
                    throw new IllegalStateException("Put the car in P first: DRL shows play only when parked");
                }
                JSONObject size = check(p);
                if (p.isEmpty()) {
                    throw new IllegalArgumentException("The pattern is empty");
                }
                if (!size.getBoolean("fits")) {
                    throw new IllegalArgumentException("The pattern is too long for the lamps: fewer steps, repeats or lights");
                }
                DrlLog.attach(context);
                DrlLog.i("web: play " + p.name);
                com.kooo.evcam.blackbox.BlackBox.note("car-link: DRL show played from the web");
                Context app = context.getApplicationContext();
                MAIN.post(() -> DrlShow.play(app, p.toShow()));
                return size.put("quickStart", DrlShow.quickStart(context));
            }
            case "drl.stop":
                MAIN.post(DrlShow::stop);
                return new JSONObject();
            default:
                throw new IllegalArgumentException("this 7xbox does not know \"" + op + "\"");
        }
    }

    private static JSONObject check(DrlPattern p) throws JSONException {
        int bytes = p.scriptBytes();
        return new JSONObject().put("bytes", bytes).put("maxBytes", DrlScript.MAX_BYTES)
                .put("fits", bytes <= DrlScript.MAX_BYTES)
                .put("loadSeconds", DrlPattern.loadSeconds(bytes))
                .put("lengthMs", p.lengthMs());
    }

    /** A pattern sent along ({@code pattern}), a saved one ({@code id}) or a ready-made one ({@code key}). */
    private static DrlPattern patternOf(Context context, JSONObject req) {
        DrlPattern p = null;
        JSONObject sent = req.optJSONObject("pattern");
        if (sent != null) {
            p = DrlPattern.fromJson(sent);
            p.name = clip(p.name, "Pattern");
        } else if (req.has("design")) {
            DrlPatterns.Saved s = DrlPatterns.get(context, parseId(req.optString("design", "")));
            p = s == null ? null : s.pattern;
        } else if (req.has("key")) {
            p = DrlPattern.readyMade(req.optString("key"));
        }
        if (p == null) {
            throw new IllegalArgumentException("That pattern is no longer on the car");
        }
        return p;
    }

    // ================================================================= both

    private static long parseId(String id) {
        try {
            return Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String clip(String name, String fallback) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            return fallback;
        }
        return n.length() > MAX_NAME ? n.substring(0, MAX_NAME) : n;
    }
}
