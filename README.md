# 智触博物 · 达芬奇

基于 **PICO Spatial SDK 6.2.8** 的全沉浸达芬奇 3D 空间展厅应用（面向 PICO Space Program 空间应用大赛优化版）。应用直接进入 3D 文艺复兴画廊，围绕观众构建**三联弧形空间工作台**与**6 幅 3D 实体装裱真迹**。

## 核心亮点

- **3D 实体装裱画廊 & 双氛围光影**：6 幅核心名画以实木背板 + 暖金黄铜立体画框 + 真实画作高清纹理 + 顶部画廊射灯环绕陈列于 3D 展厅，点击画框本体可触发聚光点亮与金色微粒光环并进入细读；支持**「暗调聚光 / 暖沙明廊」**一键实时切换。
- **三联弧形空间多面板工作台**：
  - **左翼「策展导览」**：七阶段十三节点互动轨迹地图、阶段故事卡、氛围切换与**「上一站 / 正中 / 下一站」360° 平滑空间巡游**。
  - **中屏「主画台」**：最大化画布视野，承载生平双轨列表、真迹细读、三模式物证比对与作品瀑布流。
  - **右翼「观察与物证台」**：独立悬浮呈现观察热点卡片（点击平滑运镜推进局部）与关联物证预览、轮廓线及眼线初对齐控制。
- **真迹细读（平滑运镜 + 按需高清分块）**：支持空间双手缩放/旋转、单手平移与热点平滑聚焦；高倍视图通过 `BitmapRegionDecoder` 按需读取原图区域。
- **物证比对（卷帘 / 叠加 / 并置三模式）**：新增**暖金卷帘对比（Swipe Reveal）**与 SpatialUI 滑动条，支持实时揭开对比《蒙娜丽莎》与都灵红粉笔头像、《岩间圣母》卢浮宫版与伦敦版等物证；红粉笔头像的归属与叠加假说保留学术不确定性。
- **作品瀑布流**：收录 20 件作品与版本，支持按「全部 / 核心细读 / 合作与存疑」分类筛选。

展品图像和观察说明全部本地离线运行，当前版本不含外部 AI 讲解或语音服务。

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

AVD 名称与设备编号以上一步的实际输出为准。六幅作品与比对素材的文件链接和分辨率见 [图源清单](LEONARDO-SOURCES.md)。
