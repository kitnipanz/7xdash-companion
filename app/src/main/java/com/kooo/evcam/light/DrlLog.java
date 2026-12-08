package com.kooo.evcam.light;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import com.kooo.evcam.AppLog;
import com.kooo.evcam.RemoteLog;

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
 * Everything the DRL page does and reads: lamp shows sent to the car, what the light show service
 * answers, the car's light settings and light sensor readings. For analysis later, three ways at once:
 * <ul>
 *   <li>{@code files/logs/drl.log} on the car (kept across restarts; the oldest half goes past
 *   {@link #LIMIT_BYTES});</li>
 *   <li>the computer's live log ({@code tools/livelog.py}, Settings › Live log to a computer), through
 *   {@link RemoteLog#info}, which LiveLog forwards as {@code 7xlog} whether the car log is on or not;</li>
 *   <li>logcat ({@link AppLog}).</li>
 * </ul>
 * Lines start with a word saying what they are ({@code show}, {@code service}, {@code car}, {@code sensor}),
 * so they can be filtered.
 */
public final class DrlLog {

    public static final String TAG = "DrlLight";
    public static final String FILE_NAME = "drl.log";
    static final long LIMIT_BYTES = 512 * 1024;

    private static volatile File file;
    private static Handler writer;

    private DrlLog() {
    }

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

    public static void i(String line) {
        AppLog.i(TAG, line);
        RemoteLog.info(TAG, line);
        write("I", line);
    }

    public static void w(String line) {
        // AppLog sends warnings to RemoteLog (and so to the live log) itself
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
            HandlerThread thread = new HandlerThread("drl-log");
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
            Log.w(TAG, "drl.log write failed: " + e);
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
            Log.w(TAG, "drl.log read failed: " + e);
        }
        return lines;
    }
}
