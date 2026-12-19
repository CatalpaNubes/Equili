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
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Equili 控制面板。
 * 只保留必要控件：模式、数量、大小、不透明度、距离、配色、响应、图标、状态、开关。
 */
public class MainActivity extends Activity implements SensorEventListener {

    private static final int REQ_NOTIF = 101;
    private static final int REQ_PICK = 102;

    private static final int COLOR_BG = 0xFF0B0C10;
    private static final int COLOR_CARD = 0xFF15171E;
    private static final int COLOR_TEXT = 0xFFF2F4F8;
    private static final int COLOR_TEXT_SUB = 0xFF8E94A6;
    private static final int COLOR_PRIMARY = 0xFF2F6BFF;
    private static final int COLOR_OK = 0xFF4FD08A;
    private static final int COLOR_BAD = 0xFFFF6B6B;
    private static final int COLOR_WARN = 0xFFFFB020;

    private static final String SPONSOR_URL = "https://afdian.com/u/a25fc462fb7911f1b52652540083324c";
    private static final String FEEDBACK_MAIL = "154860285@qq.com";

    private float d;

    private TextView statusOverlay;
    private TextView statusNotif;
    private TextView statusBattery;
    private TextView statusSensor;

    private PreviewView preview;
    private TextView valueCount;
    private TextView valueScale;
    private TextView valueAlpha;
    private TextView valueDist;
    private TextView modeTitleView;
    private Button styleDual, styleWhite, styleBlack;
    private Button res32, res64, res128;
    private Button sensSmooth, sensFast;
    private AlertDialog picker;

    private final Button[] modeButtons = new Button[6];
    private static final int[] MODE_VALUES = {
            Prefs.MODE_EDGE, Prefs.MODE_COPY, Prefs.MODE_FOLLOW,
            Prefs.MODE_TRAIL, Prefs.MODE_SPREAD, Prefs.MODE_VMC};

    private SensorManager sensorManager;
    private final float[] grav = new float[3];
    private boolean gravInit;
    private long sensorTs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        d = getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(COLOR_BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(px(20), px(36), px(20), px(28));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- 标题 + 帮助 ----------
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(topRow, matchWrap());

        TextView title = new TextView(this);
        title.setText("Equili");
        title.setTextSize(24);
        title.setTextColor(COLOR_TEXT);
        topRow.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button helpBtn = smallButton(topRow, L.t(this, "help"));
        helpBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHelp();
            }
        });

        // ---------- 语言 ----------
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams langLp = matchWrap();
        langLp.topMargin = px(10);
        root.addView(langRow, langLp);

        String[] langNames = {"中文", "EN", "日本語", "한국어"};
        final int[] langValues = {L.ZH, L.EN, L.JA, L.KO};
        int curLang = Prefs.getLang(this);
        for (int i = 0; i < langNames.length; i++) {
            final int lv = langValues[i];
            Button b = new Button(this);
            b.setText(langNames[i]);
            b.setAllCaps(false);
            b.setTextSize(12);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(38), 1f);
            if (i < langNames.length - 1) lp.rightMargin = px(6);
            langRow.addView(b, lp);
            paintChoiceButton(b, curLang == lv);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setLang(MainActivity.this, lv);
                    recreate();
                }
            });
        }

        // ---------- 预览 ----------
        preview = new PreviewView(this);
        GradientDrawable prevBg = new GradientDrawable();
        prevBg.setColor(COLOR_CARD);
        prevBg.setCornerRadius(px(12));
        preview.setBackground(prevBg);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(120));
        prevLp.topMargin = px(14);
        root.addView(preview, prevLp);

        // ---------- 运动模式 ----------
        LinearLayout modeCard = card(root);

        modeTitleView = new TextView(this);
        modeTitleView.setText(L.t(this, "mode") + " · " + modeName(Prefs.getMode(this)));
        modeTitleView.setTextSize(13);
        modeTitleView.setTextColor(COLOR_TEXT);
        modeCard.addView(modeTitleView);

        LinearLayout modeRow1 = new LinearLayout(this);
        modeRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mr1 = matchWrap();
        mr1.topMargin = px(8);
        modeCard.addView(modeRow1, mr1);

        LinearLayout modeRow2 = new LinearLayout(this);
        modeRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mr2 = matchWrap();
        mr2.topMargin = px(6);
        modeCard.addView(modeRow2, mr2);

        modeButtons[0] = makeModeButton(modeRow1, L.t(this, "m_edge"), Prefs.MODE_EDGE);
        modeButtons[1] = makeModeButton(modeRow1, L.t(this, "m_copy"), Prefs.MODE_COPY);
        modeButtons[2] = makeModeButton(modeRow1, L.t(this, "m_follow"), Prefs.MODE_FOLLOW);
        modeButtons[3] = makeModeButton(modeRow2, L.t(this, "m_trail"), Prefs.MODE_TRAIL);
        modeButtons[4] = makeModeButton(modeRow2, L.t(this, "m_spread"), Prefs.MODE_SPREAD);
        modeButtons[5] = makeModeButton(modeRow2, L.t(this, "m_vmc"), Prefs.MODE_VMC);
        refreshModeButtons();

        // ---------- 参数 ----------
        LinearLayout card = card(root);

        final String kDots = L.t(this, "dots");
        valueCount = addSliderLabel(card, kDots + " · " + Prefs.getCount(this));
        addSlider(card, 8, 24, Prefs.getCount(this), new OnIntChange() {
            @Override
            public void onChanged(int v) {
                Prefs.setCount(MainActivity.this, v);
                valueCount.setText(kDots + " · " + v);
                applyLive();
            }
        });

        final String kSize = L.t(this, "size");
        int scaleProgress = (int) (Prefs.getScale(this) * 100);
        valueScale = addSliderLabel(card, kSize + " · " + scaleProgress + "%");
        addSlider(card, 60, 220, scaleProgress, new OnIntChange() {
            @Override
            public void onChanged(int v) {
                Prefs.setScale(MainActivity.this, v / 100f);
                valueScale.setText(kSize + " · " + v + "%");
                applyLive();
            }
        });

        final String kAlpha = L.t(this, "opacity");
        int alphaP = Prefs.getAlpha(this);
        valueAlpha = addSliderLabel(card, kAlpha + " · " + (int) (alphaP * 100f / 255f) + "%");
        addSlider(card, 60, 255, alphaP, new OnIntChange() {
            @Override
            public void onChanged(int v) {
                Prefs.setAlpha(MainActivity.this, v);
                valueAlpha.setText(kAlpha + " · " + (int) (v * 100f / 255f) + "%");
                applyLive();
            }
        });

        final String kDist = L.t(this, "distance");
        int distP = (int) (Prefs.getDistance(this) * 100);
        valueDist = addSliderLabel(card, kDist + " · " + distP + "%");
        addSlider(card, 30, 200, distP, new OnIntChange() {
            @Override
            public void onChanged(int v) {
                Prefs.setDistance(MainActivity.this, v / 100f);
                valueDist.setText(kDist + " · " + v + "%");
                applyLive();
            }
        });

        // 配色
        addSliderLabel(card, L.t(this, "colors"));
        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = matchWrap();
        rowLp.topMargin = px(4);
        rowLp.bottomMargin = px(6);
        card.addView(styleRow, rowLp);
        styleDual = makeChoiceButton(styleRow, L.t(this, "c_dual"));
        styleWhite = makeChoiceButton(styleRow, L.t(this, "c_white"));
        styleBlack = makeChoiceButton(styleRow, L.t(this, "c_black"));
        styleDual.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setStyle(MainActivity.this, Prefs.STYLE_DUAL);
                refreshStyleButtons();
                applyLive();
            }
        });
        styleWhite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setStyle(MainActivity.this, Prefs.STYLE_WHITE);
                refreshStyleButtons();
                applyLive();
            }
        });
        styleBlack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setStyle(MainActivity.this, Prefs.STYLE_BLACK);
                refreshStyleButtons();
                applyLive();
            }
        });
        refreshStyleButtons();

        // 响应
        addSliderLabel(card, L.t(this, "response"));
        LinearLayout sensRow = new LinearLayout(this);
        sensRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sensLp = matchWrap();
        sensLp.topMargin = px(4);
        sensLp.bottomMargin = px(6);
        card.addView(sensRow, sensLp);
        sensSmooth = makeChoiceButton(sensRow, L.t(this, "r_smooth"));
        sensFast = makeChoiceButton(sensRow, L.t(this, "r_fast"));
        sensSmooth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setSmooth(MainActivity.this, true);
                refreshSensButtons();
                applyLive();
            }
        });
        sensFast.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setSmooth(MainActivity.this, false);
                refreshSensButtons();
                applyLive();
            }
        });
        refreshSensButtons();

        // ---------- 图标 ----------
        LinearLayout iconCard = card(root);
        addSliderLabel(iconCard, L.t(this, "icon"));

        Button changeImg = makeFullButton(iconCard, L.t(this, "change_img"));
        changeImg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showImagePicker();
            }
        });

        LinearLayout resRow = new LinearLayout(this);
        resRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams resLp = matchWrap();
        resLp.topMargin = px(8);
        iconCard.addView(resRow, resLp);

        TextView resLabel = new TextView(this);
        resLabel.setText(L.t(this, "resolution"));
        resLabel.setTextSize(13);
        resLabel.setTextColor(COLOR_TEXT_SUB);
        LinearLayout.LayoutParams rlLp = new LinearLayout.LayoutParams(0, px(40), 1.2f);
        resRow.addView(resLabel, rlLp);

        res32 = makeChoiceButton(resRow, "32");
        res64 = makeChoiceButton(resRow, "64");
        res128 = makeChoiceButton(resRow, "128");
        res32.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setRes(32);
            }
        });
        res64.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setRes(64);
            }
        });
        res128.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setRes(128);
            }
        });
        refreshResButtons();

        // ---------- 状态 ----------
        LinearLayout statusBox = card(root);
        TextView statusTitle = new TextView(this);
        statusTitle.setText(L.t(this, "status"));
        statusTitle.setTextSize(12);
        statusTitle.setTextColor(COLOR_TEXT_SUB);
        statusBox.addView(statusTitle);

        statusOverlay = makeStatusLine(statusBox);
        statusNotif = makeStatusLine(statusBox);
        statusBattery = makeStatusLine(statusBox);
        statusSensor = makeStatusLine(statusBox);

        // ---------- 开关 ----------
        Button startBtn = makeFullButton(root, L.t(this, "start"));
        startBtn.setBackgroundColor(COLOR_PRIMARY);
        startBtn.setTextColor(Color.WHITE);
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startCue();
            }
        });

        Button stopBtn = makeFullButton(root, L.t(this, "stop"));
        stopBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, OverlayService.class);
                i.setAction(OverlayService.ACTION_STOP);
                startService(i);
                toast(L.t(MainActivity.this, "stopped"));
                refreshStatus();
            }
        });

        // 权限三连
        LinearLayout permRow = new LinearLayout(this);
        permRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams permLp = matchWrap();
        permLp.topMargin = px(12);
        root.addView(permRow, permLp);

        Button permBtn = makeChoiceButton(permRow, L.t(this, "p_overlay"));
        Button battBtn = makeChoiceButton(permRow, L.t(this, "p_battery"));
        Button autoBtn = makeChoiceButton(permRow, L.t(this, "p_auto"));
        permBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openOverlayPermission();
            }
        });
        battBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestIgnoreBattery();
            }
        });
        autoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAppDetails();
            }
        });

        // ---------- 赞助（最底部、不显眼） ----------
        TextView sponsor = new TextView(this);
        sponsor.setText(L.t(this, "sponsor"));
        sponsor.setTextSize(11);
        sponsor.setTextColor(0xFF565C6B);
        sponsor.setPadding(0, px(26), 0, px(6));
        root.addView(sponsor, matchWrap());
        sponsor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SPONSOR_URL)));
                } catch (Exception e) {
                    toast(SPONSOR_URL);
                }
            }
        });

        TextView feedback = new TextView(this);
        feedback.setText(L.t(this, "feedback") + " · " + FEEDBACK_MAIL);
        feedback.setTextSize(11);
        feedback.setTextColor(0xFF565C6B);
        feedback.setPadding(0, 0, 0, px(10));
        root.addView(feedback, matchWrap());
        feedback.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent m = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + FEEDBACK_MAIL));
                    m.putExtra(Intent.EXTRA_SUBJECT, "Equili feedback");
                    startActivity(m);
                } catch (Exception e) {
                    toast(FEEDBACK_MAIL);
                }
            }
        });

        setContentView(scroll);
        refreshStatus();
    }

    // ---------------- 图片选择 ----------------

    private File imgDir() {
        File dir = new File(getFilesDir(), "dots");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private List<File> imageFiles() {
        File[] fs = imgDir().listFiles();
        List<File> out = new ArrayList<File>();
        if (fs == null) return out;
        Arrays.sort(fs);
        for (File f : fs) {
            String n = f.getName().toLowerCase();
            if (n.endsWith(".gif") || n.endsWith(".png") || n.endsWith(".jpg")
                    || n.endsWith(".jpeg") || n.endsWith(".webp")) {
                out.add(f);
            }
        }
        return out;
    }

    /** 抽屉式图片库：点选用、长按删、底部添加 */
    private void showImagePicker() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(px(16), px(10), px(16), px(6));

        TextView hint = new TextView(this);
        hint.setText(L.t(this, "del_hint"));
        hint.setTextSize(11);
        hint.setTextColor(COLOR_TEXT_SUB);
        box.addView(hint);

        final List<File> files = imageFiles();
        String cur = Prefs.getImg(this);

        if (files.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(L.t(this, "empty"));
            empty.setTextSize(13);
            empty.setTextColor(COLOR_TEXT_SUB);
            empty.setPadding(0, px(14), 0, px(14));
            box.addView(empty);
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        box.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(240)));

        for (int i = 0; i < files.size(); i++) {
            final File f = files.get(i);
            final boolean active = f.getAbsolutePath().equals(cur);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            GradientDrawable rbg = new GradientDrawable();
            rbg.setColor(active ? 0xFF23304D : 0xFF1B1E26);
            rbg.setCornerRadius(px(10));
            row.setBackground(rbg);
            row.setPadding(px(10), px(8), px(10), px(8));
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = px(6);
            list.addView(row, rowLp);

            ImageView thumb = new ImageView(this);
            Bitmap bmp = decodeThumb(f);
            if (bmp != null) thumb.setImageBitmap(bmp);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(px(44), px(44));
            tLp.rightMargin = px(12);
            row.addView(thumb, tLp);

            TextView name = new TextView(this);
            String nm = f.getName();
            name.setText(nm.length() > 26 ? nm.substring(0, 26) : nm);
            name.setTextSize(12);
            name.setTextColor(active ? COLOR_TEXT : COLOR_TEXT_SUB);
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
                    boolean wasActive = f.getAbsolutePath().equals(Prefs.getImg(MainActivity.this));
                    if (f.delete()) {
                        if (wasActive) Prefs.setImg(MainActivity.this, "");
                        toast(L.t(MainActivity.this, "img_deleted"));
                        applyLive();
                        if (picker != null) picker.dismiss();
                        showImagePicker();
                    }
                    return true;
                }
            });
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brLp = matchWrap();
        brLp.topMargin = px(10);
        box.addView(btnRow, brLp);

        Button addBtn = makeChoiceButton(btnRow, L.t(this, "add"));
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (picker != null) picker.dismiss();
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                try {
                    startActivityForResult(i, REQ_PICK);
                } catch (Exception e) {
                    toast(L.t(MainActivity.this, "img_bad"));
                }
            }
        });

        Button dotBtn = makeChoiceButton(btnRow, L.t(this, "reset_img"));
        dotBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setImg(MainActivity.this, "");
                applyLive();
                if (picker != null) picker.dismiss();
            }
        });

        picker = new AlertDialog.Builder(this)
                .setTitle(L.t(this, "icon"))
                .setView(box)
                .setNegativeButton("×", null)
                .create();
        picker.show();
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

    private void setRes(int r) {
        Prefs.setImgRes(this, r);
        refreshResButtons();
        applyLive();
    }

    private void refreshResButtons() {
        int cur = Prefs.getImgRes(this);
        if (res32 != null) paintChoiceButton(res32, cur == 32);
        if (res64 != null) paintChoiceButton(res64, cur == 64);
        if (res128 != null) paintChoiceButton(res128, cur == 128);
    }

    // ---------------- 帮助 ----------------

    private void showHelp() {
        new AlertDialog.Builder(this)
                .setTitle(L.t(this, "help"))
                .setMessage(L.t(this, "help_body"))
                .setPositiveButton("OK", null)
                .show();
    }

    // ---------------- 控件工厂 ----------------

    private interface OnIntChange {
        void onChanged(int v);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout card(LinearLayout root) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COLOR_CARD);
        bg.setCornerRadius(px(14));
        c.setBackground(bg);
        c.setPadding(px(14), px(10), px(14), px(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = px(14);
        root.addView(c, lp);
        return c;
    }

    private TextView addSliderLabel(LinearLayout parent, String name) {
        TextView tv = new TextView(this);
        tv.setTextSize(13);
        tv.setTextColor(COLOR_TEXT);
        tv.setText(name);
        tv.setPadding(0, px(8), 0, px(2));
        parent.addView(tv);
        return tv;
    }

    private void addSlider(LinearLayout parent, final int min, int max, int cur, final OnIntChange cb) {
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, cur - min)));
        bar.setPadding(0, px(2), 0, px(2));
        parent.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(34)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                cb.onChanged(progress + min);
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
    }

    private Button makeChoiceButton(LinearLayout row, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(40), 1f);
        lp.rightMargin = px(6);
        row.addView(b, lp);
        paintChoiceButton(b, false);
        return b;
    }

    private Button smallButton(LinearLayout row, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12);
        row.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, px(38)));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(10));
        bg.setColor(0xFF1C1F28);
        b.setBackground(bg);
        b.setTextColor(COLOR_TEXT_SUB);
        return b;
    }

    private Button makeFullButton(LinearLayout parent, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setBackgroundColor(0xFF1C1F28);
        b.setTextColor(0xFFD5D9E4);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(46));
        lp.topMargin = px(8);
        parent.addView(b, lp);
        return b;
    }

    private Button makeModeButton(LinearLayout row, String text, final int modeValue) {
        final Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(42), 1f);
        lp.rightMargin = px(6);
        row.addView(b, lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setMode(MainActivity.this, modeValue);
                if (modeTitleView != null) {
                    modeTitleView.setText(L.t(MainActivity.this, "mode") + " · " + modeName(modeValue));
                }
                refreshModeButtons();
                applyLive();
            }
        });
        return b;
    }

    private String modeName(int mode) {
        switch (mode) {
            case Prefs.MODE_EDGE: return L.t(this, "m_edge");
            case Prefs.MODE_FOLLOW: return L.t(this, "m_follow");
            case Prefs.MODE_TRAIL: return L.t(this, "m_trail");
            case Prefs.MODE_SPREAD: return L.t(this, "m_spread");
            case Prefs.MODE_VMC: return L.t(this, "m_vmc");
            default: return L.t(this, "m_copy");
        }
    }

    private void refreshModeButtons() {
        int cur = Prefs.getMode(this);
        for (int i = 0; i < MODE_VALUES.length && i < modeButtons.length; i++) {
            if (modeButtons[i] == null) continue;
            paintChoiceButton(modeButtons[i], cur == MODE_VALUES[i]);
        }
    }

    private void refreshStyleButtons() {
        int cur = Prefs.getStyle(this);
        if (styleDual != null) paintChoiceButton(styleDual, cur == Prefs.STYLE_DUAL);
        if (styleWhite != null) paintChoiceButton(styleWhite, cur == Prefs.STYLE_WHITE);
        if (styleBlack != null) paintChoiceButton(styleBlack, cur == Prefs.STYLE_BLACK);
    }

    private void refreshSensButtons() {
        boolean smooth = Prefs.getSmooth(this);
        if (sensSmooth != null) paintChoiceButton(sensSmooth, smooth);
        if (sensFast != null) paintChoiceButton(sensFast, !smooth);
    }

    private void paintChoiceButton(Button b, boolean active) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(10));
        bg.setColor(active ? COLOR_PRIMARY : 0xFF1C1F28);
        bg.setStroke(px(1), active ? COLOR_PRIMARY : 0xFF2A2F3A);
        b.setBackground(bg);
        b.setTextColor(active ? Color.WHITE : COLOR_TEXT_SUB);
    }

    private TextView makeStatusLine(LinearLayout parent) {
        TextView tv = new TextView(this);
        tv.setTextSize(12);
        tv.setTextColor(COLOR_TEXT);
        tv.setPadding(0, px(4), 0, px(4));
        parent.addView(tv);
        return tv;
    }

    private int px(int dp) {
        return (int) (dp * d);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void applyLive() {
        if (preview != null) preview.loadSettings();
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(OverlayService.ACTION_REFRESH);
        startService(i);
    }

    // ---------------- 生命周期 ----------------

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (preview != null) preview.loadSettings();
        startSensorProbe();
    }

    private void startSensorProbe() {
        if (sensorManager == null) {
            sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        }
        if (sensorManager == null) {
            statusSensor.setText("✘ " + L.t(this, "accel"));
            statusSensor.setTextColor(COLOR_BAD);
            return;
        }
        Sensor s = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
        if (s == null) s = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s == null) {
            statusSensor.setText("✘ " + L.t(this, "accel"));
            statusSensor.setTextColor(COLOR_BAD);
            return;
        }
        gravInit = false;
        sensorTs = 0;
        sensorManager.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        long now = event.timestamp;
        float dt = sensorTs == 0 ? 0.02f : (now - sensorTs) / 1e9f;
        sensorTs = now;
        if (dt <= 0.0005f || dt > 0.2f) dt = 0.02f;

        float vx, vy;
        if (event.sensor.getType() == Sensor.TYPE_LINEAR_ACCELERATION) {
            vx = event.values[0];
            vy = event.values[1];
        } else {
            if (!gravInit) {
                grav[0] = event.values[0];
                grav[1] = event.values[1];
                grav[2] = event.values[2];
                gravInit = true;
            }
            float a = (float) (1.0 - Math.exp(-dt / 0.7f));
            grav[0] += (event.values[0] - grav[0]) * a;
            grav[1] += (event.values[1] - grav[1]) * a;
            grav[2] += (event.values[2] - grav[2]) * a;
            vx = event.values[0] - grav[0];
            vy = event.values[1] - grav[1];
        }
        float mag = (float) Math.hypot(vx, -vy);
        int pct = (int) (Math.min(1f, mag / 0.5f) * 100f);
        if (statusSensor != null) {
            statusSensor.setText(String.format("%s · %.2f · %d%%", L.t(this, "accel"), mag, pct));
            statusSensor.setTextColor(pct > 8 ? COLOR_OK : COLOR_TEXT_SUB);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    private void refreshStatus() {
        boolean overlayOk = Settings.canDrawOverlays(this);
        statusOverlay.setText((overlayOk ? "✔ " : "✘ ") + L.t(this, "p_overlay"));
        statusOverlay.setTextColor(overlayOk ? COLOR_OK : COLOR_BAD);

        boolean notifOk = true;
        if (Build.VERSION.SDK_INT >= 33) {
            notifOk = checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        statusNotif.setText((notifOk ? "✔ " : "✘ ") + L.t(this, "p_notif"));
        statusNotif.setTextColor(notifOk ? COLOR_OK : COLOR_WARN);

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean batteryOk = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        statusBattery.setText((batteryOk ? "✔ " : "✘ ") + L.t(this, "p_battery"));
        statusBattery.setTextColor(batteryOk ? COLOR_OK : COLOR_WARN);
    }

    private void startCue() {
        if (!Settings.canDrawOverlays(this)) {
            toast(L.t(this, "need_overlay"));
            openOverlayPermission();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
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
}