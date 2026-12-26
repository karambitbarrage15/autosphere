# AutoSphere — Automotive Infotainment HMI

[![Live Demo](https://img.shields.io/badge/Live_Demo-GitHub_Pages-E0B462?style=for-the-badge)](https://karambitbarrage15.github.io/autosphere/)
[![Download APK](https://img.shields.io/badge/Download-Android_APK_v1.0.0-34D399?style=for-the-badge)](https://github.com/karambitbarrage15/autosphere/releases/tag/v1.0.0-mvp)

Portfolio-grade **Android Automotive Infotainment HMI** built with **Kotlin + Java**, **XML + ViewBinding**, **MVVM + Clean Architecture**, **AndroidX Media3**, **Room**, **DataStore**, **Hilt**, and **Coroutines/StateFlow** — plus a zero-build **Interactive Web Twin** (`web/`) deployable to **GitHub Pages** and **Vercel**.

Designed to align directly with automotive **Brand Experience / EPIC** workflows: branded audio experiences, acoustic sound-field control, offline demo-vehicle reliability, multi-resolution responsiveness, QA traceability, and global engineering handover.

> **Simulation Notice:** All vehicle telemetry, CAN signal frames, tire pressures, door sensors, parking distance arcs, Bluetooth audio routing, and voice commands are **simulated demo data** — not live CAN/VHAL sensors or a certified automotive safety system.

---

## Key Features

1. **Brand Audio Identity Studio** — Switch between *Studio Gold*, *Sport Crimson*, and *Electric Ice* to change palette tokens, gauge styling, default EQ curve, and synthesized brand chime timbre.
2. **Interactive 2D Cabin Sound Stage (Pure Java DSP)** — Drag the cabin focal puck to compute real-time FL/FR/RL/RR/Sub attenuation gains in dB via `SoundFieldCalculator.java`.
3. **Speed-Sensitive Dynamic Volume (SDVC)** — Pure-Java `SpeedVolumeCompensator.java` raises audio gain smoothly as simulated speed increases and estimates cabin noise floor (dBA).
4. **AudioFocus Priority Arbitration** — Thread-safe `AudioFocusArbitrator.java` arbitrates `SAFETY_CHIME (-14 dB) > REVERSE_PARK_SENSOR (-9 dB) > SIM_VOICE_PROMPT (-12 dB) > MEDIA_PLAYBACK` with live ducking readout.
5. **Dual-Driver Profiles & Valet Mode** — Instant profile switching (*Driver A / Driver B / Valet*) backed by DataStore restores climate, seat heat, EQ, sound focus, brand identity, and metric/imperial units. *Valet Mode* enforces a `60 km/h` warning cap and locks Brand/EQ controls.
6. **Persistent Offline Media3 Playback** — `AutoSphereMediaService` (`MediaSessionService` + `ExoPlayer`) plays 4 bundled stereo demo loops continuously across all modules with zero network dependency.
7. **Vehicle Diagnostics, CAN Inspector & CSV Export** — 2 Hz simulated telemetry, hysteresis-backed `VehicleAlertEvaluator.java`, Room alert/reading history, sparkline trend view, illustrative CAN signal inspector, drive trace replay, and RFC-4180 CSV export via `FileProvider`.
8. **Dual-Zone Climate Sync & Offline Voice Demo** — Dual-zone temperatures, SYNC, AC, AUTO, recirculate, front/rear defrost, fan speed, seat heat, and deterministic canned voice commands.
9. **Responsive Automotive Display Matrix** — Landscape IVI (`layout/`), Portrait vertical stack (`layout-port/`), Ultrawide single-row dashboard (`layout-w1024dp-h500dp/`), plus `values-sw600dp/` touch targets (`>= 56dp`) and sample German localization (`values-de/`).

---

## Multi-Module Architecture

```text
AutoSphere/
├── core/
│   ├── audio-safety-java/   # Pure Java 17 (zero Android deps): DSP, SDVC, AudioFocus, Alert Rules, CAN Frame
│   ├── domain/              # Pure Kotlin: Vehicle, Climate, Media, Profile, Voice models & use cases
│   ├── simulation/          # Pure Kotlin + Coroutines: 2 Hz telemetry engine, scenarios, CAN encoder, trace buffer
│   ├── persistence/         # Android lib: Room DB, DataStore prefs, repositories, CSV exporter
│   └── design/              # Android lib: 3 Brand themes, dimens, EN/DE strings, 5 custom Canvas views
└── app/                     # Android app: Hilt DI, Media3 service, MainActivity shell, 6 feature modules
```

---

## Engineering Handover Documentation

- [Architecture Decision Records (`docs/ADR-001-architecture.md`)](docs/ADR-001-architecture.md)
- [UML Diagrams (`docs/UML_DIAGRAMS.md`)](docs/UML_DIAGRAMS.md)
- [QA Test Strategy (`docs/TEST_STRATEGY.md`)](docs/TEST_STRATEGY.md)
- [ASPICE-Inspired Traceability (`docs/ASPICE_TRACEABILITY.md`)](docs/ASPICE_TRACEABILITY.md)
- [Global Handover & 3-Min Demo Script (`docs/HANDOVER.md`)](docs/HANDOVER.md)

---

## Build & Verify

```powershell
.\gradlew.bat :core:audio-safety-java:test
.\gradlew.bat :core:domain:test :core:simulation:test :core:persistence:testDebugUnitTest
.\gradlew.bat :app:lintDebug :app:assembleDebug
```
