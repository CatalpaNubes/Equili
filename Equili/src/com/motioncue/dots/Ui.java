package com.motioncue.dots;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Equili 1.2 · Aurora UI 视觉系统（材质 / 主题 / 抽屉）。
 *
 * 纯 framework 绘制：极光背景、可切换材质卡片、三色渐变强调、分段控件、
 * 右侧滑出抽屉。视觉参数由 Prefs 持久化，Ui.apply() 在每次界面重建时读取。
 * 不引入任何第三方库，保持 build.sh 的 aapt2 -> javac -> d8 纯命令行构建链可用。
 */
final class Ui {

    private Ui() {
    }

    // ---------------- 固定色板 ----------------
    static final int BG_DEEP = 0xFF070A12;
    static final int STROKE = 0xFF26304A;
    static final int TEXT = 0xFFF2F5FF;
    static final int SUB = 0xFF8C97B5;
    static final int MUTED = 0xFF5E6987;
    static final int OK = 0xFF4ADE80;
    static final int WARN = 0xFFFBBF24;
    static final int BAD = 0xFFFB7185;
    static final int INNER = 0xFF0E1424;

    // ---------------- 主题（可切换） ----------------
    static final int[][] THEMES = {
            {0xFF6B8AFD, 0xFF8B5CF6, 0xFF22D3EE}, // Aurora
            {0xFFFF8A65, 0xFFF45B8A, 0xFFFFC46B}, // Ember
            {0xFF34D399, 0xFF22D3EE, 0xFF60A5FA}, // Mint
            {0xFFE2E8F0, 0xFF94A3B8, 0xFFCBD5E1}, // Mono
    };
    static int[] GRAD = THEMES[0];
    static int[] GRAD_SOFT;
    static int A1 = GRAD[0];
    static int A2 = GRAD[1];
    static int A3 = GRAD[2];

    // ---------------- 材质 ----------------
    static final int MAT_FROST = 0;  // 磨玻璃
    static final int MAT_GLASS = 1;  // 玻璃
    static final int MAT_SOLID = 2;  // 纯色
    static final int MAT_LINE = 3;   // 线框
    static final int MAT_NEON = 4;   // 霓虹
    static final int MAT_COUNT = 5;

    static int material = MAT_FROST;
    static int accent = 0;
    static int radius = 1;
    static boolean aurora = true;
    static int auroraLevel = 1;
    static boolean grid = true;
    static boolean glow = true;
    static boolean rule = true;
    static int density = 1;
    static int font = 1;
    static boolean anim = true;
    static int drawerW = 0;

    private static float D = 1f;

    /** 从 Prefs 载入视觉设置；MainActivity.onCreate 和每次设置变更后调用 */
    static void apply(Context c) {
        D = c.getResources().getDisplayMetrics().density;
        material = clamp(Prefs.getMaterial(c), 0, MAT_COUNT - 1);
        accent = clamp(Prefs.getAccent(c), 0, THEMES.length - 1);
        radius = clamp(Prefs.getRadius(c), 0, 2);
        aurora = Prefs.getAurora(c);
        auroraLevel = clamp(Prefs.getAuroraLevel(c), 0, 2);
        grid = Prefs.getGrid(c);
        glow = Prefs.getGlow(c);
        rule = Prefs.getRule(c);
        density = clamp(Prefs.getDensity(c), 0, 2);
        font = clamp(Prefs.getFont(c), 0, 2);
        anim = Prefs.getAnim(c);
        drawerW = clamp(Prefs.getDrawerWidth(c), 0, 1);
        GRAD = THEMES[accent];
        A1 = GRAD[0];
        A2 = GRAD[1];
        A3 = GRAD[2];
        GRAD_SOFT = new int[]{soft(GRAD[0]), soft(GRAD[1]), soft(GRAD[2])};
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static int soft(int c) {
        return Color.argb(0x33, Color.red(c), Color.green(c), Color.blue(c));
    }

    static int alpha(int c, int a) {
        return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c));
    }

    static int dp(int v) {
        return (int) (v * D + 0.5f);
    }

    /** 圆角档位：0 小 / 1 中 / 2 大，返回 px 半径 */
    static int r(int v) {
        float s = radius == 0 ? 0.62f : (radius == 2 ? 1.45f : 1f);
        return dp(Math.round(v * s));
    }

    /** 布局密度：0 紧凑 / 1 标准 / 2 宽松，返回 px 间距 */
    static int pad(int v) {
        float s = density == 0 ? 0.72f : (density == 2 ? 1.32f : 1f);
        return dp(Math.round(v * s));
    }

    /** 字号档位：0 小 / 1 中 / 2 大，返回 sp */
    static int sp(int v) {
        float s = font == 0 ? 0.88f : (font == 2 ? 1.16f : 1f);
        return Math.round(v * s);
    }

    /** 极光强度倍率：0 弱 / 1 中 / 2 强 */
    static float aura() {
        return auroraLevel == 0 ? 0.45f : (auroraLevel == 2 ? 1.7f : 1f);
    }

    /** 抽屉宽度（px） */
    static int panelWidth() {
        return dp(drawerW == 1 ? 348 : 330);
    }

    /** 动效时长；关掉动效时返回 0 */
    static long ms(long base) {
        return anim ? base : 0L;
    }

    // ---------------- 基础 Drawable ----------------

    static GradientDrawable grad(int[] colors, float radiusPx) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable solid(int color, float radiusPx, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    /** 主按钮下方的柔光 */
    static Drawable glowUnder() {
        return grad(GRAD_SOFT, r(30));
    }

    static Drawable valuePill() {
        return solid(alpha(A1, 0x1A), r(9), alpha(A1, 0x33));
    }

    static LayerDrawable seekTrack() {
        GradientDrawable track = solid(0xFF1B2338, r(3), 0);
        GradientDrawable fill = grad(GRAD, r(3));
        ClipDrawable clip = new ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{track, clip});
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        return ld;
    }

    static Drawable seekThumb() {
        GradientDrawable t = oval(TEXT);
        t.setSize(dp(14), dp(14));
        t.setStroke(dp(2), A1);
        return t;
    }

    /** 分段控件底槽：各材质下都保持低对比，选中态由渐变滑块承担 */
    static Drawable segBg() {
        return solid(alpha(INNER, material == MAT_LINE ? 0x20 : 0xCC), r(14), STROKE);
    }

    // ---------------- 材质卡片 ----------------

    /** 当前材质的卡片背景（卡片 / 抽屉行 / 弹窗统一走这里） */
    static Drawable cardBg() {
        return cardBg(material);
    }

    static Drawable cardBg(int m) {
        float rad = r(20);
        switch (m) {
            case MAT_FROST: {
                // 半透明深色渐变 + 左上高光 + 细描边，模拟磨砂玻璃
                GradientDrawable base = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{0xE6222C46, 0xCC101828});
                base.setCornerRadius(rad);
                base.setStroke(dp(1), 0x33FFFFFF);
                GradientDrawable gloss = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{0x18FFFFFF, 0x00FFFFFF});
                gloss.setCornerRadius(rad);
                LayerDrawable ld = new LayerDrawable(new Drawable[]{base, gloss});
                ld.setLayerInset(1, dp(1), dp(1), dp(1), dp(1));
                return ld;
            }
            case MAT_GLASS:
                return solid(0xE6141C2E, rad, STROKE);
            case MAT_SOLID:
                return solid(0xFF151C2C, rad, 0xFF1C2740);
            case MAT_LINE: {
                GradientDrawable g = solid(0x120A1020, rad, alpha(A1, 0x80));
                g.setStroke(dp(1), alpha(A1, 0x80));
                return g;
            }
            case MAT_NEON: {
                Drawable glow = grad(GRAD_SOFT, rad);
                GradientDrawable face = solid(0xE60E1424, rad, alpha(A1, 0xB3));
                LayerDrawable ld = new LayerDrawable(new Drawable[]{glow, face});
                ld.setLayerInset(1, dp(1), dp(1), dp(1), dp(1));
                return ld;
            }
            default:
                return cardBg(MAT_FROST);
        }
    }

    /** 抽屉面板：左侧圆角，底色/描边跟随材质 */
    static Drawable panelBg() {
        float rad = r(24);
        GradientDrawable g;
        if (material == MAT_FROST) {
            g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xF61C2438, 0xF60C1220});
            g.setStroke(dp(1), 0x33FFFFFF);
        } else if (material == MAT_LINE) {
            g = solid(0xF0080C18, 0, alpha(A1, 0x80));
            g.setStroke(dp(1), alpha(A1, 0x80));
        } else if (material == MAT_NEON) {
            g = solid(0xF60C1220, 0, alpha(A1, 0xB3));
            g.setStroke(dp(1), alpha(A1, 0xB3));
        } else if (material == MAT_SOLID) {
            g = solid(0xFF151C2C, 0, 0xFF1C2740);
        } else {
            g = solid(0xF6141C2E, 0, STROKE);
        }
        g.setCornerRadii(new float[]{rad, rad, 0, 0, 0, 0, rad, rad});
        return g;
    }

    /** 材质选项小预览块；线框/霓虹的描边压淡，避免与选中环混淆 */
    static Drawable materialSwatch(int m) {
        if (m == MAT_LINE) {
            return solid(0x120A1020, r(14), alpha(A1, 0x45));
        }
        if (m == MAT_NEON) {
            Drawable glow = grad(GRAD_SOFT, r(14));
            GradientDrawable face = solid(0xE60E1424, r(14), alpha(A1, 0x55));
            LayerDrawable ld = new LayerDrawable(new Drawable[]{glow, face});
            ld.setLayerInset(1, dp(1), dp(1), dp(1), dp(1));
            return ld;
        }
        return cardBg(m).mutate();
    }

    /** 强调色选项小圆点 */
    static Drawable accentSwatch(int idx) {
        GradientDrawable g = grad(THEMES[idx], r(11));
        g.setStroke(dp(1), 0x33FFFFFF);
        return g;
    }

    static Drawable selectedSwatch(Drawable inner, boolean on) {
        GradientDrawable ring = solid(0x00000000, r(14), on ? A1 : STROKE);
        ring.setStroke(dp(on ? 2 : 1), on ? A1 : STROKE);
        return new LayerDrawable(new Drawable[]{inner, ring});
    }

    // ---------------- 极光背景 ----------------

    static final class Backdrop extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Backdrop(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            cv.drawColor(BG_DEEP);
            if (aurora) {
                float k = aura();
                float r = Math.max(w, h) * 0.78f;
                radial(cv, w * 0.10f, h * 0.02f, r, alpha(A1, (int) (0x30 * k)));
                radial(cv, w * 0.98f, h * 0.38f, r * 0.82f, alpha(A2, (int) (0x26 * k)));
                radial(cv, w * 0.42f, h * 1.02f, r * 0.70f, alpha(A3, (int) (0x18 * k)));
            }
            p.setShader(null);
            if (grid) {
                p.setColor(0x08FFFFFF);
                p.setStrokeWidth(1f);
                int step = dp(26);
                for (int x = 0; x < w; x += step) cv.drawLine(x, 0, x, h, p);
                for (int y = 0; y < h; y += step) cv.drawLine(0, y, w, y, p);
            }
            p.setShader(new LinearGradient(0, h * 0.55f, 0, h,
                    0x00000000, BG_DEEP, Shader.TileMode.CLAMP));
            cv.drawRect(0, h * 0.55f, w, h, p);
            p.setShader(null);
        }

        private void radial(Canvas cv, float cx, float cy, float r, int color) {
            p.setShader(new RadialGradient(cx, cy, r,
                    new int[]{color, 0x00000000}, null, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, r, p);
            p.setShader(null);
        }
    }

    // ---------------- 抽屉 ----------------

    interface OnDismiss {
        void onDismiss();
    }

    /** 右侧滑出抽屉：遮罩 + 面板 + 标题栏 + 可滚动内容，位移动画纯 framework 实现 */
    static final class Drawer extends FrameLayout {
        private final View shade;
        private final LinearLayout panel;
        private final TextView title;
        private final LinearLayout body;
        private boolean open;
        private OnDismiss cb;

        Drawer(Context c) {
            super(c);
            setVisibility(GONE);
            shade = new View(c);
            shade.setBackgroundColor(0xB0040710);
            shade.setAlpha(0f);
            addView(shade, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            shade.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismiss();
                }
            });

            panel = new LinearLayout(c);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackground(panelBg());
            panel.setPadding(pad(18), pad(16), pad(18), pad(24));
            LayoutParams plp = new LayoutParams(panelWidth(), LayoutParams.MATCH_PARENT, Gravity.END);
            panel.setLayoutParams(plp);
            addView(panel);

            LinearLayout head = new LinearLayout(c);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            panel.addView(head, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(40)));

            title = new TextView(c);
            title.setTextSize(sp(17));
            title.setTextColor(TEXT);
            title.setLetterSpacing(0.05f);
            head.addView(title, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button close = new Button(c);
            close.setText("×");
            close.setTextSize(18);
            close.setAllCaps(false);
            close.setPadding(0, 0, 0, 0);
            close.setBackground(solid(0x00000000, r(18), STROKE));
            close.setTextColor(SUB);
            head.addView(close, new LinearLayout.LayoutParams(dp(36), dp(36)));
            close.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismiss();
                }
            });

            if (rule) {
                View ruleLine = new View(c);
                ruleLine.setBackground(grad(GRAD, r(1)));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(2));
                rlp.topMargin = pad(12);
                panel.addView(ruleLine, rlp);
            }

            ScrollView sv = new ScrollView(c);
            sv.setVerticalScrollBarEnabled(false);
            sv.setFillViewport(true);
            body = new LinearLayout(c);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(0, dp(14), 0, dp(12));
            sv.addView(body, new ScrollView.LayoutParams(
                    ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
            panel.addView(sv, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        void setTitle(String s) {
            title.setText(s);
        }

        void addContent(View v) {
            body.addView(v);
        }

        void clearContent() {
            body.removeAllViews();
        }

        /** 内容容器，供需要 LinearLayout 的控件工厂使用 */
        LinearLayout body() {
            return body;
        }

        void setOnDismiss(OnDismiss c) {
            cb = c;
        }

        boolean isOpen() {
            return open;
        }

        void show() {
            setVisibility(VISIBLE);
            open = true;
            shade.animate().alpha(1f).setDuration(ms(220)).start();
            float w = panel.getWidth() > 0 ? panel.getWidth() : panelWidth();
            panel.setTranslationX(anim ? w : 0f);
            panel.animate().translationX(0f).setDuration(ms(280))
                    .setInterpolator(new DecelerateInterpolator()).start();
        }

        void dismiss() {
            if (!open) return;
            open = false;
            shade.animate().alpha(0f).setDuration(ms(200)).start();
            float w = panel.getWidth() > 0 ? panel.getWidth() : panelWidth();
            panel.animate().translationX(w).setDuration(ms(240))
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            setVisibility(GONE);
                            if (cb != null) cb.onDismiss();
                        }
                    }).start();
        }
    }

    // ---------------- 主界面入口按钮 ----------------

    /** 渐变小条 + 短标签，无任何解释性文字 */
    static LinearLayout entry(Context c, String text, View.OnClickListener l) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackground(cardBg());
        box.setPadding(dp(6), dp(14), dp(6), dp(12));

        View bar = new View(c);
        bar.setBackground(grad(GRAD, r(2)));
        box.addView(bar, new LinearLayout.LayoutParams(dp(22), dp(4)));

        TextView tv = new TextView(c);
        tv.setText(text);
        tv.setTextSize(sp(12));
        tv.setTextColor(TEXT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = pad(11);
        box.addView(tv, lp);
        box.setOnClickListener(l);
        return box;
    }

    // ---------------- 分段控件 ----------------

    interface OnSelect {
        void onSelect(int index);
    }

    static final class SegBar extends LinearLayout {
        private final Button[] items;
        private int selected = -1;

        SegBar(Context c, String[] labels, int heightPx, final OnSelect cb) {
            super(c);
            setOrientation(HORIZONTAL);
            setBackground(segBg());
            setPadding(dp(4), dp(4), dp(4), dp(4));
            items = new Button[labels.length];
            for (int i = 0; i < labels.length; i++) {
                final int idx = i;
                Button b = new Button(c);
                b.setText(labels[i]);
                b.setAllCaps(false);
                b.setTextSize(sp(11));
                b.setPadding(0, 0, 0, 0);
                b.setBackground(new GradientDrawable());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, heightPx, 1f);
                if (i > 0) lp.leftMargin = dp(3);
                addView(b, lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        setSelected(idx);
                        if (cb != null) cb.onSelect(idx);
                    }
                });
                items[i] = b;
            }
        }

        void setSelected(int idx) {
            selected = idx;
            for (int i = 0; i < items.length; i++) {
                boolean on = i == idx;
                GradientDrawable g;
                if (on) {
                    g = grad(GRAD, r(10));
                    g.setStroke(0, Color.TRANSPARENT);
                } else {
                    g = solid(0x00000000, r(10), 0);
                }
                items[i].setBackground(g);
                items[i].setTextColor(on ? Color.WHITE : SUB);
            }
        }

        int selected() {
            return selected;
        }
    }

    /** 抽屉内一行：左短标签 + 右分段控件 */
    static SegBar optionRow(LinearLayout parent, String label, String[] values,
                            int heightPx, OnSelect cb) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, rowLp());

        TextView tv = new TextView(parent.getContext());
        tv.setText(label);
        tv.setTextSize(sp(13));
        tv.setTextColor(TEXT);
        row.addView(tv, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        SegBar seg = new SegBar(parent.getContext(), values, heightPx, cb);
        row.addView(seg, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.55f));
        return seg;
    }

    /** 抽屉内一行：左短标签 + 右侧自定义控件 */
    static LinearLayout row(LinearLayout parent, String label) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, rowLp());

        TextView tv = new TextView(parent.getContext());
        tv.setText(label);
        tv.setTextSize(sp(13));
        tv.setTextColor(TEXT);
        row.addView(tv, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    static LinearLayout.LayoutParams rowLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = pad(14);
        return lp;
    }

    /** 抽屉内分组：渐变小竖条 + 短标题 + 细线（短词，不含解释句） */
    static void group(LinearLayout parent, String text) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = pad(20);
        parent.addView(row, lp);

        View bar = new View(parent.getContext());
        bar.setBackground(grad(GRAD, r(2)));
        row.addView(bar, new LinearLayout.LayoutParams(dp(3), dp(12)));

        TextView tv = new TextView(parent.getContext());
        tv.setText(text);
        tv.setTextSize(sp(11));
        tv.setTextColor(SUB);
        tv.setLetterSpacing(0.10f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = pad(8);
        row.addView(tv, tlp);

        if (rule) {
            TextView mark = new TextView(parent.getContext());
            mark.setText("·");
            mark.setTextSize(sp(13));
            mark.setTextColor(MUTED);
            row.addView(mark);
        }
    }

    // ---------------- 模式卡片 ----------------

    static LinearLayout modeCard(Context c, String num, String name, String en) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(cardBg());
        box.setPadding(dp(10), dp(9), dp(8), dp(9));

        TextView n = new TextView(c);
        n.setText(num);
        n.setTextSize(sp(9));
        n.setTextColor(MUTED);
        n.setLetterSpacing(0.12f);
        box.addView(n);

        TextView t = new TextView(c);
        t.setText(name);
        t.setTextSize(sp(12));
        t.setTextColor(TEXT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        box.addView(t, lp);

        TextView e = new TextView(c);
        e.setText(en);
        e.setTextSize(sp(9));
        e.setTextColor(MUTED);
        e.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.topMargin = dp(2);
        box.addView(e, elp);
        return box;
    }

    static void paintMode(LinearLayout card, boolean on) {
        if (card == null) return;
        if (on) {
            GradientDrawable g = grad(GRAD_SOFT, r(14));
            g.setStroke(dp(1), A1);
            card.setBackground(g);
        } else {
            card.setBackground(cardBg());
        }
        ((TextView) card.getChildAt(0)).setTextColor(on ? A3 : MUTED);
        ((TextView) card.getChildAt(1)).setTextColor(on ? Color.WHITE : TEXT);
        ((TextView) card.getChildAt(2)).setTextColor(on ? SUB : MUTED);
    }

    // ---------------- 状态行 ----------------

    static final class StatusRow extends LinearLayout {
        private final GradientDrawable dot;
        final TextView name;
        private final TextView mark;

        StatusRow(Context c, String text, View.OnClickListener l) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(pad(12), pad(11), pad(12), pad(11));
            setBackground(cardBg());

            dot = oval(MUTED);
            View dv = new View(c);
            dv.setBackground(dot);
            addView(dv, new LinearLayout.LayoutParams(dp(8), dp(8)));

            name = new TextView(c);
            name.setText(text);
            name.setTextSize(sp(13));
            name.setTextColor(SUB);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nlp.leftMargin = dp(12);
            addView(name, nlp);

            mark = new TextView(c);
            mark.setText("›");
            mark.setTextSize(16);
            mark.setTextColor(MUTED);
            addView(mark);
            setOnClickListener(l);
        }

        void apply(boolean ok, boolean required) {
            dot.setColor(ok ? OK : (required ? BAD : WARN));
            name.setTextColor(ok ? TEXT : SUB);
            mark.setText(ok ? "✓" : "›");
            mark.setTextColor(ok ? OK : MUTED);
        }
    }
}
