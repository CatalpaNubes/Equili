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
                        return "1. Grant overlay permission, then tap Start.\n"
                                + "2. Place the phone so you can see the screen; dots follow the car's motion.\n"
                                + "3. Nothing moves? Switch Response to Fast.\n"
                                + "4. Pick any mode, size and colors you like.\n"
                                + "5. Import a square GIF or PNG as the moving icon.\n"
                                + "6. Keep the app out of battery optimization.";
                    case JA:
                        return "1. オーバーレイ権限を許可して「開始」を押します。\n"
                                + "2. 画面が見える位置にスマホを置くと、ドットが車の動きに反応します。\n"
                                + "3. 動かないときは「反応」を敏感に。\n"
                                + "4. モード・大きさ・色は自由に。\n"
                                + "5. 正方形のGIF/PNGをアイコンとして使えます。\n"
                                + "6. バッテリー最適化から除外してください。";
                    case KO:
                        return "1. 오버레이 권한을 허용한 뒤 시작을 누르세요.\n"
                                + "2. 화면이 보이게 두면 점이 차의 움직임을 따라갑니다.\n"
                                + "3. 움직이지 않으면 반응을 민감으로 바꾸세요.\n"
                                + "4. 모드·크기·색상은 자유롭게.\n"
                                + "5. 정사각형 GIF/PNG를 아이콘으로 쓸 수 있습니다.\n"
                                + "6. 배터리 최적화에서 제외하세요.";
                    default:
                        return "1. 授予悬浮窗权限，点「开启」。\n"
                                + "2. 手机放能看到屏幕的位置，圆点会跟着车动。\n"
                                + "3. 没反应就把「响应」切到灵敏。\n"
                                + "4. 模式、大小、配色都可随意调。\n"
                                + "5. 支持导入正方形 GIF/PNG 当移动图标。\n"
                                + "6. 建议把本应用排除在电池优化之外。";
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