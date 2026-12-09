package com.kooo.evcam.overlay;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import com.kooo.evcam.AppConfig;
import com.kooo.evcam.AppLog;
import com.kooo.evcam.MainActivity;
import com.kooo.evcam.UserExit;
import com.kooo.evcam.telemetry.Readings;
import com.kooo.evcam.telemetry.Signal;
import com.kooo.evcam.telemetry.Telemetry;
import com.kooo.evcam.zeekr.FloatingWindowGestures;

/**
 * Battery only: a small pill over any app with the car's battery percent, the same battery as on
 * the Dash panel (green above 20%, yellow from 11% to 20%, red at 10% and under). Moves, pinches and docks
 * like the other floating windows; a tap opens 7xDash. Off by default (Settings → Floating windows).
 * While the whole Dash panel is up it steps aside, since the panel shows the same battery after its
 * clock; it comes back when the panel is minimized or closed.
 *
 * <p>Not a service of its own: a new service would change the app's manifest, and 7xbox can only
 * take a build with the same manifest as an in-app update. The window lives in the app's process
 * like the others and is put back up at start by {@link OverlayCoordinator}. Main thread.
 */
public final class BatteryPill {

    private static final String TAG = "BatteryPill";
    private static final String TELEMETRY_USER = "battery_pill";
    /** Width : height of the pill. */
    static final float ASPECT = 2.6f;
    private static final int DEFAULT_HEIGHT_DP = 56;
    private static final int MIN_HEIGHT_DP = 32;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static BatteryPill shown;

    private final Context app;
    private final AppConfig config;
    private final WindowManager windowManager;
    private final PillView view;
    private final WindowManager.LayoutParams params;
    private final Telemetry.Listener listener;
    /** The window is on screen (not stepped aside for the Dash panel). */
    private boolean onScreen;

    public static void show(Context context) {
        Context app = context.getApplicationContext();
        MAIN.post(() -> {
            if (shown != null || UserExit.blocks(app, TAG)) {
                return;
            }
            BatteryPill pill = new BatteryPill(app);
            if (pill.attach()) {
                shown = pill;
            }
        });
    }

    /** The Dash panel opened, closed, minimized or expanded: step aside while it is whole. Main thread. */
    static void followDashPanel() {
        BatteryPill pill = shown;
        if (pill != null) {
            pill.place(!DashPanelService.isExpanded());
        }
    }

    public static void hide(Context context) {
        MAIN.post(() -> {
            BatteryPill pill = shown;
            shown = null;
            if (pill != null) {
                pill.detach();
            }
        });
    }

    private BatteryPill(Context app) {
        this.app = app;
        config = new AppConfig(app);
        windowManager = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        view = new PillView(app);
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        listener = readings -> MAIN.post(this::refresh);
    }

    private boolean attach() {
        int[] saved = config.getBatteryPillBounds();
        int h = saved[3] > 0 ? saved[3] : dp(DEFAULT_HEIGHT_DP);
        params.height = Math.max(dp(MIN_HEIGHT_DP), Math.min(h, screenHeight() / 3));
        params.width = Math.round(params.height * ASPECT);
        params.x = saved[2] > 0 ? saved[0] : screenWidth() - params.width - dp(24);
        params.y = saved[2] > 0 ? saved[1] : dp(96);
        FloatingWindowGestures gestures = new FloatingWindowGestures(app, new FloatingWindowGestures.Host() {
            @Override
            public WindowManager.LayoutParams params() {
                return params;
            }

            @Override
            public int screenWidth() {
                return BatteryPill.this.screenWidth();
            }

            @Override
            public int screenHeight() {
                return BatteryPill.this.screenHeight();
            }

            @Override
            public int minSize() {
                return dp(MIN_HEIGHT_DP);
            }

            @Override
            public void apply() {
                if (view.isAttachedToWindow()) {
                    // a pinch sets the height; the width follows
                    params.width = Math.round(params.height * ASPECT);
                    OverlayAccess.update(windowManager, view, params);
                }
            }

            @Override
            public void save() {
                config.setBatteryPillBounds(params.x, params.y, params.width, params.height);
            }

            @Override
            public void onTap(MotionEvent up) {
                try {
                    app.startActivity(new Intent(app, MainActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                } catch (Exception e) {
                    AppLog.w(TAG, "open 7xDash: " + e.getMessage());
                }
            }
        });
        view.setOnTouchListener((v, event) -> gestures.onTouch(event));
        if (!DashPanelService.isExpanded()) {
            try {
                OverlayAccess.add(windowManager, view, params);
                onScreen = true;
            } catch (Exception e) {
                AppLog.e(TAG, "add window failed", e);
                return false;
            }
        } else {
            AppLog.i(TAG, "waiting: the Dash panel shows the battery");
        }
        // The battery is a float sensor: only read while someone asks for it
        Telemetry.get().acquire(app, TELEMETRY_USER);
        Telemetry.get().addListener(listener);
        refresh();
        AppLog.i(TAG, "shown");
        return true;
    }

    private void detach() {
        Telemetry.get().removeListener(listener);
        Telemetry.get().release(TELEMETRY_USER);
        place(false);
        AppLog.i(TAG, "hidden");
    }

    /** Puts the window up or takes it down, keeping where it was. */
    private void place(boolean up) {
        if (up == onScreen) {
            return;
        }
        try {
            if (up) {
                OverlayAccess.add(windowManager, view, params);
            } else {
                OverlayAccess.remove(windowManager, view);
            }
            onScreen = up;
            AppLog.i(TAG, up ? "back on screen" : "stepped aside for the Dash panel");
        } catch (Exception e) {
            AppLog.w(TAG, (up ? "add" : "remove") + " window: " + e.getMessage());
        }
    }

    private void refresh() {
        Readings r = Telemetry.get().readings();
        view.setPercent(r.number(Signal.BATTERY));
    }

    private int dp(int value) {
        return Math.round(value * app.getResources().getDisplayMetrics().density);
    }

    private int screenWidth() {
        DisplayMetrics m = app.getResources().getDisplayMetrics();
        return m.widthPixels;
    }

    private int screenHeight() {
        DisplayMetrics m = app.getResources().getDisplayMetrics();
        return m.heightPixels;
    }

    /** The pill: a battery filled to the percent, and the percent; "--" until the car says. */
    static final class PillView extends View {

        private static final int BG = 0xE6141518;
        private static final int TEXT = 0xFFFFFFFF;
        private static final int DIM = 0xFF8E9096;
        static final int OK = 0xFF3DD68C;
        static final int MID = 0xFFFFC53D;
        static final int LOW = 0xFFFF4D4F;

        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Rect digit = new Rect();
        private Float percent;

        PillView(Context context) {
            super(context);
            text.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            setContentDescription("Battery");
        }

        void setPercent(Float value) {
            Float next = value == null ? null : Math.max(0f, Math.min(100f, value));
            if (next == null ? percent != null : percent == null || Math.round(next) != Math.round(percent)) {
                percent = next;
                setContentDescription(next == null ? "Battery" : "Battery " + Math.round(next) + "%");
                invalidate();
            }
        }

        static int colorFor(float percent) {
            return percent > 20f ? OK : percent > 10f ? MID : LOW;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float h = getHeight();
            float w = getWidth();
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(BG);
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, fill);

            Float p = percent;
            String label = p == null ? "--" : Math.round(p) + "%";
            text.setTextSize(h * 0.46f);
            text.getTextBounds("0", 0, 1, digit);
            float dh = digit.height();
            float base = h / 2f + dh / 2f;
            float bw = dh * 2f;
            float nub = dh * 0.18f;
            float gap = h * 0.12f;
            float total = bw + nub + gap + text.measureText(label);
            float left = (w - total) / 2f;
            float top = base - dh;
            float stroke = Math.max(1f, dh * 0.12f);

            // outline inside the box, so the icon is no taller than the digits
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(stroke);
            fill.setColor(DIM);
            rect.set(left + stroke / 2, top + stroke / 2, left + bw - stroke / 2, top + dh - stroke / 2);
            canvas.drawRoundRect(rect, dh * 0.18f, dh * 0.18f, fill);
            fill.setStyle(Paint.Style.FILL);
            rect.set(left + bw, top + dh * 0.3f, left + bw + nub, top + dh * 0.7f);
            canvas.drawRect(rect, fill);
            if (p != null) {
                float inner = bw - 2 * stroke;
                // never thinner than a sliver, so a low battery still shows its red
                float filled = p <= 0f ? 0f : Math.max(0.15f, p / 100f);
                fill.setColor(colorFor(p));
                rect.set(left + stroke, top + stroke, left + stroke + inner * filled, top + dh - stroke);
                canvas.drawRect(rect, fill);
            }
            text.setTextAlign(Paint.Align.LEFT);
            text.setColor(p == null ? DIM : TEXT);
            canvas.drawText(label, left + bw + nub + gap, base, text);
        }
    }
}
