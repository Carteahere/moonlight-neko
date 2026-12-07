## Introduction:

[中文](README.md) | [English](readme.en.md)

Built on the 西瓜hub(WACrown) remaster and the original design, tuned to preserve the original feel while adding more customization options, UI scaling for tablets, and more.

**Download:** [Release](https://github.com/Carteahere/moonlight-neko/release/)

## New Features:

### Main interface:

- Added `Open desktop by default` to the PC long-press menu; tap it to start streaming directly instead of opening the app list
- Added `Computer note` to the PC long-press menu; the note is displayed below the model name
- Added a customizable `UI scale` (25%–200%) for a better fit on tablets
- Removed settings that had no real effect

### Streaming:

- In picture-in-picture mode, the small window automatically hides all on-screen buttons
- Increased the maximum streaming bitrate to 500 Mbps; tap the number to edit it directly
- Added `Screen off action`, with an option to keep the stream running when the screen turns off
- Added `Custom resolution` — you can even enter 16K
- Added more frame rate options: 100 / 120 / 144 / 165 / 180 / Unlimited

### Virtual buttons

- Menu display: swipe from the side / tap the floating ball
- The floating ball supports a custom size and custom PNG/GIF images; in floating ball mode, pressing Back twice exits the stream
- Added an `Auto snap` switch; in edit mode, virtual buttons snap to and align with each other when moved close
- Added a `Switch configuration` button; tap it to switch directly to the corresponding configuration
- Added a `Launch keyboard` button; tap it to open the keyboard, choosing between the phone keyboard and the built-in virtual keyboard
- Reworked `Group keys` into `Button group`: deleting a group no longer deletes the other buttons in it, and you no longer need to type `DELETE` to confirm deletion
- Virtual button parameters such as width, height and coordinates can be edited by tapping the numbers directly

### Configuration management

- Edit shortcuts: edit custom virtual buttons directly without starting a stream
- Configuration management: lists all current configurations and supports renaming, deleting and drag-to-reorder
- Backup configuration: besides button layouts, Moonlight settings can be exported as `.json`, and the original `.mdat` format is supported for import
