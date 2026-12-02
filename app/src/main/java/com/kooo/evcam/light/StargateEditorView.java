package com.kooo.evcam.light;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Draw dots by hand: a zoomed-in part of the curtain, big enough for a finger. Touch and drag to
 * paint (or erase) dots; {@link #setStart} pans across the 230 columns. Edits the same
 * {@link StargateFrame} the preview shows.
 */
public class StargateEditorView extends View {

    public interface Listener {
        /** A stroke is about to change the frame: save it for Undo. */
        void beforeStroke();

        /** Dots changed. */
        void changed();
    }

    /** Dot size to aim for, in dp; the number of columns shown follows from the width. */
    private static final float TARGET_PITCH_DP = 30f;

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint off = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint logo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ruler = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;

    private StargateFrame frame = new StargateFrame();
    private Listener listener;
    private boolean erase;
    private int start;
    private int visible = 40;
    private float pitch;
    private float rulerHeight;

    private boolean stroking;
    private int lastX = -1;
    private int lastY = -1;

    public StargateEditorView(Context context) {
        this(context, null);
    }

    public StargateEditorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        bg.setColor(0xFF1E1F22);
        on.setColor(0xFFFFFFFF);
        off.setColor(0xFF3A3B40);
        logo.setColor(0x44FF8A1F);
        ruler.setColor(0xFF9EA0A5);
        ruler.setTextSize(11 * density);
        ruler.setTextAlign(Paint.Align.CENTER);
        rulerHeight = 16 * density;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setFrame(StargateFrame frame) {
        this.frame = frame == null ? new StargateFrame() : frame;
        invalidate();
    }

    public void setErase(boolean erase) {
        this.erase = erase;
    }

    /** First column shown. */
    public void setStart(int column) {
        start = Math.max(0, Math.min(StargateFrame.WIDTH - visible, column));
        invalidate();
    }

    public int start() {
        return start;
    }

    /** How many columns fit at a finger-friendly size. */
    public int visibleColumns() {
        return visible;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int cols = Math.max(16, Math.min(StargateFrame.WIDTH, Math.round(w / (TARGET_PITCH_DP * density))));
        float p = w / (float) cols;
        int h = Math.round(p * StargateFrame.HEIGHT + rulerHeight);
        setMeasuredDimension(w, resolveSize(h, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        visible = Math.max(16, Math.min(StargateFrame.WIDTH, Math.round(w / (TARGET_PITCH_DP * density))));
        pitch = w / (float) visible;
        setStart(start);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float gridH = pitch * StargateFrame.HEIGHT;
        rect.set(0, 0, w, gridH);
        canvas.drawRoundRect(rect, 12 * density, 12 * density, bg);

        int logoFrom = Math.max(StargateFrame.LOGO_FROM, start);
        int logoTo = Math.min(StargateFrame.LOGO_TO, start + visible - 1);
        if (logoFrom <= logoTo) {
            rect.set((logoFrom - start) * pitch, 0, (logoTo - start + 1) * pitch, gridH);
            canvas.drawRect(rect, logo);
        }

        float r = pitch * 0.36f;
        for (int c = 0; c < visible; c++) {
            int x = start + c;
            float cx = (c + 0.5f) * pitch;
            for (int y = 0; y < StargateFrame.HEIGHT; y++) {
                boolean lit = frame.get(x, y);
                canvas.drawCircle(cx, (y + 0.5f) * pitch, lit ? r : r * 0.4f, lit ? on : off);
            }
            // Column numbers every 10, to find your place on the strip
            if (x % 10 == 0) {
                canvas.drawText(String.valueOf(x), cx, gridH + rulerHeight - 3 * density, ruler);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (pitch <= 0) {
            return false;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Keep the scroll view from taking the drag
                getParent().requestDisallowInterceptTouchEvent(true);
                stroking = true;
                lastX = -1;
                lastY = -1;
                if (listener != null) {
                    listener.beforeStroke();
                }
                paintAt(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (stroking) {
                    for (int i = 0; i < e.getHistorySize(); i++) {
                        paintAt(e.getHistoricalX(i), e.getHistoricalY(i));
                    }
                    paintAt(e.getX(), e.getY());
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                stroking = false;
                getParent().requestDisallowInterceptTouchEvent(false);
                performClick();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Paints the dot under the finger, and every dot on the line from the last one. */
    private void paintAt(float px, float py) {
        int x = start + (int) Math.floor(px / pitch);
        int y = (int) Math.floor(py / pitch);
        x = Math.max(start, Math.min(start + visible - 1, x));
        y = Math.max(0, Math.min(StargateFrame.HEIGHT - 1, y));
        if (x == lastX && y == lastY) {
            return;
        }
        if (lastX < 0) {
            frame.set(x, y, !erase);
        } else {
            int steps = Math.max(Math.abs(x - lastX), Math.abs(y - lastY));
            for (int i = 1; i <= steps; i++) {
                frame.set(lastX + Math.round((x - lastX) * i / (float) steps),
                        lastY + Math.round((y - lastY) * i / (float) steps), !erase);
            }
        }
        lastX = x;
        lastY = y;
        invalidate();
        if (listener != null) {
            listener.changed();
        }
    }
}
