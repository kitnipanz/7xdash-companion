package com.kooo.evcam.light;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

/** The Stargate frame wire format 7xDash web uses: 460 hex characters, 4 dots each, top bit first. */
public class LightRemoteTest {

    @Test
    public void firstDotIsTopBitOfFirstChar() {
        StargateFrame f = new StargateFrame();
        f.set(0, 0, true);
        String hex = LightRemote.toHex(f);
        assertEquals(LightRemote.FRAME_HEX, hex.length());
        assertEquals('8', hex.charAt(0));
    }

    @Test
    public void roundTrips() {
        StargateFrame f = new StargateFrame();
        f.set(0, 0, true);
        f.set(229, 7, true);
        f.set(100, 3, true);
        StargateFrame back = LightRemote.fromHex(LightRemote.toHex(f));
        assertTrue(back.get(0, 0));
        assertTrue(back.get(229, 7));
        assertTrue(back.get(100, 3));
        assertFalse(back.get(1, 0));
        assertEquals(LightRemote.toHex(f), LightRemote.toHex(back));
    }

    @Test
    public void refusesWrongLength() {
        try {
            LightRemote.fromHex("00");
            fail();
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }
}
