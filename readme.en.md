## Introduction:

[中文](README.md) | [English](README.en.md)

Based on the WACrown (西瓜hub) remaster and the original design, tuned to preserve the original feel while adding more customization features, including UI scaling for tablets.

**Download:** [Releases](https://github.com/Carteahere/moonlight-neko/releases/)

## New Features:

### Main interface:

- Added `Open desktop by default` to the PC long-press menu; when set, tapping the PC starts streaming directly instead of opening the app list
- Added `Computer note` to the PC long-press menu; the note is displayed below the model name
- Added `UI scale` (20%–200%) for better display on tablets
- Added `Custom wallpaper`, shown on the home page and the app list page
- Added `Auto rotate`, which ignores the system orientation lock
- Upgraded dependencies; minSdk raised to 21
- Removed settings that had no real effect

### Streaming:

- Added `Screen off action`, with an option not to automatically exit the stream when the screen turns off
- Added `Custom resolution` — you can even enter 40K
- Added more frame rates: 100 / 120 / 144 / 165 / 180 / Unlimited
- In picture-in-picture mode, the small window automatically hides the floating buttons
- Increased the maximum streaming bitrate to 1000 Mbps; tap the number to edit it directly
- Synced the official controller driver; controller touchpads are theoretically supported

### Virtual buttons:

**Added:**

- Menu display: swipe from the side to show the menu / tap the floating ball to show the menu
- The floating ball supports a custom size and custom PNG/GIF images; in this mode, pressing Back twice exits the stream
- Added an `Auto snap` switch; in edit mode, virtual buttons automatically snap and align when moved close to each other
- Added a `Switch configuration` button; tap it to switch directly to the corresponding configuration
- Added a `Launch keyboard` button; tap it to open the keyboard, choosing between the phone keyboard and the built-in virtual keyboard

**Modified:**

- `Simplified info` refresh interval changed to 500ms
- Reworked `Group keys` into `Button group`: deleting a group no longer deletes the other buttons inside it, and you no longer need to type `DELETE`
- New keys now default to the center of the screen, preventing them from spawning off-screen and becoming uneditable
- The built-in virtual keyboard now adapts to the screen size
- Virtual button parameters such as width, height and coordinates can be edited by tapping the numbers directly

### Configuration management:

- Edit button scheme: edit custom virtual button layouts directly without starting a stream
- Configuration management: shows all current configurations and supports renaming, deleting, and drag-to-reorder
- Backup configuration: besides button schemes, you can also export Moonlight settings and custom wallpaper / floating ball; supports importing original `.mdat` files, and the MD5 check for `.mdat` files has been removed

## Other:

### Documentation:

[Project structure and build documentation](build.en.md)

### Screenshots:

Main Interface and Settings:

<img width="1080" height="820" alt="1" src="https://github.com/user-attachments/assets/9210b88e-7e43-4210-a83b-99293e01787e" />

Edit Key Bindings:

<img width="1080" height="990" alt="2" src="https://github.com/user-attachments/assets/b49d2c4e-0b57-4849-9cd2-4876d0e09987" />
