# AutoSphere — Architecture Decision Records (ADRs)

## ADR-001: MVVM + Unidirectional Data Flow vs. MVC vs. MVP

- **Status:** Accepted
- **Context:** Automotive HMI screens must survive display/locale/brand-theme recreation cleanly while sharing live 2 Hz telemetry and persistent playback state across 6 destinations.
- **Comparison:**
  - **MVC:** Activities/Fragments absorb both UI binding and state/business logic, leading to untestable god-classes and lost state on configuration change.
  - **MVP:** Decouples Views via Presenter interfaces, improving unit testability, but adds repetitive 1:1 View contract boilerplate and manual lifecycle detach handling.
  - **MVVM + `StateFlow` (Chosen):** ViewModels survive configuration changes, expose immutable `StateFlow<UiState>` collected safely via `repeatOnLifecycle(STARTED)`, and remain pure-constructor-injectable via Hilt.

## ADR-002: ViewBinding + `StateFlow` vs. XML DataBinding + `LiveData`

- **Status:** Accepted
- **Decision:** Use compile-time type-safe **ViewBinding** + Kotlin **`StateFlow`** instead of XML DataBinding + `LiveData`.
- **Rationale:** Drops `kapt` overhead (everything uses **KSP**), prevents hidden expressions inside XML layouts, and standardizes on a single coroutine reactive stream API from simulator → repository → ViewModel → UI.

## ADR-003: Pure Java `:core:audio-safety-java` Module

- **Status:** Accepted
- **Decision:** Implement `SoundFieldCalculator`, `SpeedVolumeCompensator`, `AudioFocusArbitrator`, `VehicleAlertEvaluator`, and `CanSignalFrame` in **Java 17** with zero Android SDK dependencies.
- **Rationale:** Directly demonstrates **Kotlin + Java interoperability** with domain-critical acoustic DSP and safety-threshold rules rather than trivial wrappers, while enabling sub-second pure JVM JUnit tests.

## ADR-004: 6 Gradle Modules (Sweet Spot Modularity)

- **Status:** Accepted
- **Decision:** Split into `:core:audio-safety-java`, `:core:domain`, `:core:simulation`, `:core:persistence`, `:core:design`, and `:app`.
- **Rationale:** Enforces Clean Architecture inward dependency rules and bounded contexts without the Gradle sync overhead of 10+ micro-modules.

## ADR-005: Offline-First Bundled Audio & Deterministic Voice Demo

- **Status:** Accepted
- **Decision:** Bundle 4 synthesized stereo chord loops (`res/raw/demo_track_*.wav`), synthesize brand-distinct chimes via `AudioTrack`, and parse demo voice intents locally via `VoiceCommandParser`.
- **Rationale:** Guarantees demo-vehicle and CI reliability with zero network permissions, zero expiring API keys, and zero copyright risk.

## ADR-006: ASPICE-Inspired Traceability (Not Formally Certified)

- **Status:** Accepted
- **Decision:** Maintain a lightweight `SWE.1`–`SWE.6` inspired traceability matrix linking requirements to architecture, test cases, and actual automated test methods.
- **Rationale:** Mirrors HARMAN EPIC team QA/handover rigor for portfolio review without overclaiming formal ASPICE certification.
