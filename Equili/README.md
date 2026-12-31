# Equili

> An anti-motion sickness app for Android
> Keep the screen's motion in sync with your body, and let the car sickness fade.

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)]()
[![Version](https://img.shields.io/badge/Version-1.2-2F6BFF)]()
[![Language](https://img.shields.io/badge/i18n-中文%20%7C%20EN%20%7C%20日本語%20%7C%20한국어-orange)]()
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

---

## 这是什么

坐车看手机容易晕，是因为**内耳感觉到的加速度**和**眼睛看到的静止画面**互相矛盾。
Equili 在屏幕上铺一层悬浮圆点，让它们跟着车体加速度反向漂移，等于给大脑补上"外面在动"的视觉证据，冲突一减轻，晕的感觉也就淡了。

画面透明、不挡点击、浮在所有 App 上面，几 MB 大小，纯本地运行、不联网、不收集数据。

## 功能

<details>
<summary><b>展开完整功能列表</b></summary>

- **6 种运动模式**
  - 边缘点阵 —— 整圈点一起反向平移，最接近 iPhone 车辆运动提示
  - 复制飞点 —— 原点钉住，复制一颗沿加速度方向飞出去再淡出（默认）
  - 跟随漂移 —— 滞后跟随、回中极慢，漂移感最强
  - 拖尾粒子 —— 移动时留下一串衰减短拖尾
  - 扩散波纹 —— 一次加速结束后向四周炸开
  - 边缘流动 —— 点贴四边沿轨道滑动（Vehicle Motion Cues 风格）
- **Aurora UI 抽屉式面板**：主界面只留实时预览 + 主开关，模式 / 外观 / 智能 / 状态 / 界面 / 帮助 收进六个右侧抽屉
- **界面自定义**：三套方案预设（磨砂 / 霓虹 / 素净），5 种材质、4 套强调色、圆角 / 密度 / 字号 / 抽屉宽度 / 动效，极光背景与网格可调
- **自定义图标**：支持导入正方形 **GIF 动图** / PNG / JPG / WebP，替换掉默认圆点
- **图标分辨率**：32 / 64 / 128 px 三档，小尺寸省电、大尺寸清晰
- **多语言**：中文、English、日本語、한국어，切换即时生效
- **参数可调**：数量、大小、不透明度、飞出距离、配色（描边/纯白/纯黑）
- **响应速度**：强平滑（稳）/ 灵敏（反应快、采样率最高档）
- **手腕翻动 & 手抖过滤（MotionGate）**：One Euro 滤波 + 陀螺仪角速度闸门，翻腕时圆点定住不动；无陀螺仪时用重力方向估转角
- **停车自动隐藏**：1 秒滑窗的加速度标准差与角速度能量判断停稳，停稳后圆点淡出，起步立即淡入
- **实时加速度读数**：直接看到传感器有没有出数，方便排查"没反应"
- **内置帮助**：当前语言的操作步骤
- **深色背景适配**：描边模式白点套黑环，白底页面也能看见

> 本项目包含部分 AI 生成内容。

</details>

## 使用

<details>
<summary><b>展开使用步骤</b></summary>

1. 从 [Releases](../../releases) 下载 `Equili_x.x.apk` 安装
2. 打开 App，点「悬浮窗」授予**显示在其他应用上层**权限
3. 点「电池」关闭电池优化，避免后台被系统杀掉（荣耀/华为尤其需要）
4. 选模式、图标、灵敏度，点「开启」
5. 手机放在能看到屏幕的位置（腿上、支架上都行），别挡住屏幕下方

**觉得没反应？** 看面板里的加速度读数：
- 一直是 `0.0x`：传感器没出数，检查系统权限或省电策略
- 数字在跳但看不清变化：响应切「灵敏」，再把「距离」拉到 150% 以上

</details>

## 从源码构建

<details>
<summary><b>展开构建说明</b></summary>

需要 **JDK 17+** 和 **Android SDK**（build-tools 34+、platform android-34+）。不依赖 Gradle。

```bash
# 可选：手动指定环境
export JAVA_HOME=/path/to/jdk-17
export ANDROID_SDK_ROOT=/path/to/android-sdk

bash build.sh
# 产物：Equili_1.2.apk
```

脚本会自动探测 JDK 和 SDK，版本号从 `AndroidManifest.xml` 读取。
首次构建若没有 `keystore.jks`，会自动生成一份签名密钥。

> ⚠️ **签名密钥不要提交到仓库**。`.gitignore` 已经挡掉 `*.jks`。
> 密钥丢了就无法再做覆盖升级，只能卸载重装；泄露了别人能伪造你的安装包。

</details>

## 项目结构

```
Equili/
├── AndroidManifest.xml            清单（包名 com.motioncue.dots）
├── build.sh                       命令行构建脚本（aapt2 → javac → d8 → apksigner）
├── res/values/strings.xml         应用名
├── ui_preview.png                 界面示意（非真机截图）
├── src/com/motioncue/dots/
│   ├── MainActivity.java          控制面板（主界面 + 六个抽屉）
│   ├── Ui.java                    视觉系统：材质 / 主题 / 抽屉 / 渐变 / 分段控件
│   ├── CueView.java               核心绘制：6 种模式 + GIF/图片图标
│   ├── OverlayService.java        前台服务 + 悬浮窗 + 传感器采样 + MotionGate
│   ├── PreviewView.java           面板内真实效果预览
│   ├── MotionGate.java            手腕抖动过滤 + 车辆停止判断
│   ├── Prefs.java                 参数存储
│   └── L.java                     中/英/日/韩 文案表
└── （构建产物 Equili_1.2.apk 不入库，见 Releases）
```

## 技术说明

<details>
<summary><b>展开实现细节</b></summary>

- **传感器**：始终挂载原始加速度（负责去重力 + 判转动），按需再挂线性加速度与陀螺仪。
- **手腕过滤（MotionGate）**：One Euro 滤波，慢速时截止频率 0.85 Hz 压抖动，速度上来后抬高截止频率；陀螺仪角速度闸门 |ω| < 0.55 rad/s 全通、0.55~1.9 之间 smoothstep 压、≥ 1.9 全关，瞬时 ≥ 2.2 直接硬封。判定在转时圆点位置定住。
- **停车判断**：1 秒滑窗（64 帧环形缓冲）看三轴加速度标准差 max(σx,σy,σz) 与角速度能量 mean|ω|。进入静止 σ < 0.13 且 mean|ω| < 0.075 连续 1.2 秒；退出 σ ≥ 0.26 或 mean|ω| ≥ 0.14 立即退出。
- **动图解码**：Android 9+ 用 `ImageDecoder` + `AnimatedImageDrawable` 播放 GIF/WebP；低版本回退 `Movie`；静态图 `BitmapFactory`。
- **省电**：静止时彻底停帧，只在有位移或动图播放时请求下一帧。
- **悬浮窗**：`TYPE_APPLICATION_OVERLAY`，`FLAG_NOT_TOUCHABLE` 不拦截触摸。

</details>

## 链接

- 爱发电：https://afdian.com/u/a25fc462fb7911f1b52652540083324c
- 意见反馈：154860285@qq.com

## License

[MIT](LICENSE) © 2026 CatalpaNubes
