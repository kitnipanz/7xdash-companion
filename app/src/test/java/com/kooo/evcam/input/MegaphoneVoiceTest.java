package com.kooo.evcam.input;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MegaphoneVoiceTest {

    private static final int RATE = 48_000;
    private static final int CHUNK = 960;

    /** Runs {@code seconds} of a tone through in 20 ms chunks; returns the RMS of the last 100 ms out. */
    private static double run(MegaphoneVoice v, double hz, double amp, double seconds, int gain) {
        int total = (int) (RATE * seconds);
        double sum = 0;
        int counted = 0;
        for (int at = 0; at < total; at += CHUNK) {
            byte[] buf = new byte[CHUNK * 2];
            for (int i = 0; i < CHUNK; i++) {
                short s = (short) Math.round(amp * Math.sin(2 * Math.PI * hz * (at + i) / RATE));
                buf[2 * i] = (byte) s;
                buf[2 * i + 1] = (byte) (s >> 8);
            }
            v.process(buf, buf.length, gain);
            if (at >= total - RATE / 10) {
                for (int i = 0; i < CHUNK; i++) {
                    short s = (short) ((buf[2 * i] & 0xFF) | (buf[2 * i + 1] << 8));
                    sum += (double) s * s;
                    counted++;
                }
            }
        }
        return Math.sqrt(sum / Math.max(1, counted));
    }

    @Test
    public void rumbleIsCut() {
        MegaphoneVoice v = new MegaphoneVoice(RATE, 1, true);
        double rumble = run(v, 40, 600, 1, 4);
        double voice = run(new MegaphoneVoice(RATE, 1, true), 1000, 600, 1, 4);
        assertTrue("rumble " + rumble + " voice " + voice, rumble < voice * 0.2);
    }

    @Test
    public void softLimitNeverClips() {
        assertEquals(10000f, MegaphoneVoice.softLimit(10000f), 0f);
        assertTrue(MegaphoneVoice.softLimit(1e6f) <= 32767f);
        assertTrue(MegaphoneVoice.softLimit(-1e6f) >= -32768f);
        assertTrue(MegaphoneVoice.softLimit(30000f) > MegaphoneVoice.softLimit(26000f));
    }

    @Test
    public void zeroGainIsSilence() {
        byte[] buf = {10, 20, 30, 40};
        assertEquals(0, new MegaphoneVoice(RATE, 1, true).process(buf, buf.length, 0));
        assertEquals(0, buf[0] | buf[1] | buf[2] | buf[3]);
    }

    @Test public void delayedSpeakerLeakDiesAway() {
        // Six 20 ms chunks of round-trip delay, 12% of output picked up by the mic.
        for (boolean clean : new boolean[]{false, true}) {
            for (int boost : SpeakPlan.BOOSTS) {
                MegaphoneVoice voice = new MegaphoneVoice(48000, boost, clean);
                byte[][] delay = new byte[6][1920];
                int speech = 0, tail = 0;
                for (int frame = 0; frame < 120; frame++) {
                    byte[] pcm = delay[frame % delay.length];
                    for (int i = 0; i < pcm.length; i += 2) {
                        short old = (short) ((pcm[i] & 255) | pcm[i + 1] << 8);
                        double talk = frame < 5 ? 600 * Math.sin(Math.PI * i / 48) : 0;
                        int sample = (int) Math.round(talk + old * 0.12);
                        pcm[i] = (byte) sample;
                        pcm[i + 1] = (byte) (sample >> 8);
                    }
                    int peak = voice.process(pcm, pcm.length, SpeakPlan.gain(100));
                    if (frame < 5) speech = Math.max(speech, peak);
                    if (frame >= 30) tail = Math.max(tail, peak);
                }
                assertTrue("speech " + speech, speech >= 6);
                assertTrue("clean=" + clean + " boost=" + boost + " tail=" + tail, tail <= 1);
            }
        }
    }

    @Test public void gateLearnsBackgroundAfterDigitalSilenceAndReopensForSpeech() {
        MegaphoneVoice voice = new MegaphoneVoice(48000, 1, true);
        byte[] frame = new byte[1920];
        voice.process(frame, frame.length, 4f);
        int early = 0, settled = 0, speech = 0;
        for (int f = 0; f < 170; f++) {
            for (int i = 0; i < frame.length; i += 2) {
                int sample = (int) ((f < 160 ? 80 : 600) * Math.sin(Math.PI * i / 48));
                frame[i] = (byte) sample;
                frame[i + 1] = (byte) (sample >> 8);
            }
            voice.process(frame, frame.length, 4f);
            for (int i = 0; i < frame.length; i += 2) {
                int level = Math.abs((short) ((frame[i] & 255) | frame[i + 1] << 8));
                if (f == 5) early = Math.max(early, level);
                if (f == 159) settled = Math.max(settled, level);
                if (f >= 160) speech = Math.max(speech, level);
            }
        }
        assertTrue("initial noise " + early, early > 250);
        assertTrue("settled noise " + settled, settled < early / 10);
        assertTrue("speech " + speech, speech > 2000);
    }

    @Test public void boostPresetsStayWithinFiveTimesInput() {
        for (int boost : SpeakPlan.BOOSTS) {
            byte[] pcm = {100, 0};
            new MegaphoneVoice(48000, boost, false).process(pcm, 2, SpeakPlan.gain(100));
            assertEquals(400 + 50 * (boost - 1), (pcm[0] & 255) | pcm[1] << 8);
        }
    }

    @Test public void quietSignalStaysAtSelectedGain() {
        MegaphoneVoice voice = new MegaphoneVoice(48000, 1, false);
        byte[] pcm = new byte[1920];
        for (int frame = 0; frame < 100; frame++) {
            for (int i = 0; i < pcm.length; i += 2) {
                pcm[i] = 100;
                pcm[i + 1] = 0;
            }
            voice.process(pcm, pcm.length, SpeakPlan.gain(50));
        }
        assertEquals(200, (pcm[0] & 255) | pcm[1] << 8);
        assertEquals(0, voice.process(pcm, pcm.length, SpeakPlan.gain(0)));
        assertArrayEquals(new byte[pcm.length], pcm);
    }
}
