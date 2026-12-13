## 1. Directory structure

```
moonlight-neko\                  # Git repository / Gradle project root
   ├─ build.gradle                  # Root build script: AGP 9.4.0, repositories
   ├─ settings.gradle               # Only include ':app'
   ├─ gradle.properties             # JVM options, android.useAndroidX
   ├─ local.properties              # Local SDK path (not in Git)
   ├─ gradlew / gradlew.bat         # Gradle Wrapper launchers
   ├─ gradle\wrapper\               # gradle-wrapper.jar + properties (9.7.1)
   ├─ README.md / README.en.md      # Project description
   ├─ LICENSE.txt / THIRD_PARTY_NOTICES.md
   └─ app\
      ├─ build.gradle               # Module config: version, SDK, flavors, deps, JNI
      ├─ proguard-rules.pro         # R8/ProGuard rules
      ├─ lint.xml                   # Lint config
      └─ src\
         ├─ main\
         │  ├─ AndroidManifest.xml
         │  ├─ java\com\limelight\  # 141 Java files
         │  ├─ jni\                 # Native code
         │  │  ├─ Android.mk        # Entry: all-subdir-makefiles
         │  │  ├─ Application.mk    # APP_PLATFORM=android-16
         │  │  ├─ moonlight-core\   # Core native library
         │  │  │  ├─ Android.mk
         │  │  │  ├─ simplejni.c / callbacks.c / minisdl.c
         │  │  │  ├─ moonlight-common-c\   # Git submodule
         │  │  │  ├─ libopus\              # Prebuilt static libs (4 ABIs)
         │  │  │  └─ openssl\              # Prebuilt static libs (4 ABIs)
         │  │  └─ evdev_reader\     # evdev reader, only for the root flavor
         │  └─ res\                 # Resources
         │     ├─ layout\           # 41 layouts
         │     ├─ drawable*\        # Icons / backgrounds
         │     ├─ mipmap-*\         # Launcher icons
         │     └─ values*           # Strings, arrays, styles, 4 languages
         ├─ root\                   # root flavor overlay
         │  ├─ AndroidManifest.xml
         │  └─ java\...\evdev\      # EvdevCaptureProvider / EvdevReader, etc.
         └─ nonRoot\
            └─ AndroidManifest.xml # nonRoot flavor overlay
```

### 1.1 Java package structure (`app/src/main/java/com/limelight`)

| Package | Main contents |
| --- | --- |
| `com.limelight` (root) | Entry and global classes: `PcView` (home / PC list), `AppView` (app list), `Game` (streaming), `GameMenu` (in-game menu), `ShortcutEditActivity` (button-scheme editor), `ShortcutTrampoline`, `MoonlightApplication`, `LimeLog`, `HelpActivity`, `PosterContentProvider` |
| `binding` | `PlatformBinding`; `audio` (audio rendering), `video` (MediaCodec decoding, performance overlay), `crypto` (crypto implementations) |
| `binding.input` | Input subsystem: `capture` (input capture, incl. root evdev), `driver` (USB gamepad drivers: Xbox 360 / Xbox One / wireless dongle), `touch` (touch-to-mouse), `advance_setting` (custom virtual buttons: element system, page editing, SQLite scheme storage `SuperConfigDatabaseHelper`) |
| `computers` | PC database, pairing identity `IdentityManager`, `ComputerManagerService`, legacy DB migration |
| `discovery` | `DiscoveryService` (mDNS host discovery) |
| `grid` | Home PC grid, app grid, icon-loading adapters |
| `nvstream` | Streaming protocol layer: `NvConnection`, `StreamConfiguration`; `http` (`NvHTTP`, `PairingManager`), `jni` (`MoonBridge`), `input` (gamepad / keyboard / mouse packets), `mdns`, `wol` (Wake-on-LAN) |
| `preferences` | `StreamSettings` (settings page), `PreferenceConfiguration` (config I/O), custom resolution / language / SeekBar preferences |
| `ui` | `StreamView` (streaming render view), `FloatingBallView` (floating ball menu), `GameGestures` |
| `utils` | Cache, logging (`DebugLogger`), dialogs, server / shortcut helpers, language & UI (`UiHelper`), wallpaper (`WallpaperHelper`), etc. |

### 1.2 Native layer (`app/src/main/jni`)

- `moonlight-core`: built as `libmoonlight-core.so`, containing the JNI bridge (`simplejni.c`), callbacks, miniSDL, and `moonlight-common-c` submodule sources (A/V stream, control stream, RTSP, ENet, Reed-Solomon).
- `moonlight-common-c` is a Git submodule: `https://github.com/moonlight-stream/moonlight-common-c.git`; must be initialized before the first build.
- `libopus`, `openssl`: prebuilt static libraries (`.a`) for 4 ABIs are included; no need to build them.
- `evdev_reader`: built only when `PRODUCT_FLAVOR=root`, producing an executable named `libevdev_reader.so`.

### 1.3 Resources and configuration

- `res/xml/preferences.xml`: all settings entries (video, audio, input, virtual buttons, backup, about).
- `res/xml/locales_config.xml`: declares 4 languages (en, zh-CN, zh-TW, ja).
- `res/xml/backup_rules*.xml`, `network_security_config.xml`, `game_mode_config.xml`: backup rules, network security, game mode.
- `bundle.language/density.enableSplit = false` in `app/build.gradle`: AAB is not split by language/density.

---

## 2. Build environment requirements

| Dependency | Requirement |
| --- | --- |
| JDK | 17 or later (required by AGP 9.4) |
| Gradle | 9.7.1 (specified by the Wrapper) |
| Android Gradle Plugin | 9.4.0 |
| Android SDK Platform | 37 |
| Android Build-Tools | 34+ |
| NDK | 23.2.8568313 (must match `ndkVersion`) |
| Git submodule | `moonlight-common-c` |

> Note: building with Java 26 emits a `restricted method ... native access` warning. It is a Gradle JDK-compatibility notice and does not affect the output.

### 2.1 Module configuration (`app/build.gradle`)

- `compileSdk 37`, `targetSdk 36`, `minSdk 21`
- `versionName "1.0.9"`, `versionCode = 10`
- Java source/target 17, with core library desugaring enabled (`desugar_jdk_libs:2.1.5`)
- `ndkVersion "23.2.8568313"`; `externalNativeBuild.ndkBuild` points to `src/main/jni/Android.mk`
- Debug: `minifyEnabled false`; Release: `minifyEnabled true` + `proguard-rules.pro`
- Lint disables `MissingTranslation` (missing strings in some languages fall back to English)
- Flavor `root`: `maxSdk 25`, `ROOT_BUILD=true`, NDK argument `PRODUCT_FLAVOR=root`
- From Android 16.1 on, keyboard capture uses the native `LayoutParams.setKeyboardCaptureEnabled`; older versions fall back to Samsung `SemWindowManager` reflection. The manifest declares `android.permission.CAPTURE_KEYBOARD`.
- Advanced settings include an “YUV 4:4:4 format (Experimental)” toggle (off by default). It currently covers H.264/HEVC 8-bit and is only advertised when the decoder reports `AVCProfileHigh444` / `HEVCProfileMain444` and the host runs Sunshine with 4:4:4 support.

### 2.2 Dependencies

| Dependency | Version | Purpose |
| --- | --- | --- |
| `org.bouncycastle:bcprov-jdk18on` | 1.85.2 | Crypto |
| `org.bouncycastle:bcpkix-jdk18on` | 1.85 | Certificates / keys |
| `org.jcodec:jcodec` | 0.2.5 | Video utilities |
| `com.squareup.okhttp3:okhttp` | 5.4.0 | HTTP |
| `org.jmdns:jmdns` | 3.6.3 | mDNS |
| `com.github.cgutman:ShieldControllerExtensions` | 1.0.1 | Shield controller |
| `com.google.code.gson:gson` | 2.9.1 | JSON (backup / schemes) |
| `desugar_jdk_libs` | 2.1.5 | Java 8+ API compatibility |

Root `build.gradle` repositories: `mavenCentral()`, `google()`, `https://jitpack.io`.

### 2.3 Native libraries

- Build scripts: `app/src/main/jni/Android.mk` → recursively includes `moonlight-core` and `evdev_reader`.
- `Application.mk` sets `APP_PLATFORM := android-16` (native platform level; does not conflict with `minSdk 21`).
- `moonlight-core` links prebuilt static libraries: `libopus`, `libssl`, `libcrypto`, `cpufeatures`.
- `evdev_reader` is produced only for the root flavor and is not packaged otherwise.
