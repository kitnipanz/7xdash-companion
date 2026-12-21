package com.kooo.evcam.input;

/** Fixed live mic gain with optional speech filtering and gating. One instance per run. */
final class MegaphoneVoice {

    /** How far the gate turns down between words (−24 dB). */
    static final float CLOSED = 0.063f;
    /** Voice must be this many times the room level to open the gate (+12 dB). */
    static final float OPEN_RATIO = 4f;
    /** Gate threshold in raw microphone PCM units, independent of volume and boost. */
    static final float MIN_OPEN = 25f;

    private final Biquad highPass;
    private final Biquad lowPass;
    private final float envAttack;
    private final float envRelease;
    private final float gainAttack;
    private final float gainRelease;
    private final int holdSamples;
    private final float boost;

    private float env;
    /** Quiet level of the room: falls fast, rises slowly. */
    private float floor = MIN_OPEN / OPEN_RATIO;
    private float gate = CLOSED;
    private int hold;
    /** Whether to filter and gate (echo reduction); false is the voice as heard, louder. */
    private final boolean clean;

    MegaphoneVoice(int rate, int boost, boolean clean) {
        this.clean = clean;
        highPass = Biquad.highPass(rate, 150);
        lowPass = Biquad.lowPass(rate, 5000);
        envAttack = coeff(rate, 0.003);
        envRelease = coeff(rate, 0.020);
        gainAttack = coeff(rate, 0.002);
        gainRelease = coeff(rate, 0.035);
        holdSamples = rate * 60 / 1000;
        // Saved values are preset IDs. Keep the 4x base gain within 5x even at Max.
        this.boost = 1f + (SpeakPlan.boost(boost) - 1) * 0.125f;
    }

    private static float coeff(int rate, double seconds) {
        return 1f - (float) Math.exp(-1.0 / (rate * seconds));
    }

    /**
     * Cleans and amplifies a 16-bit little-endian chunk in place; returns the peak written, 0–100.
     * {@code gain} is the fixed gain scaled by the volume ({@link SpeakPlan#gain}).
     */
    int process(byte[] pcm, int length, float gain) {
        if (pcm == null || length < 2) {
            return 0;
        }
        int n = Math.min(length, pcm.length) & ~1;
        if (gain <= 0) {
            java.util.Arrays.fill(pcm, 0, n, (byte) 0);
            return 0;
        }
        float scale = gain * boost;
        int peak = 0;
        for (int i = 0; i < n; i += 2) {
            float x = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
            if (clean) {
                x = lowPass.step(highPass.step(x));
                x *= gateStep(x);
            }
            float y = x * scale;
            int out = Math.round(softLimit(y));
            pcm[i] = (byte) out;
            pcm[i + 1] = (byte) (out >> 8);
            peak = Math.max(peak, Math.abs(out));
        }
        return peak >= 32767 ? 100 : peak * 100 / 32767;
    }

    /** Gate gain for this sample (CLOSED..1). */
    private float gateStep(float x) {
        float level = Math.abs(x);
        env += (level > env ? envAttack : envRelease) * (level - env);
        // Keep a nonzero seed after digital silence so the floor can grow again.
        // At 48 kHz it follows falling noise immediately and rises at up to 6 dB/s.
        floor = Math.max(MIN_OPEN / OPEN_RATIO, Math.min(env, floor * 1.00001444f));
        boolean voice = env > floor * OPEN_RATIO;
        if (voice) {
            hold = holdSamples;
        } else if (hold > 0) {
            hold--;
        }
        float want = voice || hold > 0 ? 1f : CLOSED;
        gate += (want > gate ? gainAttack : gainRelease) * (want - gate);
        return gate;
    }

    /** Straight up to 24 000, then a smooth bend that never passes full scale. */
    static float softLimit(float y) {
        float knee = 24000f;
        float a = Math.abs(y);
        if (a <= knee) {
            return y;
        }
        float room = 32767f - knee;
        float over = a - knee;
        float bent = knee + room * (float) Math.tanh(over / room);
        return Math.copySign(bent, y);
    }

    /** RBJ cookbook biquad, Q 0.707 (no peak at the corner). */
    static final class Biquad {
        private final float b0, b1, b2, a1, a2;
        private float x1, x2, y1, y2;

        private Biquad(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = (float) (b0 / a0);
            this.b1 = (float) (b1 / a0);
            this.b2 = (float) (b2 / a0);
            this.a1 = (float) (a1 / a0);
            this.a2 = (float) (a2 / a0);
        }

        static Biquad highPass(int rate, double hz) {
            double w = 2 * Math.PI * hz / rate;
            double cos = Math.cos(w);
            double alpha = Math.sin(w) / (2 * 0.7071);
            return new Biquad((1 + cos) / 2, -(1 + cos), (1 + cos) / 2, 1 + alpha, -2 * cos, 1 - alpha);
        }

        static Biquad lowPass(int rate, double hz) {
            double w = 2 * Math.PI * hz / rate;
            double cos = Math.cos(w);
            double alpha = Math.sin(w) / (2 * 0.7071);
            return new Biquad((1 - cos) / 2, 1 - cos, (1 - cos) / 2, 1 + alpha, -2 * cos, 1 - alpha);
        }

        float step(float x) {
            float y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1;
            x1 = x;
            y2 = y1;
            y1 = y;
            return y;
        }
    }
}
