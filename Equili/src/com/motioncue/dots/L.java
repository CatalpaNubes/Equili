package com.motioncue.dots;

import android.content.Context;

/**
 * 极简多语言：中文 / English / 日本語 / 한국어。
 * 只放界面上真正用得到的短词，避免一堆冗余说明。
 */
public final class L {

    public static final int ZH = 0;
    public static final int EN = 1;
    public static final int JA = 2;
    public static final int KO = 3;

    private L() {
    }

    public static String langCode(int l) {
        switch (l) {
            case EN: return "en";
            case JA: return "ja";
            case KO: return "ko";
            default: return "zh";
        }
    }

    public static String t(Context c, String key) {
        return t(Prefs.getLang(c), key);
    }

    public static String t(int l, String key) {
        switch (key) {
            // ---- Aurora UI 抽屉 / 界面设置（全部短词，无解释句） ----
            case "d_mode":
                return pick(l, "模式", "Mode", "モード", "모드");
            case "d_look":
                return pick(l, "外观", "Look", "見た目", "모양");
            case "d_smart":
                return pick(l, "智能", "Smart", "スマート", "스마트");
            case "d_status":
                return pick(l, "状态", "Status", "状態", "상태");
            case "d_ui":
                return pick(l, "界面", "UI", "UI", "UI");
            case "material":
                return pick(l, "材质", "Material", "材質", "재질");
            case "accent":
                return pick(l, "强调色", "Accent", "アクセント", "강조색");
            case "corner":
                return pick(l, "圆角", "Radius", "角丸", "둥글기");
            case "aurora":
                return pick(l, "极光", "Aurora", "オーロラ", "오로라");
            case "mat_frost":
                return pick(l, "磨砂", "Frost", "フロスト", "프로스트");
            case "mat_glass":
                return pick(l, "玻璃", "Glass", "ガラス", "유리");
            case "mat_solid":
                return pick(l, "纯色", "Solid", "ベタ", "단색");
            case "mat_line":
                return pick(l, "线框", "Line", "線", "선");
            case "mat_neon":
                return pick(l, "霓虹", "Neon", "ネオン", "네온");

            // ---- 界面设置完善 ----
            case "g_preset":
                return pick(l, "方案", "PRESETS", "プリセット", "프리셋");
            case "preset":
                return pick(l, "套用", "Preset", "セット", "프리셋");
            case "preset_0":
                return pick(l, "磨砂", "Frost", "フロスト", "프로스트");
            case "preset_1":
                return pick(l, "霓虹", "Neon", "ネオン", "네온");
            case "preset_2":
                return pick(l, "素净", "Plain", "無地", "무지");
            case "reset":
                return pick(l, "重置", "Reset", "リセット", "초기화");
            case "g_surface":
                return pick(l, "外观", "SURFACE", "外観", "외관");
            case "glow":
                return pick(l, "发光", "Glow", "グロー", "글로우");
            case "rule":
                return pick(l, "分隔线", "Rule", "罫線", "구분선");
            case "g_backdrop":
                return pick(l, "背景", "BACKDROP", "背景", "배경");
            case "level":
                return pick(l, "强度", "Level", "強さ", "강도");
            case "grid":
                return pick(l, "网格", "Grid", "グリッド", "격자");
            case "g_layout":
                return pick(l, "布局", "LAYOUT", "レイアウト", "레이아웃");
            case "density":
                return pick(l, "密度", "Density", "密度", "밀도");
            case "font":
                return pick(l, "字号", "Type", "文字", "글자");
            case "width":
                return pick(l, "宽度", "Width", "幅", "너비");
            case "w_normal":
                return pick(l, "标准", "Std", "標準", "표준");
            case "w_wide":
                return pick(l, "宽", "Wide", "広", "넓게");
            case "anim":
                return pick(l, "动效", "Motion", "アニメ", "모션");
            case "g_lang":
                return pick(l, "语言", "LANGUAGE", "言語", "언어");

            // ---- 板块 ----
            case "mode":
                return pick(l, "运动模式", "Mode", "モーション", "모드");
            case "dots":
                return pick(l, "数量", "Count", "数", "개수");
            case "size":
                return pick(l, "大小", "Size", "大きさ", "크기");
            case "opacity":
                return pick(l, "不透明度", "Opacity", "不透明度", "불투명도");
            case "distance":
                return pick(l, "距离", "Distance", "距離", "거리");
            case "colors":
                return pick(l, "配色", "Colors", "配色", "색상");
            case "response":
                return pick(l, "响应", "Response", "反応", "반응");
            case "icon":
                return pick(l, "图标", "Icon", "アイコン", "아이콘");
            case "language":
                return pick(l, "语言", "Language", "言語", "언어");
            case "status":
                return pick(l, "状态", "Status", "状態", "상태");
            case "appearance":
                return pick(l, "外观", "Look", "見た目", "모양");
            case "smart":
                return pick(l, "智能", "Smart", "スマート", "스마트");
            case "sw_wrist":
                return pick(l, "手腕抖动过滤", "Wrist filter", "手ぶれフィルター", "손목 흔들림 필터");
            case "sw_stop":
                return pick(l, "停车自动隐藏", "Hide when stopped", "停車時に隠す", "정차 시 숨기기");
            case "no_sensor":
                return pick(l, "没有可用的加速度传感器", "No accelerometer",
                        "加速度センサーがありません", "가속도 센서가 없습니다");
            case "about":
                return pick(l, "关于", "About", "このアプリ", "정보");
            case "usage":
                return pick(l, "使用", "Usage", "使い方", "사용법");
            case "perms":
                return pick(l, "权限", "Permissions", "権限", "권한");
            case "modes":
                return pick(l, "模式", "Modes", "モード", "모드");
            case "features":
                return pick(l, "信号处理", "Signal", "信号処理", "신호 처리");

            // ---- 模式名 ----
            case "m_edge":
                return pick(l, "边缘点阵", "Edge", "エッジ", "가장자리");
            case "m_copy":
                return pick(l, "复制飞点", "Copy", "コピー", "복사");
            case "m_follow":
                return pick(l, "跟随漂移", "Follow", "追従", "따라가기");
            case "m_trail":
                return pick(l, "拖尾粒子", "Trail", "トレイル", "잔상");
            case "m_spread":
                return pick(l, "扩散波纹", "Spread", "拡散", "확산");
            case "m_vmc":
                return pick(l, "边缘流动", "Drift", "ドリフト", "흐름");

            // ---- 配色 ----
            case "c_dual":
                return pick(l, "描边", "Outline", "縁取り", "테두리");
            case "c_white":
                return pick(l, "白", "White", "白", "흰색");
            case "c_black":
                return pick(l, "黑", "Black", "黒", "검정");

            // ---- 响应 ----
            case "r_smooth":
                return pick(l, "平滑", "Smooth", "なめらか", "부드럽게");
            case "r_fast":
                return pick(l, "灵敏", "Fast", "敏感", "민감");

            // ---- 按钮 ----
            case "start":
                return pick(l, "开启", "Start", "開始", "시작");
            case "stop":
                return pick(l, "停止", "Stop", "停止", "중지");
            case "help":
                return pick(l, "帮助", "Help", "ヘルプ", "도움말");
            case "feedback":
                return pick(l, "意见反馈", "Feedback", "フィードバック", "피드백");
            case "sponsor":
                return pick(l, "支持作者", "Support", "支援", "후원");
            case "change_img":
                return pick(l, "更换图片", "Change image", "画像を変更", "이미지 변경");
            case "add":
                return pick(l, "添加", "Add", "追加", "추가");
            case "resolution":
                return pick(l, "分辨率", "Resolution", "解像度", "해상도");
            case "empty":
                return pick(l, "还没有图片", "No images yet", "画像がありません", "이미지 없음");
            case "del_hint":
                return pick(l, "长按删除", "Long-press to delete", "長押しで削除", "길게 눌러 삭제");
            case "reset_img":
                return pick(l, "恢复圆点", "Use dots", "ドットに戻す", "점으로 복구");

            // ---- 权限 / 状态 ----
            case "p_overlay":
                return pick(l, "悬浮窗", "Overlay", "オーバーレイ", "오버레이");
            case "p_notif":
                return pick(l, "通知", "Notify", "通知", "알림");
            case "p_battery":
                return pick(l, "电池", "Battery", "バッテリー", "배터리");
            case "p_auto":
                return pick(l, "自启动", "Autostart", "自動起動", "자동 시작");
            case "sensor":
                return pick(l, "传感器", "Sensor", "センサー", "센서");
            case "accel":
                return pick(l, "加速度", "Accel", "加速度", "가속도");

            // ---- 提示 ----
            case "need_overlay":
                return pick(l, "请先授予悬浮窗权限", "Grant overlay permission first",
                        "オーバーレイ権限を許可してください", "오버레이 권한을 먼저 허용하세요");
            case "started":
                return pick(l, "已开启", "Started", "開始しました", "시작됨");
            case "stopped":
                return pick(l, "已停止", "Stopped", "停止しました", "중지됨");
            case "img_added":
                return pick(l, "已添加", "Added", "追加しました", "추가됨");
            case "img_deleted":
                return pick(l, "已删除", "Deleted", "削除しました", "삭제됨");
            case "img_bad":
                return pick(l, "这张图片读不了", "Cannot read this image",
                        "この画像は読み込めません", "이 이미지를 읽을 수 없습니다");

            case "help_body":
                switch (l) {
                    case EN:
                        return "-- Usage --\n"
                                + "1. Grant Overlay permission, then tap Start.\n"
                                + "2. Put the phone where you can see the screen, lying flat or held still.\n"
                                + "3. Dots drift opposite to the car's motion; watch them, not the road ahead.\n"
                                + "4. Tune count / size / opacity / distance to taste.\n"
                                + "5. A square GIF or PNG can replace the dots.\n\n"
                                + "-- Signal processing --\n"
                                + "- Wrist filter: the accelerometer cannot tell a car's jolt from a wrist flick. "
                                + "The gyroscope can. Any angular rate above ~0.6 rad/s closes the gate, so "
                                + "turning your wrist no longer throws the dots around.\n"
                                + "- Hide when stopped: in a 1 s window, if the standard deviation of all three "
                                + "acceleration axes and the gyro energy stay under threshold for 1.2 s, the "
                                + "car counts as stopped and the dots fade out. It resumes instantly.\n"
                                + "- Response Smooth = heavy low-pass (One Euro filter, low cutoff), "
                                + "Fast = light filtering, more immediate.\n\n"
                                + "-- Modes --\n"
                                + "Edge: the ring shifts as a whole. Copy: a copy of each dot flies off. "
                                + "Follow: slow lagging drift. Trail: fading trail. Spread: burst outward. "
                                + "Drift: dots travel along the screen edges.\n\n"
                                + "-- Permissions --\n"
                                + "Overlay (required), Notifications (keeps the service alive), "
                                + "Battery optimization exemption (prevents being killed), "
                                + "Autostart (vendor settings).\n\n"
                                + "-- About --\n"
                                + "Equili 1.2 · feedback: 154860285@qq.com";
                    case JA:
                        return "-- 使い方 --\n"
                                + "1. オーバーレイ権限を許可して「開始」を押します。\n"
                                + "2. 画面が見える位置に、平らか手で持ったまま置きます。\n"
                                + "3. ドットが車の動きと逆向きに流れます。道路ではなくドットを見てください。\n"
                                + "4. 数・大きさ・不透明度・距離はお好みで。\n"
                                + "5. 正方形のGIF/PNGをドットの代わりに使えます。\n\n"
                                + "-- 信号処理 --\n"
                                + "- 手ぶれフィルター：加速度計は車の揺れと手首の返しを区別できませんが、"
                                + "ジャイロは区別できます。角速度が約0.6 rad/sを超えるとゲートが閉じ、"
                                + "手首を返してもドットが暴れません。\n"
                                + "- 停車時に隠す：1秒間の三軸加速度の標準偏差とジャイロ能量が閾値以下で"
                                + "1.2秒続くと停車と判定し、ドットをフェードアウトします。発進で即復帰。\n"
                                + "- 反応：なめらか＝強いローパス（One Euro、低いカットオフ）、"
                                + "敏感＝弱いフィルタで即応。\n\n"
                                + "-- モード --\n"
                                + "エッジ：全体が平行移動。コピー：複製が飛ぶ。追従：遅れて漂う。"
                                + "トレイル：残像。拡散：外へ弾ける。ドリフト：画面の縁を流れる。\n\n"
                                + "-- 権限 --\n"
                                + "オーバーレイ（必須）、通知（サービス維持）、バッテリー最適化除外、"
                                + "自動起動（メーカー設定）。\n\n"
                                + "-- このアプリ --\n"
                                + "Equili 1.2 · フィードバック: 154860285@qq.com";
                    case KO:
                        return "-- 사용법 --\n"
                                + "1. 오버레이 권한을 허용하고 시작을 누릅니다.\n"
                                + "2. 화면이 보이는 위치에 평평하게 두거나 손에 들고 고정합니다.\n"
                                + "3. 점이 차의 움직임 반대 방향으로 흐릅니다. 도로가 아니라 점을 보세요.\n"
                                + "4. 개수·크기·불투명도·거리를 취향대로.\n"
                                + "5. 정사각형 GIF/PNG를 점 대신 쓸 수 있습니다.\n\n"
                                + "-- 신호 처리 --\n"
                                + "- 손목 흔들림 필터: 가속도계는 차의 흔들림과 손목 회전을 구분하지 못하지만 "
                                + "자이로는 구분합니다. 각속도가 약 0.6 rad/s를 넘으면 게이트가 닫혀 "
                                + "손목을 돌려도 점이 튀지 않습니다.\n"
                                + "- 정차 시 숨기기: 1초 창에서 세 축 가속도의 표준편차와 자이로 에너지가 "
                                + "임계값 이하로 1.2초 지속되면 정차로 판단해 점을 페이드아웃합니다. "
                                + "출발하면 즉시 복귀.\n"
                                + "- 반응: 부드럽게 = 강한 저역통과(One Euro, 낮은 컷오프), "
                                + "민감 = 약한 필터로 즉각 반응.\n\n"
                                + "-- 모드 --\n"
                                + "가장자리: 전체 평행 이동. 복사: 복제가 날아감. 따라가기: 느리게 지연. "
                                + "잔상: 잔상. 확산: 바깥으로 퍼짐. 흐름: 화면 네 변을 따라 이동.\n\n"
                                + "-- 권한 --\n"
                                + "오버레이(필수), 알림(서비스 유지), 배터리 최적화 제외, "
                                + "자동 시작(제조사 설정).\n\n"
                                + "-- 정보 --\n"
                                + "Equili 1.2 · 피드백: 154860285@qq.com";
                    default:
                        return "— 使用 —\n"
                                + "1. 授予悬浮窗权限，点「开启」。\n"
                                + "2. 手机放在能看到屏幕的位置，平放或手持不动都行。\n"
                                + "3. 圆点会朝车身加速度的反方向流动；看圆点，不要盯路面。\n"
                                + "4. 数量、大小、不透明度、距离按喜好调。\n"
                                + "5. 可导入正方形 GIF/PNG 替代圆点。\n\n"
                                + "— 信号处理 —\n"
                                + "· 手腕抖动过滤：加速度计分不清「车颠」和「手腕翻」，但陀螺仪可以。"
                                + "角速度超过约 0.6 rad/s 时闸门关闭，翻手腕不再把圆点甩飞。\n"
                                + "· 停车自动隐藏：1 秒滑窗内，三轴线加速度标准差与角速度能量同时低于阈值"
                                + "并持续 1.2 秒，判定为停稳，圆点淡出；起步立刻恢复。\n"
                                + "· 响应：平滑＝强低通（One Euro，低截止频率），灵敏＝弱滤波、跟得更紧。\n\n"
                                + "— 模式 —\n"
                                + "边缘点阵：整圈平移。复制飞点：复制一份飞出。跟随漂移：缓慢滞后。"
                                + "拖尾粒子：留下残影。扩散波纹：向外炸开。边缘流动：沿四边滑动。\n\n"
                                + "— 权限 —\n"
                                + "悬浮窗（必需）、通知（保活）、电池优化白名单（防被杀）、"
                                + "自启动（厂商设置）。\n\n"
                                + "— 关于 —\n"
                                + "Equili 1.2 · 反馈 154860285@qq.com";
                }
            default:
                return key;
        }
    }

    private static String pick(int l, String zh, String en, String ja, String ko) {
        switch (l) {
            case EN: return en;
            case JA: return ja;
            case KO: return ko;
            default: return zh;
        }
    }
}