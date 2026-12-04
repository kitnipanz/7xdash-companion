package com.kooo.evcam.overlay;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;

import androidx.annotation.Nullable;

import com.kooo.evcam.AppConfig;
import com.kooo.evcam.AppLog;
import com.kooo.evcam.UserExit;
import com.kooo.evcam.input.ShortcutAction;
import com.kooo.evcam.input.ShortcutPerformer;
import com.kooo.evcam.recording.RecordingCoordinator;
import com.kooo.evcam.telemetry.Readings;
import com.kooo.evcam.telemetry.Telemetry;
import com.kooo.evcam.zeekr.FloatingWindowGestures;
import com.kooo.evcam.zeekr.RearViewTouchModel;

/**
 * Dash panel: a small floating card over any app (maps, music, AirPlay) with speed, gear, turn
 * signals, the clock and whether 7xDash is recording, plus four buttons: surround photo, instant
 * capture, Super mirror and open 7xDash, and on the right what the floating button used to carry:
 * minimize (to a small pill with speed and gear, these buttons in a row beside it; tap the pill or
 * expand to bring the panel back), record, dim (tap
 * on / off, slide for how dark) and quit (tap twice). Head units rarely allow real split screen for normal apps
 * ({@link com.kooo.evcam.screen.MultiWindowProbe}); this is the part of 7xDash that can sit next to
 * another app anyway.
 *
 * <p>Moves, pinches and docks like Super mirror ({@link FloatingWindowGestures}).</p>
 */
public class DashPanelService extends Service implements Telemetry.Listener {

    private static final String TAG = "DashPanel";
    private static final String TELEMETRY_USER = "dash-panel";
    private static final String ACTION_SHOW = "com.kooo.evcam.action.SHOW_DASH_PANEL";
    private static final String ACTION_HIDE = "com.kooo.evcam.action.HIDE_DASH_PANEL";
    private static final String ACTION_RESET = "com.kooo.evcam.action.RESET_DASH_PANEL";
    /** Default and smallest height, in dp. */
    private static final int DEFAULT_HEIGHT_DP = 220;
    private static final int MIN_HEIGHT_DP = 90;
    /** Smallest height of the minimized pill, in dp. */
    private static final int MINI_MIN_HEIGHT_DP = 36;
    private static final long TICK_MS = 500L;
    /** Buttons, in the order {@link DashPanelView#ICONS} draws them: the bottom row, then the column. */
    private static final ShortcutAction[] ACTIONS = {ShortcutAction.PHOTO_SURROUND, ShortcutAction.INSTANT_CAPTURE,
            ShortcutAction.MIRROR, ShortcutAction.APP, null, ShortcutAction.RECORD, ShortcutAction.DIM, ShortcutAction.QUIT};
    /** Quitting stops recording, so one stray tap only arms the button; a second tap within this quits. */
    private static final long QUIT_ARM_MS = 3_000L;

    private static volatile DashPanelService instance;

    /**
     * The dim was put on top: put the panel back above it, so its buttons (Dim among them) still
     * work at full dark. Waits while a finger is on the dim button: taking the window off would end the slide.
     */
    public static void raiseAboveShade() {
        DashPanelService svc = instance;
        if (svc != null) {
            svc.main.post(svc::raise);
        }
    }

    /**
     * Where the panel's window is now, {x, y, width, height} in pixels, or null when it is not up.
     * Main thread; the Macro pad docks under it ({@link MacroPadService}).
     */
    @Nullable
    static int[] windowBounds() {
        DashPanelService svc = instance;
        if (svc == null || svc.view == null || svc.view.getParent() == null || svc.params == null) {
            return null;
        }
        int[] panel = {svc.params.x, svc.params.y, svc.params.width, svc.params.height};
        if (svc.gaugeView == null || svc.gaugeView.getParent() == null) {
            return panel;
        }
        // the gauges hang under (or over) the panel: the pad goes under both
        WindowManager.LayoutParams g = svc.gaugeParams;
        int top = Math.min(panel[1], g.y);
        int bottom = Math.max(panel[1] + panel[3], g.y + g.height);
        return new int[]{panel[0], top, panel[2], bottom - top};
    }

    /** The gauges were switched on or off, or a gauge changed: show them as chosen. */
    public static void gaugesChanged() {
        DashPanelService svc = instance;
        if (svc != null) {
            svc.main.post(() -> {
                if (svc.gaugeView != null) {
                    svc.gaugeView.setGauges(DashGauge.parse(svc.config.getDashGaugeSlots()));
                }
                svc.moved();
            });
        }
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private DashPanelView view;
    private WindowManager.LayoutParams params;
    private AppConfig config;
    private FloatingWindowGestures gestures;
    private boolean blink;
    private boolean raiseWhenLifted;
    private boolean quitArmed;
    private boolean minimized;
    /** The whole panel's size; the window is smaller while {@link #minimized}. */
    private int fullWidth;
    private int fullHeight;
    /** Three dials under the panel ({@link DashGaugesView}), or null when off or minimized. */
    private DashGaugesView gaugeView;
    private WindowManager.LayoutParams gaugeParams;
    private final GaugeFeed feed = new GaugeFeed();
    /** Space between the panel and the gauges, in dp. */
    private static final int GAUGE_GAP_DP = 6;
    private final Runnable disarmQuit = () -> {
        quitArmed = false;
        refresh();
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            blink = !blink;
            refresh();
            main.postDelayed(this, TICK_MS);
        }
    };

    /** The whole panel is up (not closed, not the minimized pill); it shows the battery itself. Main thread. */
    static boolean isExpanded() {
        DashPanelService svc = instance;
        return svc != null && svc.view != null && svc.view.getParent() != null && !svc.minimized;
    }

    public static void show(Context context) {
        start(context, ACTION_SHOW);
    }

    public static void hide(Context context) {
        start(context, ACTION_HIDE);
    }

    /** Size and place back to the default. Only moves the panel if it is up. */
    public static void resetPosition(Context context) {
        new AppConfig(context).setDashPanelBounds(0, 0, 0, 0);
        if (instance != null) {
            start(context, ACTION_RESET);
        }
    }

    private static void start(Context context, String action) {
        try {
            context.startService(new Intent(context, DashPanelService.class).setAction(action));
        } catch (Exception e) {
            AppLog.e(TAG, "start failed", e);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        config = new AppConfig(this);
        instance = this;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (UserExit.blocks(this, TAG)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String action = intent == null ? ACTION_SHOW : intent.getAction();
        if (ACTION_HIDE.equals(action)) {
            stopSelf();
        } else if (ACTION_RESET.equals(action)) {
            if (view != null) {
                place();
                com.kooo.evcam.overlay.OverlayAccess.update(windowManager, view, params);
                moved();
            }
        } else {
            attach();
        }
        return START_NOT_STICKY;
    }

    private void attach() {
        if (view != null) {
            return;
        }
        view = new DashPanelView(this);
        minimized = config.isDashPanelMinimized();
        view.setMinimized(minimized, stacked());
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        place();
        gestures = new FloatingWindowGestures(this, new FloatingWindowGestures.Host() {
            @Override
            public WindowManager.LayoutParams params() {
                return params;
            }

            @Override
            public int screenWidth() {
                return DashPanelService.this.screenWidth();
            }

            @Override
            public int screenHeight() {
                return DashPanelService.this.screenHeight();
            }

            @Override
            public int minSize() {
                return dp(minimized ? MINI_MIN_HEIGHT_DP : MIN_HEIGHT_DP);
            }

            @Override
            public void apply() {
                if (view != null && view.isAttachedToWindow()) {
                    com.kooo.evcam.overlay.OverlayAccess.update(windowManager, view, params);
                    moved();
                }
            }

            @Override
            public void save() {
                if (minimized) {
                    // a pinch on the pill sizes the whole panel by the same amount
                    setFullHeight(Math.round(DashPanelView.pillHeight(params.width, stacked())
                            / DashPanelView.MINI_SCALE));
                } else {
                    fullWidth = params.width;
                    fullHeight = params.height;
                }
                config.setDashPanelBounds(params.x, params.y, fullWidth, fullHeight);
            }

            @Override
            public void onTap(MotionEvent up) {
                int button = view.buttonAt(up);
                if (minimized && button < 0) {
                    // the pill itself
                    setMinimized(false);
                } else {
                    press(button);
                }
            }
        });
        view.setOnTouchListener((v, event) -> dimTouch(event) || gestures.onTouch(event));
        try {
            com.kooo.evcam.overlay.OverlayAccess.add(windowManager, view, params);
        } catch (Exception e) {
            AppLog.e(TAG, "add window failed", e);
            view = null;
            stopSelf();
            return;
        }
        moved();
        Telemetry.get().acquire(this, TELEMETRY_USER);
        Telemetry.get().addListener(this);
        main.post(tick);
        AppLog.i(TAG, "shown");
    }

    /** Saved size and place, or the default (top right). Width follows the height. The pill keeps the top-left corner. */
    private void place() {
        int[] saved = config.getDashPanelBounds();
        setFullHeight(saved[3] > 0 ? saved[3] : dp(DEFAULT_HEIGHT_DP));
        params.x = saved[2] > 0 ? saved[0] : screenWidth() - fullWidth - dp(24);
        params.y = saved[2] > 0 ? saved[1] : dp(96);
        sizeWindow();
    }

    private void setFullHeight(int height) {
        fullHeight = Math.max(dp(MIN_HEIGHT_DP), Math.min(height, screenHeight()));
        fullWidth = Math.min(Math.round(fullHeight * DashPanelView.ASPECT), screenWidth());
    }

    /** The window to the whole panel's size or the pill's, as {@link #minimized} says. */
    private void sizeWindow() {
        if (minimized) {
            int[] mini = DashPanelView.miniSize(fullHeight, dp(MINI_MIN_HEIGHT_DP), stacked());
            params.width = mini[0];
            params.height = mini[1];
        } else {
            params.width = fullWidth;
            params.height = fullHeight;
        }
    }

    /**
     * Minimized, the buttons go under the pill when the Macro pad is not up (the pill and its row
     * then make a small block), and beside it when the pad is, so the pad docks under one strip.
     */
    private static boolean stacked() {
        return !MacroPadService.isUp();
    }

    /** The Macro pad opened or closed: minimized, the buttons move under or beside the pill. */
    static void macroPadChanged() {
        DashPanelService svc = instance;
        if (svc != null) {
            svc.main.post(() -> {
                if (svc.minimized && svc.view != null) {
                    svc.relayout();
                }
            });
        }
    }

    /**
     * Pill or whole panel. The top-left corner stays put; tucked into a side it stays tucked into
     * that side; otherwise it is kept on screen. Remembered for next time.
     */
    private void setMinimized(boolean minimize) {
        if (view == null || minimized == minimize) {
            return;
        }
        minimized = minimize;
        config.setDashPanelMinimized(minimize);
        relayout();
        AppLog.i(TAG, minimize ? "minimized" : "expanded");
    }

    /** Window and picture to {@link #minimized} and {@link #stacked()}, keeping the corner and any dock. */
    private void relayout() {
        int sw = screenWidth();
        RearViewTouchModel.Dock dock = RearViewTouchModel.dockedAt(params.x, params.width, sw);
        view.setMinimized(minimized, stacked());
        sizeWindow();
        int peek = FloatingWindowGestures.PEEK_WIDTH_PX;
        if (dock == RearViewTouchModel.Dock.RIGHT) {
            params.x = sw - peek;
        } else if (dock == RearViewTouchModel.Dock.LEFT) {
            params.x = peek - params.width;
        } else {
            params.x = Math.max(0, Math.min(params.x, sw - params.width));
        }
        params.y = RearViewTouchModel.clampY(params.y, params.height, screenHeight());
        try {
                    com.kooo.evcam.overlay.OverlayAccess.update(windowManager, view, params);
        } catch (Exception e) {
            AppLog.w(TAG, "resize: " + e.getMessage());
        }
        config.setDashPanelBounds(params.x, params.y, fullWidth, fullHeight);
        moved();
    }

    /** The panel moved, resized, minimized or expanded: the gauges follow it, then the Macro pad follows both. */
    private void moved() {
        updateGauges();
        OverlayCoordinator.dashPanelMoved();
    }

    /**
     * Gauges up when switched on and the panel is whole (not the pill), as wide as the panel, right
     * under it (over it when there is no room below).
     */
    private void updateGauges() {
        boolean want = view != null && view.getParent() != null && !minimized && config.isDashGaugesEnabled();
        if (!want) {
            removeGauges();
            return;
        }
        boolean add = gaugeView == null;
        if (add) {
            gaugeView = new DashGaugesView(this);
            gaugeView.setGauges(DashGauge.parse(config.getDashGaugeSlots()));
            gaugeParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            gaugeParams.gravity = Gravity.TOP | Gravity.START;
            gaugeView.setOnTouchListener(this::gaugeTouch);
        }
        gaugeParams.width = params.width;
        gaugeParams.height = Math.round(params.width / DashGaugesView.ASPECT);
        int[] at = MacroPadDock.place(new int[]{params.x, params.y, params.width, params.height},
                gaugeParams.width, gaugeParams.height, screenHeight(), dp(GAUGE_GAP_DP));
        gaugeParams.x = at[0];
        gaugeParams.y = at[1];
        try {
            if (add) {
                com.kooo.evcam.overlay.OverlayAccess.add(windowManager, gaugeView, gaugeParams);
                refresh();
            } else {
                com.kooo.evcam.overlay.OverlayAccess.update(windowManager, gaugeView, gaugeParams);
            }
        } catch (Exception e) {
            AppLog.w(TAG, "gauges: " + e.getMessage());
            if (add) {
                gaugeView = null;
            }
        }
    }

    private void removeGauges() {
        if (gaugeView != null) {
            try {
                com.kooo.evcam.overlay.OverlayAccess.removeImmediate(windowManager, gaugeView);
            } catch (Exception ignored) {
            }
            gaugeView = null;
        }
    }

    private float gaugeDownX;
    private float gaugeDownY;
    private boolean gaugeMoved;

    /** A tap on a gauge opens the screen to choose what it shows. */
    private boolean gaugeTouch(android.view.View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                gaugeDownX = e.getRawX();
                gaugeDownY = e.getRawY();
                gaugeMoved = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(e.getRawX() - gaugeDownX) > dp(10) || Math.abs(e.getRawY() - gaugeDownY) > dp(10)) {
                    gaugeMoved = true;
                }
                return true;
            case MotionEvent.ACTION_UP:
                int slot = gaugeView == null || gaugeMoved ? -1 : gaugeView.gaugeAt(e);
                if (slot >= 0) {
                    gaugeView.flash(slot);
                    try {
                        startActivity(new Intent(this, DashGaugesActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                .putExtra(DashGaugesActivity.EXTRA_SLOT, slot));
                    } catch (Exception ex) {
                        AppLog.w(TAG, "open gauges: " + ex.getMessage());
                    }
                }
                return true;
            default:
                return true;
        }
    }

    private void press(int button) {
        if (button < 0 || button >= ACTIONS.length) {
            return;
        }
        if (button == DashPanelView.MINIMIZE) {
            setMinimized(!minimized);
            return;
        }
        if (button == DashPanelView.QUIT_BUTTON) {
            main.removeCallbacks(disarmQuit);
            if (!quitArmed) {
                quitArmed = true;
                refresh();
                com.kooo.evcam.ui.Notice.makeText(this, com.kooo.evcam.R.string.floating_quit_again,
                        android.widget.Toast.LENGTH_SHORT).show();
                main.postDelayed(disarmQuit, QUIT_ARM_MS);
                return;
            }
            quitArmed = false;
            AppLog.i(TAG, "Quit from the Dash panel");
        }
        ShortcutPerformer.perform(this, ACTIONS[button].key, "dash_panel", null);
        main.postDelayed(this::refresh, 300);
    }

    private void raise() {
        if (view == null || !view.isAttachedToWindow() || params == null) {
            return;
        }
        if (onDim) {
            raiseWhenLifted = true;
            return;
        }
        raiseWhenLifted = false;
        try {
            com.kooo.evcam.overlay.OverlayAccess.removeImmediate(windowManager, view);
            com.kooo.evcam.overlay.OverlayAccess.add(windowManager, view, params);
            if (gaugeView != null) {
                com.kooo.evcam.overlay.OverlayAccess.removeImmediate(windowManager, gaugeView);
                com.kooo.evcam.overlay.OverlayAccess.add(windowManager, gaugeView, gaugeParams);
            }
        } catch (Exception e) {
            AppLog.w(TAG, "raise above the dim: " + e.getMessage());
        }
    }

    /** Finger went down on the dim button: it stays with it until lifted, the panel does not move. */
    private boolean onDim;
    private boolean dimSliding;
    private float dimDownX;
    private float dimDownY;
    private int dimOrigin;
    private int dimShown;
    private static final int DIM_MIN = 10;
    private static final int DIM_MAX = 100;

    /**
     * The dim button, like the moon on the old floating button: a tap turns the dim on or off,
     * sliding from it sets how dark (right or down darker, left or up lighter), turning it on if it was off.
     */
    private boolean dimTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                onDim = view != null && view.buttonAt(event) == DashPanelView.DIM_BUTTON;
                if (onDim) {
                    dimSliding = false;
                    dimDownX = event.getRawX();
                    dimDownY = event.getRawY();
                    dimOrigin = config.getDimOpacity();
                    dimShown = -1;
                }
                return onDim;
            case MotionEvent.ACTION_MOVE:
                if (!onDim) {
                    return false;
                }
                float dx = event.getRawX() - dimDownX;
                float dy = event.getRawY() - dimDownY;
                if (dimSliding || Math.abs(dx) > dp(10) || Math.abs(dy) > dp(10)) {
                    dimSliding = true;
                    setDim(dimOrigin + Math.round((dx + dy) / Math.max(1, dp(6))));
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!onDim) {
                    return false;
                }
                onDim = false;
                if (!dimSliding) {
                    press(DashPanelView.DIM_BUTTON);
                }
                if (raiseWhenLifted) {
                    main.post(this::raise);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                boolean was = onDim;
                onDim = false;
                return was;
            default:
                return onDim;
        }
    }

    private void setDim(int level) {
        level = Math.max(DIM_MIN, Math.min(DIM_MAX, level));
        if (level == dimShown) {
            return;
        }
        dimShown = level;
        if (!config.isDimOverlayEnabled() && !OverlayCoordinator.setDimOverlayEnabled(this, true)) {
            return;
        }
        config.setDimOpacity(level);
        DimOverlayService.apply(this);
        refresh();
    }

    @Override
    public void onReadingsChanged(Readings readings) {
        feed.onReadings(readings);
        refresh();
    }

    private void refresh() {
        if (view == null) {
            return;
        }
        // the trip from Navigation, or from the place shared from the iPhone
        com.kooo.evcam.nav.TripLine trip = com.kooo.evcam.nav.TripLine.now(this);
        view.arrival(trip == null ? null : trip.text, trip == null ? 0xFFFFFFFF : trip.color(
                0xFFFFFFFF, androidx.core.content.ContextCompat.getColor(this, com.kooo.evcam.R.color.energy),
                androidx.core.content.ContextCompat.getColor(this, com.kooo.evcam.R.color.recording)));
        view.controls(config.isDimOverlayEnabled(), quitArmed);
        view.battery(Telemetry.get().readings().number(com.kooo.evcam.telemetry.Signal.BATTERY),
                config.isBatteryPillEnabled());
        view.show(Telemetry.get().latest(),
                RecordingCoordinator.get(this).isRecordingOrResuming(), blink);
        if (gaugeView != null) {
            gaugeView.setValues(feed.values(DashGauge.parse(config.getDashGaugeSlots()),
                    Telemetry.get().readings()));
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int screenWidth() {
        DisplayMetrics m = getResources().getDisplayMetrics();
        return m.widthPixels;
    }

    private int screenHeight() {
        DisplayMetrics m = getResources().getDisplayMetrics();
        return m.heightPixels;
    }

    @Override
    public void onDestroy() {
        instance = null;
        main.removeCallbacksAndMessages(null);
        Telemetry.get().removeListener(this);
        Telemetry.get().release(TELEMETRY_USER);
        removeGauges();
        if (view != null) {
            try {
                com.kooo.evcam.overlay.OverlayAccess.remove(windowManager, view);
            } catch (Exception ignored) {
            }
            view = null;
        }
        // the Macro pad floats on its own again
        OverlayCoordinator.dashPanelMoved();
        AppLog.i(TAG, "hidden");
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
