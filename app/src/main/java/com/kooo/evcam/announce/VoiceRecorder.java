package com.kooo.evcam.announce;

import android.media.AudioRecord;
import android.os.Process;

import java.io.File;
import java.nio.file.Files;

/**
 * Records the driver saying a phrase with the cabin mic (the one the megaphone uses), so the phrase
 * plays in their own voice when the head unit has none. Mono 16-bit at {@link #RATE}, at most
 * {@link #MAX_SECONDS}. On save the cabin's echo and rumble are pulled down and the quiet ends
 * trimmed ({@link Wav#clean}), then it is raised to a usable level.
 */
final class VoiceRecorder {

    static final int RATE = 48_000;
    static final int MAX_SECONDS = 20;
    /** The cabin mic is quiet: the megaphone multiplies it by 20. */
    private static final float MAX_GAIN = 30f;

    interface Level {
        /** Pump thread: loudest sample of the last chunk, 0–100. */
        void onLevel(int percent, int elapsedMs);
    }

    private final short[] pcm = new short[RATE * MAX_SECONDS];
    private volatile boolean go;
    private volatile int frames;
    private Thread worker;

    /** False when the mic would not open (permission, or another app holds it). */
    boolean start(Level level) {
        com.kooo.evcam.input.CabinMic cabin;
        try {
            cabin = com.kooo.evcam.input.CabinMic.open(RATE, 4096, "Recording");
        } catch (RuntimeException e) {
            return false;
        }
        if (cabin == null) {
            return false;
        }
        try {
            cabin.record.startRecording();
        } catch (RuntimeException e) {
            cabin.release();
            return false;
        }
        AudioRecord record = cabin.record;
        go = true;
        frames = 0;
        worker = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
            short[] chunk = new short[RATE / 20];
            try {
                while (go && frames < pcm.length) {
                    int n = record.read(chunk, 0, Math.min(chunk.length, pcm.length - frames));
                    if (n <= 0) {
                        break;
                    }
                    System.arraycopy(chunk, 0, pcm, frames, n);
                    frames += n;
                    int peak = 0;
                    for (int i = 0; i < n; i++) {
                        peak = Math.max(peak, Math.abs((int) chunk[i]));
                    }
                    if (level != null) {
                        level.onLevel(Math.min(100, peak * 100 * 20 / 32767), frames * 1000 / RATE);
                    }
                }
            } finally {
                go = false;
                cabin.release();
            }
        }, "announce-record");
        worker.start();
        return true;
    }

    boolean isRecording() {
        return go;
    }

    /** Stops and waits for the mic to close. */
    void stop() {
        go = false;
        Thread running = worker;
        if (running != null) {
            try {
                running.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Stops, raises the level and saves; false when under half a second was heard or the write failed. */
    boolean saveTo(File file) {
        stop();
        int n = frames;
        if (n < RATE / 2) {
            return false;
        }
        n = Wav.clean(pcm, n, RATE);
        if (n < RATE / 4) {
            return false;
        }
        Wav.normalize(pcm, n, MAX_GAIN);
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                return false;
            }
            Files.write(file.toPath(), Wav.write(RATE, pcm, n));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
