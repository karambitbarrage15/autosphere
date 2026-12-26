# AutoSphere — Global Engineering Handover Guide

## 1. Quick Build & Test

```powershell
# Run pure Java DSP & Safety tests
.\gradlew.bat :core:audio-safety-java:test

# Run all JVM unit tests across modules
.\gradlew.bat testDebugUnitTest

# Run Android Lint & assemble debug APK
.\gradlew.bat lintDebug assembleDebug
```

## 2. Simulated Telemetry vs. Production AAOS Boundary

| Layer | Current PoC (AutoSphere) | Future Production Swap |
| :--- | :--- | :--- |
| Vehicle Speed / Gear / TPMS / SOC | `SimulatedVehicleRepository` + `VehicleTelemetrySimulator` (2 Hz) | `CarPropertyManager` (`VehiclePropertyIds.*`) implementing `VehicleRepository` |
| CAN Frame Inspector | `SimulatedCanBusEncoder` (illustrative hex payloads) | Diagnostic CAN bridge service |
| Audio DSP / Fader / EQ | `SoundFieldCalculator.java` + `SpeedVolumeCompensator.java` + Media3 volume/gain | OEM Amplifier / A2B DSP Hal via `CarAudioManager` |
| Voice Assistant | Deterministic offline `VoiceCommandParser` | Automotive Voice Interaction Service |

**ViewModels, Fragments, and pure Java core logic require zero changes** when swapping implementations behind Hilt bindings in `app/src/main/java/com/autosphere/hmi/di/AppModules.kt`.

## 3. 3-Minute Interview Demo Script

1. **Brand Experience (30s):** Open **Studio** tab → switch *Studio Gold → Electric Ice → Sport Crimson* and listen to the distinct brand chime ducking active music.
2. **Sound Stage & SDVC (45s):** Play a bundled offline track → open **Sound** tab → drag the cabin focal puck from center to Driver corner (FL/FR/RL/RR/Sub dB matrix updates live via Java `SoundFieldCalculator`).
3. **Highway Alert & AudioFocus Ducking (45s):** Tap top-bar Scenario chip → **Highway Alert** → observe Caution banner, safety chime ducking (`-14 dB`), Room Alert Log entry, and SDVC boost rising with speed.
4. **Reverse & Drive Lockout (30s):** Open **Vehicle** tab → shift Gear **R** (proximity arc overlay + audio duck) → shift **P** → open **CAN Inspector** and export alerts CSV.
5. **Dual-Driver / Valet Profile (30s):** Tap top-bar Profile chip → switch **Driver B** (metric/imperial + climate + theme swap instantly) → switch **Valet Mode** (brand/EQ locked + 60 km/h speed alert).
