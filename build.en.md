## 1. Directory structure

```
moonlight-neko\                  # Git repository / Gradle project root
   ├─ build.gradle                  # Root build script: AGP 8.13.0, repositories
   ├─ settings.gradle               # includes only ':app'
   ├─ gradle.properties             # JVM args, android.useAndroidX
   ├─ local.properties              # Local SDK path (not tracked)
   ├─ gradlew / gradlew.bat         # Gradle Wrapper launch scripts
   ├─ gradle\wrapper\               # gradle-wrapper.jar + properties (9.5.0)
   ├─ readme.md / readme.en.md      # Project documentation
   ├─ LICENSE.txt
   └─ app\
      ├─ build.gradle               # Module config: versions, SDK, flavors, dependencies, JNI
      ├─ proguard-rules.pro         # R8/ProGuard rules
      ├─ lint.xml                   # Lint config
      ├─ nonRoot\release\           # Empty directory (currently unused, no signing config)
      └─ src\
         ├─ main\
         │  ├─ AndroidManifest.xml
         │  ├─ java\com\limelight\  # All Java sources (about 133 files)
         │  ├─ jni\                 # Native code
         │  │  ├─ Android.mk        # Entry: all-subdir-makefiles
         │  │  ├─ Application.mk    # APP_PLATFORM=android-16
         │  │  ├─ moonlight-core\   # Core native library
         │  │  │  ├─ Android.mk
         │  │  │  ├─ simplejni.c / callbacks.c / minisdl.c
         │  │  │  ├─ moonlight-common-c\   # Git submodule
         │  │  │  ├─ libopus\              # Prebuilt static libraries (4 ABIs)
         │  │  │  └─ openssl\              # Prebuilt static libraries (4 ABIs)
         │  │  └─ evdev_reader\     # evdev reader built only for the root flavor
         │  └─ res\                 # Resources
         │     ├─ layout\           # 37 layouts
         │     ├─ drawable*\        # Icons/backgrounds
         │     ├─ mipmap-*\         # Launcher icons
         │     └─ values*           # Strings, arrays, styles, 16 languages
         ├─ root\                   # root flavor overlay
         │  ├─ AndroidManifest.xml
         │  └─ java\...\evdev\      # EvdevCaptureProvider / EvdevReader etc.
         └─ nonRoot\
            └─ AndroidManifest.xml # nonRoot flavor overlay
```

### 1.1 Java package structure (`app/src/main/java/com/limelight`)

| Package | Main contents |
| --- | --- |
| `com.limelight` (root) | Entry points and global classes: `PcView` (home/host list), `AppView` (app list), `Game` (streaming screen), `GameMenu` (in-game menu), `ShortcutEditActivity` (button layout editor), `ShortcutTrampoline` (shortcut trampoline), `MoonlightApplication`, `LimeLog`, `HelpActivity`, `PosterContentProvider` |
| `binding` | `PlatformBinding`; `audio` (audio rendering), `video` (MediaCodec decoding, performance overlay), `crypto` (crypto implementations) |
| `binding.input` | Input subsystem: `capture` (input capture, including root evdev), `driver` (USB controller drivers: Xbox 360 / Xbox One / wireless receiver), `touch` (touchscreen mouse), `advance_setting` (custom virtual buttons: element system, page editing, SQLite layout storage `SuperConfigDatabaseHelper`) |
| `computers` | Host database, pairing identity `IdentityManager`, `ComputerManagerService`, legacy database migration |
| `discovery` | `DiscoveryService` (mDNS host discovery) |
| `grid` | Home host grid, app grid and icon-loading adapters |
| `nvstream` | Streaming protocol layer: `NvConnection`, `StreamConfiguration`; `http` (`NvHTTP`, `PairingManager`), `jni` (`MoonBridge`), `input` (controller/keyboard/mouse packets), `mdns`, `wol` (wake-on-LAN) |
| `preferences` | `StreamSettings` (settings screen), `PreferenceConfiguration` (config read/write), custom resolution/debug/language/SeekBar preferences, etc. |
| `ui` | `StreamView` (streaming render view), `FloatingBallView` (floating ball menu), `GameGestures` |
| `utils` | Caching, logging (`DebugLogger`), dialogs, server/shortcut helpers, language and UI (`UiHelper`), wallpaper (`WallpaperHelper`), etc. |

### 1.2 Native layer (`app/src/main/jni`)

- `moonlight-core`: built as `libmoonlight-core.so`, containing the JNI bridge (`simplejni.c`), callbacks, miniSDL, and the sources of the `moonlight-common-c` submodule (audio/video streams, control stream, RTSP, ENet, Reed-Solomon).
- `moonlight-common-c` is a Git submodule: `https://github.com/moonlight-stream/moonlight-common-c.git`; it must be initialized before the first build.
- `libopus`, `openssl`: prebuilt static libraries (`.a`) for 4 ABIs are already provided in the repository; no need to build them yourself.
- `evdev_reader`: built only when `PRODUCT_FLAVOR=root`, producing an executable named `libevdev_reader.so`.

### 1.3 Resources and configuration

- `res/xml/preferences.xml`: all settings entries (video, audio, input, floating ball, wallpaper, backup, about).
- `res/xml/locales_config.xml`: declares 16 languages (en, zh-CN, zh-TW, de, es, fr, it, ja, ko, nl, pl, pt, pt-BR, ru, uk, vi).
- `res/xml/backup_rules*.xml`, `network_security_config.xml`, `game_mode_config.xml`: backup rules, network security, game mode.
- `bundle.language/density.enableSplit = false` in `app/build.gradle`: the AAB is not split by language/density.

---

## 3. Build environment requirements

| Dependency | Requirement |
| --- | --- |
| JDK | 17 or later (required by AGP 8.13) |
| Gradle | 9.5.0 (specified by the Wrapper) |
| Android Gradle Plugin | 8.13.0 |
| Android SDK Platform | 36 |
| Android Build-Tools | 34+ |
| NDK | 23.2.8568313 (matches `ndkVersion`) |
| Git submodule | `moonlight-common-c` |

> Note: building with Java 26 shows `restricted method ... native access` warnings; these are Gradle's own JDK compatibility notices and do not affect the output.

### 3.1 Module configuration (`app/build.gradle`)

- `compileSdk 36`, `targetSdk 36`, `minSdk 21`
- `versionName "1.0.1"`, `versionCode = 2`
- Java source/target 17, core library desugaring enabled (`desugar_jdk_libs:2.1.5`)
- `ndkVersion "23.2.8568313"`, `externalNativeBuild.ndkBuild` points to `src/main/jni/Android.mk`
- `minifyEnabled true` for both Debug and Release (Debug remains debuggable; R8 skips optimization/obfuscation, and Gradle prints a notice)
- Lint disables `MissingTranslation` (missing strings in some languages fall back to English)
- Flavor `root`: `maxSdk 25`, `ROOT_BUILD=true`, NDK argument `PRODUCT_FLAVOR=root`

### 3.2 Dependencies

| Dependency | Version | Purpose |
| --- | --- | --- |
| `org.bouncycastle:bcprov-jdk18on` | 1.85.2 | Cryptography |
| `org.bouncycastle:bcpkix-jdk18on` | 1.85 | Certificates/keys |
| `org.jcodec:jcodec` | 0.2.5 | Video tools |
| `com.squareup.okhttp3:okhttp` | 5.4.0 | HTTP |
| `org.jmdns:jmdns` | 3.6.3 | mDNS |
| `com.github.cgutman:ShieldControllerExtensions` | 1.0.1 | Shield controller |
| `com.google.code.gson:gson` | 2.9.1 | JSON (backup/layouts) |
| `desugar_jdk_libs` | 2.1.5 | Java 8+ API compatibility |

`settings.gradle` / root `build.gradle` repositories: `google()`, `mavenCentral()`, `https://jitpack.io`.

### 3.3 Native libraries

- Build script: `app/src/main/jni/Android.mk` → recursively includes `moonlight-core` and `evdev_reader`.
- `APP_PLATFORM := android-16` in `Application.mk` (native platform level; does not conflict with `minSdk 21`).
- `moonlight-core` links prebuilt static libraries: `libopus`, `libssl`, `libcrypto`, `cpufeatures`.
- `evdev_reader` is produced only for the root flavor and is not packaged when it is disabled.
