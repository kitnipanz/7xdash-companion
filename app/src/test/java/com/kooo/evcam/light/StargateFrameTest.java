package com.kooo.evcam.light;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StargateFrameTest {

    private static StargateFrame sample() {
        StargateFrame f = new StargateFrame();
        f.set(0, 0, true);
        f.set(229, 7, true);
        f.set(5, 3, true);
        return f;
    }

    @Test
    public void sizesOfEachLayout() {
        StargateFrame f = sample();
        assertEquals(1840, f.encode(StargateFrame.Layout.ROWS).length);
        assertEquals(1840, f.encode(StargateFrame.Layout.COLUMNS).length);
        assertEquals(230, f.encode(StargateFrame.Layout.COLUMN_BITS).length);
        assertEquals(230, f.encode(StargateFrame.Layout.ROW_BITS).length);
        assertEquals(7360, f.encode(StargateFrame.Layout.COLOR).length);
        assertEquals(1840, f.encode(StargateFrame.Layout.ROWS_ONE).length);
        assertEquals(1840, f.encode(StargateFrame.Layout.COLUMNS_ONE).length);
        assertEquals(230, f.encode(StargateFrame.Layout.ROW_BITS_LSB).length);
        assertEquals(232, f.encode(StargateFrame.Layout.ROW_BITS_PADDED).length);
        assertEquals(230, f.encode(StargateFrame.Layout.COLUMN_BITS_MSB).length);
        assertEquals(5520, f.encode(StargateFrame.Layout.RGB).length);
        assertEquals(3680, f.encode(StargateFrame.Layout.RGB565).length);
    }

    @Test
    public void everyLayoutHasTheSameDotsLit() {
        // sample(): (0, 0), (5, 3) and (229, 7) are lit, nothing else
        StargateFrame f = sample();
        byte[] one = f.encode(StargateFrame.Layout.ROWS_ONE);
        assertEquals(1, one[0]);
        assertEquals(1, one[3 * 230 + 5]);
        assertEquals(1, one[1839]);
        assertEquals(3, sum(one));
        byte[] colOne = f.encode(StargateFrame.Layout.COLUMNS_ONE);
        assertEquals(1, colOne[0]);
        assertEquals(1, colOne[5 * 8 + 3]);
        assertEquals(1, colOne[229 * 8 + 7]);
        assertEquals(3, sum(colOne));
        byte[] lsb = f.encode(StargateFrame.Layout.ROW_BITS_LSB);
        assertEquals(1, lsb[0]);                      // dot 0: bit 0 of byte 0
        assertEquals((byte) 0x80, lsb[229]);          // dot 1839: bit 7 of byte 229
        byte[] padded = f.encode(StargateFrame.Layout.ROW_BITS_PADDED);
        assertEquals((byte) 0x80, padded[0]);         // (0, 0): high bit of row 0
        assertEquals((byte) 0x04, padded[3 * 29]);    // (5, 3): bit 5 from the left of row 3
        assertEquals((byte) 0x04, padded[7 * 29 + 28]); // (229, 7): 229 = 28 * 8 + 5
        byte[] msb = f.encode(StargateFrame.Layout.COLUMN_BITS_MSB);
        assertEquals((byte) 0x80, msb[0]);            // top dot of column 0
        assertEquals((byte) 0x10, msb[5]);            // row 3 of column 5
        assertEquals((byte) 0x01, msb[229]);          // bottom dot of the last column
        byte[] rgb = f.encode(StargateFrame.Layout.RGB);
        assertEquals((byte) 0xFF, rgb[2]);
        assertEquals(0, rgb[3]);
        assertEquals((byte) 0xFF, rgb[5519]);
        byte[] r565 = f.encode(StargateFrame.Layout.RGB565);
        assertEquals((byte) 0xFF, r565[1]);
        assertEquals(0, r565[2]);
        assertEquals((byte) 0xFF, r565[3679]);
    }

    private static int sum(byte[] bytes) {
        int n = 0;
        for (byte b : bytes) {
            n += b;
        }
        return n;
    }

    @Test
    public void colourIsWhiteOnOpaqueBlack() {
        byte[] c = sample().encode(StargateFrame.Layout.COLOR);
        // dot (0, 0) is on: white, opaque
        assertEquals((byte) 0xFF, c[0]);
        assertEquals((byte) 0xFF, c[3]);
        // dot (1, 0) is off: black, opaque
        assertEquals(0, c[4]);
        assertEquals((byte) 0xFF, c[7]);
        // dot (229, 7), the last one, is on
        assertEquals((byte) 0xFF, c[7360 - 4]);
    }

    @Test
    public void pngUnpacksToTheSameDots() throws Exception {
        byte[] png = sample().encode(StargateFrame.Layout.PNG);
        java.nio.ByteBuffer in = java.nio.ByteBuffer.wrap(png);
        byte[] signature = new byte[8];
        in.get(signature);
        assertEquals((byte) 0x89, signature[0]);
        assertEquals('P', signature[1]);
        assertEquals('G', signature[3]);
        java.io.ByteArrayOutputStream packed = new java.io.ByteArrayOutputStream();
        int width = 0;
        int height = 0;
        boolean ended = false;
        while (in.remaining() > 0) {
            int length = in.getInt();
            byte[] name = new byte[4];
            in.get(name);
            byte[] data = new byte[length];
            in.get(data);
            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            crc.update(name);
            crc.update(data);
            assertEquals("checksum of " + new String(name), (int) crc.getValue(), in.getInt());
            String type = new String(name, java.nio.charset.StandardCharsets.US_ASCII);
            if (type.equals("IHDR")) {
                java.nio.ByteBuffer h = java.nio.ByteBuffer.wrap(data);
                width = h.getInt();
                height = h.getInt();
                assertEquals(8, h.get()); // bits per dot
                assertEquals(0, h.get()); // grey
            } else if (type.equals("IDAT")) {
                packed.write(data, 0, data.length);
            } else if (type.equals("IEND")) {
                ended = true;
            }
        }
        assertTrue(ended);
        assertEquals(230, width);
        assertEquals(8, height);
        java.util.zip.Inflater inflater = new java.util.zip.Inflater();
        inflater.setInput(packed.toByteArray());
        byte[] raw = new byte[8 * 231];
        assertEquals(raw.length, inflater.inflate(raw));
        // each row: a filter byte (0), then the dots
        assertEquals(0, raw[0]);
        assertEquals((byte) 0xFF, raw[1]);              // (0, 0)
        assertEquals(0, raw[2]);                        // (1, 0)
        assertEquals((byte) 0xFF, raw[3 * 231 + 1 + 5]);   // (5, 3)
        assertEquals((byte) 0xFF, raw[7 * 231 + 1 + 229]); // (229, 7)
    }
}
