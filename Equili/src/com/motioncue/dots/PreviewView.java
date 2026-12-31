package com.motioncue.dots;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * 面板里的实时预览：左半白底、右半黑底，直接内嵌一个真正的 CueView，
 * 用合成出来的加速度喂它，所以预览效果和悬浮层完全一致（含飞点 / 拖尾 / 扩散）。
 */
public class PreviewView extends FrameLayout {

    private static final int TICK_MS = 16;

    private final Paint bgPaint = new Paint();
    private final Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final CueView cue;

    private long start;
    private long lastTick;
    private float sx, sy;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.uptimeMillis();
            float dt = lastTick == 0 ? TICK_MS / 1000f : (now - lastTick) / 1000f;
            lastTick = now;
            if (dt > 0.05f) dt = 0.05f;

            float t = now - start;
            // 模拟车辆左右晃动 + 前后轻微加减速，单位 m/s^2
            float tx = (float) Math.sin(t / 900.0) * 1.6f;
            float ty = (float) Math.cos(t / 1300.0) * 1.2f;
            // 再低通一次，让输入更接近真实传感器
            float k = (float) (1.0 - Math.exp(-dt / 0.12f));
            sx += (tx - sx) * k;
            sy += (ty - sy) * k;

            cue.pushAccel(sx, sy, dt);
            postDelayed(this, TICK_MS);
        }
    };

    public PreviewView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        dividerPaint.setColor(Color.parseColor("#3A4150"));
        dividerPaint.setStrokeWidth(1 * density);
        setWillNotDraw(false);

        cue = new CueView(c, false, true);
        addView(cue, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        cue.loadSettings();
    }

    public void loadSettings() {
        cue.loadSettings();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start = SystemClock.uptimeMillis();
        lastTick = 0;
        sx = sy = 0f;
        cue.resume();
        removeCallbacks(ticker);
        post(ticker);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        cue.pause();
        super.onDetachedFromWindow();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();

        // 左白右黑，模拟两种极端背景
        bgPaint.setColor(Color.WHITE);
        canvas.drawRect(0, 0, w / 2f, h, bgPaint);
        bgPaint.setColor(Color.parseColor("#07080B"));
        canvas.drawRect(w / 2f, 0, w, h, bgPaint);
        canvas.drawLine(w / 2f, 0, w / 2f, h, dividerPaint);

        super.dispatchDraw(canvas);
    }
}