# PenDock

PenDock brings a customizable M-Pencil shortcut ring and a resizable stylus battery widget to compatible Huawei MatePad tablets. Double-tap the side of the stylus to open the ring near the pen tip and launch favorite apps or use system tools.

## Install

Download the APK from [GitHub Releases](https://github.com/gigabeat89/PenDock/releases) and open it on your MatePad.

1. Open PenDock and tap the power icon to enable the ring. Grant **Display over other apps** if prompted, then return to PenDock and enable the ring.
2. Tap **Add app** to customize the ring. Select up to 10 items in total, including apps and built-in tools. Press and hold a row, then drag it to reorder the items. The preview updates while you drag.
3. Hold M-Pencil near the screen and double-tap its side. Hover over an icon to see its label, then tap to select it. Hover over the center to see the battery level when the tablet reports it.

Tap outside the ring or double-tap the stylus again to dismiss it. With **Use only the pen in the ring** enabled, touching the screen or clicking the touchpad dismisses the ring. Turn that setting off to select actions with touch or a touchpad. Enable **Open the ring only near the screen** to require the tablet to detect the pen tip near the display. With this option off, a double-tap opens the ring at the center of the screen when the tablet cannot locate the pen tip.

Under **Ring appearance** (directly below **Ring preview**), choose from 6 **Ring styles** (Petals, Orbit, Glass, Hexa, Dial, or Minimal), adjust **Ring size** with the slider (70%–135% of the normal size), and adjust **Dim screen when ring is open** (0%–70%) and **Blur screen when ring is open**. Under **Pen controls**, set **Open shortcuts as** (Floating, Split screen, or Full screen), adjust the **Floating window size** when Floating is selected, and keep **Start ring automatically after reboot** enabled. You can also add the **PenDock** Quick Settings tile in Control Panel to toggle the ring on or off.

The gear icon opens **Settings**, where you can choose English or Thai, set the theme to Light, Dark, or System, and **Check for updates** from GitHub Releases. New installations default to English and Light.

## Pen battery widgets

Add **Pen Battery (Resizable)** from the Home screen widget picker. It starts at 1×1. On launchers that support resizing, press and hold the widget and drag a handle to switch between the compact, large square, wide, and tall layouts.

The widget follows PenDock’s appearance setting and uses English labels. It displays the model, battery percentage, and charging status reported by the tablet. The meter turns red below 20%. If battery data is missing, it displays **Unavailable**.

## Tools and permissions

Use the **Permissions** panel to enable the services for the features you use.

| Feature | Setup and behavior |
| --- | --- |
| Screenshot and screen lock | Enable **PenDock · Screenshot and screen lock** in Accessibility. The ring calls the system screenshot and lock actions. |
| Floating window | Enable **PenDock · Window status** and **PenDock · Screenshot and screen lock**. Smoothly shrinks the active full-screen app into a floating window (adapting to remembered HarmonyOS resized scales). Tapping an already-floating app's icon on Home, the dock, or the PenDock ring highlights it with a soft white heartbeat glow and background spotlight dim. The floating-window tool is disabled on Home, when the current app is already floating, or when the app does not support floating windows. Opening a shortcut as a floating window can fall back to full screen if the system or app restricts floating windows. |
| Split screen | Enable **PenDock · Window status** and **PenDock · Screenshot and screen lock**. Places the current app in the primary split half and opens a second-app picker with pinned shortcuts, recent apps, and instant search on the other half (tap **Close** or press Back to expand back to full screen). Also available as a shortcut launch mode to pair a pinned app alongside the current app. |
| Laser pointer | Opens a full-screen transparent presentation laser pointer with a glowing hover dot, fading drag trail, and selectable colors (red, green, blue). Double-tap the stylus, press Back, or tap **Close** to exit. |
| Circle to Search | Enable **PenDock · Circle to Search** (Android 11 or later). Circle an area with the pen, then search with **Google Lens** or **Baidu 识图**, or choose **Share**, **Copy**, or **Save** to `Pictures/PenDock`. Use the gear beside Circle to Search to switch the provider to **Baidu 识图** and to toggle the extra actions. With all extra actions off, circling opens the chosen provider directly. Baidu uses its consumer website and asks before uploading the circled image. Temporary cropped images stay in the app cache for up to one day. |
| Excluded apps | Enable **PenDock · Window status**, then add apps in **Excluded apps** to keep PenDock from opening over them. GoPaint, Notepad, and Notes are excluded by default when installed. Your saved exclusions are preserved when you update PenDock. |

If Huawei stops PenDock in the background, use **Battery → Launch manager** to turn off **Manage automatically** for PenDock and enable **Run in background**. To keep PenDock open when you tap **Close all**, swipe down on its card in Recent tasks to lock it. The info buttons in PenDock show both steps.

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
