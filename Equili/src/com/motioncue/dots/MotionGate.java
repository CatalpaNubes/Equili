package com.motioncue.dots;

/**
 * 传感器信号闸门：分开「车在动」和「手在翻腕」，并判断车是否停稳。
 *
 * 1) 手腕/手机转动检测（两路取大，任一路超阈值就关闸）
 *    a. 陀螺仪角速度 |ω|（有陀螺仪时最准，rad/s）
 *    b. 重力方向变化率 |dg/dt|（加速度计算出来，等效角速度；
 *       没有陀螺仪的设备靠这一路，纯转动时重力方向必然在转）
 *    闸门：< 0.35 rad/s 全通，0.35~1.6 smoothstep 压，>=1.6 全关，瞬时 >=1.8 硬封。
 *
 * 2) 手腕抖动的另一路来源：重力估计滞后
 *    加速度计里 9.8 m/s^2 的重力是「车身姿态」而不是「车在加速」。
 *    如果重力估计用固定 0.7s 低通，翻腕时估计跟不上，减出来的「线性加速度」
 *    就是手造成的假信号 —— 圆点会跟着手乱飞，等手停稳、重力估计收敛了才归位。
 *    这里改成自适应：转动明显时冻结重力更新，并用力/角速度把重力方向一起转过去。
 *
 * 3) 车辆停止判断：1 秒滑窗内三轴加速度标准差 + 角速度能量同时低于阈值，
 *    连续 1.2 秒判定停稳；任一指标越线立刻恢复行进（带迟滞，不来回跳）。
 */
public final class MotionGate {

    // ---------------- One Euro ----------------
    static final class OneEuro {
        private double minCutoff;
        private final double beta;
        private final double dCutoff;
        private double xPrev, xHat, dxHat, tPrev;
        private boolean primed;

        OneEuro(double minCutoff, double beta, double dCutoff) {
            this.minCutoff = minCutoff;
            this.beta = beta;
            this.dCutoff = dCutoff;
        }

        void setMinCutoff(double fc) {
            minCutoff = fc;
        }

        void reset() {
            primed = false;
            xPrev = xHat = dxHat = 0;
            tPrev = 0;
        }

        private static double alpha(double dt, double cutoff) {
            double tau = 1.0 / (2.0 * Math.PI * cutoff);
            return dt / (dt + tau);
        }

        /** 闸门关着的时候把状态往 0 拉，免得一开闸把刚才手制造的值放出去 */
        void decay(double dt) {
            if (!primed) return;
            double a = alpha(dt, 4.0);
            xHat += (0 - xHat) * a;
            dxHat *= 0.5;
            xPrev = xHat;
        }

        double filter(double x, double t) {
            if (!primed) {
                primed = true;
                xPrev = x;
                xHat = x;
                dxHat = 0;
                tPrev = t;
                return x;
            }
            double dt = t - tPrev;
            if (dt < 1e-4) dt = 1e-4;
            if (dt > 0.25) dt = 0.25;

            double dx = (x - xPrev) / dt;
            dxHat += (dx - dxHat) * alpha(dt, dCutoff);
            double cutoff = minCutoff + beta * Math.abs(dxHat);
            double a = alpha(dt, cutoff);
            xHat += (x - xHat) * a;

            xPrev = x;
            tPrev = t;
            return xHat;
        }
    }

    // ---------------- 滤波参数 ----------------
    private static final double FC_MIN_SMOOTH = 0.85;
    private static final double FC_MIN_FAST = 1.7;
    private static final double FC_BETA = 0.055;
    private static final double FC_D = 1.2;

    // ---------------- 转动闸门 ----------------
    /** 低于这个角速度当作「没在转」，rad/s */
    private static final double ROT_LO = 0.35;
    /** 到这里完全关闸，rad/s */
    private static final double ROT_HI = 1.6;
    /** 瞬时到这里硬封，不等平滑，rad/s */
    private static final double ROT_HARD = 1.8;
    /** 超过这个角速度就认为"手在转"，圆点原地定住（低于闸门阈值，反应更早） */
    private static final double ROT_HOLD = 0.50;
    /** 重力方向变化率换算成等效角速度的权重 */
    private static final double DG_WEIGHT = 1.0;

    // ---------------- 静止判定 ----------------
    private static final double WINDOW = 1.0;
    private static final int RING = 64;
    private static final double STD_ENTER = 0.13;
    private static final double STD_EXIT = 0.26;
    private static final double GYRO_STD_ENTER = 0.075;
    private static final double GYRO_STD_EXIT = 0.14;
    private static final double STOP_HOLD = 1.2;

    private static final double GRAVITY = 9.81;
    /** 去重力用的时间常数（秒）：平时稳，转动时快速跟上，避免收手瞬间重力估计还停在旧姿态 */
    private static final double GRAV_TAU = 0.7;
    private static final double GRAV_TAU_TURN = 0.10;
    /** 判转速用的滑动窗口长度（秒）：要覆盖至少一个车颠周期，净转角才会抵掉 */
    private static final double GRAV_RATE_SPAN = 0.8;
    /** 输出限幅，m/s^2，防止闸门将开未开时漏出大尖峰 */
    private static final double OUT_CLAMP = 3.5;
    /** 判定「明显在转」的重力变化率，rad/s */
    private static final double DG_FREEZE = 0.25;

    private final OneEuro fx = new OneEuro(FC_MIN_SMOOTH, FC_BETA, FC_D);
    private final OneEuro fy = new OneEuro(FC_MIN_SMOOTH, FC_BETA, FC_D);

    private final float[] wx = new float[RING];
    private final float[] wy = new float[RING];
    private final float[] wz = new float[RING];
    private final float[] wg = new float[RING];
    private int ringCount;
    private int ringHead;
    private double ringSpan;

    // 重力（屏幕坐标系下的分量，单位 m/s^2，长度≈9.81）
    private float gX, gY, gZ;
    private boolean gravPrimed;
    /** 重力方向环形缓冲：算"净转角"，用来判转速 */
    private static final int GRING = 48;
    private final float[] gRingX = new float[GRING];
    private final float[] gRingY = new float[GRING];
    private final float[] gRingZ = new float[GRING];
    private int gRingHead, gRingCount;
    private double gRingSpan;
    private float guX, guY, guZ;   // 上一帧单位重力方向（快速跟踪，用于算转动速度）
    private boolean guPrimed;

    private double rotLp;
    private double stopHold;
    private double lastT;

    // ---------------- 输出 ----------------
    public float outX, outY;
    public float rotationGate = 1f;
    /** 当前转动强度（取陀螺仪与重力变化率的较大者），rad/s */
    public float rotationRate;
    public boolean stationary;
    public float activity;
    /** 这一刻手/设备是否在转（闸门关着） */
    public boolean rotating;

    public void setSmooth(boolean smooth) {
        double fc = smooth ? FC_MIN_SMOOTH : FC_MIN_FAST;
        fx.setMinCutoff(fc);
        fy.setMinCutoff(fc);
    }

    public void reset() {
        fx.reset();
        fy.reset();
        ringCount = 0;
        ringHead = 0;
        ringSpan = 0;
        rotLp = 0;
        stopHold = 0;
        lastT = 0;
        stationary = false;
        rotating = false;
        rotationGate = 1f;
        rotationRate = 0;
        outX = outY = 0;
        activity = 0;
        gravPrimed = false;
        guPrimed = false;
        gRingHead = 0;
        gRingCount = 0;
        gRingSpan = 0;
        gX = gY = 0;
        gZ = (float) GRAVITY;
    }

    /**
     * 每来一帧加速度调一次（陀螺仪取最近一次缓存）。
     *
     * @param sx,sy,sz 原始加速度（含重力），已换算到屏幕坐标，m/s^2
     * @param hasLinear 设备是否另外给了「去重力」的线性加速度
     * @param lx,ly,lz  线性加速度（屏幕坐标）；hasLinear=false 时忽略
     * @param gx,gy,gz  角速度，rad/s（没有陀螺仪传 0）
     * @param hasGyro   设备有没有陀螺仪
     */
    public void update(float sx, float sy, float sz, boolean hasLinear,
                       float lx, float ly, float lz,
                       float gx, float gy, float gz, boolean hasGyro,
                       double tSec, boolean wristFilter, boolean stopDetect) {
        double dt = lastT == 0 ? 0.02 : tSec - lastT;
        lastT = tSec;
        if (dt <= 1e-4) dt = 0.02;
        if (dt > 0.25) dt = 0.25;

        // ---------- 1. 角速度两路合成 ----------
        double wGyro = hasGyro
                ? Math.sqrt((double) gx * gx + (double) gy * gy + (double) gz * gz)
                : 0.0;

        // 纯转动时重力方向必然在转：用「最近 0.8 秒内重力方向的净转角 ÷ 时间」当等效角速度。
        //  · 车颠/路面振动是来回摆，净转角互相抵消 ≈ 0，不会被当成"在转"
        //  · 手腕转动是单调的，净转角就是真实转过的角度
        // 没有陀螺仪的设备靠这一路（有陀螺仪时取两者较大值，双保险）。
        double wGrav = 0;
        {
            double len = Math.sqrt((double) sx * sx + (double) sy * sy + (double) sz * sz);
            if (len > 1.0) {
                float nx = (float) (sx / len), ny = (float) (sy / len), nz = (float) (sz / len);
                gRingX[gRingHead] = nx;
                gRingY[gRingHead] = ny;
                gRingZ[gRingHead] = nz;
                gRingHead = (gRingHead + 1) % GRING;
                if (gRingCount < GRING) gRingCount++;
                gRingSpan += dt;
                if (gRingSpan > GRAV_RATE_SPAN) gRingSpan = GRAV_RATE_SPAN;
                if (gRingCount >= 6) {
                    int idx = (gRingHead - gRingCount + GRING) % GRING;
                    double ox = gRingX[idx], oy = gRingY[idx], oz = gRingZ[idx];
                    double dot = nx * ox + ny * oy + nz * oz;
                    if (dot > 1) dot = 1;
                    if (dot < -1) dot = -1;
                    double theta = Math.acos(dot);
                    if (gRingSpan > 0.2) {
                        wGrav = theta / gRingSpan;
                    }
                }
            }
        }

        // 有陀螺仪就以它为准（瞬时、无滞后）；没有才退回重力净转角，避免"手停了闸门还关着"
        double wNow = hasGyro ? wGyro : wGrav;
        double kRot = 1.0 - Math.exp(-dt / 0.04);
        rotLp += (wNow - rotLp) * kRot;
        rotationRate = (float) Math.max(rotLp, wNow * 0.8);

        // ---------- 2. 去重力 ----------
        updateGravity(sx, sy, sz, dt, rotationRate > DG_FREEZE);
        float ax, ay, az;
        if (hasLinear) {
            ax = lx;
            ay = ly;
            az = lz;
        } else {
            ax = sx - gX;
            ay = sy - gY;
            az = sz - gZ;
        }

        // ---------- 3. 闸门 ----------
        float gate;
        if (!wristFilter) {
            gate = 1f;
        } else if (rotationRate <= ROT_LO) {
            gate = 1f;
        } else if (rotationRate >= ROT_HI) {
            gate = 0f;
        } else {
            double t = (rotationRate - ROT_LO) / (ROT_HI - ROT_LO);
            gate = (float) (1.0 - t * t * (3.0 - 2.0 * t));
        }
        // 平滑只是为了不出台阶，关闸本身要快（40ms 时间常数）
        rotationGate += (gate - rotationGate) * (float) (1.0 - Math.exp(-dt / 0.04));
        if (wristFilter && (wNow >= ROT_HARD || rotationRate >= ROT_HI)) {
            rotationGate = 0f;
        }
        // 只要"判定在转"就让圆点原地定住，不等闸门彻底关死
        rotating = wristFilter && rotationRate > ROT_HOLD;

        // ---------- 4. One Euro + 闸门衰减 ----------
        float fxv = (float) fx.filter(ax, tSec);
        float fyv = (float) fy.filter(ay, tSec);
        if (rotationGate < 0.15f) {
            // 闸门关死时把滤波状态也拉回 0，开闸瞬间不会把手的值放出去
            fx.decay(dt);
            fy.decay(dt);
            fxv = 0f;
            fyv = 0f;
        }
        outX = fxv * rotationGate;
        outY = fyv * rotationGate;
        double mag = Math.hypot(outX, outY);
        if (mag > OUT_CLAMP) {
            double s2 = OUT_CLAMP / mag;
            outX = (float) (outX * s2);
            outY = (float) (outY * s2);
        }
        activity = Math.min(1f, (float) Math.hypot(outX, outY) / 0.5f);

        // ---------- 5. 静止检测 ----------
        pushRing(ax, ay, az, (float) rotationRate, dt);
        if (!stopDetect) {
            stationary = false;
            stopHold = 0;
            return;
        }
        if (ringSpan < 0.45 || ringCount < 8) {
            return;
        }
        double mx = 0, my = 0, mz = 0, mg = 0;
        for (int i = 0; i < ringCount; i++) {
            mx += wx[i];
            my += wy[i];
            mz += wz[i];
            mg += wg[i];
        }
        mx /= ringCount;
        my /= ringCount;
        mz /= ringCount;
        mg /= ringCount;

        double vx = 0, vy = 0, vz = 0;
        for (int i = 0; i < ringCount; i++) {
            double a = wx[i] - mx;
            double b = wy[i] - my;
            double c = wz[i] - mz;
            vx += a * a;
            vy += b * b;
            vz += c * c;
        }
        double std = Math.sqrt(Math.max(vx, Math.max(vy, vz)) / ringCount);

        boolean stillNow = std < (stationary ? STD_EXIT : STD_ENTER)
                && mg < (stationary ? GYRO_STD_EXIT : GYRO_STD_ENTER);
        if (stillNow) {
            stopHold += dt;
            if (!stationary && stopHold >= STOP_HOLD) {
                stationary = true;
            }
        } else {
            stopHold = 0;
            stationary = false;
        }
    }

    /** 自适应重力估计：转动明显时冻结更新，避免把手的转动误当成车的加速度 */
    private void updateGravity(float sx, float sy, float sz, double dt, boolean freeze) {
        if (!gravPrimed) {
            gX = sx;
            gY = sy;
            gZ = sz;
            float len = (float) Math.sqrt((double) gX * gX + (double) gY * gY + (double) gZ * gZ);
            if (len < 1f) {
                // 起始瞬间在加速，用不了，先给个默认竖直向下的重力
                gX = 0;
                gY = (float) GRAVITY;
                gZ = 0;
            }
            gravPrimed = true;
            return;
        }
        // 转动时不能冻结（冻结了收手瞬间重力估计还停在旧姿态，圆点会突然甩一下），
        // 改成短时间常数快速跟上真实姿态；静止/平移时用长常数保持稳定。
        double tau = freeze ? GRAV_TAU_TURN : GRAV_TAU;
        double a = 1.0 - Math.exp(-dt / tau);
        gX += (sx - gX) * a;
        gY += (sy - gY) * a;
        gZ += (sz - gZ) * a;
    }

    private void normalizeGravity() {
        float len = (float) Math.sqrt((double) gX * gX + (double) gY * gY + (double) gZ * gZ);
        if (len < 1e-3f) {
            guX = 0;
            guY = 1;
            guZ = 0;
        } else {
            guX = gX / len;
            guY = gY / len;
            guZ = gZ / len;
        }
    }

    private void pushRing(float x, float y, float z, float g, double dt) {
        wx[ringHead] = x;
        wy[ringHead] = y;
        wz[ringHead] = z;
        wg[ringHead] = g;
        ringHead = (ringHead + 1) % RING;
        if (ringCount < RING) ringCount++;
        ringSpan += dt;
        if (ringSpan > WINDOW) ringSpan = WINDOW;
    }

    public String debugLine() {
        return String.format(java.util.Locale.US,
                "gate=%.2f rot=%.2f rotating=%s stationary=%s",
                rotationGate, rotationRate, rotating, stationary);
    }
}
