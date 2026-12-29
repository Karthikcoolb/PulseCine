<p align="center">
  <img src="docs/screenshots/banner.png" alt="Rumblex banner" width="100%" />
</p>

<p align="center">
  <em>(formerly PulseCine)</em>
</p>

<p align="center">
  Inspired by Apple TV's haptic F1 trailer on iPhone—an open-source Android video player that brings clean, dialogue-free real-time haptics to any video.
</p>

<p align="center">
  <a href="https://github.com/Karthikcoolb/Rumblex/releases/download/v2.0.0/Rumblex-v2.0.0.apk"><strong>Download Rumblex v2.0.0 APK</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Karthikcoolb/Rumblex/releases/tag/v2.0.0">Release Notes</a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Karthikcoolb/Rumblex/issues/new">Report Device Tier</a>
  &nbsp;·&nbsp;
  <a href="LICENSE">MIT License</a>
</p>

---

## How Punchy Mode Feels

<p align="center">
  <img src="docs/screenshots/pulse-demo.gif" alt="Rumblex Punchy DSP pulse meter preview" width="92%" />
</p>

*Illustrative DSP preview: raw audio stays active during dialogue, while **Rumblex (`Punchy`)** stays silent until real low-end hits—pit stops, engine surges, gear shifts, and crashes—land.*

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

- **Requirements & Streaming**
  - **Android 8.0+** (`minSdk 26`, `targetSdk 36`).
  - **Local playback:** MP4, MKV, MOV, WEBM, and external *"Open with Rumblex"* intents.
  - **Stream protocols:** HTTP / HTTPS direct video files and **HLS (`.m3u8`)** via Media3/ExoPlayer.
- **Modern Video Player UI**
  - Dedicated **Videos**, **Folders**, **Stream**, and **Settings** tabs.
  - Device video thumbnails with resolution tags (`4K`, `1080p`, `720p`), duration badges, search, and List/Grid toggle.
  - **Continue Watching** card with automatic resume position.
  - **5 Themes:** Obsidian, AMOLED Black, Violet, Cyan, and Minimal Light.
- **Gestures & Playback**
  - **Horizontal swipe** right / left to seek forward or back with timestamp preview.
  - **Vertical swipe** left / right side for Brightness and Volume.
  - **Pinch out / in** to zoom smoothly (`1.0×` – `3.0×`) and pan when zoomed.
  - **Double-tap** left / right for `±10s` seek.
  - **Picture-in-Picture (PiP)** button + optional auto-PiP when pressing Home.
  - Screen Lock, Loop, Mute, Sleep Timer, Playback Speed (`0.5×–2.0×`), Aspect Ratio (`FIT / ZOOM / FILL`), sidecar subtitles (`.srt` / `.vtt`), and Software Decoder fallback toggle.
- **Clean, Dialogue-Free Haptics Engine**
  - **Punchy** default feel: stays quiet during dialogue and calm scenes, firing only on low-frequency drops, impacts, crashes, and heavy revs.
  - Switchable between **Punchy**, **Balanced**, and **Immersive**.
  - **2nd-order Butterworth 80 Hz biquad low-pass filter** + voice-band dialogue suppression + hard silence floor + enforced resting gaps between bursts.
  - **Processing engine:** **Smart DSP** or Android's hardware audio-coupled **`HapticGenerator`** (when supported by device hardware).
  - Sidecar **`.ahap`** track sync, Bluetooth latency offset (`0–400 ms`), sensitivity slider, and table auto-mute.

---

## Device Compatibility & Haptic Tiers

Linear-motor phones (X-axis LRAs on modern flagships/mid-rangers) feel closest to Apple TV's haptic F1 trailer. Phones with simpler motors automatically fall back so playback always works:

| Tier | API / Hardware | Feel |
| :--- | :--- | :--- |
| **Tier 1 · Android 16 PWLE** | Android 16+ with `areEnvelopeEffectsSupported()` | Smooth intensity + sharpness envelopes |
| **Tier 2 · Primitives + Waveform** | Linear motor with `Composition` primitives (Android 11+) | Crisp transient taps + amplitude waveforms |
| **Tier 3 · Amplitude Waveform** | `hasAmplitudeControl()` | Variable-strength pulses |
| **Tier 4 · Basic Pulse** | Standard ERM motor | On/off fallback pulses |

**Help map device support:** Check **Settings → Haptics** at the bottom to see your detected tier, and [open an issue](https://github.com/Karthikcoolb/Rumblex/issues/new) with your **phone model**, **Android version**, and **tier badge** (plus whether **HW HapticGenerator** shows as available)!

### Quick Tips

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
