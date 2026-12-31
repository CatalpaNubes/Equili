package com.motioncue.dots;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 统一的参数存储。圆点数量 / 大小 / 不透明度 / 配色 / 运动模式 / 界面视觉设置都存在这里，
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
    public static final String K_WRIST = "wrist_filter";
    public static final String K_STOP_HIDE = "stop_hide";

    // ---- Aurora UI 界面设置 ----
    public static final String K_MATERIAL = "ui_material";
    public static final String K_ACCENT = "ui_accent";
    public static final String K_RADIUS = "ui_radius";
    public static final String K_AURORA = "ui_aurora";
    public static final String K_AURORA_LEVEL = "ui_aurora_level";
    public static final String K_GRID = "ui_grid";
    public static final String K_GLOW = "ui_glow";
    public static final String K_RULE = "ui_rule";
    public static final String K_DENSITY = "ui_density";
    public static final String K_FONT = "ui_font";
    public static final String K_ANIM = "ui_anim";
    public static final String K_DRAWER_W = "ui_drawer_w";
    public static final String K_PRESET = "ui_preset";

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

    /** 手腕抖动过滤：翻手腕产生的加速度不算车的运动 */
    public static boolean getWristFilter(Context c) {
        return sp(c).getBoolean(K_WRIST, true);
    }

    public static void setWristFilter(Context c, boolean v) {
        sp(c).edit().putBoolean(K_WRIST, v).apply();
    }

    /** 车辆停稳时自动隐藏圆点 */
    public static boolean getStopHide(Context c) {
        return sp(c).getBoolean(K_STOP_HIDE, true);
    }

    public static void setStopHide(Context c, boolean v) {
        sp(c).edit().putBoolean(K_STOP_HIDE, v).apply();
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

    // ============================================================ 界面设置

    /** 材质：0 磨玻璃 1 玻璃 2 纯色 3 线框 4 霓虹 */
    public static int getMaterial(Context c) {
        return sp(c).getInt(K_MATERIAL, 0);
    }

    public static void setMaterial(Context c, int v) {
        sp(c).edit().putInt(K_MATERIAL, v).apply();
    }

    /** 强调色主题序号，对应 Ui.THEMES */
    public static int getAccent(Context c) {
        return sp(c).getInt(K_ACCENT, 0);
    }

    public static void setAccent(Context c, int v) {
        sp(c).edit().putInt(K_ACCENT, v).apply();
    }

    /** 圆角档位：0 小 1 中 2 大 */
    public static int getRadius(Context c) {
        return sp(c).getInt(K_RADIUS, 1);
    }

    public static void setRadius(Context c, int v) {
        sp(c).edit().putInt(K_RADIUS, v).apply();
    }

    /** 极光背景开关 */
    public static boolean getAurora(Context c) {
        return sp(c).getBoolean(K_AURORA, true);
    }

    public static void setAurora(Context c, boolean v) {
        sp(c).edit().putBoolean(K_AURORA, v).apply();
    }

    /** 极光强度：0 弱 1 中 2 强 */
    public static int getAuroraLevel(Context c) {
        return sp(c).getInt(K_AURORA_LEVEL, 1);
    }

    public static void setAuroraLevel(Context c, int v) {
        sp(c).edit().putInt(K_AURORA_LEVEL, v).apply();
    }

    /** 背景细网格 */
    public static boolean getGrid(Context c) {
        return sp(c).getBoolean(K_GRID, true);
    }

    public static void setGrid(Context c, boolean v) {
        sp(c).edit().putBoolean(K_GRID, v).apply();
    }

    /** 主按钮柔光 */
    public static boolean getGlow(Context c) {
        return sp(c).getBoolean(K_GLOW, true);
    }

    public static void setGlow(Context c, boolean v) {
        sp(c).edit().putBoolean(K_GLOW, v).apply();
    }

    /** 渐变分隔线 */
    public static boolean getRule(Context c) {
        return sp(c).getBoolean(K_RULE, true);
    }

    public static void setRule(Context c, boolean v) {
        sp(c).edit().putBoolean(K_RULE, v).apply();
    }

    /** 布局密度：0 紧凑 1 标准 2 宽松 */
    public static int getDensity(Context c) {
        return sp(c).getInt(K_DENSITY, 1);
    }

    public static void setDensity(Context c, int v) {
        sp(c).edit().putInt(K_DENSITY, v).apply();
    }

    /** 字号档位：0 小 1 中 2 大 */
    public static int getFont(Context c) {
        return sp(c).getInt(K_FONT, 1);
    }

    public static void setFont(Context c, int v) {
        sp(c).edit().putInt(K_FONT, v).apply();
    }

    /** 抽屉动效 */
    public static boolean getAnim(Context c) {
        return sp(c).getBoolean(K_ANIM, true);
    }

    public static void setAnim(Context c, boolean v) {
        sp(c).edit().putBoolean(K_ANIM, v).apply();
    }

    /** 抽屉宽度：0 标准 1 宽 */
    public static int getDrawerWidth(Context c) {
        return sp(c).getInt(K_DRAWER_W, 0);
    }

    public static void setDrawerWidth(Context c, int v) {
        sp(c).edit().putInt(K_DRAWER_W, v).apply();
    }

    /** 当前预设序号，-1 = 自定义 */
    public static int getPreset(Context c) {
        return sp(c).getInt(K_PRESET, 0);
    }

    public static void setPreset(Context c, int v) {
        sp(c).edit().putInt(K_PRESET, v).apply();
    }

    /** 单项设置被改动后，标记为自定义 */
    public static void markCustom(Context c) {
        setPreset(c, -1);
    }

    /** 恢复全部界面设置默认值 */
    public static void resetUi(Context c) {
        sp(c).edit()
                .putInt(K_MATERIAL, 0)
                .putInt(K_ACCENT, 0)
                .putInt(K_RADIUS, 1)
                .putBoolean(K_AURORA, true)
                .putInt(K_AURORA_LEVEL, 1)
                .putBoolean(K_GRID, true)
                .putBoolean(K_GLOW, true)
                .putBoolean(K_RULE, true)
                .putInt(K_DENSITY, 1)
                .putInt(K_FONT, 1)
                .putBoolean(K_ANIM, true)
                .putInt(K_DRAWER_W, 0)
                .putInt(K_PRESET, 0)
                .apply();
    }

    /** 一次性套用整套界面方案 */
    public static void applyPreset(Context c, int p) {
        SharedPreferences.Editor e = sp(c).edit();
        switch (p) {
            case 1: // 霓虹
                e.putInt(K_MATERIAL, 4).putInt(K_ACCENT, 1).putInt(K_RADIUS, 0)
                        .putBoolean(K_AURORA, true).putInt(K_AURORA_LEVEL, 2)
                        .putBoolean(K_GRID, true).putBoolean(K_GLOW, true)
                        .putBoolean(K_RULE, true).putInt(K_DENSITY, 1)
                        .putInt(K_FONT, 1).putBoolean(K_ANIM, true).putInt(K_DRAWER_W, 0);
                break;
            case 2: // 素净
                e.putInt(K_MATERIAL, 2).putInt(K_ACCENT, 3).putInt(K_RADIUS, 0)
                        .putBoolean(K_AURORA, false).putInt(K_AURORA_LEVEL, 0)
                        .putBoolean(K_GRID, false).putBoolean(K_GLOW, false)
                        .putBoolean(K_RULE, false).putInt(K_DENSITY, 0)
                        .putInt(K_FONT, 0).putBoolean(K_ANIM, true).putInt(K_DRAWER_W, 0);
                break;
            default: // 磨砂
                e.putInt(K_MATERIAL, 0).putInt(K_ACCENT, 0).putInt(K_RADIUS, 1)
                        .putBoolean(K_AURORA, true).putInt(K_AURORA_LEVEL, 1)
                        .putBoolean(K_GRID, true).putBoolean(K_GLOW, true)
                        .putBoolean(K_RULE, true).putInt(K_DENSITY, 1)
                        .putInt(K_FONT, 1).putBoolean(K_ANIM, true).putInt(K_DRAWER_W, 0);
                p = 0;
                break;
        }
        e.putInt(K_PRESET, p).apply();
    }
}
