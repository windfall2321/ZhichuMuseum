# 智触博物 · 蒙娜丽莎 VR 展厅

基于 **PICO Spatial SDK 6.2.8** 的暖调极简全沉浸达芬奇《蒙娜丽莎》数字展厅应用。

## 空间与视觉设计

- **暖调极简拼色展厅空间**：
  - 正前方采用无缝圆弧转角双拼色矿物墙面（左侧 **Rose Quartz 玫瑰石英粉** + 右侧 **Brook / Meadow Green 柔和溪流绿**），搭配**浅米灰哑光微水泥地面**与柔和雾绿穹顶；
  - 明亮暖色漫射打光（暖白主方向光 + 两侧柔和天光/花影漫射补光）；
  - 两侧贴墙自然造景：左侧翠绿乔木、苔藓景石与斜立导览牌，右侧盛放樱花树与花境草甸。
- **毛玻璃质感（Glassmorphism）空间 UI 系统**：
  - 无硬边框、16dp 圆角（顶栏胶囊圆角）、PICO OS 原生毛玻璃（`Material.Regular`）叠加半透明色彩滤镜与柔和白光描边；
  - 配色严格限定为 **Rose Quartz**、**Bark 深棕（`#5B4636`）** 与 **Meadow / Brook Green（`#A9C47F`）**。
- **9 块空间悬浮面板与核心交互**：
  - **顶部导航胶囊**：切换 `生平时间线`、`真迹解读`、`论证比对`；
  - **中央《蒙娜丽莎》互动展板 + 控制坞**：支持点击画上 3 处热点（`嘴角渐隐法`、`交叠双手`、`背景风景`）自动对焦放大、步进缩放（`100%–350%`）、`90°` 旋转、复位、空间双指缩放手势及实时局部缩略预览；
  - **生平时间线（1452–1519）与观察热点卡**：左侧双层玫瑰石英毛玻璃卡片，联动右侧焦点解读卡与前景主展签；
  - **论证比对与细节对照**：支持同框卷帘对照《蒙娜丽莎》与《吉内薇拉·班琪》，并在最右侧 `1:1` 细节对照窗同步呈现高清局部特写。

## 构建与运行

按照 [PICO CLI 安装与初始化指南](https://developer-cn.picoxr.com/document/pico-cli/quickstart-common/) 准备 Node.js 和 PICO CLI。项目需要 JDK 21、Android SDK Platform 35 与 Build Tools 37.0.0。使用 Android Studio 或本机 `local.properties` 设置设备的 Android SDK 路径。

```sh
pico-cli --version
pico-cli doctor
./gradlew :app:assembleDebug
pico-cli emulator list --format json
pico-cli emulator start --avd Pico_Emulator_6_2 --format json
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace --device emulator-5554
pico-cli app launch com.interactimuse.spatial --activity .platform.LaunchActivity --device emulator-5554
```
