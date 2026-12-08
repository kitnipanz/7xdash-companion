package com.kooo.evcam.light;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds the lamp script of a car music light show: the {@code 1.bin} the light show service
 * ({@code com.zeekr.swe.lightshow}) sends to the headlamp and rear lamp controllers, zipped as the
 * service reads it, plus the two files a show needs beside it (a Stargate panel file and a sound).
 *
 * <p>Format, from the car's own converter ({@code utils/rcmjson/TransFrom}) and checked against its
 * preset shows (Canon Rock: 34008 B = 109 steps × 78 groups × 4 B, last step all hold):</p>
 * <ul>
 *   <li>A list of steps; each step is one 32-bit little-endian word per lamp group, groups 1–78.
 *   Each group runs its own words one after another: step k holds the k-th command of every group.
 *   A group with no command left holds {@link #HOLD}. The last step is all {@link #HOLD}.</li>
 *   <li>A word, top bit first: {@code 0 | brightness at end (4) | brightness at start (4) |
 *   length (8, 10 ms units, the delay included) | delay (6, 20 ms units) | effect (6) | step % 8 (3)}.</li>
 *   <li>A lamp is lit only during its own command; between commands the converter puts OFF fillers
 *   of at most 2.55 s. A longer light is several commands in a row.</li>
 * </ul>
 *
 * <p>Groups: 1–48 front (odd left, even right: 1/2 = group 1, 3/4 = group 2…), 49–78 rear (group
 * 1–30). The car's rules for the 7X ({@code lightGroupModelsRuleForCX1E.json}) list front left 1–5,
 * front right 1–6 and rear 1–16; which lamp each group is, the car does not say ({@link #lampFinder}).</p>
 */
public final class DrlScript {

    public static final int GROUPS = 78;
    /** "No change" for a group in a step. */
    public static final int HOLD = 0x7FFFFFFF;
    /** Longest command, 10 ms units. */
    static final int MAX_LENGTH = 255;
    /** Longest delay before an effect, 10 ms units (6 bits of 20 ms). */
    static final int MAX_DELAY = 126;
    /** Shortest and longest effect the car's rules allow, 10 ms units (0.40 s – 2.52 s). */
    static final int MIN_EFFECT = 40;
    static final int MAX_EFFECT = 252;
    /** Shortest ON / OFF, 10 ms units: the car's own shows flash for 80 ms. */
    static final int MIN_FLASH = 5;
    /** The service keeps at most this many bytes of a script ({@code RHCM_BIGGEST_SIZE}). */
    public static final int MAX_BYTES = 93_600;

    /** The effects a group can play, with the number the car uses. */
    public enum Effect {
        OFF(0), ON(1), FADE_IN(2), FADE_OUT(3),
        WIPE_FORWARD_ON(4), WIPE_BACKWARD_ON(5), WIPE_OUTWARD_ON(6), WIPE_INWARD_ON(7),
        WIPE_FORWARD_OFF(8), WIPE_BACKWARD_OFF(9), WIPE_OUTWARD_OFF(10), WIPE_INWARD_OFF(11),
        SCAN_FORWARD(12), SCAN_BACKWARD(13);

        public final int code;

        Effect(int code) {
            this.code = code;
        }

        /** Whether only the long groups (wipe / scan set in the car's rules) can play it. */
        public boolean needsStrip() {
            return code >= 4;
        }
    }

    /** The groups the car's rules list for the 7X (CX1E). */
    public static final int[] CAR_GROUPS = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12,
            49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64};
    /** Groups the car's rules allow wipes and scans on (long strips). */
    static final int[] STRIP_GROUPS = {5, 6, 7, 8, 9, 10, 49, 50, 51, 57, 58, 59, 63, 64};

    /** One effect on one group: from {@code startMs} for {@code lengthMs}. */
    public static final class Cue {
        public final int group;
        public final long startMs;
        public final long lengthMs;
        public final Effect effect;

        public Cue(int group, long startMs, long lengthMs, Effect effect) {
            if (group < 1 || group > GROUPS) {
                throw new IllegalArgumentException("group " + group);
            }
            this.group = group;
            this.startMs = startMs;
            this.lengthMs = lengthMs;
            this.effect = effect;
        }
    }

    private DrlScript() {
    }

    // ================================================================= groups

    /** "Front left 3", "Front right 1", "Rear 5". */
    public static String groupName(int group) {
        if (group <= 48) {
            return (group % 2 == 1 ? "Front left " : "Front right ") + ((group + 1) / 2);
        }
        return "Rear " + (group - 48);
    }

    /** "FL3", "FR1", "R5": short, for the Stargate panel. */
    public static String groupShort(int group) {
        if (group <= 48) {
            return (group % 2 == 1 ? "FL" : "FR") + ((group + 1) / 2);
        }
        return "R" + (group - 48);
    }

    public static boolean isStrip(int group) {
        for (int g : STRIP_GROUPS) {
            if (g == group) {
                return true;
            }
        }
        return false;
    }

    /**
     * Brightness the car's converter gives a group (it does not take one from the show): 1 for the
     * high-power front lamps and two rear ones, 2 for a few, 10 for the rest.
     */
    static int brightness(int group) {
        switch (group) {
            case 1: case 2: case 3: case 4: case 9: case 10: case 50: case 51: case 58: case 59:
                return 1;
            case 7: case 8: case 54: case 55: case 62:
                return 2;
            default:
                return 10;
        }
    }

    // ================================================================= words

    /** One command word, as the car's converter writes it. */
    static int word(int group, Effect effect, int length, int delay, int step) {
        int lum = brightness(group);
        int lower;
        int upper;
        if (effect == Effect.OFF) {
            lower = 0;
            upper = 0;
        } else if (effect == Effect.ON) {
            lower = lum;
            upper = lum;
        } else {
            lower = 0;
            upper = lum;
        }
        return (upper << 27) | (lower << 23) | ((length & 0xFF) << 15) | ((delay & 0x3F) << 9)
                | ((effect.code & 0x3F) << 3) | (step & 7);
    }

    /** A word's fields, for the log and the tests: effect, delay and length in ms, brightness. */
    public static String describe(int w) {
        if (w == HOLD) {
            return "hold";
        }
        int effect = (w >> 3) & 0x3F;
        String name = effect < Effect.values().length ? Effect.values()[effect].name() : "#" + effect;
        return String.format(Locale.US, "%s delay %d ms, %d ms, bright %d→%d", name,
                ((w >> 9) & 0x3F) * 20, ((w >> 15) & 0xFF) * 10, (w >> 23) & 0xF, (w >> 27) & 0xF);
    }

    /** A command before it is numbered: effect, length and delay in 10 ms units. */
    private static final class Command {
        final Effect effect;
        final int length;
        final int delay;

        Command(Effect effect, int length, int delay) {
            this.effect = effect;
            this.length = length;
            this.delay = delay;
        }
    }

    /**
     * The commands of one group, as the car's {@code handleFrames} lays them out: a gap of up to
     * 1.26 s goes in the command's delay, a longer one in OFF fillers of up to 2.55 s; an effect
     * longer than 2.52 s is split into several (ON stays ON across them).
     */
    static List<Command> commands(List<Cue> cues) {
        List<Cue> sorted = new ArrayList<>(cues);
        sorted.sort(Comparator.comparingLong(c -> c.startMs));
        List<Command> out = new ArrayList<>();
        long cursor = 0; // 10 ms units
        for (Cue cue : sorted) {
            long start = Math.max(cursor, cue.startMs / 10);
            boolean flash = cue.effect == Effect.ON || cue.effect == Effect.OFF;
            long left = Math.max(flash ? MIN_FLASH : MIN_EFFECT, cue.lengthMs / 10);
            boolean first = true;
            while (left > 0) {
                int piece = (int) Math.min(MAX_EFFECT, left);
                if (left - piece > 0 && left - piece < MIN_EFFECT) {
                    // Keep the last piece long enough
                    piece = (int) (left - MIN_EFFECT);
                }
                // Only the first piece of a fade or wipe plays it; the rest keep the lamp lit
                Effect e = first || cue.effect == Effect.OFF ? cue.effect : Effect.ON;
                long gap = start - cursor;
                while (gap > MAX_LENGTH) {
                    out.add(new Command(Effect.OFF, MAX_LENGTH, 0));
                    gap -= MAX_LENGTH;
                }
                if (gap + piece <= MAX_LENGTH && gap <= MAX_DELAY) {
                    // Odd 10 ms of a delay are dropped (the field counts 20 ms), as the car's converter does
                    out.add(new Command(e, (int) (gap + piece), (int) (gap / 2)));
                } else {
                    if (gap > 0) {
                        out.add(new Command(Effect.OFF, (int) gap, 0));
                    }
                    out.add(new Command(e, piece, 0));
                }
                cursor = start + piece;
                start = cursor;
                left -= piece;
                first = false;
            }
        }
        return out;
    }

    /** The {@code 1.bin} for these cues. */
    public static byte[] build(List<Cue> cues) {
        List<List<Command>> perGroup = new ArrayList<>();
        int steps = 0;
        for (int g = 1; g <= GROUPS; g++) {
            List<Cue> mine = new ArrayList<>();
            for (Cue c : cues) {
                if (c.group == g) {
                    mine.add(c);
                }
            }
            List<Command> list = commands(mine);
            perGroup.add(list);
            steps = Math.max(steps, list.size());
        }
        steps++; // the closing step, all hold
        ByteBuffer buf = ByteBuffer.allocate(steps * GROUPS * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int s = 0; s < steps; s++) {
            for (int g = 1; g <= GROUPS; g++) {
                List<Command> list = perGroup.get(g - 1);
                if (s < list.size()) {
                    Command c = list.get(s);
                    buf.putInt(word(g, c.effect, c.length, c.delay, s));
                } else {
                    buf.putInt(HOLD);
                }
            }
        }
        return buf.array();
    }

    /** The words of a {@code 1.bin}, step by step. */
    public static int[] words(byte[] bin) {
        ByteBuffer b = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN);
        int[] out = new int[bin.length / 4];
        for (int i = 0; i < out.length; i++) {
            out[i] = b.getInt();
        }
        return out;
    }

    /** {@code 1.bin} in a zip, as the service reads a show's lamp script. */
    public static byte[] zip(byte[] bin) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            z.putNextEntry(new ZipEntry("1.bin"));
            z.write(bin);
            z.closeEntry();
        }
        return out.toByteArray();
    }

    // ================================================================= the files beside it

    /** Frame time of the Stargate panel file, ms (the car's own files use 40). */
    public static final int PANEL_STEP_MS = 40;

    /**
     * A Stargate panel file (MPSF 1.0) of {@code frames}: "MPSF", minor 0, major 1, channels and
     * frame count (big-endian), step time, width and height, then 1841 bytes a frame.
     */
    public static byte[] panelFile(List<StargateFrame> frames) {
        int ch = StargateFrame.PCM_BYTES;
        ByteBuffer b = ByteBuffer.allocate(19 + ch * frames.size()).order(ByteOrder.BIG_ENDIAN);
        b.put(new byte[]{'M', 'P', 'S', 'F', 0, 1});
        b.putInt(ch);
        b.putInt(frames.size());
        b.put((byte) PANEL_STEP_MS);
        b.putShort((short) StargateFrame.WIDTH);
        b.putShort((short) StargateFrame.HEIGHT);
        for (StargateFrame f : frames) {
            b.put(f.encode(StargateFrame.Layout.PCM, (byte) 0));
        }
        return b.array();
    }

    /** Silence as a WAV (8 kHz, 8 bit, mono): the show starts when its sound is ready. */
    public static byte[] silence(long ms) {
        int rate = 8000;
        int n = (int) (rate * ms / 1000);
        ByteBuffer b = ByteBuffer.allocate(44 + n).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[]{'R', 'I', 'F', 'F'}).putInt(36 + n).put(new byte[]{'W', 'A', 'V', 'E'});
        b.put(new byte[]{'f', 'm', 't', ' '}).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(rate).putInt(rate).putShort((short) 1).putShort((short) 8);
        b.put(new byte[]{'d', 'a', 't', 'a'}).putInt(n);
        byte[] quiet = new byte[n];
        Arrays.fill(quiet, (byte) 0x80);
        b.put(quiet);
        return b.array();
    }

    // ================================================================= ready-made shows

    /** A show: the cues, how long it runs, and what the panel shows when. */
    public static final class Show {
        public final String name;
        public final List<Cue> cues;
        public final long lengthMs;
        /** One label per {@link #stepMs}, shown on the panel and on screen while it plays. */
        public final List<String> labels;
        public final long leadMs;
        public final long stepMs;
        /** The show's sound as a WAV, or null for silence. */
        public final byte[] sound;

        Show(String name, List<Cue> cues, long lengthMs, List<String> labels, long leadMs, long stepMs) {
            this(name, cues, lengthMs, labels, leadMs, stepMs, null);
        }

        Show(String name, List<Cue> cues, long lengthMs, List<String> labels, long leadMs, long stepMs,
                byte[] sound) {
            this.sound = sound;
            this.name = name;
            this.cues = cues;
            this.lengthMs = lengthMs;
            this.labels = labels;
            this.leadMs = leadMs;
            this.stepMs = stepMs;
        }

        /** The label at {@code ms} after the show started, or null before the first and after the last. */
        public String labelAt(long ms) {
            if (ms < leadMs || stepMs <= 0) {
                return null;
            }
            int i = (int) ((ms - leadMs) / stepMs);
            return i < labels.size() ? labels.get(i) : null;
        }

        /** The panel file: the label of each step as text, blank before and after. */
        public List<StargateFrame> panelFrames() {
            List<StargateFrame> frames = new ArrayList<>();
            int count = (int) (lengthMs / PANEL_STEP_MS);
            StargateFrame blank = new StargateFrame();
            String last = null;
            StargateFrame lastFrame = blank;
            for (int i = 0; i < count; i++) {
                String label = labelAt((long) i * PANEL_STEP_MS);
                if (label == null) {
                    frames.add(blank);
                    continue;
                }
                if (!label.equals(last)) {
                    last = label;
                    lastFrame = StargateFrame.text(label, 2);
                }
                frames.add(lastFrame);
            }
            return frames;
        }
    }

    /** Lead-in before the first group, so the first one is not missed. */
    static final long LEAD_MS = 2_000;
    /** Dark gap between two groups, so one is told from the next. */
    static final long GAP_MS = 500;

    /**
     * Lights {@code groups} one at a time, each ON for {@code stepMs} less a short gap, with its
     * number and short name on the Stargate panel ("5 FL3"): which lamp is which, filmed once.
     */
    public static Show lampFinder(int[] groups, long stepMs) {
        List<Cue> cues = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < groups.length; i++) {
            int g = groups[i];
            cues.add(new Cue(g, LEAD_MS + i * stepMs, stepMs - GAP_MS, Effect.ON));
            labels.add(g + " " + groupShort(g));
        }
        long length = LEAD_MS + groups.length * stepMs + 1_000;
        return new Show("lamp finder", cues, length, labels, LEAD_MS, stepMs);
    }

    /** One group playing {@code effect} {@code times} times, a second apart. */
    public static Show single(int group, Effect effect, long effectMs, int times) {
        List<Cue> cues = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        long step = effectMs + 1_000;
        for (int i = 0; i < times; i++) {
            cues.add(new Cue(group, LEAD_MS + i * step, effectMs, effect));
            labels.add(group + " " + groupShort(group));
        }
        long length = LEAD_MS + times * step + 1_000;
        return new Show(groupShort(group) + " " + effect.name().toLowerCase(Locale.ROOT), cues, length, labels,
                LEAD_MS, step);
    }
}
