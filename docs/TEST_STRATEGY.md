# AutoSphere — Test Strategy & QA Case Catalog

> Designed for collaborative QA handover: every critical requirement has a traceable test ID and clear pass criterion.

## 1. Test Pyramid

| Layer | Framework | Target Modules | Execution |
| :--- | :--- | :--- | :--- |
| **Pure Java Unit** | JUnit 4 | `:core:audio-safety-java` | `./gradlew :core:audio-safety-java:test` |
| **Pure Kotlin Unit** | JUnit 4, Coroutines Test, Turbine | `:core:domain`, `:core:simulation`, `:core:persistence` | `./gradlew testDebugUnitTest` |
| **Static Analysis** | Android Lint | `:app`, `:core:design`, `:core:persistence` | `./gradlew lintDebug` |
| **Build Verification** | Gradle / AGP / KSP / Hilt | All 6 modules | `./gradlew assembleDebug` |
| **Manual / AVD Matrix** | Emulator | 1280×720 Land, 1920×720 Ultrawide, 800×1280 Port | Visual + interactive verification |

## 2. Test Case Catalog

| TC ID | Module / Feature | Scenario | Expected Result | Automated Test |
| :--- | :--- | :--- | :--- | :--- |
| `TC-001` | Java DSP | Focus at center `(0, 0)` | Balanced FL/FR/RL/RR = 0.0 dB | `SoundFieldCalculatorTest.centerFocusProducesBalancedGains` |
| `TC-002` | Java DSP | Focus at FL `(-1, 1)` | FL > RR; stereo balance = `-1.0` | `SoundFieldCalculatorTest.frontLeftFocusAttenuatesRearRightMost` |
| `TC-003` | Java DSP | NaN / out-of-range coordinates | Clamped safely, no exception | `SoundFieldCalculatorTest.invalidCoordinatesClampSafely` |
| `TC-004` | SDVC | Speed = 0 or sensitivity = 0 | Boost = `0.0 dB` | `SpeedVolumeCompensatorTest.stationaryOrZeroSensitivityGivesZeroBoost` |
| `TC-005` | SDVC | Rising speed `40 → 110 → 220` | Monotonic increase, capped at `9.0 dB` | `SpeedVolumeCompensatorTest.gainIncreasesMonotonicallyAndCapsAtNineDb` |
| `TC-006` | AudioFocus | Concurrent safety, reverse, voice, media | Safety preempts all (`-14 dB`) | `AudioFocusArbitratorTest.safetyChimePreemptsLowerPrioritySources` |
| `TC-007` | AudioFocus | Release highest priority source | Restores previous owner cleanly | `AudioFocusArbitratorTest.releasingHigherPriorityRestoresPreviousOwner` |
| `TC-008` | Diagnostics | Tire PSI dips `< 28`, rises to `28.8`, then `29.6` | Holds through hysteresis band, clears at `>= 29.5` | `VehicleAlertEvaluatorTest.tirePressureHysteresisPreventsBoundaryFlicker` |
| `TC-009` | Diagnostics | Door open at 75 km/h + Valet mode | `CRITICAL` door alert sorted before `CAUTION` valet alert | `VehicleAlertEvaluatorTest.criticalDoorOpenAndValetSpeedSortBySeverity` |
| `TC-010` | Policy | Moving vehicle (`42 km/h`, `D`) | Locks playlist, EQ, brand, settings | `DriverDistractionPolicyTest.movingVehicleLocksComplexControls` |
| `TC-011` | Policy | Parked `VALET` profile | Locks brand & EQ even when parked | `DriverDistractionPolicyTest.valetLocksBrandAndEqEvenWhenParked` |
| `TC-012` | Voice | Offline phrase parsing & temp clamping | Valid `VoiceCommand` or `Unrecognized` | `VoiceCommandParserTest.*` |
| `TC-013` | Simulator | Switch to `HIGHWAY_LOW_TIRE` | Emits >90 km/h, FL caution alert, 5 CAN frames | `VehicleTelemetrySimulatorTest.highwayLowTireScenarioTriggersCautionAlertAndCanFrames` |
| `TC-014` | CSV Export | Alert containing commas & quotes | RFC-4180 escaped CSV with header | `CsvAlertExporterTest.emitsHeaderAndEscapesCommasAndQuotes` |
