package com.motioncue.dots;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import java.io.File;
import java.util.Random;

/**
 * 防晕车视觉参照层 v2.0。
 *
 * 原理：晕车来自「前庭感觉到的加速度」与「眼睛看到的静止画面」之间的冲突。
 * 这里在屏幕四周铺一圈圆点，让圆点跟着车体加速度做反向运动，
 * 相当于给大脑一个「外面世界在动」的视觉证据，抵消冲突。
 *
 * 五种运动模式（Prefs.MODE_*）：
 *   EDGE   整圈点一起反向平移
 *   COPY   原点不动，复制一份沿运动方向飞出一段并淡出  ← v2.0 新增，默认
 *   FOLLOW 缓慢滞后跟随，回中极慢，漂移感更强
 *   TRAIL  移动时不断留下衰减拖尾
 *   SPREAD 一次加速结束后向四周炸开淡出
 *   VMC    边缘流动：点始终贴在四边，但沿轨道朝一侧流动（Vehicle Motion Cues 风格）
 *
 * overlayMode = true 时背景透明，用于悬浮在其他 App 上面；
 * previewMode = true 用于面板里的内嵌预览（透明底、不显示提示文字）。
 */
public class CueView extends View {

    public static final int MODE_EDGE = Prefs.MODE_EDGE;
    public static final int MODE_COPY = Prefs.MODE_COPY;
    public static final int MODE_FOLLOW = Prefs.MODE_FOLLOW;
    public static final int MODE_TRAIL = Prefs.MODE_TRAIL;
    public static final int MODE_SPREAD = Prefs.MODE_SPREAD;
    public static final int MODE_VMC = Prefs.MODE_VMC;

    /** 同屏最多同时存在的「飞出去的点」，用并行数组省掉对象分配与 GC */
    private static final int MAX_FLY = 300;

    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float density;
    private final boolean overlayMode;
    private final boolean previewMode;
    private final Random rnd = new Random();

    private int viewW, viewH;
    private float[] baseX = new float[0];
    private float[] baseY = new float[0];

    // 边缘流动模式（VMC）用：每个点属于哪条边（0上 1右 2下 3左）、在这条边上的归一化位置、已累计的流动量
    private int[] edgeIdx = new int[0];
    private float[] edgePos = new float[0];
    private float[] edgeDrift = new float[0];

    // 可调参数
    private int dotCount = 14;
    private float dotScale = 1.0f;
    private int dotAlpha = 255;
    private int style = Prefs.STYLE_DUAL;
    private int mode = Prefs.MODE_COPY;
    private float flyDistFactor = 1.0f;
    private boolean smoothEnabled = true;

    // 自定义图标：静态图用 Bitmap，动图（GIF）用 Movie 逐帧画
    private String imgPath = "";
    private Bitmap imgBmp;
    private Movie imgMovie;
    private Drawable imgDraw;      // API 28+ 的 AnimatedImageDrawable，GIF/WEBP 动图走这条
    private boolean imgAnimated;
    private int imgRes = 64;
    private long gifT0;
    private final Rect imgDst = new Rect();
    private final RectF imgDstF = new RectF();

    // 滤波后的加速度（屏幕坐标系，单位 m/s^2）
    private float fx, fy;
    // 当前位移、目标位移（px）
    private float dx, dy, targetX, targetY;
    // 运动强度 0~1
    private float motion;
    // 扩散模式用：记录这一波加速的峰值
    private float peakMotion;

    // 飞出去的点（并行数组）
    private final float[] fX = new float[MAX_FLY];
    private final float[] fY = new float[MAX_FLY];
    private final float[] fVX = new float[MAX_FLY];
    private final float[] fVY = new float[MAX_FLY];
    private final float[] fAge = new float[MAX_FLY];
    private final float[] fLife = new float[MAX_FLY];
    private final float[] fR = new float[MAX_FLY];
    private int flyCount;

    private float emitTimer;
    private float trailTimer;
    private int rotateIndex;
    private boolean spreadArmed;

    private long lastFrame;
    private long startTime;
    private boolean running;
    private boolean noSensor;
    /** 车停稳了：圆点淡出，避免「没动还乱飘」 */
    private boolean stationary;
    /** 手/手机正在被转动：圆点立刻收住，不跟手飘 */
    private boolean rotating;
    private float stopFade = 1f;

    public CueView(Context context, boolean overlayMode) {
        this(context, overlayMode, false);
    }

    public CueView(Context context, boolean overlayMode, boolean previewMode) {
        super(context);
        this.overlayMode = overlayMode;
        this.previewMode = previewMode;
        density = context.getResources().getDisplayMetrics().density;
        if (!overlayMode && !previewMode) {
            setBackgroundColor(Color.BLACK);
        }

        corePaint.setStyle(Paint.Style.FILL);
        ringPaint.setStyle(Paint.Style.FILL);
        glowPaint.setStyle(Paint.Style.FILL);

        textPaint.setColor(Color.parseColor("#B0FFFFFF"));
        textPaint.setTextSize(13 * density);
        textPaint.setTextAlign(Paint.Align.CENTER);

        loadSettings();
    }

    /** 从面板读取最新参数；数量变化会重建点位布局 */
    public void loadSettings() {
        Context ctx = getContext();
        int newCount = Prefs.getCount(ctx);
        dotScale = Prefs.getScale(ctx);
        dotAlpha = Prefs.getAlpha(ctx);
        style = Prefs.getStyle(ctx);
        mode = Prefs.getMode(ctx);
        flyDistFactor = Prefs.getDistance(ctx);
        smoothEnabled = Prefs.getSmooth(ctx);
        imgRes = Prefs.getImgRes(ctx);
        String newPath = Prefs.getImg(ctx);
        if (!newPath.equals(imgPath) || (imgBmp == null && imgMovie == null)) {
            loadImage(newPath);
        }
        if (newCount != dotCount || baseX.length != newCount) {
            dotCount = newCount;
            if (viewW > 0 && viewH > 0) buildBasePoints();
        }
        // 切换模式时清空残留的飞点，避免两套动画混在一起
        flyCount = 0;
        emitTimer = 0f;
        trailTimer = 0f;
        spreadArmed = false;
        for (int i = 0; i < edgeDrift.length; i++) edgeDrift[i] = 0f;
        invalidate();
    }

    /** 车停稳 / 重新起步。停稳时圆点淡出，起步后立刻淡回来。 */
    public void setStationary(boolean s) {
        if (stationary == s) return;
        stationary = s;
        postInvalidateOnAnimation();
    }

    /** 翻腕过滤：手在转的时候圆点立刻停住并归位（不是等手停下来才归位）。 */
    public void setRotating(boolean r) {
        if (rotating == r) return;
        rotating = r;
        if (r) {
            // 立刻掐掉还没归位的飞点和位移，避免残留拖影被看成"手在带它走"
            flyCount = 0;
            emitTimer = 0f;
            trailTimer = 0f;
        }
        postInvalidateOnAnimation();
    }

    public void setNoSensor(boolean b) {
        noSensor = b;
        invalidate();
    }

    public void resume() {
        running = true;
        startTime = SystemClock.uptimeMillis();
        lastFrame = 0;
        fx = fy = 0f;
        dx = dy = targetX = targetY = 0f;
        motion = 0f;
        peakMotion = 0f;
        stopFade = 1f;
        flyCount = 0;
        postInvalidateOnAnimation();
    }

    public void pause() {
        running = false;
    }

    public void pushAccel(float sx, float sy, float dt) {
        // 强平滑：抹掉手抖和轮子高频震动；灵敏模式：几乎实时跟随，反应快但略抖
        if (rotating) {
            // 手在转：这一帧根本不吃输入，也不留残余
            fx = 0f;
            fy = 0f;
            sx = 0f;
            sy = 0f;
        }
        float tau = smoothEnabled ? 0.08f : 0.024f;
        float a1 = (float) (1.0 - Math.exp(-dt / tau));
        fx += (sx - fx) * a1;
        fy += (sy - fy) * a1;

        // 阈值从 1.1 降到 0.50：轻微加速/打方向也能带动圆点
        float mag = (float) Math.hypot(fx, fy);
        motion = Math.min(1.0f, mag / 0.50f);
        if (motion > peakMotion) peakMotion = motion;

        float minDim = Math.min(viewW, viewH);
        if (minDim <= 0) return;

        float maxOff = maxOffsetPx(minDim);
        float gain = maxOff;

        // 灵敏度放大 1.6 倍，同样的加速度能看到明显得多的位移
        float rawX = -fx * gain * 1.6f;
        float rawY = -fy * gain * 1.6f;

        // 软饱和，靠近边缘不会突然卡死
        rawX = maxOff * (float) Math.tanh(rawX / maxOff);
        rawY = maxOff * (float) Math.tanh(rawY / maxOff);

        targetX = rawX;
        targetY = rawY;

        if (moveNeedsFrame()) {
            postInvalidateOnAnimation();
        }
    }

    private boolean moveNeedsFrame() {
        return motion > 0.01f
                || Math.abs(targetX - dx) > 0.6f
                || Math.abs(targetY - dy) > 0.6f
                || flyCount > 0;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewW = w;
        viewH = h;
        buildBasePoints();
    }

    private float insetPx(float minDim) {
        return Math.max(18 * density, minDim * 0.062f);
    }

    private float maxOffsetPx(float minDim) {
        return insetPx(minDim) * 0.92f;
    }

    private float baseRadius() {
        float minDim = Math.min(viewW, viewH);
        float baseR = overlayMode
                ? Math.max(3.0f * density, minDim * 0.010f)
                : Math.max(3.6f * density, minDim * 0.012f);
        return baseR * dotScale;
    }

    private void buildBasePoints() {
        int n = Math.max(4, dotCount);
        float inset = insetPx(Math.min(viewW, viewH));
        float left = inset;
        float right = viewW - inset;
        float top = inset;
        float bottom = viewH - inset;

        float pw = right - left;
        float ph = bottom - top;
        float perimeter = 2 * (pw + ph);

        baseX = new float[n];
        baseY = new float[n];
        edgeIdx = new int[n];
        edgePos = new float[n];
        edgeDrift = new float[n];

        for (int i = 0; i < n; i++) {
            float s = perimeter * (i / (float) n);
            float x, y;
            int e;
            float t;                             // 在这条边上的归一化位置 0~1
            if (s < pw) {                        // 上边，从左到右
                x = left + s;
                y = top;
                e = 0;
                t = pw > 0 ? s / pw : 0f;
            } else if (s < pw + ph) {            // 右边，从上到下
                x = right;
                y = top + (s - pw);
                e = 1;
                t = ph > 0 ? (s - pw) / ph : 0f;
            } else if (s < pw + ph + pw) {       // 下边，从右到左
                x = right - (s - pw - ph);
                y = bottom;
                e = 2;
                t = pw > 0 ? (s - pw - ph) / pw : 0f;
            } else {                             // 左边，从下到上
                x = left;
                y = bottom - (s - pw - ph - pw);
                e = 3;
                t = ph > 0 ? (s - pw - ph - pw) / ph : 0f;
            }
            baseX[i] = x;
            baseY[i] = y;
            edgeIdx[i] = e;
            edgePos[i] = t;
            edgeDrift[i] = 0f;
        }
    }

    /** 某条边的切向单位向量（上边向右、右边向下、下边向左、左边向上，构成一整圈） */
    private void edgeTangent(int e, float[] out) {
        switch (e) {
            case 0: out[0] = 1f; out[1] = 0f; break;
            case 1: out[0] = 0f; out[1] = 1f; break;
            case 2: out[0] = -1f; out[1] = 0f; break;
            default: out[0] = 0f; out[1] = -1f; break;
        }
    }

    /**
     * 边缘流动：点始终贴在四边的轨道上，但会沿轨道整体流动。
     * 横向加速度 → 上下两边点头尾方向滑动；纵向加速度 → 左右两边点上下滑动。
     * 这就是 Vehicle Motion Cues 那种「边缘一圈点在滑」的观感。
     */
    private void updateVmc(float dt) {
        float minDim = Math.min(viewW, viewH);
        if (minDim <= 0 || baseX.length == 0) return;

        int n = baseX.length;
        float inset = insetPx(minDim);
        float pw = Math.max(1f, viewW - 2 * inset);
        float ph = Math.max(1f, viewH - 2 * inset);
        float[] tan = new float[2];

        for (int i = 0; i < n; i++) {
            edgeTangent(edgeIdx[i], tan);
            float proj = fx * tan[0] + fy * tan[1];
            // 反向流动（像窗外景物往加速的反方向滑），1 m/s² 时每秒滑过这条边的 22%
            if (Math.abs(proj) < 0.04f) continue;  // 极小信号当日志噪，不动，免得来回抖
            float perSec = -proj * 0.22f * flyDistFactor;
            edgeDrift[i] += perSec * dt;
            // 防止数值无限增大（画的时候还会再取一次小数部分）
            if (edgeDrift[i] > 1000f) edgeDrift[i] -= 1000f;
            if (edgeDrift[i] < -1000f) edgeDrift[i] += 1000f;
        }
    }

    /** 取边缘流动模式下第 i 个点当前应该画在哪 */
    private void vmcPoint(int i, float[] out) {
        float minDim = Math.min(viewW, viewH);
        float inset = insetPx(minDim);
        float left = inset;
        float right = viewW - inset;
        float top = inset;
        float bottom = viewH - inset;
        float pw = right - left;
        float ph = bottom - top;

        float p = edgePos[i] + edgeDrift[i];
        p = p - (float) Math.floor(p);
        int e = edgeIdx[i];
        switch (e) {
            case 0: out[0] = left + pw * p; out[1] = top; break;
            case 1: out[0] = right; out[1] = top + ph * p; break;
            case 2: out[0] = right - pw * p; out[1] = bottom; break;
            default: out[0] = left; out[1] = bottom - ph * p; break;
        }
    }

    // ---------------- 飞点池 ----------------

    private void spawn(float x, float y, float ux, float uy, float dist, float life, float r) {
        if (flyCount >= MAX_FLY || life <= 0.001f) return;
        int i = flyCount++;
        fX[i] = x;
        fY[i] = y;
        fVX[i] = ux * dist / life;
        fVY[i] = uy * dist / life;
        fAge[i] = 0f;
        fLife[i] = life;
        fR[i] = r;
    }

    private void removeFly(int i) {
        int last = flyCount - 1;
        if (i != last) {
            fX[i] = fX[last];
            fY[i] = fY[last];
            fVX[i] = fVX[last];
            fVY[i] = fVY[last];
            fAge[i] = fAge[last];
            fLife[i] = fLife[last];
            fR[i] = fR[last];
        }
        flyCount = last;
    }

    private void updateFlies(float dt) {
        int i = 0;
        float damp = (float) Math.exp(-2.6f * dt);
        while (i < flyCount) {
            fAge[i] += dt;
            if (fAge[i] >= fLife[i]) {
                removeFly(i);
                continue;
            }
            fX[i] += fVX[i] * dt;
            fY[i] += fVY[i] * dt;
            fVX[i] *= damp;
            fVY[i] *= damp;
            i++;
        }
    }

    /** 当前运动方向（屏幕坐标系），动得很小时给随机方向，避免点原地堆叠 */
    private float dirAngle() {
        float mx = targetX;
        float my = targetY;
        float mag = (float) Math.hypot(mx, my);
        if (mag < 0.5f) {
            return (float) (rnd.nextFloat() * Math.PI * 2);
        }
        return (float) Math.atan2(my, mx);
    }

    private void emitCopies(float dt) {
        if (motion < 0.18f) {
            emitTimer = 0f;
            return;
        }
        emitTimer += dt;
        if (emitTimer < 0.15f) return;
        emitTimer = 0f;

        float minDim = Math.min(viewW, viewH);
        float ang = dirAngle();
        float dist = minDim * 0.11f * flyDistFactor * (0.65f + 0.9f * motion);
        float life = 0.42f + 0.16f * motion;
        float r = baseRadius();

        for (int i = 0; i < baseX.length; i++) {
            float j = (rnd.nextFloat() - 0.5f) * 0.30f;
            float a = ang + j;
            spawn(baseX[i], baseY[i], (float) Math.cos(a), (float) Math.sin(a), dist, life, r);
        }
    }

    private void emitTrail(float dt) {
        if (motion < 0.14f) {
            trailTimer = 0f;
            return;
        }
        trailTimer += dt;
        if (trailTimer < 0.045f) return;
        trailTimer = 0f;

        float r = baseRadius() * 0.82f;
        float life = 0.30f + 0.18f * motion;
        for (int i = 0; i < baseX.length; i++) {
            spawn(baseX[i] + dx, baseY[i] + dy, 0f, 0f, 0f, life, r);
        }
    }

    /** 加速结束后（峰值 > 0.30 再回落到 0.16 以下）触发一次四周扩散 */
    private void emitSpread(float dt) {
        if (motion > 0.30f) {
            spreadArmed = true;
        } else if (spreadArmed && motion < 0.16f) {
            spreadArmed = false;
            float minDim = Math.min(viewW, viewH);
            float dist = minDim * 0.13f * flyDistFactor;
            float life = 0.55f;
            float r = baseRadius() * 0.92f;
            float cx = viewW * 0.5f;
            float cy = viewH * 0.5f;
            for (int i = 0; i < baseX.length; i++) {
                float vx = baseX[i] - cx;
                float vy = baseY[i] - cy;
                float mag = (float) Math.hypot(vx, vy);
                if (mag < 1f) {
                    vx = 1f;
                    vy = 0f;
                    mag = 1f;
                }
                spawn(baseX[i], baseY[i], vx / mag, vy / mag, dist, life, r);
            }
        }
    }

    // ---------------- 自定义图标 ----------------

    private void loadImage(String path) {
        imgPath = path == null ? "" : path;
        imgBmp = null;
        imgMovie = null;
        imgDraw = null;
        imgAnimated = false;
        gifT0 = SystemClock.uptimeMillis();
        if (imgPath.length() == 0) return;

        String low = imgPath.toLowerCase();
        boolean maybeAnim = low.endsWith(".gif") || low.endsWith(".webp");

        // 现代系统直接用 ImageDecoder：GIF/WEBP 动图都能正常播，Movie 在很多新 GIF 上解不出来
        if (maybeAnim && Build.VERSION.SDK_INT >= 28) {
            try {
                Drawable dr = ImageDecoder.decodeDrawable(
                        ImageDecoder.createSource(new File(imgPath)));
                if (dr instanceof AnimatedImageDrawable) {
                    AnimatedImageDrawable anim = (AnimatedImageDrawable) dr;
                    anim.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
                    anim.start();
                    imgDraw = anim;
                    imgAnimated = true;
                    return;
                }
            } catch (Throwable ignored) {
                // 落到下面的兼容分支
            }
        }

        if (maybeAnim) {
            try {
                imgMovie = Movie.decodeFile(imgPath);
            } catch (Throwable ignored) {
                imgMovie = null;
            }
            if (imgMovie != null && imgMovie.duration() <= 0) imgMovie = null;
            if (imgMovie != null) {
                imgAnimated = true;
                return;
            }
        }

        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            imgBmp = BitmapFactory.decodeFile(imgPath, o);
        } catch (Throwable ignored) {
            imgBmp = null;
        }
    }

    private boolean hasImage() {
        return imgBmp != null || imgMovie != null || imgDraw != null;
    }

    /** 画一个自定义图标，size 是边长（px） */
    private void drawImageDot(Canvas canvas, float cx, float cy, int alpha, float size) {
        if (alpha <= 2 || size < 2) return;
        int half = (int) (size / 2f);
        imgDst.set((int) cx - half, (int) cy - half, (int) cx + half, (int) cy + half);

        if (imgDraw != null) {
            imgDraw.setAlpha(alpha);
            imgDraw.setBounds(imgDst);
            imgDraw.draw(canvas);
        } else if (imgMovie != null) {
            int dur = imgMovie.duration();
            long now = SystemClock.uptimeMillis() - gifT0;
            imgMovie.setTime(dur > 0 ? (int) (now % dur) : 0);
            corePaint.setAlpha(alpha);
            imgDstF.set(imgDst);
            canvas.saveLayerAlpha(imgDstF, alpha);
            imgMovie.draw(canvas, imgDst.left, imgDst.top, corePaint);
            canvas.restore();
        } else if (imgBmp != null) {
            corePaint.setAlpha(alpha);
            canvas.drawBitmap(imgBmp, null, imgDst, corePaint);
        }
    }

    // ---------------- 绘制 ----------------

    /** 画一个点：双色描边 / 纯白 / 纯黑 */
    private void drawDot(Canvas canvas, float cx, float cy, float r, int alpha) {
        if (alpha <= 2) return;
        if (style == Prefs.STYLE_DUAL) {
            float ringW = Math.max(2.2f * density, r * 0.62f);
            ringPaint.setColor(Color.BLACK);
            ringPaint.setAlpha(Math.min(255, (int) (alpha * 1.05f)));
            canvas.drawCircle(cx, cy, r + ringW, ringPaint);

            corePaint.setColor(Color.WHITE);
            corePaint.setAlpha(alpha);
            canvas.drawCircle(cx, cy, r, corePaint);

            glowPaint.setColor(Color.BLACK);
            glowPaint.setAlpha((int) (alpha * 0.22f));
            canvas.drawCircle(cx, cy, r + ringW * 2.2f, glowPaint);
        } else {
            int color = style == Prefs.STYLE_BLACK ? Color.BLACK : Color.WHITE;
            glowPaint.setColor(color);
            glowPaint.setAlpha((int) (alpha * 0.22f));
            canvas.drawCircle(cx, cy, r * 2.6f, glowPaint);

            corePaint.setColor(color);
            corePaint.setAlpha(alpha);
            canvas.drawCircle(cx, cy, r, corePaint);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        long now = SystemClock.uptimeMillis();
        float dt = lastFrame == 0 ? 0.016f : (now - lastFrame) / 1000f;
        lastFrame = now;
        if (dt > 0.05f) dt = 0.05f;

        if (running) {
            // 不同模式跟随速度不同：跟随漂移故意做得很慢
            float tau = mode == MODE_FOLLOW ? 0.55f : 0.13f;
            float k = (float) (1.0 - Math.exp(-dt / tau));
            if (rotating) {
                // 翻腕期：位置完全定住，一点都不跟手走；只让尺寸/亮度慢慢收下来
                motion *= (float) (1.0 - Math.exp(-dt / 0.12f));
            } else {
                dx += (targetX - dx) * k;
                dy += (targetY - dy) * k;
            }

            if (motion < 0.04f) {
                // 回中：边缘点阵较快归位，跟随漂移慢慢漂回去
                float tauBack = mode == MODE_FOLLOW ? 2.6f : 0.8f;
                float back = (float) (1.0 - Math.exp(-dt / tauBack));
                dx -= dx * back;
                dy -= dy * back;
            }

            if (mode == MODE_COPY) emitCopies(dt);
            else if (mode == MODE_TRAIL) emitTrail(dt);
            else if (mode == MODE_SPREAD) emitSpread(dt);
            else if (mode == MODE_VMC) updateVmc(dt);

            updateFlies(dt);
        }

        float r0 = baseRadius();
        float motionR = r0 * (1.0f + 0.22f * motion);

        // 停车淡出 / 起步淡入
        float fadeTarget = stationary ? 0f : 1f;
        stopFade += (fadeTarget - stopFade) * (float) (1.0 - Math.exp(-dt / 0.30f));

        // 亮度：静止时也保证看得清，晃动时更亮
        int a = dotAlpha;
        int aLive = Math.min(255,
                (int) ((a * 0.85f + (255 - a * 0.85f) * 0.55f * motion) * stopFade));

        boolean useImg = hasImage();
        float imgSize = imgRes * dotScale * (1.0f + 0.22f * motion);

        // 先画飞出去的点（在底层，不会盖住原点）
        for (int i = 0; i < flyCount; i++) {
            float t = fAge[i] / fLife[i];
            float fade = 1f - t;
            fade = fade * fade * (1.2f - 0.2f * fade); // 先慢后快，尾巴干净
            int fa = (int) (aLive * fade);
            float fr = fR[i] * (1f - 0.38f * t);
            if (useImg) drawImageDot(canvas, fX[i], fY[i], fa, imgSize * (1f - 0.30f * t));
            else drawDot(canvas, fX[i], fY[i], fr, fa);
        }

        // 再画原点
        boolean anchorsMove = mode == MODE_EDGE || mode == MODE_FOLLOW || mode == MODE_TRAIL;
        float ax = anchorsMove ? dx : 0f;
        float ay = anchorsMove ? dy : 0f;

        if (mode == MODE_VMC) {
            // 边缘流动：点位沿四边滑动，不再整体平移
            float[] pt = new float[2];
            float outward = 2.5f * density * motion; // 动得越猛，点略微往外推一点
            for (int i = 0; i < baseX.length; i++) {
                vmcPoint(i, pt);
                float ox = 0f, oy = 0f;
                switch (edgeIdx[i]) {
                    case 0: oy = -outward; break;
                    case 1: ox = outward; break;
                    case 2: oy = outward; break;
                    default: ox = -outward; break;
                }
                if (useImg) drawImageDot(canvas, pt[0] + ox, pt[1] + oy, aLive, imgSize);
                else drawDot(canvas, pt[0] + ox, pt[1] + oy, motionR, aLive);
            }
        } else {
            for (int i = 0; i < baseX.length; i++) {
                if (useImg) drawImageDot(canvas, baseX[i] + ax, baseY[i] + ay, aLive, imgSize);
                else drawDot(canvas, baseX[i] + ax, baseY[i] + ay, motionR, aLive);
            }
        }

        if (running && noSensor && !overlayMode && !previewMode) {
            textPaint.setAlpha(200);
            canvas.drawText(L.t(getContext(), "no_sensor"), viewW / 2f, viewH / 2f, textPaint);
        }

        // 只在真正有变化时才继续要下一帧：静止时彻底停帧，避免常驻狂刷耗电
        boolean needFrame = flyCount > 0
                || (imgAnimated && running)
                || Math.abs(fadeTarget - stopFade) > 0.01f
                || Math.abs(dx) > 0.2f || Math.abs(dy) > 0.2f
                || motion > 0.01f
                || Math.abs(targetX - dx) > 0.6f
                || Math.abs(targetY - dy) > 0.6f;
        if (running && needFrame) {
            postInvalidateOnAnimation();
        }
    }
}