package com.kooo.evcam.light;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import com.kooo.evcam.AppLog;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Everything the Stargate curtain does, written to its own file ({@code files/logs/stargate.log})
 * as it happens, so a first try on a car can be read back afterwards from the Diagnostics report
 * without adb. Survives restarts and updates; the oldest half is dropped past {@link #LIMIT_BYTES}.
 * Each line also goes to {@link AppLog} (logcat).
 */
public final class StargateLog {

    private static final String TAG = "StargateCurtain";
    public static final String FILE_NAME = "stargate.log";
    static final long LIMIT_BYTES = 256 * 1024;

    private static volatile File file;
    private static Handler writer;

    private StargateLog() {
    }

    /** Where lines go from now on. Called by every entry point that has a context. */
    static void attach(Context context) {
        if (file == null && context != null) {
            file = file(context);
        }
    }

    public static File file(Context context) {
        File dir = new File(context.getApplicationContext().getFilesDir(), "logs");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return new File(dir, FILE_NAME);
    }

    static void i(String line) {
        AppLog.i(TAG, line);
        com.kooo.evcam.RemoteLog.info(TAG, line);
        write("I", line);
    }

    static void w(String line) {
        AppLog.w(TAG, line);
        write("W", line);
    }

    private static void write(String level, String line) {
        File f = file;
        if (f == null) {
            return;
        }
        String entry = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(new Date())
                + " " + level + " " + line + "\n";
        writer().post(() -> append(f, entry));
    }

    private static synchronized Handler writer() {
        if (writer == null) {
            HandlerThread thread = new HandlerThread("stargate-log");
            thread.start();
            writer = new Handler(thread.getLooper());
        }
        return writer;
    }

    private static void append(File f, String entry) {
        try {
            if (f.length() > LIMIT_BYTES) {
                byte[] all = java.nio.file.Files.readAllBytes(f.toPath());
                int from = all.length / 2;
                while (from < all.length && all[from] != '\n') {
                    from++;
                }
                java.nio.file.Files.write(f.toPath(),
                        java.util.Arrays.copyOfRange(all, Math.min(all.length, from + 1), all.length));
            }
            try (OutputStreamWriter out = new OutputStreamWriter(
                    new FileOutputStream(f, true), StandardCharsets.UTF_8)) {
                out.write(entry);
            }
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "stargate.log write failed: " + e);
        }
    }

    /** The last {@code max} lines, oldest first. */
    public static List<String> tail(Context context, int max) {
        List<String> lines = new ArrayList<>();
        File f = file(context);
        if (!f.isFile()) {
            return lines;
        }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                lines.add(line);
                if (lines.size() > max) {
                    lines.remove(0);
                }
            }
        } catch (IOException e) {
            Log.w(TAG, "stargate.log read failed: " + e);
        }
        return lines;
    }

    /** First bytes in hex and how many dots are lit, to see what was sent. */
    static String bytes(byte[] b) {
        StringBuilder sb = new StringBuilder();
        int lit = 0;
        for (byte x : b) {
            lit += Integer.bitCount(x & 0xFF);
        }
        sb.append(b.length).append(" B, ").append(lit).append(" bits set, head ");
        for (int i = 0; i < Math.min(16, b.length); i++) {
            sb.append(String.format(Locale.US, "%02x", b[i] & 0xFF));
        }
        return sb.toString();
    }
}
