/* Exact JS mirror of :core:audio-safety-java & :core:domain business rules */

const EQ_PRESETS = {
  REFERENCE: { label: 'Reference', gains: [0, 0, 0, 0, 0] },
  VOCAL_CLARITY: { label: 'Vocal Clarity', gains: [-1, 0.5, 2.5, 3, 1] },
  CONCERT_HALL: { label: 'Concert Hall', gains: [2.5, 1, -0.5, 2, 3.5] },
  DEEP_BASS: { label: 'Deep Bass', gains: [5, 3, -1, 0.5, 1.5] },
  PODCAST: { label: 'Podcast', gains: [-2.5, 1, 3.5, 2, -1] },
};

const BRANDS = {
  studio_gold: { label: 'Studio Gold', defaultEq: 'REFERENCE', baseHz: 523.25, ratios: [1, 1.25, 1.5] },
  sport_crimson: { label: 'Sport Crimson', defaultEq: 'DEEP_BASS', baseHz: 440.0, ratios: [1, 1.5, 2] },
  electric_ice: { label: 'Electric Ice', defaultEq: 'VOCAL_CLARITY', baseHz: 659.25, ratios: [1, 1.189, 1.5] },
};

const TRACKS = [
  { id: 'trk_01', title: 'Midnight Autobahn', artist: 'SoundHelix · T. Schürger (Demo 1)', genre: 'Ambient Electronic', tag: 'SH1', url: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3', freqs: [220, 261.63, 329.63, 392] },
  { id: 'trk_02', title: 'Acoustic Cabin Study', artist: 'SoundHelix · T. Schürger (Demo 2)', genre: 'Downtempo', tag: 'SH2', url: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3', freqs: [196, 246.94, 293.66, 369.99] },
  { id: 'trk_03', title: 'Horizon Electric', artist: 'SoundHelix · T. Schürger (Demo 3)', genre: 'Synth Groove', tag: 'SH3', url: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3', freqs: [261.63, 311.13, 392, 466.16] },
  { id: 'trk_04', title: 'Crimson Apex', artist: 'SoundHelix · T. Schürger (Demo 4)', genre: 'Driving Beat', tag: 'SH4', url: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3', freqs: [146.83, 220, 261.63, 329.63] },
];

const SCENARIOS = {
  PARKED_SHOWROOM: { label: 'Parked', speed: 0, amp: 0, gear: 'PARK', soc: 82, motor: 54, outside: 24, tires: [33.2, 33.0, 32.8, 32.6] },
  CITY_CRUISE: { label: 'City Cruise', speed: 46, amp: 12, gear: 'DRIVE', soc: 76, motor: 74, outside: 26.5, tires: [33.0, 33.1, 32.5, 32.7] },
  HIGHWAY_LOW_TIRE: { label: 'Highway Alert', speed: 108, amp: 6, gear: 'DRIVE', soc: 61, motor: 86, outside: 29, tires: [25.4, 32.8, 32.4, 32.5] },
  THERMAL_WARNING: { label: 'Thermal Alert', speed: 92, amp: 5, gear: 'DRIVE', soc: 17, motor: 101.5, outside: 38, tires: [32.0, 32.2, 31.8, 31.9] },
};

const I18N = {
  en: {
    nav_home: 'Home', nav_media: 'Media', nav_sound: 'Sound', nav_vehicle: 'Vehicle',
    nav_climate: 'Climate', nav_settings: 'Studio', label_battery_soc: 'EV Battery',
    label_sound_stage: 'Acoustic Sound Stage', label_now_playing: 'Now Playing',
    label_cabin_temp: 'Cabin', label_playlist: 'Queue', label_eq_presets: 'Equalizer Preset',
    label_sdvc: 'SDVC Speed Compensation', label_driver_zone: 'Driver Zone',
    label_passenger_zone: 'Passenger Zone', reverse_title: 'REVERSE · Simulated Park Assist',
  },
  de: {
    nav_home: 'Start', nav_media: 'Medien', nav_sound: 'Klang', nav_vehicle: 'Fahrzeug',
    nav_climate: 'Klima', nav_settings: 'Studio', label_battery_soc: 'EV-Batterie',
    label_sound_stage: 'Akustische Klangbühne', label_now_playing: 'Aktuell',
    label_cabin_temp: 'Innenraum', label_playlist: 'Warteschlange', label_eq_presets: 'Equalizer-Preset',
    label_sdvc: 'SDVC-Lautstärkeanpassung', label_driver_zone: 'Fahrerzone',
    label_passenger_zone: 'Beifahrerzone', reverse_title: 'RÜCKWÄRTS · Parkassistenz-Simulation',
  },
};

const clamp = (v, min, max) => Math.max(min, Math.min(max, Number.isFinite(v) ? v : 0));
const round1 = (v) => Math.round(v * 10) / 10;

// Port of SoundFieldCalculator.java
function calculateSpeakerGains(focusX, focusY, eqKey) {
  const x = clamp(focusX, -1, 1);
  const y = clamp(focusY, -1, 1);
  const ref = Math.SQRT2;
  const gain = (sx, sy) => round1(clamp((ref - Math.hypot(x - sx, y - sy)) * 5.2, -12, 3));
  const preset = EQ_PRESETS[eqKey] || EQ_PRESETS.REFERENCE;
  return {
    fl: gain(-1, 1),
    fr: gain(1, 1),
    rl: gain(-1, -1),
    rr: gain(1, -1),
    sub: round1(clamp(preset.gains[0] * 0.6, -4, 3)),
    balance: Math.round(x * 100) / 100,
  };
}

// Port of SpeedVolumeCompensator.java
function computeSdvc(speedKmh, sensitivity) {
  const s = Math.max(0, speedKmh);
  const k = clamp(sensitivity, 0, 1);
  const boostDb = (s === 0 || k === 0) ? 0 : round1(Math.min(9, Math.pow(Math.min(1, s / 140), 0.85) * 9 * k));
  const noiseDba = round1(46 + Math.min(28, (s / 100) * 22));
  return { boostDb, noiseDba };
}

// Port of VehicleAlertEvaluator.java (with hysteresis)
function evaluateAlerts(status, prevCodes, isValet) {
  const out = [];
  const evalTire = (code, msg, psi) => {
    if (psi < 24) out.push({ code, severity: 'CRITICAL', msg, value: psi, threshold: 24 });
    else if (prevCodes.has(code) ? psi < 29.5 : psi < 28) out.push({ code, severity: 'CAUTION', msg, value: psi, threshold: 28 });
  };
  evalTire('TPMS_FL_LOW', 'Front-Left Tire Pressure Low', status.tires[0]);
  evalTire('TPMS_FR_LOW', 'Front-Right Tire Pressure Low', status.tires[1]);
  evalTire('TPMS_RL_LOW', 'Rear-Left Tire Pressure Low', status.tires[2]);
  evalTire('TPMS_RR_LOW', 'Rear-Right Tire Pressure Low', status.tires[3]);

  if (status.motor >= 108) out.push({ code: 'MOTOR_TEMP_HIGH', severity: 'CRITICAL', msg: 'Motor Thermal Threshold Exceeded', value: status.motor, threshold: 108 });
  else if (prevCodes.has('MOTOR_TEMP_HIGH') ? status.motor > 90 : status.motor >= 95) out.push({ code: 'MOTOR_TEMP_HIGH', severity: 'CAUTION', msg: 'Motor Thermal Threshold Exceeded', value: status.motor, threshold: 95 });

  if (status.soc <= 10) out.push({ code: 'HV_BATTERY_LOW', severity: 'CRITICAL', msg: 'HV Battery State of Charge Low', value: status.soc, threshold: 10 });
  else if (prevCodes.has('HV_BATTERY_LOW') ? status.soc < 23 : status.soc <= 20) out.push({ code: 'HV_BATTERY_LOW', severity: 'CAUTION', msg: 'HV Battery State of Charge Low', value: status.soc, threshold: 20 });

  if (status.doorFlOpen && status.speed > 5) out.push({ code: 'DOOR_OPEN_MOVING', severity: 'CRITICAL', msg: 'Door Open While Vehicle Moving', value: status.speed, threshold: 5 });
  if (isValet && status.speed > 60) out.push({ code: 'VALET_SPEED_EXCEEDED', severity: 'CAUTION', msg: 'Valet Mode Speed Limit (60 km/h) Exceeded', value: status.speed, threshold: 60 });

  const rank = { CRITICAL: 3, CAUTION: 2, INFO: 1 };
  return out.sort((a, b) => rank[b.severity] - rank[a.severity]);
}

// Port of SimulatedCanBusEncoder.kt
function encodeCanFrames(status, driverTempC) {
  const hex = (n, w) => Math.max(0, Math.round(n)).toString(16).toUpperCase().padStart(w, '0');
  return [
    { id: '0x201', name: 'VEH_SPEED', val: `${status.speed.toFixed(1)} km/h`, hex: `${hex(status.speed * 10, 4)} 0${['PARK', 'REVERSE', 'NEUTRAL', 'DRIVE'].indexOf(status.gear)} 00` },
    { id: '0x314', name: 'TPMS_FL_PSI', val: `${status.tires[0].toFixed(1)} PSI`, hex: `${hex(status.tires[0] * 10, 4)} ${hex(status.tires[1] * 10, 4)}` },
    { id: '0x410', name: 'HV_BAT_SOC', val: `${status.soc} %`, hex: `${hex(status.soc, 2)} ${hex(status.rangeKm, 4)} 60` },
    { id: '0x442', name: 'MOTOR_COOLANT_C', val: `${status.motor.toFixed(1)} °C`, hex: `${hex(status.motor, 2)} 00 0${status.doorFlOpen ? 1 : 0}` },
    { id: '0x520', name: 'HVAC_DRV_TEMP', val: `${driverTempC.toFixed(1)} °C`, hex: `${hex(driverTempC * 2, 2)} 01 00 00` },
  ];
}

// Port of VoiceCommandParser.kt
function parseVoice(phrase) {
  const n = phrase.toLowerCase();
  if (n.includes('defrost')) return { type: 'REAR_DEFROST', enabled: !n.includes('off') };
  if (n.includes('temp')) {
    const m = n.match(/(\d{2}(?:\.\d)?)/);
    if (m) return { type: 'DRV_TEMP', value: clamp(parseFloat(m[1]), 16, 30) };
  }
  if (n.includes('ice') || n.includes('electric')) return { type: 'BRAND', brand: 'electric_ice' };
  if (n.includes('gold')) return { type: 'BRAND', brand: 'studio_gold' };
  if (n.includes('crimson')) return { type: 'BRAND', brand: 'sport_crimson' };
  if (n.includes('next')) return { type: 'NEXT' };
  return { type: 'UNKNOWN' };
}
