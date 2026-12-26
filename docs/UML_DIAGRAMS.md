# AutoSphere — UML Diagrams (Mermaid)

## 1. Multi-Module Component Architecture

```mermaid
flowchart TB
    APP[":app (Kotlin + XML + Hilt + Media3)"]
    DESIGN[":core:design (Brand Themes + Custom Canvas Views)"]
    PERSIST[":core:persistence (Room + DataStore + CSV Export)"]
    SIM[":core:simulation (2 Hz Telemetry + CAN Encoder)"]
    DOMAIN[":core:domain (Pure Kotlin Models + Use Cases)"]
    JAVA[":core:audio-safety-java (Pure Java DSP + Alert Rules)"]

    APP --> DESIGN & PERSIST & SIM & DOMAIN & JAVA
    PERSIST --> DOMAIN & SIM & JAVA
    SIM --> DOMAIN & JAVA
    DOMAIN --> JAVA
```

## 2. AudioFocus Priority & Ducking State Machine

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> MediaPlaying: Acquire MEDIA_PLAYBACK (prio 10)
    MediaPlaying --> DuckedByVoice: Acquire SIM_VOICE_PROMPT (prio 50, -12 dB)
    DuckedByVoice --> MediaPlaying: Release SIM_VOICE_PROMPT
    MediaPlaying --> DuckedByReverse: Acquire REVERSE_PARK_SENSOR (prio 75, -9 dB)
    DuckedByReverse --> MediaPlaying: Release REVERSE_PARK_SENSOR
    MediaPlaying --> DuckedBySafety: Acquire SAFETY_CHIME (prio 100, -14 dB)
    DuckedByVoice --> DuckedBySafety: Preempted
    DuckedByReverse --> DuckedBySafety: Preempted
    DuckedBySafety --> MediaPlaying: Release SAFETY_CHIME
    MediaPlaying --> Idle: Release MEDIA_PLAYBACK
```

## 3. Driver Distraction & Gear State Machine

```mermaid
stateDiagram-v2
    [*] --> Parked
    Parked --> Driving: Gear = D & Speed > 0.5 km/h
    Parked --> ReverseOverlay: Gear = R
    ReverseOverlay --> Parked: Gear = P
    Driving --> DrivingWithAlert: Active Alert >= CAUTION
    DrivingWithAlert --> Driving: Cleared (hysteresis band)
    Driving --> Parked: Gear = P & Speed == 0
    DrivingWithAlert --> Parked: Gear = P & Speed == 0
```

## 4. Sequence: Low Tire Alert → Audio Ducking → Room DB → Banner

```mermaid
sequenceDiagram
    autonumber
    participant SIM as VehicleTelemetrySimulator
    participant EVAL as VehicleAlertEvaluator (Java)
    participant REPO as SimulatedVehicleRepository
    participant DB as Room VehicleAlertDao
    participant VM as ShellViewModel
    participant COORD as PlaybackCoordinator
    participant ARB as AudioFocusArbitrator (Java)
    participant UI as MainActivity

    SIM->>EVAL: evaluate(speed, tires, temp, soc, doors, valet)
    EVAL-->>SIM: [TPMS_FL_LOW, CAUTION]
    REPO->>DB: insert(VehicleAlertEntity)
    VM->>COORD: triggerBrandChime(brand, TPMS_FL_LOW)
    COORD->>ARB: acquire(SAFETY_CHIME)
    ARB-->>COORD: FocusDecision(DUCK_MEDIA, -14 dB)
    VM-->>UI: Render Caution Banner + Badge Count
    COORD->>ARB: release(SAFETY_CHIME)
```

## 5. Sequence: Multi-Driver Profile Switch

```mermaid
sequenceDiagram
    autonumber
    participant User as Driver
    participant Dlg as ProfileSwitcherDialog
    participant VM as ShellViewModel
    participant Repo as DataStoreProfileRepository
    participant Act as MainActivity

    User->>Dlg: Choose Driver B / Valet
    Dlg->>VM: switchProfile(profileId)
    VM->>Repo: setActiveProfile(profileId)
    Repo-->>VM: DriverProfile (theme, units, eq, focusXY, climate)
    VM-->>Act: Emit ShellUiState
    Act-->>User: Re-theme Brand Overlay + apply units, climate & Sound Stage
```
