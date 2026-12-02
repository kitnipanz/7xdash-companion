package com.kooo.evcam.light;

import java.util.ArrayList;
import java.util.List;

/**
 * One or more {@link StargateFrame}s shown in turn, each for {@link #frameMs}. A still picture is
 * an animation of one frame.
 */
public final class StargateAnimation {

    /** Speeds offered in Stargate Studio, in milliseconds per frame. */
    public static final int[] SPEEDS = {100, 200, 400, 800};
    public static final int DEFAULT_MS = 200;
    /** Most frames one animation keeps; long scrolls step further to fit. */
    public static final int MAX_FRAMES = 240;

    public final List<StargateFrame> frames;
    public int frameMs;

    public StargateAnimation(List<StargateFrame> frames, int frameMs) {
        this.frames = frames;
        if (frames.isEmpty()) {
            frames.add(new StargateFrame());
        }
        this.frameMs = frameMs;
    }

    public static StargateAnimation still(StargateFrame frame) {
        List<StargateFrame> one = new ArrayList<>();
        one.add(frame);
        return new StargateAnimation(one, DEFAULT_MS);
    }

    public boolean isAnimated() {
        return frames.size() > 1;
    }

    public int size() {
        return frames.size();
    }

    public StargateAnimation copy() {
        List<StargateFrame> c = new ArrayList<>(frames.size());
        for (StargateFrame f : frames) {
            c.add(f.copy());
        }
        return new StargateAnimation(c, frameMs);
    }

    // ================================================================= saved form

    /** Frames one after another, each in {@link StargateFrame#save()} form, separated by commas. */
    public String saveFrames() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < frames.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(frames.get(i).save());
        }
        return sb.toString();
    }

    public static StargateAnimation load(String frames, int frameMs) {
        List<StargateFrame> list = new ArrayList<>();
        if (frames != null && !frames.isEmpty()) {
            for (String one : frames.split(",")) {
                list.add(StargateFrame.load(one));
            }
        }
        return new StargateAnimation(list, frameMs <= 0 ? DEFAULT_MS : frameMs);
    }

    // ================================================================= made for you

    /** The message sliding in from the right and out to the left. */
    public static StargateAnimation scroll(String message, int size, int frameMs) {
        boolean[][] cols = StargateFrame.textColumns(message, size);
        int travel = StargateFrame.WIDTH + cols.length;
        int step = Math.max(2, (travel + MAX_FRAMES - 1) / MAX_FRAMES);
        List<StargateFrame> list = new ArrayList<>();
        for (int offset = StargateFrame.WIDTH; offset > -cols.length; offset -= step) {
            StargateFrame f = new StargateFrame();
            for (int c = 0; c < cols.length; c++) {
                int x = offset + c;
                if (x < 0 || x >= StargateFrame.WIDTH) {
                    continue;
                }
                for (int y = 0; y < StargateFrame.HEIGHT; y++) {
                    f.set(x, y, cols[c][y]);
                }
            }
            list.add(f);
        }
        return new StargateAnimation(list, frameMs);
    }

    /** Moving designs offered in the Designs list. */
    public enum Moving {
        ARROWS_LEFT, ARROWS_RIGHT, WAVE, SCANNER, TWINKLE
    }

    public static StargateAnimation moving(Moving m) {
        List<StargateFrame> list = new ArrayList<>();
        switch (m) {
            case ARROWS_LEFT:
            case ARROWS_RIGHT: {
                boolean right = m == Moving.ARROWS_RIGHT;
                StargateFrame base = StargateFrame.pattern(
                        right ? StargateFrame.Pattern.CHEVRONS_RIGHT : StargateFrame.Pattern.CHEVRONS_LEFT);
                // The arrows repeat every 12 columns, so 12 one-column steps loop seamlessly
                for (int i = 0; i < 12; i++) {
                    list.add(base.shifted(right ? i : -i));
                }
                return new StargateAnimation(list, 100);
            }
            case WAVE: {
                StargateFrame base = StargateFrame.pattern(StargateFrame.Pattern.WAVE);
                // The wave repeats every 32 columns; 2 columns a frame
                for (int i = 0; i < 32; i += 2) {
                    list.add(base.shifted(i));
                }
                return new StargateAnimation(list, 100);
            }
            case SCANNER: {
                int width = 12;
                for (int pos = 0; pos <= StargateFrame.WIDTH - width; pos += 6) {
                    list.add(block(pos, width));
                }
                for (int pos = StargateFrame.WIDTH - width - 6; pos > 0; pos -= 6) {
                    list.add(block(pos, width));
                }
                return new StargateAnimation(list, 100);
            }
            case TWINKLE:
            default: {
                java.util.Random r = new java.util.Random(11);
                for (int i = 0; i < 8; i++) {
                    StargateFrame f = new StargateFrame();
                    for (int k = 0; k < 140; k++) {
                        f.set(r.nextInt(StargateFrame.WIDTH), r.nextInt(StargateFrame.HEIGHT), true);
                    }
                    list.add(f);
                }
                return new StargateAnimation(list, 200);
            }
        }
    }

    private static StargateFrame block(int from, int width) {
        StargateFrame f = new StargateFrame();
        for (int x = from; x < from + width; x++) {
            for (int y = 0; y < StargateFrame.HEIGHT; y++) {
                f.set(x, y, true);
            }
        }
        return f;
    }
}
