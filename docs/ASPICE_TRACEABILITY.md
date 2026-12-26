# AutoSphere — ASPICE-Inspired Traceability Matrix

> **Disclaimer:** This is an **ASPICE-inspired** portfolio engineering artifact mapping `SWE.1` (Requirements) → `SWE.2` (Architecture) → `SWE.3` (Detailed Design) → `SWE.4` (Unit Verification) → `SWE.5` (Component Integration). AutoSphere is **not** formally ASPICE-certified.

| Req ID | Stakeholder Requirement (`SWE.1`) | Module (`SWE.2`) | Primary Component (`SWE.3`) | Verification (`SWE.4`/`SWE.5`) |
| :--- | :--- | :--- | :--- | :--- |
| `REQ-HMI-001` | Multi-brand HMI identity with coordinated palette & chime timbre | `:core:design`, `:app` | `BrandThemeApplier`, `SynthesizedChimePlayer` | Manual visual + audio check + `lintDebug` |
| `REQ-HMI-002` | Interactive 2D cabin sound stage with 4.1 dB gain matrix | `:core:audio-safety-java`, `:core:design`, `:app` | `SoundFieldCalculator.java`, `SoundStagePadView` | `TC-001`..`TC-003` (`SoundFieldCalculatorTest`) |
| `REQ-HMI-003` | Speed-Sensitive Dynamic Volume Compensation (SDVC) | `:core:audio-safety-java`, `:app` | `SpeedVolumeCompensator.java`, `PlaybackCoordinator` | `TC-004`..`TC-005` (`SpeedVolumeCompensatorTest`) |
| `REQ-HMI-004` | Priority audio focus arbitration with live ducking readout | `:core:audio-safety-java`, `:app` | `AudioFocusArbitrator.java`, `MainActivity` dock | `TC-006`..`TC-007` (`AudioFocusArbitratorTest`) |
| `REQ-HMI-005` | Hysteresis-backed vehicle warnings & Valet speed cap | `:core:audio-safety-java`, `:core:simulation` | `VehicleAlertEvaluator.java`, `VehicleTelemetrySimulator` | `TC-008`..`TC-009`, `TC-013` |
| `REQ-HMI-006` | Driver distraction lockout while moving & Reverse overlay | `:core:domain`, `:app` | `DriverDistractionPolicy`, `ParkSensorArcView` | `TC-010`..`TC-011` (`DriverDistractionPolicyTest`) |
| `REQ-HMI-007` | Persistent offline Media3 background playback | `:core:persistence`, `:app` | `AutoSphereMediaService`, `RoomMediaRepository` | `assembleDebug` + manual nav-persistence check |
| `REQ-HMI-008` | Dual-zone climate sync persisted per driver profile | `:core:domain`, `:core:persistence`, `:app` | `UpdateCabinTemperatureUseCase`, `DriverProfileDataStore` | `assembleDebug` + manual relaunch persistence |
| `REQ-HMI-009` | Offline voice command intent execution | `:core:domain`, `:app` | `VoiceCommandParser`, `VoicePromptDialog` | `TC-012` (`VoiceCommandParserTest`) |
| `REQ-HMI-010` | Simulated CAN signal inspector & CSV alert export | `:core:simulation`, `:core:persistence`, `:app` | `SimulatedCanBusEncoder`, `CsvAlertExporter` | `TC-013`..`TC-014` (`CsvAlertExporterTest`) |
| `REQ-HMI-011` | Responsive multi-resolution layouts + sample DE i18n | `:core:design`, `:app` | `layout/`, `layout-port/`, `layout-w1024dp-h500dp/`, `values-de/` | `lintDebug` + manual display checks |
