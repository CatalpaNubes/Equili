package com.motioncue.dots;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;

/**
 * 前台服务：把圆点画在一层透明、不吃触摸的悬浮窗上，覆盖在导航/视频等任何 App 上面。
 * 前台服务 + 通知，切后台、锁屏再回来都不容易被系统回收。
 */
public class OverlayService extends Service implements SensorEventListener {

    public static final String ACTION_START = "com.motioncue.dots.START";
    public static final String ACTION_STOP = "com.motioncue.dots.STOP";
    /** 面板改了参数，通知正在跑的悬浮层重新读一次配置 */
    public static final String ACTION_REFRESH = "com.motioncue.dots.REFRESH";

    /** 让面板能直接通知到正在运行的实例，改完立刻生效 */
    public static OverlayService instance;

    private static final String CHANNEL_ID = "cue_fg";
    private static final int NOTI_ID = 1001;

    private WindowManager windowManager;
    private CueView cueView;
    private boolean viewAdded = false;

    private SensorManager sensorManager;
    private Sensor accelSensor;
    private Sensor linearSensor;
    private Sensor gyroSensor;
    private boolean hasLinear = false;
    private boolean hasGyro = false;

    private boolean smoothInit = false;
    private final float[] gravity = new float[3];
    private long lastTs = 0;

    /** 手腕抖动过滤 + 车辆停止判断都在这一个闸门里 */
    private final MotionGate gate = new MotionGate();
    /** 陀螺仪最近一次读数（rad/s），赶不上加速度帧时直接用缓存 */
    private final float[] gyro = new float[3];
    private boolean stopHiddenNotified = false;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            linearSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            hasLinear = linearSensor != null;
            hasGyro = gyroSensor != null;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();

        if (ACTION_STOP.equals(action)) {
            stopEverything();
            return START_NOT_STICKY;
        }

        if (ACTION_REFRESH.equals(action)) {
            if (cueView != null) cueView.loadSettings();
            restartSensorIfRunning();
            return START_STICKY;
        }

        startAsForeground();

        if (!Settings.canDrawOverlays(this)) {
            // 没有悬浮窗权限，直接停掉，不让用户以为开了
            stopEverything();
            return START_NOT_STICKY;
        }

        addOverlay();
        startSensor();
        return START_STICKY;
    }

    /** 面板调完参数直接调这里，正在跑的悬浮层立刻换新参数 */
    public void refreshCue() {
        if (cueView != null) cueView.loadSettings();
    }

    private void startAsForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "防晕车悬浮提示", NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            channel.setSound(null, null);
            if (nm != null) nm.createNotificationChannel(channel);
        }

        Intent stopIntent = new Intent(this, OverlayService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPi;
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) piFlags |= PendingIntent.FLAG_IMMUTABLE;
        stopPi = PendingIntent.getService(this, 0, stopIntent, piFlags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        builder.setContentTitle("防晕车提示已开启")
                .setContentText("边缘圆点正在跟随车身晃动，点此可停止")
                .setSmallIcon(R.drawable.ic_launcher)
                .setOngoing(true)
                .setShowWhen(false)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel, "停止", stopPi).build());

        startForeground(NOTI_ID, builder.build());
    }

    private void addOverlay() {
        if (viewAdded) return;

        cueView = new CueView(this, true);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
        lp.type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY;
        lp.format = PixelFormat.TRANSLUCENT;
        lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = 0;
        lp.y = 0;
        lp.width = WindowManager.LayoutParams.MATCH_PARENT;
        lp.height = WindowManager.LayoutParams.MATCH_PARENT;

        try {
            windowManager.addView(cueView, lp);
            viewAdded = true;
            cueView.resume();
        } catch (Exception e) {
            viewAdded = false;
        }
    }

    /** 原始加速度（含重力）最近一帧，用于重力方向变化率 */
    private final float[] raw = new float[3];
    /** 线性加速度（已去重力）最近一帧，没有该传感器时不用 */
    private final float[] lin = new float[3];
    private boolean haveRaw;
    private boolean haveLin;
    /** 每帧读 SharedPreferences 会拖慢传感器回调，改成开始时取一次 */
    private boolean wristOn = true;
    private boolean stopOn = true;

    private void startSensor() {
        if (sensorManager == null) {
            if (cueView != null) cueView.setNoSensor(true);
            return;
        }
        // 原始加速度必须挂：它同时负责「去重力」和「翻腕判据」两件事
        if (accelSensor == null) {
            if (cueView != null) cueView.setNoSensor(true);
            return;
        }
        lastTs = 0;
        smoothInit = false;
        gate.reset();
        gate.setSmooth(Prefs.getSmooth(this));
        gyro[0] = gyro[1] = gyro[2] = 0;
        haveRaw = false;
        haveLin = false;
        wristOn = Prefs.getWristFilter(this);
        stopOn = Prefs.getStopHide(this);
        // 灵敏模式用最快采样，强平滑模式用游戏级（约 20ms）省电
        int rate = Prefs.getSmooth(this)
                ? SensorManager.SENSOR_DELAY_GAME
                : SensorManager.SENSOR_DELAY_FASTEST;
        sensorManager.registerListener(this, accelSensor, rate);
        if (hasLinear && linearSensor != null) {
            sensorManager.registerListener(this, linearSensor, rate);
        }
        // 陀螺仪用最快采样：翻腕动作只有一两百毫秒，低频采样会漏掉峰值
        if (hasGyro) {
            sensorManager.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_FASTEST);
        }
    }

    /** 采样率是按偏好定的，偏好变了要重挂一次监听 */
    private void restartSensorIfRunning() {
        if (!viewAdded || sensorManager == null) return;
        sensorManager.unregisterListener(this);
        startSensor();
    }

    private void stopEverything() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (viewAdded && cueView != null) {
            cueView.pause();
            try {
                windowManager.removeView(cueView);
            } catch (Exception ignored) {
            }
            viewAdded = false;
            cueView = null;
        }
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(true);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (viewAdded && cueView != null) {
            cueView.pause();
            try {
                windowManager.removeView(cueView);
            } catch (Exception ignored) {
            }
            viewAdded = false;
        }
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        int type = event.sensor.getType();

        if (type == Sensor.TYPE_GYROSCOPE) {
            gyro[0] = event.values[0];
            gyro[1] = event.values[1];
            gyro[2] = event.values[2];
            return;
        }

        if (type == Sensor.TYPE_ACCELEROMETER) {
            raw[0] = event.values[0];
            raw[1] = event.values[1];
            raw[2] = event.values[2];
            haveRaw = true;
        } else if (type == Sensor.TYPE_LINEAR_ACCELERATION) {
            lin[0] = event.values[0];
            lin[1] = event.values[1];
            lin[2] = event.values[2];
            haveLin = true;
        } else {
            return;
        }

        // 统一用原始加速度这一路当节拍，避免两路各自推进把时间轴搞乱
        if (!haveRaw) return;

        long now = event.timestamp;
        float dt = 1.0f / 60.0f;
        if (lastTs != 0) {
            dt = (now - lastTs) / 1e9f;
            if (dt < 0.001f) dt = 0.001f;
            if (dt > 0.1f) dt = 0.1f;
        }
        lastTs = now;

        // 设备坐标 -> 屏幕坐标（竖屏）：设备 +Y 朝上，屏幕 Y 朝下
        float rx = raw[0];
        float ry = -raw[1];
        float rz = raw[2];
        float lx = lin[0];
        float ly = -lin[1];
        float lz = lin[2];

        gate.update(rx, ry, rz, hasLinear && haveLin, lx, ly, lz,
                gyro[0], gyro[1], gyro[2], hasGyro,
                now / 1e9, wristOn, stopOn);

        if (cueView != null) {
            // 手在翻：圆点原地收住（不是等手停下来才归位）
            cueView.setRotating(gate.rotating);
            if (gate.stationary) {
                // 停稳了，圆点没有可补偿的运动，直接淡出（也顺便省电）
                if (!stopHiddenNotified) {
                    stopHiddenNotified = true;
                    cueView.setStationary(true);
                }
                cueView.pushAccel(0f, 0f, dt);
            } else {
                if (stopHiddenNotified) {
                    stopHiddenNotified = false;
                    cueView.setStationary(false);
                }
                cueView.pushAccel(gate.outX, gate.outY, dt);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // 忽略
    }
}
