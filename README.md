# FloatBall

一个基于 Jetpack Compose 的 Android 悬浮球 Demo。

项目演示了如何通过 `Service` 和 `WindowManager` 在应用外显示可拖拽的悬浮球，并在点击后展开一个独立的悬浮面板。

## 功能特性

- 使用 Jetpack Compose 构建悬浮球和展开面板界面
- 通过 `SYSTEM_ALERT_WINDOW` 权限显示系统级悬浮层
- 支持拖拽悬浮球，并自动限制在屏幕范围内
- 点击悬浮球后显示独立面板，再次点击可收起
- 面板位置会跟随悬浮球动态调整

## 项目结构

- `MainActivity`：主页入口，负责申请悬浮窗权限以及启动/停止服务
- `FloatBallOverlayService`：悬浮球服务，负责创建和管理悬浮球与面板窗口
- `FloatBallOverlay.kt`：Compose UI，包含悬浮球与面板两个组件

## 环境要求

- Android Studio 新版本
- Android SDK `minSdk 24`
- `targetSdk 36`
- Java 11

## 运行方式

1. 使用 Android Studio 打开项目
2. 等待 Gradle 同步完成
3. 运行 `app` 模块到真机或模拟器
4. 首次启动后，为应用授予“显示在其他应用上层”权限
5. 点击“启动悬浮球服务”即可显示悬浮球

## 权限说明

项目在 [AndroidManifest.xml](/Users/shaobingsure/StudioProjects/FloatBall/app/src/main/AndroidManifest.xml) 中声明了以下权限：

- `android.permission.SYSTEM_ALERT_WINDOW`

如果没有该权限，应用会先引导用户前往系统设置页完成授权。

## 当前实现说明

当前版本采用两个独立浮层：

- 一个浮层用于显示可拖拽的悬浮球
- 一个浮层用于显示点击后展开的内容面板

这种实现方式更容易分别控制悬浮球和面板的位置，也便于后续扩展更多面板内容。

## 开源协议

本项目基于 [MIT License](/Users/shaobingsure/StudioProjects/FloatBall/LICENSE) 开源。
