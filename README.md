# PulseCine

<p align="center">
  <img src="docs/app_icon.png" width="128" alt="PulseCine App Icon" />
</p>

<p align="center">
  <strong>Feel every engine roar, crash &amp; beat.</strong><br/>
  A native Android haptic video player inspired by Apple TV's F1 haptic trailer — tuned for modern X-axis linear motors and <strong>Android 16 (API 36)</strong> PWLE envelope haptics.
</p>

<p align="center">
  <a href="https://github.com/Karthikcoolb/PulseCine/releases/download/v1.0.0/PulseCine-v1.0.0.apk"><strong>⬇ Download PulseCine v1.0.0 APK</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Karthikcoolb/PulseCine/releases/tag/v1.0.0">Release Notes</a>
</p>

---

## Features

- **Real-Time Audio-to-Haptics DSP** inside `Media3 / ExoPlayer` (`TeeAudioProcessor`):
  - Splits audio into **sub-bass rumble** (`< 120 Hz`), **impact punch** (`120–320 Hz`), **RPM / engine texture** (`300–1400 Hz`), and **human dialogue** (`350–2600 Hz`) bands.
  - **Onset / transient detector** delivers sharp impacts for gear shifts, crashes, wheel guns, and kick drums.
  - **Adaptive gain tracking** keeps quiet trailers and loud action movies balanced.
  - **Non-blocking background worker thread** so video/audio playback never stutters.
- **Smart Dialogue Suppression**:
  - Automatically dampens vibrations during talking scenes so explosions and engine roars hit much harder.
- **4 Curated Haptic Profiles**:
  - **F1 Racing** — continuous RPM-driven sharpness + exhaust rumble
  - **Cinema** — deep rumbles + crisp transient impacts
  - **Music** — beat-synced kick pulses
  - **Subtle** — gentle background immersion
- **Tiered Hardware Haptic Engine** (auto-detected on launch):
  - **Tier 1 — Android 16 (API 36) PWLE Envelopes** (`BasicEnvelopeBuilder`) with continuous intensity + sharpness curves.
  - **Tier 2 — Composition Primitives + Amplitude Waveforms** (Android 11–15 / X-axis linear motors).
  - **Tier 3 — Amplitude Waveforms** (Android 8+).
  - **Tier 4 — Basic Pulse** fallback.
  - Uses `VibrationAttributes.USAGE_MEDIA` so HyperOS / Android treats feedback as media haptics.
- **Sidecar `.ahap` Track Playback**:
  - Load Apple Haptic and Audio Pattern (`.ahap`) JSON files synced to `ExoPlayer` timestamps for hand-crafted cinema experiences.
- **Instant Haptic Demo Buttons**:
  - Test your phone's motor immediately with *F1 Rev*, *Explosion*, *Pit Stop*, and *Heartbeat*.
- **Bluetooth Delay Offset Slider** (`0–400 ms`) to align vibrations with wireless earbuds.
- **Table-Mode Auto-Mute**:
  - Uses the accelerometer to pause vibrations when your phone rests flat & still on a desk.
- **Open Videos Anywhere**:
  - Supports MP4, MKV, MOV, WEBM, direct MP4/HLS stream URLs, and *"Open with PulseCine"* from your Gallery or File Manager.

---

## Poco F6 / HyperOS Tips

1. Go to **Settings → Sound & vibration → Haptic feedback** and make sure it is turned **ON**.
2. Turn **Battery Saver OFF** while watching for full X-axis motor intensity.
3. For wireless earbuds, increase **Bluetooth Audio Delay** (typically `+150 ms` to `+220 ms`).
4. Check the **Device Hardware Card** on the home screen to see whether your ROM exposes Android 16 PWLE envelopes or X-axis primitives (`Tier 1` / `Tier 2`).

---

## Build from Source

```bash
./gradlew assembleRelease
```

Output APK: `app/build/outputs/apk/release/app-release.apk`
(Signed with debug keystore for easy sideloading during testing.)

## Roadmap

- [ ] Offline pre-scan look-ahead pass (cached `.hapt` track per local video)
- [ ] Companion Python script for SFX/dialogue stem separation → `.ahap` export
- [ ] Optional Android `AudioPlaybackCapture` System-Wide mode for non-DRM apps
