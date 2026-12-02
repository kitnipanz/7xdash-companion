package com.kooo.evcam.light;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Draws a {@link StargateFrame} as the curtain looks from the front: a dark bar of dots, lit ones
 * white, with an orange band where the centre logo sits.
 */
public class StargateBarView extends View {

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint off = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint logo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Paint window = new Paint(Paint.ANTI_ALIAS_FLAG);
    private StargateFrame frame = new StargateFrame();
    private boolean showLogo = true;
    /** Columns the hand-drawing grid shows, outlined; -1 = none. */
    private int windowFrom = -1;
    private int windowCount;
    private ColumnListener columnListener;
    private float lastLeft;
    private float lastPitch;

    /** A column of the bar was touched. */
    public interface ColumnListener {
        void column(int x);
    }

    public StargateBarView(Context context) {
        this(context, null);
    }

    public StargateBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        bar.setColor(0xFF1E1F22);
        on.setColor(0xFFFFFFFF);
        off.setColor(0xFF3A3B40);
        logo.setColor(0x55FF8A1F);
        window.setColor(0xFFF0622D);
        window.setStyle(Paint.Style.STROKE);
        window.setStrokeWidth(2 * getResources().getDisplayMetrics().density);
    }

    /** Outlines the columns the drawing grid shows. */
    public void setWindow(int from, int count) {
        windowFrom = from;
        windowCount = count;
        invalidate();
    }

    /** Touching the bar reports the column under the finger (to move the drawing grid there). */
    public void setColumnListener(ColumnListener listener) {
        columnListener = listener;
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent e) {
        if (columnListener == null || lastPitch <= 0) {
            return super.onTouchEvent(e);
        }
        int action = e.getActionMasked();
        if (action == android.view.MotionEvent.ACTION_DOWN || action == android.view.MotionEvent.ACTION_MOVE) {
            getParent().requestDisallowInterceptTouchEvent(true);
            int x = (int) Math.floor((e.getX() - lastLeft) / lastPitch);
            columnListener.column(Math.max(0, Math.min(StargateFrame.WIDTH - 1, x)));
        } else if (action == android.view.MotionEvent.ACTION_UP) {
            getParent().requestDisallowInterceptTouchEvent(false);
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    public void setFrame(StargateFrame frame) {
        this.frame = frame == null ? new StargateFrame() : frame;
        invalidate();
    }

    public StargateFrame frame() {
        return frame;
    }

    public void setShowLogo(boolean show) {
        showLogo = show;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        // Dots are square: the bar is as tall as 8 dots plus padding
        float pitch = w / (float) (StargateFrame.WIDTH + 8);
        int h = Math.round(pitch * (StargateFrame.HEIGHT + 4));
        setMeasuredDimension(w, resolveSize(h, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float radius = h / 2f;
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, radius, radius, bar);

        float pitch = Math.min((w - radius) / StargateFrame.WIDTH, (h * 0.8f) / StargateFrame.HEIGHT);
        float left = (w - pitch * StargateFrame.WIDTH) / 2f;
        float top = (h - pitch * StargateFrame.HEIGHT) / 2f;
        if (showLogo) {
            rect.set(left + StargateFrame.LOGO_FROM * pitch, top - pitch,
                    left + (StargateFrame.LOGO_TO + 1) * pitch, top + (StargateFrame.HEIGHT + 1) * pitch);
            canvas.drawRect(rect, logo);
        }
        float r = Math.max(0.6f, pitch * 0.38f);
        for (int y = 0; y < StargateFrame.HEIGHT; y++) {
            for (int x = 0; x < StargateFrame.WIDTH; x++) {
                boolean lit = frame.get(x, y);
                canvas.drawCircle(left + (x + 0.5f) * pitch, top + (y + 0.5f) * pitch,
                        lit ? r : r * 0.55f, lit ? on : off);
            }
        }
        lastLeft = left;
        lastPitch = pitch;
        if (windowFrom >= 0) {
            rect.set(left + windowFrom * pitch - 1, top - pitch * 0.8f,
                    left + (windowFrom + windowCount) * pitch + 1, top + (StargateFrame.HEIGHT + 0.8f) * pitch);
            canvas.drawRoundRect(rect, pitch, pitch, window);
        }
    }
}
