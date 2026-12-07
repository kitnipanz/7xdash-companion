package com.kooo.evcam.light;

import java.util.Arrays;

/**
 * One picture for the Stargate light curtain on the 7X: a strip of 230 × 8 white dots.
 * Draws text with a built-in 5 × 7 dot font (stretched sideways for the bigger sizes) and a few
 * patterns, and turns the dots into the bytes the car's light show service takes
 * ({@link StargateCurtain}).
 *
 * <p>The car's own format is {@link Layout#PCM}, read from the light show service (its
 * {@code MatrixLightShowPlayer.sendMatrixData} and its Say hello / Draw screens): {@link #PCM_BYTES}
 * bytes, one per dot, a column of 8 at a time from the left, top dot first, each 0 (off) to 15
 * (full; the car's own screens use {@link #PCM_ON}), then one byte for the logo lamp. The service
 * looks up channel 1841 for every frame, so anything shorter makes it throw and the service dies
 * about a second later. The other layouts are the older guesses, kept for saved settings only.
 */
public final class StargateFrame {

    public static final int WIDTH = 230;
    public static final int HEIGHT = 8;

    /** Columns behind the centre logo, roughly. Dots there are hidden; the preview marks them. */
    public static final int LOGO_FROM = 104;
    public static final int LOGO_TO = 125;

    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 5;

    public static final char HEART = '♥';
    public static final char STAR = '★';
    public static final char DIAMOND = '◆';
    public static final char DOT = '·';

    /** Bytes in one frame the car takes: 230 × 8 dots and the logo lamp. */
    public static final int PCM_BYTES = WIDTH * HEIGHT + 1;
    /** Brightness of a lit dot, as the car's own Draw and Say hello screens send it (0 to 15). */
    public static final byte PCM_ON = 13;

    /** Byte order for the service. {@link #PCM} is the car's own; the rest were guesses that crash it. */
    public enum Layout {
        /**
         * The car's own: one byte per dot (0 or {@link #PCM_ON}), a column of 8 at a time from the
         * left, top dot first, then the logo lamp byte: {@link #PCM_BYTES} bytes.
         */
        PCM,
        /** {@link #PCM} with the picture flipped left to right, in case the car's left is the other way. */
        PCM_MIRRORED,
        /** One byte per dot (0 or 255), a row of 230 at a time, top row first: 1840 bytes. */
        ROWS,
        /** One byte per dot (0 or 255), a column of 8 at a time, left column first: 1840 bytes. */
        COLUMNS,
        /** One byte per column, bit 0 = top dot: 230 bytes. */
        COLUMN_BITS,
        /** One bit per dot, row after row, high bit first: 230 bytes. */
        ROW_BITS,
        /**
         * A full-colour picture, 4 bytes per dot (red, green, blue, alpha; white on opaque black),
         * a row at a time: 7360 bytes. For a service that copies the bytes into a bitmap.
         */
        COLOR,
        /** The dots as a PNG picture file (230 × 8, grey, white on black): about 100 bytes and up. */
        PNG,
        // Guesses added after the car's light show service kept stopping on ROWS
        /** {@link #ROWS} with 1 for a lit dot instead of 255 (a byte of 255 is −1 to Java): 1840 bytes. */
        ROWS_ONE,
        /** {@link #COLUMNS} with 1 for a lit dot instead of 255: 1840 bytes. */
        COLUMNS_ONE,
        /** One bit per dot, row after row, low bit first: 230 bytes. */
        ROW_BITS_LSB,
        /** One bit per dot, high bit first, each row starting on a new byte (29 bytes a row): 232 bytes. */
        ROW_BITS_PADDED,
        /** One byte per column, bit 7 = top dot: 230 bytes. */
        COLUMN_BITS_MSB,
        /** A colour picture with 3 bytes per dot (red, green, blue), a row at a time: 5520 bytes. */
        RGB,
        /** A colour picture with 2 bytes per dot (RGB565), a row at a time: 3680 bytes. */
        RGB565
    }

    private final boolean[] dots = new boolean[WIDTH * HEIGHT];

    public StargateFrame() {
    }

    public StargateFrame copy() {
        StargateFrame f = new StargateFrame();
        System.arraycopy(dots, 0, f.dots, 0, dots.length);
        return f;
    }

    public boolean get(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT && dots[y * WIDTH + x];
    }

    public void set(int x, int y, boolean on) {
        if (x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT) {
            dots[y * WIDTH + x] = on;
        }
    }

    public void clear() {
        Arrays.fill(dots, false);
    }

    public boolean isEmpty() {
        for (boolean d : dots) {
            if (d) {
                return false;
            }
        }
        return true;
    }

    // ================================================================= bytes

    public byte[] encode(Layout layout) {
        return encode(layout, (byte) 0);
    }

    /** As {@link #encode(Layout)}, with the logo lamp's brightness (0 to 15) for the PCM layouts. */
    public byte[] encode(Layout layout, byte logo) {
        switch (layout) {
            case PCM:
            case PCM_MIRRORED: {
                boolean flip = layout == Layout.PCM_MIRRORED;
                byte[] out = new byte[PCM_BYTES];
                for (int x = 0; x < WIDTH; x++) {
                    int from = flip ? WIDTH - 1 - x : x;
                    for (int y = 0; y < HEIGHT; y++) {
                        out[x * HEIGHT + y] = get(from, y) ? PCM_ON : 0;
                    }
                }
                out[PCM_BYTES - 1] = logo;
                return out;
            }
            case COLUMNS: {
                byte[] out = new byte[WIDTH * HEIGHT];
                for (int x = 0; x < WIDTH; x++) {
                    for (int y = 0; y < HEIGHT; y++) {
                        out[x * HEIGHT + y] = get(x, y) ? (byte) 0xFF : 0;
                    }
                }
                return out;
            }
            case COLUMN_BITS: {
                byte[] out = new byte[WIDTH];
                for (int x = 0; x < WIDTH; x++) {
                    int b = 0;
                    for (int y = 0; y < HEIGHT; y++) {
                        if (get(x, y)) {
                            b |= 1 << y;
                        }
                    }
                    out[x] = (byte) b;
                }
                return out;
            }
            case ROW_BITS: {
                byte[] out = new byte[(WIDTH * HEIGHT + 7) / 8];
                for (int i = 0; i < dots.length; i++) {
                    if (dots[i]) {
                        out[i >> 3] |= (byte) (0x80 >> (i & 7));
                    }
                }
                return out;
            }
            case COLOR: {
                byte[] out = new byte[WIDTH * HEIGHT * 4];
                for (int i = 0; i < dots.length; i++) {
                    byte v = dots[i] ? (byte) 0xFF : 0;
                    out[i * 4] = v;
                    out[i * 4 + 1] = v;
                    out[i * 4 + 2] = v;
                    out[i * 4 + 3] = (byte) 0xFF;
                }
                return out;
            }
            case PNG:
                return png();
            case ROWS_ONE: {
                byte[] out = new byte[WIDTH * HEIGHT];
                for (int i = 0; i < dots.length; i++) {
                    out[i] = dots[i] ? (byte) 1 : 0;
                }
                return out;
            }
            case COLUMNS_ONE: {
                byte[] out = new byte[WIDTH * HEIGHT];
                for (int x = 0; x < WIDTH; x++) {
                    for (int y = 0; y < HEIGHT; y++) {
                        out[x * HEIGHT + y] = get(x, y) ? (byte) 1 : 0;
                    }
                }
                return out;
            }
            case ROW_BITS_LSB: {
                byte[] out = new byte[(WIDTH * HEIGHT + 7) / 8];
                for (int i = 0; i < dots.length; i++) {
                    if (dots[i]) {
                        out[i >> 3] |= (byte) (1 << (i & 7));
                    }
                }
                return out;
            }
            case ROW_BITS_PADDED: {
                int stride = (WIDTH + 7) / 8;
                byte[] out = new byte[stride * HEIGHT];
                for (int y = 0; y < HEIGHT; y++) {
                    for (int x = 0; x < WIDTH; x++) {
                        if (get(x, y)) {
                            out[y * stride + (x >> 3)] |= (byte) (0x80 >> (x & 7));
                        }
                    }
                }
                return out;
            }
            case COLUMN_BITS_MSB: {
                byte[] out = new byte[WIDTH];
                for (int x = 0; x < WIDTH; x++) {
                    int b = 0;
                    for (int y = 0; y < HEIGHT; y++) {
                        if (get(x, y)) {
                            b |= 0x80 >> y;
                        }
                    }
                    out[x] = (byte) b;
                }
                return out;
            }
            case RGB: {
                byte[] out = new byte[WIDTH * HEIGHT * 3];
                for (int i = 0; i < dots.length; i++) {
                    byte v = dots[i] ? (byte) 0xFF : 0;
                    out[i * 3] = v;
                    out[i * 3 + 1] = v;
                    out[i * 3 + 2] = v;
                }
                return out;
            }
            case RGB565: {
                // white is FFFF and black 0000 whichever byte comes first
                byte[] out = new byte[WIDTH * HEIGHT * 2];
                for (int i = 0; i < dots.length; i++) {
                    byte v = dots[i] ? (byte) 0xFF : 0;
                    out[i * 2] = v;
                    out[i * 2 + 1] = v;
                }
                return out;
            }
            case ROWS:
            default: {
                byte[] out = new byte[WIDTH * HEIGHT];
                for (int i = 0; i < dots.length; i++) {
                    out[i] = dots[i] ? (byte) 0xFF : 0;
                }
                return out;
            }
        }
    }

    /** The dots as an 8-bit grey PNG, written here so it needs nothing from Android. */
    private byte[] png() {
        // each row: filter byte 0, then one byte per dot
        byte[] raw = new byte[HEIGHT * (WIDTH + 1)];
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                raw[y * (WIDTH + 1) + 1 + x] = dots[y * WIDTH + x] ? (byte) 0xFF : 0;
            }
        }
        java.util.zip.Deflater deflater = new java.util.zip.Deflater();
        deflater.setInput(raw);
        deflater.finish();
        java.io.ByteArrayOutputStream packed = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        while (!deflater.finished()) {
            packed.write(buf, 0, deflater.deflate(buf));
        }
        deflater.end();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        out.write(signature, 0, signature.length);
        java.nio.ByteBuffer header = java.nio.ByteBuffer.allocate(13);
        // width, height, 8 bits, grey, deflate, no filter set, not interlaced
        header.putInt(WIDTH).putInt(HEIGHT).put((byte) 8).put((byte) 0).put((byte) 0).put((byte) 0).put((byte) 0);
        chunk(out, "IHDR", header.array());
        chunk(out, "IDAT", packed.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(java.io.ByteArrayOutputStream out, String type, byte[] data) {
        byte[] name = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(name);
        crc.update(data);
        byte[] length = java.nio.ByteBuffer.allocate(4).putInt(data.length).array();
        byte[] sum = java.nio.ByteBuffer.allocate(4).putInt((int) crc.getValue()).array();
        out.write(length, 0, 4);
        out.write(name, 0, 4);
        out.write(data, 0, data.length);
        out.write(sum, 0, 4);
    }

    /** Saved form for preferences: one character per dot, row after row. */
    public String save() {
        StringBuilder sb = new StringBuilder(dots.length);
        for (boolean d : dots) {
            sb.append(d ? '1' : '0');
        }
        return sb.toString();
    }

    public static StargateFrame load(String saved) {
        StargateFrame f = new StargateFrame();
        if (saved != null && saved.length() == f.dots.length) {
            for (int i = 0; i < f.dots.length; i++) {
                f.dots[i] = saved.charAt(i) == '1';
            }
        }
        return f;
    }

    // ================================================================= text

    /** Glyph width in dots at this size: 5 dots wide at size 1, stretched sideways after that. */
    private static int glyphStep(int size) {
        return size;
    }

    /** Columns one character takes, gap included. */
    public static int advance(int size) {
        return 6 * glyphStep(clampSize(size));
    }

    /** How many characters fit on the strip at this size. */
    public static int maxChars(int size) {
        return (WIDTH + glyphStep(clampSize(size))) / advance(size);
    }

    private static int clampSize(int size) {
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, size));
    }

    /** Text on one line, left to right from the first column; characters past the end are dropped. */
    public static StargateFrame text(String message, int size) {
        StargateFrame f = new StargateFrame();
        boolean[][] cols = textColumns(message, size);
        for (int x = 0; x < Math.min(WIDTH, cols.length); x++) {
            for (int y = 0; y < HEIGHT; y++) {
                f.set(x, y, cols[x][y]);
            }
        }
        return f;
    }

    /** The whole message as columns of 8 dots, however long, for scrolling. */
    public static boolean[][] textColumns(String message, int size) {
        int s = clampSize(size);
        int step = glyphStep(s);
        String upper = message == null ? "" : message.toUpperCase(java.util.Locale.ROOT);
        boolean[][] cols = new boolean[upper.length() * advance(s)][HEIGHT];
        int x = 0;
        for (int i = 0; i < upper.length(); i++) {
            int[] glyph = glyph(upper.charAt(i));
            for (int col = 0; col < 5; col++) {
                for (int row = 0; row < 7; row++) {
                    if ((glyph[row] & (0x10 >> col)) != 0) {
                        for (int k = 0; k < step; k++) {
                            cols[x + col * step + k][row] = true;
                        }
                    }
                }
            }
            x += advance(s);
        }
        return cols;
    }

    /** This picture moved {@code dx} columns to the right, wrapping round the ends. */
    public StargateFrame shifted(int dx) {
        StargateFrame f = new StargateFrame();
        for (int x = 0; x < WIDTH; x++) {
            int from = Math.floorMod(x - dx, WIDTH);
            for (int y = 0; y < HEIGHT; y++) {
                f.set(x, y, get(from, y));
            }
        }
        return f;
    }

    /** Whether the font can draw this character (letters A–Z, digits, common signs, ♥ ★ ◆ ·). */
    public static boolean canDraw(char c) {
        return c == ' ' || FONT_CHARS.indexOf(Character.toUpperCase(c)) >= 0;
    }

    private static int[] glyph(char c) {
        int i = FONT_CHARS.indexOf(c);
        return i < 0 ? BLANK : FONT[i];
    }

    private static final int[] BLANK = {0, 0, 0, 0, 0, 0, 0};

    private static final String FONT_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.,!?-+:'/#&()<>=_*\"%"
                    + HEART + STAR + DIAMOND + DOT;

    /** 5 × 7 dot font: 7 rows per character, bit 4 = left column. */
    private static final int[][] FONT = {
            {0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11}, // A
            {0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E}, // B
            {0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E}, // C
            {0x1E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x1E}, // D
            {0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F}, // E
            {0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10}, // F
            {0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F}, // G
            {0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11}, // H
            {0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E}, // I
            {0x07, 0x02, 0x02, 0x02, 0x02, 0x12, 0x0C}, // J
            {0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11}, // K
            {0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F}, // L
            {0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11}, // M
            {0x11, 0x11, 0x19, 0x15, 0x13, 0x11, 0x11}, // N
            {0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E}, // O
            {0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10}, // P
            {0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D}, // Q
            {0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11}, // R
            {0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E}, // S
            {0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04}, // T
            {0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E}, // U
            {0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04}, // V
            {0x11, 0x11, 0x11, 0x15, 0x15, 0x15, 0x0A}, // W
            {0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11}, // X
            {0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04}, // Y
            {0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F}, // Z
            {0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E}, // 0
            {0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E}, // 1
            {0x0E, 0x11, 0x01, 0x02, 0x04, 0x08, 0x1F}, // 2
            {0x1F, 0x02, 0x04, 0x02, 0x01, 0x11, 0x0E}, // 3
            {0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02}, // 4
            {0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E}, // 5
            {0x06, 0x08, 0x10, 0x1E, 0x11, 0x11, 0x0E}, // 6
            {0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08}, // 7
            {0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E}, // 8
            {0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C}, // 9
            {0x00, 0x00, 0x00, 0x00, 0x00, 0x0C, 0x0C}, // .
            {0x00, 0x00, 0x00, 0x00, 0x0C, 0x04, 0x08}, // ,
            {0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x04}, // !
            {0x0E, 0x11, 0x01, 0x02, 0x04, 0x00, 0x04}, // ?
            {0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00}, // -
            {0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00}, // +
            {0x00, 0x0C, 0x0C, 0x00, 0x0C, 0x0C, 0x00}, // :
            {0x0C, 0x04, 0x08, 0x00, 0x00, 0x00, 0x00}, // '
            {0x00, 0x01, 0x02, 0x04, 0x08, 0x10, 0x00}, // /
            {0x0A, 0x0A, 0x1F, 0x0A, 0x1F, 0x0A, 0x0A}, // #
            {0x0C, 0x12, 0x14, 0x08, 0x15, 0x12, 0x0D}, // &
            {0x02, 0x04, 0x08, 0x08, 0x08, 0x04, 0x02}, // (
            {0x08, 0x04, 0x02, 0x02, 0x02, 0x04, 0x08}, // )
            {0x02, 0x04, 0x08, 0x10, 0x08, 0x04, 0x02}, // <
            {0x08, 0x04, 0x02, 0x01, 0x02, 0x04, 0x08}, // >
            {0x00, 0x00, 0x1F, 0x00, 0x1F, 0x00, 0x00}, // =
            {0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1F}, // _
            {0x00, 0x04, 0x15, 0x0E, 0x15, 0x04, 0x00}, // *
            {0x0A, 0x0A, 0x0A, 0x00, 0x00, 0x00, 0x00}, // "
            {0x18, 0x19, 0x02, 0x04, 0x08, 0x13, 0x03}, // %
            {0x00, 0x0A, 0x1F, 0x1F, 0x0E, 0x04, 0x00}, // heart
            {0x04, 0x04, 0x1F, 0x0E, 0x0E, 0x1B, 0x11}, // star
            {0x04, 0x0E, 0x1F, 0x1F, 0x1F, 0x0E, 0x04}, // diamond
            {0x00, 0x00, 0x00, 0x04, 0x00, 0x00, 0x00}, // dot
    };

    // ================================================================= patterns

    public enum Pattern {
        CHEVRONS_LEFT, CHEVRONS_RIGHT, WAVE, HEARTS, STARS, CHECKER, SPARKLE, BARS, FRAME, ALL_ON,
        // Tests: tell the byte order apart on the car
        TEST_LEFT_COLUMN, TEST_TOP_ROW, TEST_FIRST_DOT, TEST_LEFT_HALF
    }

    public static StargateFrame pattern(Pattern p) {
        StargateFrame f = new StargateFrame();
        switch (p) {
            case CHEVRONS_LEFT:
            case CHEVRONS_RIGHT: {
                boolean right = p == Pattern.CHEVRONS_RIGHT;
                for (int x = 0; x < WIDTH; x++) {
                    for (int y = 0; y < HEIGHT; y++) {
                        int d = y < 4 ? y : 7 - y;
                        int phase = right ? (x - d) : (x + d);
                        if (Math.floorMod(phase, 12) < 3) {
                            f.set(x, y, true);
                        }
                    }
                }
                break;
            }
            case WAVE:
                for (int x = 0; x < WIDTH; x++) {
                    double v = Math.sin(x * 2 * Math.PI / 32.0);
                    int y = (int) Math.round(3.5 - v * 3.5);
                    f.set(x, y, true);
                    if (x % 2 == 0) {
                        f.set(x, Math.min(HEIGHT - 1, y + 1), true);
                    }
                }
                break;
            case HEARTS:
                repeat(f, HEART);
                break;
            case STARS:
                repeat(f, STAR);
                break;
            case CHECKER:
                for (int x = 0; x < WIDTH; x++) {
                    for (int y = 0; y < HEIGHT; y++) {
                        f.set(x, y, ((x / 2) + (y / 2)) % 2 == 0);
                    }
                }
                break;
            case SPARKLE: {
                // Fixed seed: the same sparkle every time
                java.util.Random r = new java.util.Random(7);
                for (int i = 0; i < 160; i++) {
                    f.set(r.nextInt(WIDTH), r.nextInt(HEIGHT), true);
                }
                break;
            }
            case BARS: {
                java.util.Random r = new java.util.Random(3);
                for (int x = 0; x + 2 < WIDTH; x += 4) {
                    int h = 1 + r.nextInt(HEIGHT);
                    for (int k = 0; k < 3; k++) {
                        for (int y = HEIGHT - h; y < HEIGHT; y++) {
                            f.set(x + k, y, true);
                        }
                    }
                }
                break;
            }
            case FRAME:
                for (int x = 0; x < WIDTH; x++) {
                    f.set(x, 0, true);
                    f.set(x, HEIGHT - 1, true);
                }
                for (int y = 0; y < HEIGHT; y++) {
                    f.set(0, y, true);
                    f.set(WIDTH - 1, y, true);
                }
                break;
            case ALL_ON:
                Arrays.fill(f.dots, true);
                break;
            case TEST_LEFT_COLUMN:
                for (int y = 0; y < HEIGHT; y++) {
                    f.set(0, y, true);
                }
                break;
            case TEST_TOP_ROW:
                for (int x = 0; x < WIDTH; x++) {
                    f.set(x, 0, true);
                }
                break;
            case TEST_FIRST_DOT:
                f.set(0, 0, true);
                break;
            case TEST_LEFT_HALF:
                for (int x = 0; x < WIDTH / 2; x++) {
                    for (int y = 0; y < HEIGHT; y++) {
                        f.set(x, y, true);
                    }
                }
                break;
        }
        return f;
    }

    /** One symbol over and over, leaving the logo columns dark. */
    private static void repeat(StargateFrame f, char symbol) {
        int[] g = glyph(symbol);
        for (int x0 = 2; x0 + 5 <= WIDTH; x0 += 10) {
            if (x0 + 5 > LOGO_FROM && x0 <= LOGO_TO) {
                continue;
            }
            for (int col = 0; col < 5; col++) {
                for (int row = 0; row < 7; row++) {
                    if ((g[row] & (0x10 >> col)) != 0) {
                        f.set(x0 + col, row, true);
                    }
                }
            }
        }
    }
}
