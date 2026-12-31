package com.motioncue.dots;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Equili 1.2 · Aurora UI 控制面板（抽屉版）。
 *
 * 主界面只留：品牌栏 / 实时预览 / 主开关 / 五个抽屉入口 / 版本行，
 * 不含任何解释性文字。模式、外观、智能、状态、界面设置、帮助全部收进右侧抽屉；
 * 材质、强调色、圆角、极光背景、语言在「界面」抽屉里切换并持久化。
 * 核心业务逻辑（权限、服务启停、参数读写、悬浮层刷新）与 1.2 原版一致。
 */
public class MainActivity extends Activity implements SensorEventListener {

    private static final int REQ_NOTIF = 101;
    private static final int REQ_PICK = 102;

    private static final int D_MODE = 0;
    private static final int D_LOOK = 1;
    private static final int D_SMART = 2;
    private static final int D_STATUS = 3;
    private static final int D_UI = 4;
    private static final int D_HELP = 5;

    private static final String FEEDBACK_MAIL = "154860285@qq.com";
    private static final String SPONSOR_URL =
            "https://afdian.com/u/a25fc462fb7911f1b52652540083324c";

    private PreviewView preview;
    private Button primaryBtn;
    private View primaryGlow;
    private View primaryDot;
    private Ui.Drawer drawer;
    private AlertDialog picker;

    private final LinearLayout[] modeCards = new LinearLayout[6];
    private static final int[] MODE_VALUES = {
            Prefs.MODE_EDGE, Prefs.MODE_COPY, Prefs.MODE_FOLLOW,
            Prefs.MODE_TRAIL, Prefs.MODE_SPREAD, Prefs.MODE_VMC};
    private static final String[] MODE_KEYS = {
            "m_edge", "m_copy", "m_follow", "m_trail", "m_spread", "m_vmc"};
    private static final String[] MODE_EN = {
            "EDGE", "COPY", "FOLLOW", "TRAIL", "SPREAD", "DRIFT"};

    private final Ui.StatusRow[] statusRows = new Ui.StatusRow[4];
    private SensorManager sensorManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.apply(this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG_DEEP);
        root.addView(new Ui.Backdrop(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.pad(20), Ui.pad(32), Ui.pad(20), Ui.pad(36));
        scroll.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildHeader(content);
        buildPreview(content);
        buildPrimary(content);
        buildEntries(content);
        buildFooter(content);

        drawer = new Ui.Drawer(this);
        root.addView(drawer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        refreshAll();
    }

    // ============================================================ 主界面：头部

    private void buildHeader(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(row, matchWrap());

        FrameLayout badge = new FrameLayout(this);
        GradientDrawable ring = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, Ui.GRAD);
        ring.setShape(GradientDrawable.OVAL);
        ring.setCornerRadius(Ui.dp(22));
        badge.setBackground(ring);
        if (Build.VERSION.SDK_INT >= 21) badge.setElevation(Ui.dp(8));
        View core = new View(this);
        core.setBackground(Ui.oval(0xFFF2F5FF));
        badge.addView(core, new FrameLayout.LayoutParams(Ui.dp(12), Ui.dp(12), Gravity.CENTER));
        row.addView(badge, new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44)));

        TextView title = new TextView(this);
        title.setText("Equili");
        title.setTextSize(Ui.sp(27));
        title.setTextColor(Ui.TEXT);
        title.setLetterSpacing(0.045f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(13);
        row.addView(title, tlp);

        Button help = new Button(this);
        help.setText("?");
        help.setTextSize(15);
        help.setAllCaps(false);
        help.setPadding(0, 0, 0, 0);
        help.setBackground(Ui.cardBg());
        help.setTextColor(Ui.SUB);
        row.addView(help, new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38)));
        help.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawer(D_HELP);
            }
        });
    }

    // ============================================================ 主界面：预览

    private void buildPreview(LinearLayout root) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.cardBg());
        card.setPadding(Ui.pad(12), Ui.pad(12), Ui.pad(12), Ui.pad(12));
        if (Build.VERSION.SDK_INT >= 21) card.setElevation(Ui.dp(8));
        LinearLayout.LayoutParams clp = matchWrap();
        clp.topMargin = Ui.pad(22);
        root.addView(card, clp);

        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(Ui.solid(0xFF080C18, Ui.r(14), Ui.STROKE));
        if (Build.VERSION.SDK_INT >= 21) wrap.setClipToOutline(true);
        card.addView(wrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.pad(196)));

        preview = new PreviewView(this);
        wrap.addView(preview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addCorner(wrap, Gravity.TOP | Gravity.LEFT);
        addCorner(wrap, Gravity.TOP | Gravity.RIGHT);
        addCorner(wrap, Gravity.BOTTOM | Gravity.LEFT);
        addCorner(wrap, Gravity.BOTTOM | Gravity.RIGHT);

        View line = new View(this);
        line.setBackground(Ui.grad(Ui.GRAD, Ui.r(1)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(2));
        blp.topMargin = Ui.dp(12);
        card.addView(line, blp);
    }

    private void addCorner(FrameLayout wrap, int gravity) {
        View v = new View(this);
        v.setBackgroundColor(Ui.alpha(Ui.A1, 0x55));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(14), 1, gravity);
        if ((gravity & Gravity.LEFT) != 0) lp.leftMargin = Ui.dp(10);
        if ((gravity & Gravity.RIGHT) != 0) lp.rightMargin = Ui.dp(10);
        if ((gravity & Gravity.TOP) != 0) lp.topMargin = Ui.dp(10);
        if ((gravity & Gravity.BOTTOM) != 0) lp.bottomMargin = Ui.dp(10);
        wrap.addView(v, lp);
    }

    // ============================================================ 主界面：主开关

    private void buildPrimary(LinearLayout root) {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout.LayoutParams wlp = matchWrap();
        wlp.topMargin = Ui.pad(20);
        root.addView(wrap, wlp);

        primaryGlow = new View(this);
        primaryGlow.setBackground(Ui.glowUnder());
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(70));
        glp.leftMargin = -Ui.dp(3);
        glp.rightMargin = -Ui.dp(3);
        primaryGlow.setVisibility(Ui.glow ? View.VISIBLE : View.GONE);
        wrap.addView(primaryGlow, glp);

        primaryBtn = new Button(this);
        primaryBtn.setAllCaps(false);
        primaryBtn.setTextSize(Ui.sp(16));
        primaryBtn.setLetterSpacing(0.04f);
        wrap.addView(primaryBtn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(58)));
        primaryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isRunning()) {
                    Intent i = new Intent(MainActivity.this, OverlayService.class);
                    i.setAction(OverlayService.ACTION_STOP);
                    startService(i);
                    toast(L.t(MainActivity.this, "stopped"));
                    primaryBtn.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            updatePrimary();
                        }
                    }, 300);
                } else {
                    startCue();
                }
            }
        });

        primaryDot = new View(this);
        primaryDot.setBackground(Ui.oval(Ui.MUTED));
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(Ui.dp(9), Ui.dp(9),
                Gravity.START | Gravity.CENTER_VERTICAL);
        dlp.leftMargin = Ui.dp(22);
        wrap.addView(primaryDot, dlp);
        updatePrimary();
    }

    private boolean isRunning() {
        return OverlayService.instance != null;
    }

    private void updatePrimary() {
        if (primaryBtn == null) return;
        boolean run = isRunning();
        primaryBtn.setText(L.t(this, run ? "stop" : "start"));
        if (run) {
            primaryBtn.setBackground(Ui.solid(0x00101828, Ui.r(29), Ui.A1));
            primaryBtn.setTextColor(Ui.A1);
            primaryGlow.setAlpha(Ui.glow ? 0.22f : 0f);
        } else {
            primaryBtn.setBackground(Ui.grad(Ui.GRAD, Ui.r(29)));
            primaryBtn.setTextColor(Color.WHITE);
            primaryGlow.setAlpha(Ui.glow ? 1f : 0f);
        }
        ((GradientDrawable) primaryDot.getBackground()).setColor(run ? Ui.OK : Ui.MUTED);
    }

    // ============================================================ 主界面：抽屉入口

    private void buildEntries(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = matchWrap();
        rlp.topMargin = Ui.pad(22);
        root.addView(row, rlp);

        final int[] which = {D_MODE, D_LOOK, D_SMART, D_UI, D_STATUS};
        String[] labels = {
                L.t(this, "d_mode"), L.t(this, "d_look"), L.t(this, "d_smart"),
                L.t(this, "d_ui"), L.t(this, "d_status")};
        for (int i = 0; i < which.length; i++) {
            final int w = which[i];
            LinearLayout e = Ui.entry(this, labels[i], new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDrawer(w);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.pad(74), 1f);
            if (i > 0) lp.leftMargin = Ui.dp(6);
            row.addView(e, lp);
        }
    }

    private void buildFooter(LinearLayout root) {
        TextView ver = new TextView(this);
        ver.setText("Equili 1.2 · Aurora UI");
        ver.setTextSize(Ui.sp(10));
        ver.setGravity(Gravity.CENTER);
        ver.setTextColor(Ui.MUTED);
        ver.setLetterSpacing(0.10f);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = Ui.pad(26);
        root.addView(ver, lp);
    }

    // ============================================================ 抽屉调度

    private void openDrawer(int which) {
        drawer.clearContent();
        switch (which) {
            case D_MODE:
                drawer.setTitle(L.t(this, "d_mode"));
                buildModeDrawer(drawer);
                break;
            case D_LOOK:
                drawer.setTitle(L.t(this, "d_look"));
                buildLookDrawer(drawer);
                break;
            case D_SMART:
                drawer.setTitle(L.t(this, "d_smart"));
                buildSmartDrawer(drawer);
                break;
            case D_STATUS:
                drawer.setTitle(L.t(this, "d_status"));
                buildStatusDrawer(drawer);
                break;
            case D_UI:
                drawer.setTitle(L.t(this, "d_ui"));
                buildUiDrawer(drawer);
                break;
            case D_HELP:
                drawer.setTitle(L.t(this, "help"));
                buildHelpDrawer(drawer);
                break;
            default:
                return;
        }
        drawer.show();
    }

    private void add(View v) {
        drawer.addContent(v);
    }

    /** 视觉设置变更后重建界面（与语言切换走同一条路径） */
    private void retheme() {
        Ui.apply(this);
        recreate();
    }

    // ============================================================ 抽屉：模式

    private void buildModeDrawer(Ui.Drawer d) {
        String[] nums = {"01", "02", "03", "04", "05", "06"};
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = matchWrap();
            if (r == 1) rlp.topMargin = Ui.dp(8);
            add(row);
            for (int c = 0; c < 3; c++) {
                final int idx = r * 3 + c;
                LinearLayout item = Ui.modeCard(this, nums[idx],
                        L.t(this, MODE_KEYS[idx]), MODE_EN[idx]);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                        0, Ui.dp(76), 1f);
                if (c > 0) ilp.leftMargin = Ui.dp(8);
                row.addView(item, ilp);
                item.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setMode(MainActivity.this, MODE_VALUES[idx]);
                        refreshModeButtons();
                        applyLive();
                    }
                });
                modeCards[idx] = item;
            }
        }
        refreshModeButtons();
    }

    private void refreshModeButtons() {
        int cur = Prefs.getMode(this);
        for (int i = 0; i < MODE_VALUES.length; i++) {
            Ui.paintMode(modeCards[i], cur == MODE_VALUES[i]);
        }
    }

    // ============================================================ 抽屉：外观

    private void buildLookDrawer(Ui.Drawer d) {
        slider("dots", 8, 24, Prefs.getCount(this), "%d", new IntSetter() {
            @Override
            public void set(int v) {
                Prefs.setCount(MainActivity.this, v);
                applyLive();
            }
        }, 1f);

        slider("size", 60, 220, (int) (Prefs.getScale(this) * 100), "%d%%", new IntSetter() {
            @Override
            public void set(int v) {
                Prefs.setScale(MainActivity.this, v / 100f);
                applyLive();
            }
        }, 1f);

        slider("opacity", 30, 255, Prefs.getAlpha(this), "%d%%", new IntSetter() {
            @Override
            public void set(int v) {
                Prefs.setAlpha(MainActivity.this, v);
                applyLive();
            }
        }, 100f / 255f);

        slider("distance", 30, 200, (int) (Prefs.getDistance(this) * 100), "%d%%",
                new IntSetter() {
                    @Override
                    public void set(int v) {
                        Prefs.setDistance(MainActivity.this, v / 100f);
                        applyLive();
                    }
                }, 1f);

        final Ui.SegBar colorSeg = Ui.optionRow(drawerBody(), L.t(this, "colors"),
                new String[]{L.t(this, "c_dual"), L.t(this, "c_white"), L.t(this, "c_black")},
                Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.setStyle(MainActivity.this,
                                new int[]{Prefs.STYLE_DUAL, Prefs.STYLE_WHITE,
                                        Prefs.STYLE_BLACK}[index]);
                        applyLive();
                    }
                });
        int style = Prefs.getStyle(this);
        colorSeg.setSelected(style == Prefs.STYLE_DUAL ? 0
                : (style == Prefs.STYLE_WHITE ? 1 : 2));

        final Ui.SegBar sensSeg = Ui.optionRow(drawerBody(), L.t(this, "response"),
                new String[]{L.t(this, "r_smooth"), L.t(this, "r_fast")},
                Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.setSmooth(MainActivity.this, index == 0);
                        applyLive();
                    }
                });
        sensSeg.setSelected(Prefs.getSmooth(this) ? 0 : 1);

        final Ui.SegBar resSeg = Ui.optionRow(drawerBody(), L.t(this, "icon"),
                new String[]{"32", "64", "128"}, Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        final int[] vals = {32, 64, 128};
                        Prefs.setImgRes(MainActivity.this, vals[index]);
                        applyLive();
                    }
                });
        int res = Prefs.getImgRes(this);
        resSeg.setSelected(res == 32 ? 0 : (res == 64 ? 1 : 2));

        Button change = textButton(L.t(this, "change_img"));
        change.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showImagePicker();
            }
        });
    }

    /** 抽屉内容容器（供 Ui.optionRow 等需要 LinearLayout 的工厂使用） */
    private LinearLayout drawerBody() {
        return drawer.body();
    }

    // ============================================================ 抽屉：智能

    private void buildSmartDrawer(Ui.Drawer d) {
        addSwitch(L.t(this, "sw_wrist"), Prefs.getWristFilter(this), new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.setWristFilter(MainActivity.this, v);
                applyLive();
            }
        });
        addSwitch(L.t(this, "sw_stop"), Prefs.getStopHide(this), new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.setStopHide(MainActivity.this, v);
                applyLive();
            }
        });
    }

    private void addSwitch(String title, boolean value, final BoolSetter cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.cardBg());
        row.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(12), Ui.dp(12));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = Ui.dp(8);
        add(row);

        View icon = new View(this);
        icon.setBackground(Ui.oval(Ui.alpha(Ui.A3, 0x1A)));
        ((GradientDrawable) icon.getBackground()).setStroke(Ui.dp(1), Ui.alpha(Ui.A3, 0x55));
        row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(Ui.sp(13));
        tv.setTextColor(Ui.TEXT);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(12);
        row.addView(tv, tlp);

        final Switch sw = new Switch(this);
        sw.setChecked(value);
        if (Build.VERSION.SDK_INT >= 21) {
            if (sw.getThumbDrawable() != null) sw.getThumbDrawable().setTint(Ui.A1);
            if (sw.getTrackDrawable() != null) sw.getTrackDrawable().setTint(0x40FFFFFF);
        }
        row.addView(sw, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                cb.set(checked);
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.toggle();
            }
        });
    }

    // ============================================================ 抽屉：状态

    private void buildStatusDrawer(Ui.Drawer d) {
        statusRows[0] = addStatus(L.t(this, "p_overlay"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openOverlayPermission();
            }
        });
        statusRows[1] = addStatus(L.t(this, "p_notif"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                            REQ_NOTIF);
                }
            }
        });
        statusRows[2] = addStatus(L.t(this, "p_battery"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestIgnoreBattery();
            }
        });
        statusRows[3] = addStatus(L.t(this, "sensor"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAppDetails();
            }
        });
        refreshStatus();
    }

    private Ui.StatusRow addStatus(String text, View.OnClickListener l) {
        Ui.StatusRow row = new Ui.StatusRow(this, text, l);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = Ui.dp(8);
        add(row);
        return row;
    }

    // ============================================================ 抽屉：界面设置

    private void buildUiDrawer(Ui.Drawer d) {
        LinearLayout body = drawerBody();

        // ---------------- 方案 ----------------
        Ui.group(body, L.t(this, "g_preset"));
        final Ui.SegBar presetSeg = Ui.optionRow(body, L.t(this, "preset"),
                new String[]{L.t(this, "preset_0"), L.t(this, "preset_1"),
                        L.t(this, "preset_2")},
                Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.applyPreset(MainActivity.this, index);
                        retheme();
                    }
                });
        int preset = Prefs.getPreset(this);
        presetSeg.setSelected(preset < 0 ? -1 : preset);

        Button reset = textButton(L.t(this, "reset"));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.resetUi(MainActivity.this);
                retheme();
            }
        });

        // ---------------- 外观 ----------------
        Ui.group(body, L.t(this, "g_surface"));
        String[] matKeys = {"mat_frost", "mat_glass", "mat_solid", "mat_line", "mat_neon"};
        LinearLayout mats = new LinearLayout(this);
        mats.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mlp = matchWrap();
        mlp.topMargin = Ui.pad(10);
        add(mats);
        for (int i = 0; i < Ui.MAT_COUNT; i++) {
            final int m = i;
            Button b = new Button(this);
            b.setText(L.t(this, matKeys[i]));
            b.setAllCaps(false);
            b.setTextSize(Ui.sp(10));
            b.setTextColor(m == Ui.material ? Ui.TEXT : Ui.SUB);
            b.setBackground(Ui.selectedSwatch(Ui.materialSwatch(m), m == Ui.material));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(52), 1f);
            if (i > 0) lp.leftMargin = Ui.dp(5);
            mats.addView(b, lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.markCustom(MainActivity.this);
                    Prefs.setMaterial(MainActivity.this, m);
                    retheme();
                }
            });
        }

        Ui.row(body, L.t(this, "accent"));
        LinearLayout accents = new LinearLayout(this);
        accents.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = matchWrap();
        alp.topMargin = Ui.pad(10);
        add(accents);
        for (int i = 0; i < Ui.THEMES.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setBackground(Ui.selectedSwatch(Ui.accentSwatch(idx), idx == Ui.accent));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(38), 1f);
            if (i > 0) lp.leftMargin = Ui.dp(8);
            accents.addView(b, lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.markCustom(MainActivity.this);
                    Prefs.setAccent(MainActivity.this, idx);
                    retheme();
                }
            });
        }

        final Ui.SegBar radiusSeg = Ui.optionRow(body, L.t(this, "corner"),
                new String[]{"S", "M", "L"}, Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.markCustom(MainActivity.this);
                        Prefs.setRadius(MainActivity.this, index);
                        retheme();
                    }
                });
        radiusSeg.setSelected(Ui.radius);

        drawerSwitch("glow", Ui.glow, new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.markCustom(MainActivity.this);
                Prefs.setGlow(MainActivity.this, v);
                retheme();
            }
        });
        drawerSwitch("rule", Ui.rule, new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.markCustom(MainActivity.this);
                Prefs.setRule(MainActivity.this, v);
                retheme();
            }
        });

        // ---------------- 背景 ----------------
        Ui.group(body, L.t(this, "g_backdrop"));
        drawerSwitch("aurora", Ui.aurora, new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.markCustom(MainActivity.this);
                Prefs.setAurora(MainActivity.this, v);
                retheme();
            }
        });
        final Ui.SegBar levelSeg = Ui.optionRow(body, L.t(this, "level"),
                new String[]{"S", "M", "L"}, Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.markCustom(MainActivity.this);
                        Prefs.setAuroraLevel(MainActivity.this, index);
                        retheme();
                    }
                });
        levelSeg.setSelected(Ui.auroraLevel);
        drawerSwitch("grid", Ui.grid, new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.markCustom(MainActivity.this);
                Prefs.setGrid(MainActivity.this, v);
                retheme();
            }
        });

        // ---------------- 布局 ----------------
        Ui.group(body, L.t(this, "g_layout"));
        final Ui.SegBar densitySeg = Ui.optionRow(body, L.t(this, "density"),
                new String[]{"S", "M", "L"}, Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.markCustom(MainActivity.this);
                        Prefs.setDensity(MainActivity.this, index);
                        retheme();
                    }
                });
        densitySeg.setSelected(Ui.density);

        final Ui.SegBar fontSeg = Ui.optionRow(body, L.t(this, "font"),
                new String[]{"S", "M", "L"}, Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.markCustom(MainActivity.this);
                        Prefs.setFont(MainActivity.this, index);
                        retheme();
                    }
                });
        fontSeg.setSelected(Ui.font);

        final Ui.SegBar widthSeg = Ui.optionRow(body, L.t(this, "width"),
                new String[]{L.t(this, "w_normal"), L.t(this, "w_wide")},
                Ui.dp(32), new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.markCustom(MainActivity.this);
                        Prefs.setDrawerWidth(MainActivity.this, index);
                        retheme();
                    }
                });
        widthSeg.setSelected(Ui.drawerW);

        drawerSwitch("anim", Ui.anim, new BoolSetter() {
            @Override
            public void set(boolean v) {
                Prefs.markCustom(MainActivity.this);
                Prefs.setAnim(MainActivity.this, v);
                retheme();
            }
        });

        // ---------------- 语言 ----------------
        Ui.group(body, L.t(this, "g_lang"));
        final int[] values = {L.ZH, L.EN, L.JA, L.KO};
        final Ui.SegBar langSeg = Ui.optionRow(body, L.t(this, "language"),
                new String[]{"中文", "EN", "日本語", "한국어"}, Ui.dp(32),
                new Ui.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        Prefs.setLang(MainActivity.this, values[index]);
                        recreate();
                    }
                });
        langSeg.setSelected(Prefs.getLang(this));

        // ---------------- 底部 ----------------
        LinearLayout links = new LinearLayout(this);
        links.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams llp = matchWrap();
        llp.topMargin = Ui.pad(24);
        add(links);
        addFooterLink(links, L.t(this, "sponsor"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSponsor();
            }
        });
        addFooterLink(links, L.t(this, "feedback"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent m = new Intent(Intent.ACTION_SENDTO,
                            Uri.parse("mailto:" + FEEDBACK_MAIL));
                    m.putExtra(Intent.EXTRA_SUBJECT, "Equili feedback");
                    startActivity(m);
                } catch (Exception e) {
                    toast(FEEDBACK_MAIL);
                }
            }
        });
    }

    /** 抽屉内开关行：短标签 + Switch，整行可点按 */
    private void drawerSwitch(String key, boolean value, final BoolSetter cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.cardBg());
        row.setPadding(Ui.pad(12), Ui.pad(11), Ui.pad(12), Ui.pad(11));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = Ui.pad(8);
        add(row);

        TextView tv = new TextView(this);
        tv.setText(L.t(this, key));
        tv.setTextSize(Ui.sp(13));
        tv.setTextColor(Ui.TEXT);
        row.addView(tv, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch sw = new Switch(this);
        sw.setChecked(value);
        if (Build.VERSION.SDK_INT >= 21) {
            if (sw.getThumbDrawable() != null) sw.getThumbDrawable().setTint(Ui.A1);
            if (sw.getTrackDrawable() != null) sw.getTrackDrawable().setTint(0x40FFFFFF);
        }
        row.addView(sw, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                cb.set(checked);
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.toggle();
            }
        });
    }

    private void addFooterLink(LinearLayout row, String text, View.OnClickListener l) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(Ui.SUB);
        tv.setBackground(Ui.cardBg());
        tv.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (row.getChildCount() > 0) lp.leftMargin = Ui.dp(8);
        row.addView(tv, lp);
        tv.setOnClickListener(l);
    }

    private void openSponsor() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SPONSOR_URL)));
        } catch (Exception e) {
            toast(SPONSOR_URL);
        }
    }

    // ============================================================ 抽屉：帮助

    private void buildHelpDrawer(Ui.Drawer d) {
        TextView tv = new TextView(this);
        tv.setText(L.t(this, "help_body"));
        tv.setTextSize(Ui.sp(13));
        tv.setTextColor(0xFFD6DAE4);
        tv.setLineSpacing(Ui.dp(5), 1f);
        add(tv);
    }

    // ============================================================ 图片选择

    private File imgDir() {
        File dir = new File(getFilesDir(), "dots");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private List<File> imageFiles() {
        File[] fs = imgDir().listFiles();
        List<File> out = new ArrayList<File>();
        if (fs == null) return out;
        for (File f : fs) {
            String n = f.getName().toLowerCase();
            if (n.endsWith(".png") || n.endsWith(".gif") || n.endsWith(".jpg")
                    || n.endsWith(".jpeg") || n.endsWith(".webp")) {
                out.add(f);
            }
        }
        java.util.Collections.sort(out, new java.util.Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareTo(b.getName());
            }
        });
        return out;
    }

    private void showImagePicker() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.cardBg());
        box.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(10));

        Button addBtn = textButtonInto(box, L.t(this, "add"));
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(i, REQ_PICK);
            }
        });

        Button reset = textButtonInto(box, L.t(this, "reset_img"));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setImg(MainActivity.this, "");
                applyLive();
                if (picker != null) picker.dismiss();
            }
        });

        final List<File> files = imageFiles();
        if (files.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(L.t(this, "empty"));
            empty.setTextColor(Ui.SUB);
            empty.setTextSize(13);
            empty.setPadding(0, Ui.dp(10), 0, Ui.dp(6));
            box.addView(empty);
        } else {
            TextView hint = new TextView(this);
            hint.setText(L.t(this, "del_hint"));
            hint.setTextColor(Ui.MUTED);
            hint.setTextSize(11);
            hint.setPadding(0, Ui.dp(8), 0, Ui.dp(4));
            box.addView(hint);

            for (final File f : files) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(Ui.cardBg());
                row.setPadding(Ui.dp(8), Ui.dp(6), Ui.dp(8), Ui.dp(6));
                LinearLayout.LayoutParams rlp = matchWrap();
                rlp.topMargin = Ui.dp(6);
                box.addView(row, rlp);

                android.widget.ImageView thumb = new android.widget.ImageView(this);
                Bitmap bmp = decodeThumb(f);
                if (bmp != null) thumb.setImageBitmap(bmp);
                thumb.setBackgroundColor(Ui.INNER);
                row.addView(thumb, new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38)));

                TextView name = new TextView(this);
                name.setText(f.getName());
                name.setTextSize(12);
                name.setTextColor(Ui.TEXT);
                name.setPadding(Ui.dp(10), 0, 0, 0);
                row.addView(name, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setImg(MainActivity.this, f.getAbsolutePath());
                        applyLive();
                        if (picker != null) picker.dismiss();
                    }
                });
                row.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        if (f.delete()) {
                            Prefs.setImg(MainActivity.this, "");
                            applyLive();
                            toast(L.t(MainActivity.this, "img_deleted"));
                            if (picker != null) picker.dismiss();
                        }
                        return true;
                    }
                });
            }
        }

        picker = new AlertDialog.Builder(this)
                .setTitle(L.t(this, "icon"))
                .setView(box)
                .setNegativeButton("×", null)
                .create();
        picker.show();
        if (picker.getWindow() != null) {
            picker.getWindow().setBackgroundDrawable(Ui.cardBg());
        }
    }

    private Bitmap decodeThumb(File f) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int scale = 1;
            int big = Math.max(o.outWidth, o.outHeight);
            while (big / scale > 96) scale *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = scale;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Throwable e) {
            return null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != RESULT_OK
                || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        String name = uri.getLastPathSegment();
        String ext = ".png";
        if (name != null) {
            String low = name.toLowerCase();
            if (low.endsWith(".gif")) ext = ".gif";
            else if (low.endsWith(".jpg") || low.endsWith(".jpeg")) ext = ".jpg";
            else if (low.endsWith(".webp")) ext = ".webp";
        }
        File out = new File(imgDir(), "img_" + System.currentTimeMillis() + ext);
        InputStream in = null;
        OutputStream os = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception("no stream");
            os = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            os.flush();
            Prefs.setImg(this, out.getAbsolutePath());
            applyLive();
            toast(L.t(this, "img_added"));
        } catch (Exception e) {
            toast(L.t(this, "img_bad"));
            if (out.exists()) out.delete();
        } finally {
            try {
                if (in != null) in.close();
                if (os != null) os.close();
            } catch (Exception ignored) {
            }
        }
    }

    // ============================================================ 控件工厂

    private interface IntSetter {
        void set(int v);
    }

    private interface BoolSetter {
        void set(boolean v);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** 标签 + 数值胶囊 + 渐变滑条，滑条直接加进当前抽屉内容 */
    private void slider(String key, final int min, int max, int cur,
                        final String fmt, final IntSetter cb, final float unit) {
        LinearLayout body = drawerBody();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = Ui.rowLp();
        body.addView(row, rlp);

        TextView name = new TextView(this);
        name.setText(L.t(this, key));
        name.setTextSize(Ui.sp(13));
        name.setTextColor(Ui.TEXT);
        row.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView value = new TextView(this);
        value.setTextSize(Ui.sp(11));
        value.setTextColor(Ui.A3);
        value.setBackground(Ui.valuePill());
        value.setPadding(Ui.dp(9), Ui.dp(4), Ui.dp(9), Ui.dp(4));
        value.setText(String.format(Locale.US, fmt, Math.round(cur * unit)));
        row.addView(value);

        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, cur - min)));
        bar.setProgressDrawable(Ui.seekTrack());
        bar.setThumb(Ui.seekThumb());
        bar.setPadding(Ui.dp(7), Ui.dp(4), Ui.dp(7), Ui.dp(4));
        LinearLayout.LayoutParams blp = matchWrap();
        blp.topMargin = Ui.dp(8);
        body.addView(bar, blp);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int v = progress + min;
                value.setText(String.format(Locale.US, fmt, Math.round(v * unit)));
                cb.set(v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
    }

    private Button textButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(Ui.sp(13));
        b.setTextColor(Ui.TEXT);
        b.setBackground(Ui.cardBg());
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = Ui.pad(14);
        lp.height = Ui.dp(42);
        add(b);
        return b;
    }

    private Button textButtonInto(LinearLayout parent, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(Ui.TEXT);
        b.setBackground(Ui.cardBg());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(42));
        lp.topMargin = Ui.dp(10);
        parent.addView(b, lp);
        return b;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void applyLive() {
        if (preview != null) preview.loadSettings();
        if (isRunning()) {
            Intent i = new Intent(this, OverlayService.class);
            i.setAction(OverlayService.ACTION_REFRESH);
            startService(i);
        }
    }

    // ============================================================ 生命周期

    @Override
    protected void onResume() {
        super.onResume();
        refreshAll();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onBackPressed() {
        if (drawer != null && drawer.isOpen()) {
            drawer.dismiss();
            return;
        }
        super.onBackPressed();
    }

    private void refreshAll() {
        updatePrimary();
        refreshStatus();
        if (preview != null) preview.loadSettings();
    }

    private void refreshStatus() {
        boolean overlayOk = canOverlay();
        boolean notifOk = true;
        if (Build.VERSION.SDK_INT >= 33) {
            notifOk = checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean batteryOk = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        boolean hasSensor = false;
        SensorManager sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sm != null) {
            hasSensor = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null
                    || sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
        }
        if (statusRows[0] != null) statusRows[0].apply(overlayOk, true);
        if (statusRows[1] != null) statusRows[1].apply(notifOk, false);
        if (statusRows[2] != null) statusRows[2].apply(batteryOk, false);
        if (statusRows[3] != null) statusRows[3].apply(hasSensor, false);
    }

    /** API 21/22 没有 canDrawOverlays，那时悬浮窗由安装时权限保证 */
    private boolean canOverlay() {
        if (Build.VERSION.SDK_INT >= 23) return Settings.canDrawOverlays(this);
        return true;
    }

    private void startCue() {
        if (!canOverlay()) {
            toast(L.t(this, "need_overlay"));
            openOverlayPermission();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        REQ_NOTIF);
            }
        }
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(OverlayService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(i);
        } else {
            startService(i);
        }
        toast(L.t(this, "started"));
        primaryBtn.postDelayed(new Runnable() {
            @Override
            public void run() {
                updatePrimary();
            }
        }, 500);
        moveTaskToBack(true);
    }

    private void openOverlayPermission() {
        if (Build.VERSION.SDK_INT >= 23) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            try {
                startActivity(i);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            }
        }
    }

    private void requestIgnoreBattery() {
        if (Build.VERSION.SDK_INT < 23) return;
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())) {
            toast("OK");
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception ignored) {
                toast("—");
            }
        }
    }

    private void openAppDetails() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            toast("—");
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        // 面板不做信号处理，全部交给悬浮层的 MotionGate
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
