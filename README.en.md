## Introduction:

[中文](README.md) | [English](README.en.md)

Based on the 西瓜hub (WACrown) version and the original design, tuned to preserve the original feel while adding more customization features.

**Download:** [Releases](https://github.com/Carteahere/moonlight-neko/releases/latest)

**Versions:**

- `Moonlight-Neko_release` — standard build; this is the one to use in most cases
- `Moonlight-Neko_antutu` — Antutu package-name build, used to bypass decoding performance limits imposed by some OSes on non-benchmark apps

## Features:

### Client:

<details><summary>Expand to view</summary>

**Added:**

| Type | Feature | Description |
| --- | --- | --- |
| Interface | Gamepad test | Locally test gamepad button mappings, vibration, etc. |
| Interface | Scan to connect | Scan the QR code of the streaming address to connect automatically, and recognize shared button configurations |
| Home screen widget | WOL Wake | Tap to send a Wake-On-LAN wake-up request |
| Home screen widget | Start PC | Tap to enter the streaming or app list interface |
| Long-press menu | Open desktop directly | When enabled, tapping the PC enters streaming directly instead of the app list screen |
| Long-press menu | Computer note | The note is displayed below the model name |
| Long-press menu | Change cover | Replaces the PC icon; supports JPG/PNG/GIF, with a 1:1 ratio recommended |
| Long-press menu | Switch PC configuration | Sets an independent streaming configuration for the PC |
| Long-press menu | Switch game configuration | Sets an independent streaming configuration for apps in the app list |
| Long-press menu | Switch button scheme | Sets an independent button scheme for apps in the app list |
| Settings | Change icon | Replace the client icon; custom icons support 192x192 PNG |
| Settings | UI scale | Customizable 20% - 200%, plus tablet UI adaptation |
| Settings | Custom wallpaper | Replaces the background of the home page and the app list page |
| Switch | Auto rotate | Ignores the system orientation lock |

</details>

### Streaming:

<details><summary>Expand to view</summary>

**Added:**

| Type | Feature | Description |
| --- | --- | --- |
| Settings | Quick settings menu | Configure auto rotate, brightness adjustment, send clipboard, etc. while streaming |
| Settings | Screen off action | Choose to exit streaming / pause streaming / keep the connection when the screen turns off |
| Settings | Custom resolution | Unlimited; you can even enter 40K |
| Settings | Metered bitrate | Bitrate used when connecting over metered networks; set to 0 to use the video bitrate |
| Settings | Change renderer | StreamView can use SurfaceView or TextureView rendering |
| Settings | Brightness adjustment | Range 10%–200%; brightness works better with TextureView rendering |
| Settings | Audio delay | May help reduce audio/video desync |
| Switch | 32-bit audio output | 16-bit output by default; enabling it on unsupported devices has no effect |
| Switch | Multi-touch | Supports 10-point touch when enabled; two-finger gestures and three-finger keyboard launch are blocked |
| Switch | Two-finger zoom | Pinch to zoom in/out and rotate, with automatic 180°/90° alignment, similar to Bilibili's two-finger zoom gesture |
| Switch | Volume sync | When the client changes the volume, the host volume changes in sync; requires disabling Sunshine's "Always send scancodes" |
| Switch | SOPS mode (experimental) | NVIDIA GPUs output the Moonlight resolution directly; enabling it locks the frame rate to 60 |
| Switch | Full end-to-end encryption (experimental) | Full encryption of RTSP and video; recommended when streaming over the public Internet |
| Switch | YUV 4:4:4 format (experimental) | Improves text clarity in the stream; currently supports H.264/HEVC 8-bit |

**Modified:**

| Feature | Description |
| --- | --- |
| Frame rate setting | Supports 100 / 120 / 144 / 165 / 180 / Unlimited |
| Bitrate setting | Up to 1000 Mbps, with support for tapping the number to edit it directly |
| Picture-in-picture mode | The small window automatically hides virtual buttons |
| Auto reconnect | When disconnected, waits 10s and attempts to reconnect, up to 10 times |

</details>

### Virtual buttons:

<details><summary>Expand to view</summary>

**New keys:**

| Key | Description |
| --- | --- |
| Switch configuration | Tap to switch to the corresponding configuration |
| Switch action | Tap to switch the corresponding mouse operation mode |
| Launch keyboard | Tap to launch the keyboard; choose between the phone keyboard and the built-in virtual keyboard |
| Mouse wheel | Optional reverse scrolling and a custom number of scroll lines |
| F-key area | Regular keys can be assigned `F13`–`F24` |
| Volume | Choose volume up / volume down / mute; requires disabling Sunshine's "Always send scancodes" |
| Screenshot | Captures the current streaming frame; screenshots are saved to the `/0/Pictures/MoonlightPhotos/` directory |
| Recording | Records the current streaming frame; recordings are saved to the `/0/Pictures/MoonlightVideos/` directory |
| Send clipboard | Reads the client's clipboard and then types it on the host |
| Operation recording | Records operations such as button presses and mouse swipes, with a customizable loop interval |
| Device parameters | Displays this device's battery level, temperature, frequency, and other info |

**New settings:**

| Feature | Description |
| --- | --- |
| Menu display method | Swipe from the side to show the menu / tap the floating ball to show the menu |
| Floating ball | Supports custom size and custom PNG/GIF images |
| Auto snap | In edit mode, virtual buttons automatically snap and align when brought close |
| Virtual cursor | Displays the mouse position on the client; only takes effect in trackpad mode |
| Long-press turbo | When enabled in a button's edit menu, long-pressing the button triggers turbo (continuous firing) |
| Linear trigger | After enabling it in the LT/RT trigger edit menu, you can customize the long-press duration to simulate a 0 - 100 trigger travel; the maximum trigger travel is configurable
| Gyroscope as right stick | Uses the client's gyroscope to emulate gamepad right stick operations; sensitivity, direction inversion, etc. can be customized |
| Button fade-out | Hides virtual buttons after 5 seconds of inactivity; tap the screen to show them again |

**Modified:**

| Feature | Description |
| --- | --- |
| Performance parameters | Refresh interval reduced to 500ms; editing parameters now supports tap-to-input, and `line break`, `1% low FPS`, `stream FPS`, `packet loss`, etc. have been added |
| `Group keys` | Logic changed to `button group`; deleting one no longer deletes the other buttons in the group, and you no longer need to enter `DELETE` |
| Built-in virtual keyboard | Adaptively scales to the screen size, with 100-level transparency adjustment |
| Button generation logic | New keys default to the center of the screen, avoiding being placed off-screen and becoming uneditable |
| Button parameters | Supports tapping the numbers to edit directly, such as button width, height, and coordinates |
| Button text | Supports pressing Enter to display multiple lines and automatically adjusts the font size to fit the button size |

</details>

### Configuration management:

<details><summary>Expand to view</summary>

| Feature | Description |
| --- | --- |
| Edit button scheme | Edit custom virtual button layouts directly without starting a stream |
| Default button style | Customize the preset style for newly added buttons |
| Button scheme management | Rename, delete, and reorder existing button schemes, and export them as a QR code for sharing |
| Streaming configuration management | Manage or create new Moonlight streaming configurations that can be switched and used independently per PC/app |
| Import/Export configuration | In addition to button schemes, you can also export Moonlight settings and custom wallpapers, etc.; imports are compatible with the original `.mdat` with the MD5 check removed |

</details>

## Other:

**Features that cannot be added:**

<details><summary>Expand to view</summary>

| Feature | Description |
| --- | --- |
| Dynamic bitrate | Not possible with the original Sunshine; requires switching to foundation-sunshine |
| Virtual display | Not possible with the original Sunshine; use a GPU spoofing dongle or install VDD instead |
| Clipboard sync | The original Sunshine can only send the clipboard; two-way sync requires switching to Apollo |
| GPU frequency/usage monitoring | Varies greatly across devices, and normal app permissions can only read empty values |

</details>

**Minimum bitrate table (Mbps):**

| Resolution | 30 FPS | 60 FPS | 120 FPS | 165 FPS |
| :---: | :---: | :---: | :---: | :---: |
| 1080p | 10 | 20 | 28 | 32 |
| 2K | 16 | 30 | 42 | 48 |
| 4K(HEVC/AV1) | 20 | 38 | 52 | 60  |
| 4K(H.264) | 30 | 55 | 75 | 85  |

**Documentation:**

[Project structure and build documentation](build.en.md)

## Screenshots:

Main interface and settings:

<img width="1080" height="818" alt="1" src="https://github.com/user-attachments/assets/7ebc33d9-edef-43ce-b108-3acd84d16a42" />

Edit button scheme:

<img width="1080" height="494" alt="2" src="https://github.com/user-attachments/assets/688df8c3-0edc-4acf-aa33-28d92241eee4" />

Two-finger gestures:

<img width="1080" height="494" alt="3" src="https://github.com/user-attachments/assets/1b711b91-3249-4994-a97d-1b73c3439f35" />

Gamepad test:

<img width="1080" height="498" alt="4" src="https://github.com/user-attachments/assets/496e5a24-f1d3-4524-bccc-08081cb19bdc" />
