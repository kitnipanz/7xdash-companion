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
