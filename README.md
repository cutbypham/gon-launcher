# <img src="docs/icon.svg" width="32" align="center" alt="Gon icon" /> Gon: Minimalist Launcher

A clean, fast, distraction-free Android home screen launcher built with **Kotlin** and **Jetpack Compose**.

> *Gọn* (Vietnamese) — neat, tidy, clutter-free.

<p align="center">
  <img src="docs/screenshot.jpg" width="240" alt="Gon: Minimalist Launcher home screen" />
  <img src="docs/screenshot-3.jpg" width="240" alt="Gon: Long-press quick actions menu" />
  <img src="docs/screenshot-4.jpg" width="240" alt="Gon: Swipe Left & Right custom shortcuts" />
</p>

## Features

- **Pure `#000000` OLED black** background
- **One single screen** — all unhidden apps auto-scaled to fit, zero left/right page swiping
- **Zero clutter** — no widgets, clock, date, or calendar
- **Zero animations** — instant app launches, instant menus, and frame-0 touch feedback
- **Radial thumb-zone ranking** — most-used apps automatically form a bottom-right ergonomic arc (stored locally, no `UsageStats` permission needed)
- **Swipe Left / Right shortcuts** — assign any app or quick action to swipe left or right
- **Swipe up** — open Settings & Hidden Apps (swipe down anywhere, press Back `◀`, or press Home `●` to close)
- **Swipe down** — pull down the Android notification shade
- **Fast long-press menu (`160 ms`)** — preloaded quick actions (with icons), App info, Hide app (with Undo), and Uninstall
- **3 display styles** — *Icons Only* (default), *Icons + Text*, or *Text List*
- **Manual update checker** — check GitHub Releases directly from Settings
- **Play Store friendly** — uses `<queries>` instead of `QUERY_ALL_PACKAGES`

## Download & Install

Download the latest signed APK from [**GitHub Releases**](https://github.com/cutbypham/gon-launcher/releases/latest) (~**0.83 MB**) and open it on your Android 8.0+ device.

### Build from source (Local CLI)
Requires JDK 17 + Android SDK (`platforms;android-35`, `build-tools;35.0.0`):

```bash
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Tech Stack

- **Kotlin 2.0** + **Jetpack Compose** (Material 3)
- **Min SDK:** 26 (Android 8.0) · **Target SDK:** 35
- **Zero extra bloat:** R8 shrinking enabled for release builds

## License

MIT © [cutbypham](https://github.com/cutbypham)
