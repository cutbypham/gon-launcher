# Gon: Minimalist Launcher

A clean, fast, distraction-free Android home screen launcher built with **Kotlin** and **Jetpack Compose**.

> *Gọn* (Vietnamese) — neat, tidy, clutter-free.

<p align="center">
  <img src="docs/screenshot.jpg" width="180" alt="Gon: Minimalist Launcher home screen" />
  <img src="docs/screenshot-2.jpg" width="180" alt="Gon: Long-press quick actions menu" />
  <img src="docs/screenshot-3.jpg" width="180" alt="Gon: Settings & Hidden Apps" />
  <img src="docs/screenshot-4.jpg" width="180" alt="Gon: Swipe Left & Right custom shortcuts" />
</p>

## Features (v1)

- **Pure `#000000` OLED black** background
- **One single screen** — all unhidden apps auto-scaled to fit, zero left/right swiping
- **Zero clutter** — no widgets, clock, date, or calendar
- **Swipe Left / Right shortcuts** — assign any app or quick action to swipe left/right
- **Ergonomic bottom-right sorting** — most-opened apps automatically gravitate to the bottom-right thumb zone (tracked locally, no `UsageStats` permission needed)
- **Hide apps** — long-press any app to hide it (with Undo snackbar), restore anytime from the subtle bottom-left button
- **3 display styles** — *Icons + Labels*, *Icons Only*, or *Text List*
- **Play Store friendly** — uses `<queries>` instead of `QUERY_ALL_PACKAGES`

## Build & Install

### Option 1: GitHub Actions (zero local install)
Every push to `main` builds `app-debug.apk` in the **Actions** tab. Download the artifact and install via USB:

```bash
adb install app-debug.apk
```

### Option 2: Local CLI
Requires JDK 17 + Android SDK (`platforms;android-35`, `build-tools;35.0.0`):

```bash
gradle assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Tech Stack

- **Kotlin 2.0** + **Jetpack Compose** (Material 3)
- **Min SDK:** 26 (Android 8.0) · **Target SDK:** 35
- **Zero extra bloat:** R8 shrinking enabled for release builds

## License

MIT © [cutbypham](https://github.com/cutbypham)
