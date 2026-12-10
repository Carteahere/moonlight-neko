## Introduction:

[中文](README.md) | [English](README.en.md)

Based on a modified version of 西瓜hub (WACrown) and the original design, tuned to preserve the original feel while adding more customization features, along with UI scaling for tablets and more.

**Download:** [Releases](https://github.com/Carteahere/moonlight-neko/releases/)

## Features:

### Main interface:

**Added:**
- `Open desktop by default` in the PC long-press menu: when enabled, tapping the PC enters streaming directly instead of the app list screen
- `Computer note` in the PC long-press menu: the note is displayed below the model name
- `Change cover` in the PC long-press menu: image ratio 1:1, supports JPG/PNG/GIF
- `UI scale` setting: 20% – 200%, convenient for tablet display
- `Custom wallpaper` setting: replaces the background of the home page and the app list page
- `Auto rotate` switch: ignores the system orientation lock
- `Gamepad test`: locally test gamepad button mappings, vibration, and more

**Modified:**
- Updated dependencies, minSdk 16 → 21
- Updated the controller driver; touchpads and motion sensors are theoretically supported
- Removed settings that had no real effect

----

### Streaming:

**Added:**
- `Quick settings` side-swipe menu item: set two-finger zoom, stretch to fullscreen, auto rotate, etc. while streaming
- `Screen off action` setting: choose to pause streaming / save the connection when the screen turns off
- `Custom resolution` setting: unlimited; you can even enter 40K
- `Two-finger zoom` switch: pinch to zoom in/out and rotate, with automatic 180°/90° alignment, similar to Bilibili's two-finger zoom gesture
- `Change renderer` setting: StreamView can use SurfaceView or TextureView rendering
- `Volume sync` switch: when the client changes the volume, the host volume changes in sync; requires disabling Sunshine's "Always send scancodes"

**Modified:**
- Support for more frame rates: 100 / 120 / 144 / 165 / 180 / Unlimited
- In picture-in-picture mode, the small window automatically hides the floating buttons
- Increased the streaming bitrate limit to 1000 Mbps, with support for tapping the number to edit it directly

----

### Virtual buttons:

**Added:**

- Menu display method: swipe from the side to show the menu / tap the floating ball to show the menu
- The floating ball supports a custom size and custom PNG/GIF images; in this mode, pressing Back twice exits the stream
- `Auto snap` switch: in edit mode, virtual buttons automatically snap and align when brought close to each other
- `Switch configuration` key: tap to switch directly to the corresponding configuration
- `Launch keyboard` key: tap to launch the keyboard directly; choose between the phone keyboard and the built-in virtual keyboard
- `Mouse wheel` key: supports reverse scrolling and a custom number of scroll lines
- `Screenshot` key: captures the current streaming frame; screenshots are saved to the `/0/Pictures/Moonlight/` directory
- `Volume` key: choose volume up / volume down / mute; requires disabling Sunshine's "Always send scancodes"

**Modified:**

- `Simplified info`: parameter refresh interval reduced to 500ms; streaming parameters can now be tapped as a whole to edit, and line breaks have been added
- `Group keys`: logic changed to `button group`; deleting a group no longer deletes the other buttons in the group, and you no longer need to enter `DELETE`
- New virtual keys now default to the center of the screen, avoiding being placed off-screen and becoming uneditable
- The built-in virtual keyboard now adapts to the screen size
- Virtual button parameters support tapping the numbers to edit directly, such as button width, height, and coordinates

----

### Configuration management:

- Edit button scheme: edit custom virtual button layouts directly without starting a stream
- Configuration management: displays all current configurations and supports renaming, deleting, and drag-to-reorder
- Backup configuration: in addition to button schemes, you can also export Moonlight settings and custom wallpapers, etc.; compatible with importing original `.mdat` files, and the `.mdat` MD5 check has been removed

## Other:

### Documentation:

[Project structure and build documentation](build.en.md)

### Screenshots:

Main interface and settings:

<img width="1080" height="820" alt="1" src="https://github.com/user-attachments/assets/2093b08a-1389-4e28-8ad3-86912b176a51" />

Edit button scheme:

<img width="1080" height="990" alt="2" src="https://github.com/user-attachments/assets/b49d2c4e-0b57-4849-9cd2-4876d0e09987" />

Two-finger rotation:

<img width="1080" height="494" alt="3" src="https://github.com/user-attachments/assets/1b711b91-3249-4994-a97d-1b73c3439f35" />

Gamepad test:

<img width="1080" height="494" alt="4" src="https://github.com/user-attachments/assets/573033fd-cc17-4e64-bced-f90ddb17eec2" />
