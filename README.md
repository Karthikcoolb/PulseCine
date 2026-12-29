<p align="center">
  <img src="docs/screenshots/banner.png" alt="Rumblex banner" width="100%" />
</p>

<p align="center">
  <a href="https://github.com/Karthikcoolb/PulseCine/releases/download/v2.0.0/Rumblex-v2.0.0.apk"><strong>Download Rumblex v2.0.0 APK</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Karthikcoolb/PulseCine/releases/tag/v2.0.0">Release Notes</a>
  &nbsp;·&nbsp;
  <a href="LICENSE">MIT License</a>
</p>

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-library.png" width="30%" alt="Rumblex video library" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/02-player.png" width="30%" alt="Rumblex video player with gestures and PiP" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/03-settings.png" width="30%" alt="Rumblex settings and haptics controls" />
</p>

---

## Features

- **Modern Video Player UI**
  - Dedicated **Videos**, **Folders**, **Stream**, and **Settings** tabs.
  - Real device thumbnails with resolution tags (`4K`, `1080p`, `720p`), duration badges, search, and List/Grid toggle.
  - **Continue Watching** card with automatic resume position.
  - **5 Themes:** Obsidian, AMOLED Black, Violet, Cyan, and Minimal Light.
- **Gestures & Playback**
  - **Horizontal swipe** right / left to seek forward or back with timestamp preview.
  - **Vertical swipe** left / right side for Brightness and Volume.
  - **Pinch out / in** to zoom smoothly (`1.0×` – `3.0×`) and pan when zoomed.
  - **Double-tap** left / right for `±10s` seek.
  - **Picture-in-Picture (PiP)** button + optional auto-PiP when pressing Home.
  - Screen Lock, Loop, Mute, Sleep Timer, Playback Speed (`0.5×–2.0×`), Aspect Ratio (`FIT / ZOOM / FILL`), sidecar subtitles (`.srt` / `.vtt`), and Software Decoder fallback toggle.
- **Clean, Non-Continuous Haptics Engine**
  - **Punchy Only** default feel: stays completely quiet during dialogue and calm scenes, firing only on low-frequency drops, impacts, crashes, and heavy revs.
  - Switchable between **Punchy Only**, **Balanced**, and **Immersive**.
  - **2nd-order Butterworth 80 Hz biquad low-pass filter** + voice-band dialogue suppression + hard silence floor + enforced resting gaps between bursts.
  - **Engine toggle:** **Smart DSP** or Android's hardware audio-coupled **`HapticGenerator`** (when supported by device hardware).
  - Tiered output: Android 16 PWLE `BasicEnvelopeBuilder` → Composition Primitives → Amplitude Waveforms → Basic fallback.
  - Sidecar **`.ahap`** track sync, Bluetooth latency offset (`0–400 ms`), sensitivity slider, and table auto-mute.

---

## Device Haptics Tips

1. Ensure **Settings → Sound & vibration → Haptic feedback** is turned **ON**.
2. Turn **Battery Saver OFF** while watching for full linear motor strength.
3. For wireless earbuds, set **Bluetooth Delay** to `+150 ms` – `+220 ms`.

---

## Build from Source

```bash
./gradlew assembleRelease
```

Output APK: `app/build/outputs/apk/release/app-release.apk`

---

## Credits & License

**Developed by Karthik** · Licensed under the [MIT License](LICENSE).
