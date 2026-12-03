package com.kooo.evcam.input;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;

import com.kooo.evcam.RemoteLog;

import java.util.ArrayList;
import java.util.List;

/**
 * The cabin mic for the megaphone and for recording a phrase.
 *
 * <p>Asks for the voice-call input first ({@code VOICE_COMMUNICATION}): on a head unit that is the
 * hands-free path, which runs the car's own echo canceller, noise suppressor and de-reverb before
 * the sound reaches us. The plain {@code MIC} input is raw, so the cabin's echo came through and was
 * then raised 20 times. Falls back to {@code MIC} when the voice input will not open.
 *
 * <p>Which input opened and which cleanups took are logged (and sent with Send logs), since only the
 * car can tell whether the voice input is better.
 */
public final class CabinMic {

    private static final String TAG = "CabinMic";

    public final AudioRecord record;
    /** "voice" or "mic". */
    public final String source;
    private final List<AudioEffect> effects;

    private CabinMic(AudioRecord record, String source, List<AudioEffect> effects) {
        this.record = record;
        this.source = source;
        this.effects = effects;
    }

    /**
     * Opens a mono 16-bit mic, the voice input first. Null when no input opens. Throws
     * SecurityException without the mic permission.
     */
    public static CabinMic open(int rate, int bufferBytes, String what) {
        int min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (min <= 0) {
            return null;
        }
        int size = Math.max(min, bufferBytes) * 2;
        StringBuilder tried = new StringBuilder();
        int[] sources = {MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.MIC};
        String[] names = {"voice", "mic"};
        for (int i = 0; i < sources.length; i++) {
            AudioRecord r = null;
            try {
                r = new AudioRecord(sources[i], rate, AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, size);
                if (r.getState() == AudioRecord.STATE_INITIALIZED) {
                    List<AudioEffect> fx = new ArrayList<>();
                    String took = attach(r.getAudioSessionId(), fx);
                    String line = what + ": " + names[i] + " input, " + rate + " Hz, cleanup "
                            + (took.isEmpty() ? "none" : took) + (tried.length() == 0 ? "" : " (" + tried + ")");
                    RemoteLog.info(TAG, line);
                    com.kooo.evcam.blackbox.BlackBox.note("Mic " + line);
                    return new CabinMic(r, names[i], fx);
                }
                tried.append(names[i]).append(" not ready; ");
                r.release();
            } catch (SecurityException e) {
                if (r != null) {
                    r.release();
                }
                throw e;
            } catch (RuntimeException e) {
                tried.append(names[i]).append(' ').append(e.getClass().getSimpleName()).append("; ");
                if (r != null) {
                    r.release();
                }
            }
        }
        RemoteLog.info(TAG, what + ": no mic input opened (" + tried + ")");
        return null;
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

    /** Stops (if started) and lets go of the mic and its effects. */
    public void release() {
        for (AudioEffect effect : effects) {
            try {
                effect.release();
            } catch (RuntimeException ignored) {
                // already gone
            }
        }
        effects.clear();
        try {
            record.stop();
        } catch (IllegalStateException ignored) {
            // never started, or already stopped to unblock read
        }
        record.release();
    }
}
