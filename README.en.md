## Introduction:

[中文](README.md) | [English](README.en.md)

Based on a modified version of 西瓜hub (WACrown) and the original design, tuned to preserve the original feel while adding more customization features, along with UI scaling for tablets and more.

**Download:** [Releases](https://github.com/Carteahere/moonlight-neko/releases/)

## Features:

### Main interface:

**Added:**

| Type | Feature | Description |
| --- | --- | --- |
| PC long-press menu | Open desktop by default | When enabled, tapping the PC enters streaming directly instead of the app list screen |
| PC long-press menu | Computer note | The note is displayed below the model name |
| PC long-press menu | Change cover | Image ratio 1:1, supports JPG/PNG/GIF |
| Settings | UI scale | 20% - 200%, convenient for tablet display |
| Settings | Custom wallpaper | Replaces the background of the home page and the app list page |
| Switch | Auto rotate | Ignores the system orientation lock |
|  Interface | Gamepad test | Locally test gamepad button mappings, vibration, etc. |

**Modified:**

| Feature | Description |
| --- | --- |
| Updated dependencies | minSdk 16 → 21 |
| Updated gamepad driver | Touchpads and motion sensors are theoretically supported |

----

### Streaming:

**Added:**

| Type | Feature | Description |
| --- | --- | --- |
| Settings | Quick settings menu | Set two-finger zoom, auto rotate, and send clipboard, etc. while streaming |
|  Switch | Multi-touch | Supports 10-point touch when enabled; two-finger gestures and the three-finger keyboard launch are blocked |
| Settings | Screen off action | Choose to pause streaming / keep the connection when the screen turns off |
| Settings | Custom resolution | Unlimited; you can even enter 40K |
| Switch | Two-finger zoom | Pinch to zoom in/out and rotate, with automatic 180°/90° alignment, similar to Bilibili's two-finger zoom gesture |
| Settings | Change renderer | StreamView can use SurfaceView or TextureView rendering |
| Switch | Volume sync | When the client changes the volume, the host volume changes in sync; requires disabling Sunshine's "Always send scancodes" |

**Modified:**

| Feature | Description |
| --- | --- |
| Frame rate setting | Supports 100 / 120 / 144 / 165 / 180/ Unlimited |
| Picture-in-picture mode | The small window automatically hides the floating buttons |
| Bitrate limit | Increased to 1000 Mbps, with support for tapping the number to edit it directly |

----

### Virtual buttons:

**Added:**

| Feature | Description |
| --- | --- |
| Menu display method | Swipe from the side to show the menu / tap the floating ball to show the menu |
| Floating ball | Supports custom size and custom PNG/GIF images; in this mode, pressing Back twice exits the stream |
| `Auto snap` switch | In edit mode, virtual buttons automatically snap and align when brought close to each other |
| `Switch configuration` key | Tap to switch directly to the corresponding configuration |
| `Launch keyboard` key | Tap to launch the keyboard directly; choose between the phone keyboard and the built-in virtual keyboard |
| `Mouse wheel` key | Supports reverse scrolling and a custom number of scroll lines |
| `Screenshot` key | Captures the current streaming frame; screenshots are saved to the `/0/Pictures/Moonlight/` directory |
| `Volume` key | Choose volume up / volume down / mute; requires disabling Sunshine's "Always send scancodes" |
| `Send clipboard` key | Directly type the client's clipboard contents |

**Modified:**

| Feature | Description |
| --- | --- |
| `Simplified info` | Parameter refresh interval reduced to 500ms; streaming parameters can now be tapped as a whole to edit, and line breaks have been added |
| `Group keys` | Logic changed to `button group`; deleting a group no longer deletes the other buttons in the group, and you no longer need to enter `DELETE` |
| Built-in virtual keyboard | Adapts to the screen size |
| Virtual button generation logic | New keys default to the center of the screen, avoiding being placed off-screen and becoming uneditable |
| Virtual button parameters | Supports tapping the numbers to edit directly, such as button width, height, and coordinates |

----

### Configuration settings:

| Feature | Description |
| --- | --- |
| Edit button scheme | Edit custom virtual button layouts directly without starting a stream |
| Configuration management | Displays all current configurations and supports renaming, deleting, and drag-to-reorder |
| Backup configuration | In addition to button schemes, you can also export Moonlight settings and custom wallpapers, etc.; compatible with importing original `.mdat` files, and the `.mdat` MD5 check has been removed |

## Other:

**Features that cannot be added:**

| Feature | Description |
| --- | --- |
| Dynamic bitrate | Not possible with the original Sunshine; requires switching to foundation-sunshine |
| Virtual display | Not possible with the original Sunshine; use a GPU spoofing dongle or install VDD instead |
| Clipboard sync | The original Sunshine can only send the clipboard; two-way sync requires switching to Apollo |

**Documentation:**

[Project structure and build documentation](build.en.md)

## Screenshots:

Main interface and settings:

<img width="1080" height="820" alt="1" src="https://github.com/user-attachments/assets/2093b08a-1389-4e28-8ad3-86912b176a51" />

Edit button scheme:

<img width="1080" height="990" alt="2" src="https://github.com/user-attachments/assets/b49d2c4e-0b57-4849-9cd2-4876d0e09987" />

Two-finger rotation:

<img width="1080" height="494" alt="3" src="https://github.com/user-attachments/assets/1b711b91-3249-4994-a97d-1b73c3439f35" />

Gamepad test:
<img width="1080" height="494" alt="4" src="https://github.com/user-attachments/assets/573033fd-cc17-4e64-bced-f90ddb17eec2" />
