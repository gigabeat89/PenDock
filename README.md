# PenDock

PenDock adds an M-Pencil shortcut menu and a resizable pen battery widget to compatible Huawei MatePad tablets. Double-tap the side of the pen to open your apps and tools near the pen tip or at the top right of the screen.

## Get started

Download the APK from [GitHub Releases](https://github.com/gigabeat89/PenDock/releases) and open it on your MatePad.

1. Open PenDock and grant **Display over other apps** when prompted. Use the power icon or the **PenDock** Quick Settings tile to turn the menu on or off.
2. Tap **Add app** to choose up to 10 apps and tools in total. Press and hold a row, then drag it to reorder your shortcuts. **Menu preview** updates as you drag.
3. Hold M-Pencil near the screen and double-tap its side. Tap a shortcut to run it. Tap outside the menu or double-tap the pen again to dismiss it.

## Choose a layout

Under **Menu appearance → Menu type**, choose **Ring** or **Quick Panel**. Each remembers its last style. Both use the same shortcuts and order.

| Layout | Where to find your shortcuts |
| --- | --- |
| **Ring** (default) | Around the pen tip when you double-tap its side. Hover over an icon for its name or over the center for the pen battery level. **Ring style** offers Petals, Orbit, Glass, Hexa, Dial, Minimal, and Prism. Prism shows the active shortcut and pen battery together in the center. |
| **Quick Panel → Grid** | At the top right. The first section fills a grid from left to right. The rest appear in rows below. |
| **Quick Panel → List** | At the top right, in the same order as **Menu items**, from top to bottom. |
| **Quick Panel → Bar** | At the top right, starting beside the close button and continuing to the left. Hover over an icon to see its name. The bar wraps to a second row when space is limited. |
| **Quick Panel → Sidecar** | A vertical strip on the right. Hover or hold a shortcut for a card on its left, then tap an option. Tap the shortcut directly to run its default action. |

With two or more shortcuts, tap **Sections** under **Menu items** to group shortcuts in each Quick Panel style. Tap a shortcut to start a section there. Tap it again to remove the divider. Changes save immediately for that layout and appear in **Menu preview**. Dividers stay in place when you reorder shortcuts. **Default** restores the divider after the sixth item in Grid and List and clears dividers in Bar. Sidecar starts new groups after the third and sixth items.

**Grid** and **List** show the pen battery level when available. To add, remove, or reorder shortcuts, use **Menu items** on the PenDock home screen. The order applies to all layouts.

Each layout remembers its own **Menu size** (70%–135%) and **Menu color**. Choose one hue for all tool icons or tap **Default** to restore their individual colors. Apps keep their original icons. **Menu theme** (Follow app, Light, or Dark), screen dimming (0%–70%), and blur apply to both menu types.

## Open the menu

Under **Pen controls**, you can enable **Alt + Space** or **Double-tap the status bar to open or close the menu**. Quick Panel always opens at the top right.

1. Turn on PenDock, grant **Display over other apps**, and enable **PenDock · Window status** in Accessibility.
2. Turn on status bar double-tap and choose **Pen** (default), **Finger**, or **Both**.
3. Double-tap the status bar about a quarter of the way in from either side, using the same input both times. Repeat to close. In full screen, swipe down from the top edge first.

PenDock leaves both corners and the center clear. Swipe down in the left tap area for notifications or the right one for quick settings. For the native pull-down gesture, start at the very top edge while the status bar is visible.

When you double-tap the side of M-Pencil, **Open the menu only near the screen** requires the tablet to detect the pen tip. With that option off, Ring opens in the center if the tablet cannot locate the pen. With **Use only the pen in the menu** enabled, a finger tap or touchpad click dismisses a menu opened from the side of the pen. Turn it off to select shortcuts with touch or a touchpad.

Use **Open shortcuts as** to choose Floating, Split screen, or Full screen. For Floating, adjust **Floating window size**. Enable **Start PenDock automatically after reboot** to keep the menu available after restarting your tablet.

The gear icon opens **Settings**, where you can choose English or Thai, set the theme to Light, Dark, or System, and **Check for updates** from GitHub Releases. New installations default to English and Light.

## Press and hold for more options

Tap a tool to run its usual action. Press and hold the tool in any layout, or tap **⋯** at the end of its row in Quick Panel. Choose an option to use it once without changing your saved settings.

| Tool | Options |
| --- | --- |
| **Screen translate** | Choose Box, Point, or Full screen without changing the mode saved in the translation toolbar. |
| **Circle to Search** | Choose Search, Share, Copy, or Save, then circle an area. PenDock performs the chosen action as soon as you finish circling. All four options are available even if you hide buttons in the toolbar that appears after circling. Search uses your selected provider. Baidu still asks before uploading. |
| **Extract text** | Choose Box to draw a selection or Full screen to read the whole screen. Select and copy the text you want from the result. |
| **Laser pointer** | Start with red, green, or blue. A regular tap still starts with red. |

## Pen battery widgets

Add **Pen Battery (Resizable)** from the Home screen widget picker. It starts at 1×1. On launchers that support resizing, press and hold the widget and drag a handle to switch between the compact, large square, wide, and tall layouts.

The widget follows PenDock’s appearance setting and uses English labels. It displays the model, battery percentage, and charging status reported by the tablet. The meter turns red below 20%. If battery data is missing, it displays **Unavailable**.

## Tools and permissions

Use the **Permissions** panel to enable the services for the features you use.

| Feature | Setup and behavior |
| --- | --- |
| Screenshot and screen lock | Enable **PenDock · Screenshot and screen lock** in Accessibility. The menu calls the system screenshot and lock actions. |
| Floating window | Enable **PenDock · Window status** and **PenDock · Screenshot and screen lock**. Smoothly shrinks the active full-screen app into a floating window (adapting to remembered HarmonyOS resized scales). Tapping an already-floating app's icon on Home, the dock, or the PenDock menu highlights it with a soft white heartbeat glow and background spotlight dim. The floating-window tool is disabled on Home, when the current app is already floating, or when the app does not support floating windows. Opening a shortcut as a floating window can fall back to full screen if the system or app restricts floating windows. |
| Split screen | Enable **PenDock · Window status** and **PenDock · Screenshot and screen lock**. Places the current app in the primary split half and opens a second-app picker with pinned shortcuts, recent apps, and instant search on the other half (tap **Close** or press Back to expand back to full screen). Also available as a shortcut launch mode to pair a pinned app alongside the current app. |
| Extract text | Enable **PenDock · Circle to Search** in Accessibility and download an OCR language pack in Settings or Screen translate. Text recognition runs on the device. |
| Laser pointer | Opens a full-screen transparent presentation laser pointer with a glowing hover dot, fading drag trail, and selectable colors (red, green, blue). Double-tap the stylus, press Back, or tap **Close** to exit. |
| Circle to Search | Enable **PenDock · Circle to Search** (Android 11 or later). Circle an area with the pen, then search with **Google Lens** or **Baidu 识图**, or choose **Share**, **Copy**, or **Save** to `Pictures/PenDock`. Use the gear beside Circle to Search to switch the provider to **Baidu 识图** and to toggle the extra actions. With all extra actions off, circling opens the chosen provider directly. Baidu uses its consumer website and asks before uploading the circled image. Temporary cropped images stay in the app cache for up to one day. |
| Excluded apps | Enable **PenDock · Window status**, then add apps in **Excluded apps** to keep the pen’s side double-tap from opening PenDock over them. GoPaint, Notepad, and Notes are excluded by default when installed. Your saved exclusions are preserved when you update PenDock. |

If Huawei stops PenDock in the background, use **Battery → Launch manager** to turn off **Manage automatically** for PenDock and enable **Run in background**. To keep PenDock open when you tap **Close all**, swipe down on its card in Recent tasks to lock it. The info buttons in PenDock show both steps.

## Online screen translation

Open **Screen translate** and choose the source and target languages from the toolbar. Both menus offer 33 languages. A down arrow beside a source language means its text recognition (OCR) pack needs to be downloaded. The Latin pack covers 17 languages in one download. Russian, Ukrainian, Hindi, and Greek each have a separate pack.

Recognition runs on the device. Online translation sends the recognized text and your chosen source language to Google Translate. To let Google detect the language, select **Auto-detect** in the source menu. This keeps the current OCR pack, shown under the option. Choosing a target language requires no OCR download unless you swap it to the source side.

## Offline screen translation

Open **Settings → Offline translation** to enable on-device Chinese ↔ English, Chinese ↔ Thai, or Thai ↔ English. The first time, download the model pack, or import `PenDock-Offline-ZH-EN-TH-v1.zip` from the [model release](https://github.com/gigabeat89/PenDock/releases/tag/offline-models-v1). Keep the ZIP intact. It contains the INT8 M2M100 translation models and PP-OCRv5 models needed for these directions.

The ZIP is about 454 MB, and the installed models use about 534 MB. You can transfer the ZIP from another device and import it without a connection. After installation, screen translation works without internet access or Google Mobile Services.

## Build from source

Use JDK 17, Android SDK Platform 35, and Android SDK Build Tools 35.0.0. Set `JAVA_HOME` and `ANDROID_SDK_ROOT`, then run:

```sh
./build.sh
```

The APK is written to `build/PenDock.apk`. The script generates a local test signing key on the first build. Use the same signing key for subsequent APK updates to the same installation.

- Package ID `th.pendock`
- Minimum Android API level 29
- Internet access is used for update checks, model downloads, online translation, and image search. The window services use app and activity names, focus, and window geometry. Draft notes stay in the app's private storage.

## Support

PenDock is free with no ads. If you find it useful, you can support future updates:

- **Global:** [Buy me a coffee on Ko-fi](https://ko-fi.com/gigabeat89)
- **Thailand:** Thai QR (PromptPay / TrueMoney) is available in **Settings → Buy me a coffee** inside the app.

## License

PenDock is free to use. You may share the official download links and redistribute the original, unmodified APK for free. Sale or paid distribution requires written permission. See the [PenDock Free Use License](res/raw/pendock_license.txt).
