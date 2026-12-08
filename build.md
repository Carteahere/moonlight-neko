## 1. 目录结构

```
moonlight-neko\                  # Git 仓库 / Gradle 工程根目录
   ├─ build.gradle                  # 根构建脚本：AGP 8.13.0、仓库配置
   ├─ settings.gradle               # 仅 include ':app'
   ├─ gradle.properties             # JVM 参数、android.useAndroidX
   ├─ local.properties              # 本机 SDK 路径（不入库）
   ├─ gradlew / gradlew.bat         # Gradle Wrapper 启动脚本
   ├─ gradle\wrapper\               # gradle-wrapper.jar + properties（9.5.0）
   ├─ readme.md / readme.en.md      # 项目说明
   ├─ LICENSE.txt
   └─ app\
      ├─ build.gradle               # 模块配置：版本、SDK、风味、依赖、JNI
      ├─ proguard-rules.pro         # R8/ProGuard 规则
      ├─ lint.xml                   # Lint 配置
      ├─ nonRoot\release\           # 空目录（当前未使用，无签名配置）
      └─ src\
         ├─ main\
         │  ├─ AndroidManifest.xml
         │  ├─ java\com\limelight\  # 全部 Java 源码（约 133 个文件）
         │  ├─ jni\                 # 原生代码
         │  │  ├─ Android.mk        # 入口：all-subdir-makefiles
         │  │  ├─ Application.mk    # APP_PLATFORM=android-16
         │  │  ├─ moonlight-core\   # 核心原生库
         │  │  │  ├─ Android.mk
         │  │  │  ├─ simplejni.c / callbacks.c / minisdl.c
         │  │  │  ├─ moonlight-common-c\   # Git 子模块
         │  │  │  ├─ libopus\              # 预编译静态库（4 ABI）
         │  │  │  └─ openssl\              # 预编译静态库（4 ABI）
         │  │  └─ evdev_reader\     # 仅 root 风味编译的 evdev 读取程序
         │  └─ res\                 # 资源
         │     ├─ layout\           # 37 个布局
         │     ├─ drawable*\        # 图标/背景
         │     ├─ mipmap-*\         # 启动图标
         │     └─ values*           # 字符串、数组、样式、16 种语言
         ├─ root\                   # root 风味覆盖层
         │  ├─ AndroidManifest.xml
         │  └─ java\...\evdev\      # EvdevCaptureProvider / EvdevReader 等
         └─ nonRoot\
            └─ AndroidManifest.xml # nonRoot 风味覆盖层
```

### 1.1 Java 包结构（`app/src/main/java/com/limelight`）

| 包 | 主要内容 |
| --- | --- |
| `com.limelight`（根） | 入口与全局类：`PcView`（首页/主机列表）、`AppView`（应用列表）、`Game`（串流界面）、`GameMenu`（游戏内菜单）、`ShortcutEditActivity`（按键方案编辑器）、`ShortcutTrampoline`（快捷方式跳板）、`MoonlightApplication`、`LimeLog`、`HelpActivity`、`PosterContentProvider` |
| `binding` | `PlatformBinding`；`audio`（音频渲染）、`video`（MediaCodec 解码、性能浮层）、`crypto`（加密实现） |
| `binding.input` | 输入子系统：`capture`（输入捕获，含 root evdev）、`driver`（USB 手柄驱动：Xbox 360 / Xbox One / 无线接收器）、`touch`（触屏鼠标）、`advance_setting`（自定义虚拟按键：元素体系、页面编辑、SQLite 方案存储 `SuperConfigDatabaseHelper`） |
| `computers` | 主机数据库、配对身份 `IdentityManager`、`ComputerManagerService`、旧版数据库迁移 |
| `discovery` | `DiscoveryService`（mDNS 主机发现） |
| `grid` | 首页主机网格、应用网格及图标加载适配器 |
| `nvstream` | 串流协议层：`NvConnection`、`StreamConfiguration`；`http`（`NvHTTP`、`PairingManager`）、`jni`（`MoonBridge`）、`input`（手柄/键盘/鼠标数据包）、`mdns`、`wol`（网络唤醒） |
| `preferences` | `StreamSettings`（设置页）、`PreferenceConfiguration`（配置读写）、自定义分辨率/调试/语言/SeekBar 等 Preference |
| `ui` | `StreamView`（串流渲染视图）、`FloatingBallView`（悬浮球菜单）、`GameGestures` |
| `utils` | 缓存、日志（`DebugLogger`）、对话框、服务器/快捷方式辅助、语言与 UI（`UiHelper`）、壁纸（`WallpaperHelper`）等 |

### 1.2 原生层（`app/src/main/jni`）

- `moonlight-core`：编译为 `libmoonlight-core.so`，包含 JNI 桥（`simplejni.c`）、回调、miniSDL 以及 `moonlight-common-c` 子模块源码（音视频流、控制流、RTSP、ENet、Reed-Solomon）。
- `moonlight-common-c` 为 Git 子模块，仓库：`https://github.com/moonlight-stream/moonlight-common-c.git`，首次构建前需初始化。
- `libopus`、`openssl`：仓库内已提供 4 个 ABI 的预编译静态库（`.a`），无需自行编译。
- `evdev_reader`：仅当 `PRODUCT_FLAVOR=root` 时构建，输出名为 `libevdev_reader.so` 的可执行文件。

### 1.3 资源与配置

- `res/xml/preferences.xml`：设置页全部条目（画面、音频、输入、悬浮球、壁纸、备份、关于）。
- `res/xml/locales_config.xml`：声明 16 种语言（en、zh-CN、zh-TW、de、es、fr、it、ja、ko、nl、pl、pt、pt-BR、ru、uk、vi）。
- `res/xml/backup_rules*.xml`、`network_security_config.xml`、`game_mode_config.xml`：备份规则、网络安全、游戏模式。
- `app/build.gradle` 中 `bundle.language/density.enableSplit = false`：AAB 不按语言/密度拆分。

---

## 3. 构建环境要求

| 依赖 | 要求 |
| --- | --- |
| JDK | 17 或更高（AGP 8.13 要求） |
| Gradle | 9.5.0（由 Wrapper 指定） |
| Android Gradle Plugin | 8.13.0 |
| Android SDK Platform | 36 |
| Android Build-Tools | 34+ |
| NDK | 23.2.8568313（与 `ndkVersion` 一致） |
| Git 子模块 | `moonlight-common-c` |

> 注意：Java 26 构建时会出现 `restricted method ... native access` 警告，属于 Gradle 自身的 JDK 兼容提示，不影响产物。

### 3.1 模块配置（`app/build.gradle`）

- `compileSdk 36`、`targetSdk 36`、`minSdk 21`
- `versionName "1.0.1"`、`versionCode = 2`
- Java 源码/目标版本 17，启用 core library desugaring（`desugar_jdk_libs:2.1.5`）
- `ndkVersion "23.2.8568313"`，`externalNativeBuild.ndkBuild` 指向 `src/main/jni/Android.mk`
- Debug 与 Release 均 `minifyEnabled true`（Debug 可调试，R8 会跳过优化/混淆，Gradle 会给出提示）
- Lint 关闭 `MissingTranslation`（允许部分语言缺失字符串时回退英文）
- 风味 `root`：`maxSdk 25`、`ROOT_BUILD=true`、NDK 参数 `PRODUCT_FLAVOR=root`

### 3.2 依赖

| 依赖 | 版本 | 用途 |
| --- | --- | --- |
| `org.bouncycastle:bcprov-jdk18on` | 1.85.2 | 加密 |
| `org.bouncycastle:bcpkix-jdk18on` | 1.85 | 证书/密钥 |
| `org.jcodec:jcodec` | 0.2.5 | 视频工具 |
| `com.squareup.okhttp3:okhttp` | 5.4.0 | HTTP |
| `org.jmdns:jmdns` | 3.6.3 | mDNS |
| `com.github.cgutman:ShieldControllerExtensions` | 1.0.1 | Shield 手柄 |
| `com.google.code.gson:gson` | 2.9.1 | JSON（备份/方案） |
| `desugar_jdk_libs` | 2.1.5 | Java 8+ API 兼容 |

`settings.gradle` / 根 `build.gradle` 仓库：`google()`、`mavenCentral()`、`https://jitpack.io`。

### 3.3 原生库

- 构建脚本：`app/src/main/jni/Android.mk` → 递归包含 `moonlight-core` 与 `evdev_reader`。
- `Application.mk` 中 `APP_PLATFORM := android-16`（原生平台级别，与 `minSdk 21` 不冲突）。
- `moonlight-core` 链接预编译静态库：`libopus`、`libssl`、`libcrypto`、`cpufeatures`。
- `evdev_reader` 仅 root 风味产出，关闭时不参与打包。