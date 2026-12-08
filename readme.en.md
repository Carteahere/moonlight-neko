## Introduction:

[中文](readme.md) | [English](readme.en.md)

Based on the WACrown (西瓜hub) remaster and the original design, tuned to preserve the original feel while adding more customization options, UI scaling for tablets, and more.

**Download:** [Releases](https://github.com/Carteahere/moonlight-neko/releases/)

## New Features:

### Main interface:

- Added `Open desktop by default` to the PC long-press menu; when set, tapping the PC starts streaming directly instead of opening the app list
- Added `Computer note` to the PC long-press menu; the note is displayed below the model name
- Added a customizable `UI scale` (25%–200%) for a better fit on tablets
- Added `Custom wallpaper`, shown on the home page and the app list page
- Added `Auto rotate`, which takes effect in landscape mode when enabled
- Upgraded dependencies; minSdk raised to 21
- Removed settings that had no real effect

### Streaming:

- In picture-in-picture mode, the small window automatically hides all floating buttons
- Increased the maximum streaming bitrate to 500 Mbps; tap the number to edit it directly
- Added `Screen off action`, with an option to keep the stream running when the screen turns off
- Added `Custom resolution` — you can even enter 16K
- Added more frame rate options: 100 / 120 / 144 / 165 / 180 / Unlimited
- Synced the official controller driver; controller touchpads are theoretically supported

### Virtual buttons:

- Menu display: swipe from the side / tap the floating ball
- The floating ball supports a custom size and custom PNG/GIF images; in floating ball mode, pressing Back twice exits the stream
- Added an `Auto snap` switch; in edit mode, virtual buttons snap to and align with each other when moved close
- Added a `Switch configuration` button; tap it to switch directly to the corresponding configuration
- Added a `Launch keyboard` button; tap it to open the keyboard, choosing between the phone keyboard and the built-in virtual keyboard
- Reworked `Group keys` into `Button group`: deleting a group no longer deletes the other buttons in it, and you no longer need to type `DELETE` to confirm deletion
- Changed the new-key creation logic: new keys are centered on screen by default, so they can no longer spawn off-screen and become uneditable
- Virtual button parameters such as width, height and coordinates can be edited by tapping the numbers directly

### Configuration management:

- Edit button layout: edit custom virtual button layouts directly without starting a stream
- Configuration management: lists all current configurations and supports renaming, deleting and drag-to-reorder
- Backup Configurations: Export not only key mappings but also Moonlight settings and custom wallpapers. Supports importing original `.mdat` files; the exported `.mdat` files have the MD5 checksum removed.

## Other:

### Documentation:

[Project structure and build documentation](build.en.md)

### Screenshots:

<img width="1080" height="820" alt="1" src="https://github.com/user-attachments/assets/44865e0c-d591-40ba-ab9d-ccb8d86acfcd" />
