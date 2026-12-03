package com.kooo.evcam.input;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;
import android.os.SystemClock;

import com.kooo.evcam.RemoteLog;

import java.util.ArrayList;
import java.util.List;

/**
 * The cabin mic for the megaphone and for recording a phrase, already started.
 *
 * <p>Tries the inputs in turn: the voice-call input ({@code VOICE_COMMUNICATION}: the car's own
 * echo canceller and noise suppressor), the voice-recognition input (cleaned up, but not tied to a
 * call), then the plain {@code MIC}. Each one is listened to for {@link #PROBE_MS} first: on the 7X
 * the voice-call input opens but stays silent outside a phone call, so an input that hears nothing
 * at all (not even the hiss every live mic has) is skipped.
 *
 * <p>Which input opened, its level, and which cleanups took are logged (and sent with Send logs).
 */
public final class CabinMic {

    private static final String TAG = "CabinMic";
    /** How long an input is listened to before it is trusted. */
    static final long PROBE_MS = 500;
    /** Below this peak (16-bit) for the whole probe, the input is dead: a live mic always hisses. */
    static final int SILENT_PEAK = 4;

    public final AudioRecord record;
    /** "voice", "recognition" or "mic". */
    public final String source;
    private final List<AudioEffect> effects;

    private CabinMic(AudioRecord record, String source, List<AudioEffect> effects) {
        this.record = record;
        this.source = source;
        this.effects = effects;
    }

    /**
     * Opens and starts a mono 16-bit mic, the first input that hears something. Null when none
     * opens. Throws SecurityException without the mic permission. Blocks up to about
     * {@link #PROBE_MS} per input tried: call it off the main thread.
     */
    public static CabinMic open(int rate, int bufferBytes, String what) {
        int min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (min <= 0) {
            return null;
        }
        int size = Math.max(min, bufferBytes) * 2;
        StringBuilder tried = new StringBuilder();
        int[] sources = {MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC};
        String[] names = {"voice", "recognition", "mic"};
        for (int i = 0; i < sources.length; i++) {
            boolean last = i == sources.length - 1;
            AudioRecord r = null;
            List<AudioEffect> fx = new ArrayList<>();
            try {
                r = new AudioRecord(sources[i], rate, AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, size);
                if (r.getState() != AudioRecord.STATE_INITIALIZED) {
                    tried.append(names[i]).append(" not ready; ");
                    r.release();
                    continue;
                }
                String took = attach(r.getAudioSessionId(), fx);
                r.startRecording();
                int peak = probe(r, rate);
                if (peak < SILENT_PEAK && !last) {
                    // Opens, but hears nothing (the 7X's voice-call input outside a call)
                    tried.append(names[i]).append(" silent (peak ").append(peak).append("); ");
                    release(r, fx);
                    continue;
                }
                String line = what + ": " + names[i] + " input, " + rate + " Hz, peak " + peak
                        + ", cleanup " + (took.isEmpty() ? "none" : took)
                        + (tried.length() == 0 ? "" : " (" + tried.toString().trim() + ")");
                RemoteLog.info(TAG, line);
                com.kooo.evcam.blackbox.BlackBox.note("Mic " + line);
                return new CabinMic(r, names[i], fx);
            } catch (SecurityException e) {
                release(r, fx);
                throw e;
            } catch (RuntimeException e) {
                tried.append(names[i]).append(' ').append(e.getClass().getSimpleName()).append("; ");
                release(r, fx);
            }
        }
        RemoteLog.info(TAG, what + ": no mic input opened (" + tried + ")");
        return null;
    }

    /** Peak of what the started input hears over {@link #PROBE_MS}. */
    private static int probe(AudioRecord r, int rate) {
        short[] buf = new short[rate / 50];
        int peak = 0;
        long until = SystemClock.elapsedRealtime() + PROBE_MS;
        while (SystemClock.elapsedRealtime() < until) {
            int n = r.read(buf, 0, buf.length);
            if (n < 0) {
                return 0;
            }
            for (int k = 0; k < n; k++) {
                peak = Math.max(peak, Math.abs((int) buf[k]));
            }
        }
        return peak;
    }

    /** The head unit's own echo canceller and noise suppressor, where it has them; none is fine. */
    private static String attach(int session, List<AudioEffect> out) {
        StringBuilder took = new StringBuilder();
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler aec = AcousticEchoCanceler.create(session);
                if (aec != null) {
                    aec.setEnabled(true);
                    out.add(aec);
                    took.append("echo ");
                }
            }
            if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor ns = NoiseSuppressor.create(session);
                if (ns != null) {
                    ns.setEnabled(true);
                    out.add(ns);
                    took.append("noise ");
                }
            }
            if (AutomaticGainControl.isAvailable()) {
                // AGC pumps the echo back up between words; keep it off where the input has it on
                AutomaticGainControl agc = AutomaticGainControl.create(session);
                if (agc != null) {
                    agc.setEnabled(false);
                    out.add(agc);
                    took.append("agc-off ");
                }
            }
        } catch (RuntimeException ignored) {
            // optional: the cleanup in software runs either way
        }
        return took.toString().trim();
    }

    private static void release(AudioRecord r, List<AudioEffect> fx) {
        for (AudioEffect effect : fx) {
            try {
                effect.release();
            } catch (RuntimeException ignored) {
                // already gone
            }
        }
        fx.clear();
        if (r != null) {
            try {
                r.stop();
            } catch (IllegalStateException ignored) {
                // never started
            }
            r.release();
        }
    }

    /** Stops and lets go of the mic and its effects. */
    public void release() {
        release(record, effects);
    }
}
