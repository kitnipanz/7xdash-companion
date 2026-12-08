package com.kooo.evcam.light;

import com.kooo.evcam.light.DrlScript.Cue;
import com.kooo.evcam.light.DrlScript.Effect;
import com.kooo.evcam.light.DrlScript.Show;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A DRL Studio pattern: a step grid. Rows are lamp zones of the 7X (left and right side), columns
 * are steps of an eighth note at {@link #bpm}; each cell is an {@link Effect} or a rest. Played
 * {@link #repeats} times as one music show ({@link #toShow}), without sound.
 *
 * <p>Cell timing: ON cells next to each other in a row are one light; a single ON lasts its step
 * less a short gap so blinks stay apart. A fade, wipe or scan lasts until the row's next cell
 * (at least one step), held to the car's 0.4–2.52 s.</p>
 */
public final class DrlPattern {

    /** Lamp zones, with the groups each side drives (as the car's own 7X shows use them). */
    public enum Zone {
        FRONT_BAR("Front bar", new int[]{5}, new int[]{6}, true),
        FRONT_STRIP("Front strips", new int[]{9}, new int[]{10}, true),
        FRONT_LAMP("Front lamps", new int[]{1}, new int[]{2}, false),
        FRONT_LAMP_2("Front lamps 2", new int[]{3}, new int[]{4}, false),
        REAR_BAR("Rear bar", new int[]{49}, new int[]{57}, true),
        REAR_STRIP("Rear strips", new int[]{51}, new int[]{59}, true),
        REAR_END("Rear ends", new int[]{63}, new int[]{64}, true),
        REAR_SEG("Rear segments", new int[]{52, 54, 55}, new int[]{60, 62, 56}, false);

        public final String label;
        public final int[] left;
        public final int[] right;
        /** Long strips: the only zones the car lets wipe and scan. */
        public final boolean strip;

        Zone(String label, int[] left, int[] right, boolean strip) {
            this.label = label;
            this.left = left;
            this.right = right;
            this.strip = strip;
        }

        public boolean allows(Effect e) {
            return strip || !e.needsStrip();
        }
    }

    public static final int LEFT = 0;
    public static final int RIGHT = 1;
    public static final int MIN_BPM = 40;
    public static final int MAX_BPM = 240;
    public static final int[] STEP_CHOICES = {8, 16, 32};
    public static final int MAX_REPEATS = 8;
    /** Dark gap after a single ON, so two blinks in a row are seen as two. */
    static final long BLINK_GAP_MS = 40;

    public String name;
    public int bpm;
    public int steps;
    public int repeats;
    /** Right side copies the left. */
    public boolean linked;
    /** [zone][side][step]: an effect code, 0 for a rest (OFF is never set). */
    public final byte[][][] cells;

    public DrlPattern(String name, int bpm, int steps, int repeats, boolean linked) {
        this.name = name;
        this.bpm = clamp(bpm, MIN_BPM, MAX_BPM);
        this.steps = 32;
        this.repeats = clamp(repeats, 1, MAX_REPEATS);
        this.linked = linked;
        this.cells = new byte[Zone.values().length][2][32];
        this.steps = validSteps(steps);
    }

    public DrlPattern copy() {
        DrlPattern p = new DrlPattern(name, bpm, steps, repeats, linked);
        for (int z = 0; z < cells.length; z++) {
            for (int s = 0; s < 2; s++) {
                System.arraycopy(cells[z][s], 0, p.cells[z][s], 0, cells[z][s].length);
            }
        }
        return p;
    }

    static int validSteps(int steps) {
        for (int s : STEP_CHOICES) {
            if (s == steps) {
                return s;
            }
        }
        return 16;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public long stepMs() {
        return 30_000L / bpm;
    }

    public long lengthMs() {
        return repeats * steps * stepMs();
    }

    /** The effect in a cell, with the right side following the left when linked; null for a rest. */
    public Effect get(Zone zone, int side, int step) {
        int code = cells[zone.ordinal()][linked ? LEFT : side][step];
        return code <= 0 || code >= Effect.values().length ? null : Effect.values()[code];
    }

    /** Sets a cell (null clears it). Wipes and scans are refused on zones that are not strips. */
    public boolean set(Zone zone, int side, int step, Effect e) {
        if (e != null && (e == Effect.OFF || !zone.allows(e))) {
            return false;
        }
        cells[zone.ordinal()][linked ? LEFT : side][step] = (byte) (e == null ? 0 : e.code);
        return true;
    }

    // ================================================================= Studio tools

    /** Clears every cell. */
    public void clear() {
        for (byte[][] z : cells) {
            for (byte[] side : z) {
                java.util.Arrays.fill(side, (byte) 0);
            }
        }
    }

    /** Moves every row by {@code by} steps, wrapping around the end (positive is later). */
    public void shift(int by) {
        int n = steps;
        int k = ((by % n) + n) % n;
        if (k == 0) {
            return;
        }
        for (byte[][] z : cells) {
            for (byte[] side : z) {
                byte[] old = java.util.Arrays.copyOf(side, n);
                for (int i = 0; i < n; i++) {
                    side[(i + k) % n] = old[i];
                }
            }
        }
    }

    /** Plays the steps back to front. */
    public void reverse() {
        int n = steps;
        for (byte[][] z : cells) {
            for (byte[] side : z) {
                for (int i = 0, j = n - 1; i < j; i++, j--) {
                    byte t = side[i];
                    side[i] = side[j];
                    side[j] = t;
                }
            }
        }
    }

    /** Swaps the left and right sides (nothing to swap while linked). */
    public void swapSides() {
        if (linked) {
            return;
        }
        for (byte[][] z : cells) {
            byte[] t = z[LEFT];
            z[LEFT] = z[RIGHT];
            z[RIGHT] = t;
        }
    }

    /** The other side as a copy of this one. */
    public void copySide(int from) {
        int to = from == LEFT ? RIGHT : LEFT;
        for (byte[][] z : cells) {
            System.arraycopy(z[from], 0, z[to], 0, z[from].length);
        }
    }

    /** Doubles the steps (up to the most there can be), the new half a copy of the old. False when already at the most. */
    public boolean doubleLength() {
        int n = steps;
        int want = n * 2;
        if (validSteps(want) != want) {
            return false;
        }
        for (byte[][] z : cells) {
            for (byte[] side : z) {
                System.arraycopy(side, 0, side, n, n);
            }
        }
        steps = want;
        return true;
    }

    /** Copies everything from {@code other} (for undo). */
    public void restore(DrlPattern other) {
        name = other.name;
        bpm = other.bpm;
        steps = other.steps;
        repeats = other.repeats;
        linked = other.linked;
        for (int z = 0; z < cells.length; z++) {
            for (int s = 0; s < 2; s++) {
                System.arraycopy(other.cells[z][s], 0, cells[z][s], 0, cells[z][s].length);
            }
        }
    }

    public boolean isEmpty() {
        for (byte[][] z : cells) {
            for (byte[] s : z) {
                for (int i = 0; i < steps; i++) {
                    if (s[i] != 0) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    // ================================================================= to the car

    /** The cues of one play, repeats included. */
    public List<Cue> cues() {
        List<Cue> out = new ArrayList<>();
        long step = stepMs();
        int total = steps * repeats;
        for (Zone zone : Zone.values()) {
            for (int side = 0; side < 2; side++) {
                int[] groups = side == LEFT ? zone.left : zone.right;
                int i = 0;
                while (i < total) {
                    Effect e = get(zone, side, i % steps);
                    if (e == null) {
                        i++;
                        continue;
                    }
                    long start = i * step;
                    long length;
                    int next = i + 1;
                    if (e == Effect.ON) {
                        while (next < total && get(zone, side, next % steps) == Effect.ON) {
                            next++;
                        }
                        length = (next - i) * step - (next < total && get(zone, side, next % steps) != null
                                ? BLINK_GAP_MS : 0);
                        if (next - i == 1) {
                            length = step - BLINK_GAP_MS;
                        }
                        length = Math.max(50, length);
                    } else {
                        while (next < total && get(zone, side, next % steps) == null) {
                            next++;
                        }
                        length = (next - i) * step;
                        length = Math.max(DrlScript.MIN_EFFECT * 10L, Math.min(DrlScript.MAX_EFFECT * 10L, length));
                    }
                    for (int g : groups) {
                        out.add(new Cue(g, start, length, e));
                    }
                    i = next;
                }
            }
        }
        return out;
    }

    /** The pattern as a show for {@link DrlShow#play}: silence for sound, its name on the panel. */
    public Show toShow() {
        long length = lengthMs() + 1_000;
        return new Show(name, cues(), length, Collections.singletonList(name), 0, length);
    }

    /** The lamp script's size, bytes; over {@link DrlScript#MAX_BYTES} it will not play. */
    public int scriptBytes() {
        return DrlScript.build(cues()).length;
    }

    /** About how long the car takes to load the script, seconds (0.1 s per 312 B, plus 2 s). */
    public static double loadSeconds(int bytes) {
        return 2 + bytes / 312 * 0.1;
    }

    // ================================================================= saving

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject().put("name", name).put("bpm", bpm).put("steps", steps)
                .put("repeats", repeats).put("linked", linked);
        JSONArray rows = new JSONArray();
        for (Zone zone : Zone.values()) {
            for (int side = 0; side < 2; side++) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 32; i++) {
                    sb.append(Character.forDigit(cells[zone.ordinal()][side][i], 16));
                }
                rows.put(zone.name() + "." + side + "=" + sb);
            }
        }
        return o.put("cells", rows);
    }

    public static DrlPattern fromJson(JSONObject o) {
        DrlPattern p = new DrlPattern(o.optString("name", "Pattern"), o.optInt("bpm", 120),
                o.optInt("steps", 16), o.optInt("repeats", 2), o.optBoolean("linked", true));
        JSONArray rows = o.optJSONArray("cells");
        for (int r = 0; rows != null && r < rows.length(); r++) {
            String row = rows.optString(r, "");
            int eq = row.indexOf('=');
            int dot = row.indexOf('.');
            if (eq < 0 || dot < 0 || dot > eq) {
                continue;
            }
            try {
                Zone zone = Zone.valueOf(row.substring(0, dot));
                int side = Integer.parseInt(row.substring(dot + 1, eq)) == RIGHT ? RIGHT : LEFT;
                String bits = row.substring(eq + 1);
                for (int i = 0; i < Math.min(32, bits.length()); i++) {
                    int code = Character.digit(bits.charAt(i), 16);
                    Effect e = code <= 0 || code >= Effect.values().length ? null : Effect.values()[code];
                    if (e == null || zone.allows(e)) {
                        p.cells[zone.ordinal()][side][i] = (byte) Math.max(0, code);
                    }
                }
            } catch (IllegalArgumentException ignored) {
                // A zone from another version
            }
        }
        return p;
    }

    // ================================================================= ready-made

    /** Keys of the ready-made patterns, in list order. */
    public static final String[] READY_MADE = {"breathe", "scanner", "pingpong", "heartbeat", "wave", "strobe"};

    public static DrlPattern readyMade(String key) {
        DrlPattern p;
        switch (key) {
            case "breathe":
                p = new DrlPattern("Breathe", 60, 8, 3, true);
                for (Zone z : Zone.values()) {
                    p.set(z, LEFT, 0, Effect.FADE_IN);
                    p.set(z, LEFT, 4, Effect.FADE_OUT);
                }
                return p;
            case "scanner":
                p = new DrlPattern("Scanner", 120, 8, 4, true);
                for (Zone z : new Zone[]{Zone.FRONT_BAR, Zone.FRONT_STRIP, Zone.REAR_BAR, Zone.REAR_STRIP, Zone.REAR_END}) {
                    p.set(z, LEFT, 0, Effect.SCAN_FORWARD);
                    p.set(z, LEFT, 4, Effect.SCAN_BACKWARD);
                }
                p.set(Zone.FRONT_LAMP, LEFT, 0, Effect.ON);
                p.set(Zone.FRONT_LAMP, LEFT, 4, Effect.ON);
                return p;
            case "pingpong":
                p = new DrlPattern("Ping-pong", 120, 8, 4, false);
                for (int side = 0; side < 2; side++) {
                    for (int at : side == LEFT ? new int[]{0, 4} : new int[]{2, 6}) {
                        p.set(Zone.FRONT_BAR, side, at, Effect.WIPE_OUTWARD_ON);
                        p.set(Zone.REAR_BAR, side, at, Effect.WIPE_OUTWARD_ON);
                        p.set(Zone.FRONT_LAMP, side, at, Effect.ON);
                        p.set(Zone.REAR_SEG, side, at, Effect.ON);
                    }
                }
                return p;
            case "heartbeat":
                p = new DrlPattern("Heartbeat", 120, 8, 4, true);
                for (Zone z : Zone.values()) {
                    if (z.strip) {
                        p.set(z, LEFT, 0, Effect.FADE_OUT);
                        p.set(z, LEFT, 2, Effect.FADE_OUT);
                    } else {
                        p.set(z, LEFT, 0, Effect.ON);
                        p.set(z, LEFT, 2, Effect.ON);
                    }
                }
                return p;
            case "wave":
                p = new DrlPattern("Wave", 120, 16, 2, true);
                p.set(Zone.FRONT_BAR, LEFT, 0, Effect.WIPE_OUTWARD_ON);
                p.set(Zone.FRONT_STRIP, LEFT, 2, Effect.WIPE_FORWARD_ON);
                p.set(Zone.FRONT_LAMP, LEFT, 3, Effect.FADE_IN);
                p.set(Zone.REAR_BAR, LEFT, 4, Effect.WIPE_OUTWARD_ON);
                p.set(Zone.REAR_STRIP, LEFT, 6, Effect.WIPE_FORWARD_ON);
                p.set(Zone.REAR_END, LEFT, 6, Effect.WIPE_FORWARD_ON);
                p.set(Zone.REAR_SEG, LEFT, 7, Effect.FADE_IN);
                for (Zone z : Zone.values()) {
                    p.set(z, LEFT, 10, Effect.FADE_OUT);
                }
                return p;
            case "strobe":
            default:
                p = new DrlPattern("Strobe", 150, 8, 4, true);
                for (int i = 0; i < 8; i += 2) {
                    p.set(Zone.FRONT_LAMP, LEFT, i, Effect.ON);
                    p.set(Zone.FRONT_LAMP_2, LEFT, i, Effect.ON);
                    p.set(Zone.FRONT_BAR, LEFT, i, Effect.ON);
                    p.set(Zone.REAR_SEG, LEFT, i + 1, Effect.ON);
                    p.set(Zone.REAR_BAR, LEFT, i + 1, Effect.ON);
                }
                return p;
        }
    }

    /** An empty pattern to start from. */
    public static DrlPattern blank() {
        return new DrlPattern("My pattern", 120, 16, 2, true);
    }
}
