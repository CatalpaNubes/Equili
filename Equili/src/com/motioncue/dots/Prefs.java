package com.motioncue.dots;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 统一的参数存储。圆点数量 / 大小 / 不透明度 / 配色 / 运动模式都存在这里，
 * 面板改完立刻落盘，悬浮服务随时读取。
 */
public final class Prefs {

    private static final String NAME = "cue_prefs";

    public static final String K_COUNT = "dot_count";
    public static final String K_SCALE = "dot_scale";
    public static final String K_ALPHA = "dot_alpha";
    public static final String K_STYLE = "dot_style";
    public static final String K_MODE = "dot_mode";
    public static final String K_DIST = "fly_dist";
    public static final String K_SMOOTH = "strong_smooth";
    public static final String K_LANG = "ui_lang";
    public static final String K_IMG = "dot_image";
    public static final String K_IMG_RES = "img_res";

    /** 0 = 双色描边（白点 + 黑环，深浅背景都看得见，推荐）1 = 纯白 2 = 纯黑 */
    public static final int STYLE_DUAL = 0;
    public static final int STYLE_WHITE = 1;
    public static final int STYLE_BLACK = 2;

    /**
     * 运动模式：
     * 0 边缘点阵——整圈点一起反向平移，最接近 iPhone 车辆运动提示
     * 1 复制飞点——原点不动，复制一份沿加速度方向飞出一段再淡出
     * 2 跟随漂移——点缓慢滞后跟随，之后极慢回中，漂移感更强
     * 3 拖尾粒子——移动时不断留下衰减的短拖尾
     * 4 扩散波纹——一次加速结束后，点从原位向四周炸开淡出
     * 5 边缘流动——点不整体平移，而是沿屏幕四边自己往一侧流动（Vehicle Motion Cues 风格）
     */
    public static final int MODE_EDGE = 0;
    public static final int MODE_COPY = 1;
    public static final int MODE_FOLLOW = 2;
    public static final int MODE_TRAIL = 3;
    public static final int MODE_SPREAD = 4;
    public static final int MODE_VMC = 5;

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static int getCount(Context c) {
        return sp(c).getInt(K_COUNT, 14);
    }

    public static void setCount(Context c, int v) {
        sp(c).edit().putInt(K_COUNT, v).apply();
    }

    /** 相对基准半径的倍率，0.6 ~ 2.2 */
    public static float getScale(Context c) {
        return sp(c).getFloat(K_SCALE, 1.0f);
    }

    public static void setScale(Context c, float v) {
        sp(c).edit().putFloat(K_SCALE, v).apply();
    }

    /** 圆点不透明度 0~255 */
    public static int getAlpha(Context c) {
        return sp(c).getInt(K_ALPHA, 210);
    }

    public static void setAlpha(Context c, int v) {
        sp(c).edit().putInt(K_ALPHA, v).apply();
    }

    public static int getStyle(Context c) {
        return sp(c).getInt(K_STYLE, STYLE_DUAL);
    }

    public static void setStyle(Context c, int v) {
        sp(c).edit().putInt(K_STYLE, v).apply();
    }

    public static int getMode(Context c) {
        return sp(c).getInt(K_MODE, MODE_COPY);
    }

    public static void setMode(Context c, int v) {
        sp(c).edit().putInt(K_MODE, v).apply();
    }

    /** 复制飞点 / 扩散模式的飞出距离倍率，0.3 ~ 2.0 */
    public static float getDistance(Context c) {
        return sp(c).getFloat(K_DIST, 1.0f);
    }

    public static void setDistance(Context c, float v) {
        sp(c).edit().putFloat(K_DIST, v).apply();
    }

    /** true = 强平滑（稳、省电）false = 灵敏（响应快、轻微抖） */
    public static boolean getSmooth(Context c) {
        return sp(c).getBoolean(K_SMOOTH, true);
    }

    public static void setSmooth(Context c, boolean v) {
        sp(c).edit().putBoolean(K_SMOOTH, v).apply();
    }

    public static int getLang(Context c) {
        return sp(c).getInt(K_LANG, L.ZH);
    }

    public static void setLang(Context c, int v) {
        sp(c).edit().putInt(K_LANG, v).apply();
    }

    /** 自定义移动图标（正方形 GIF / PNG）的绝对路径，空串 = 用圆点 */
    public static String getImg(Context c) {
        return sp(c).getString(K_IMG, "");
    }

    public static void setImg(Context c, String path) {
        sp(c).edit().putString(K_IMG, path == null ? "" : path).apply();
    }

    /** 图标分辨率：32 / 64 / 128 */
    public static int getImgRes(Context c) {
        return sp(c).getInt(K_IMG_RES, 64);
    }

    public static void setImgRes(Context c, int v) {
        sp(c).edit().putInt(K_IMG_RES, v).apply();
    }
}