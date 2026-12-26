/* AutoSphere Interactive HMI Controller — Real Web Audio + Reactive State Loop */

const PROFILE_DEFAULTS = {
  DRIVER_A: { brand: 'studio_gold', metric: true, eq: 'REFERENCE', focusX: 0, focusY: 0.2, sdvc: 0.65, drvTemp: 22.0, passTemp: 22.0, sync: true, fan: 3, drvSeat: 0, passSeat: 0 },
  DRIVER_B: { brand: 'electric_ice', metric: false, eq: 'VOCAL_CLARITY', focusX: -0.4, focusY: 0.45, sdvc: 0.75, drvTemp: 19.5, passTemp: 21.0, sync: false, fan: 4, drvSeat: 1, passSeat: 0 },
  VALET: { brand: 'sport_crimson', metric: true, eq: 'DEEP_BASS', focusX: 0, focusY: 0, sdvc: 0.5, drvTemp: 21.0, passTemp: 21.0, sync: true, fan: 2, drvSeat: 0, passSeat: 0 },
};

const STORAGE_KEY = 'autosphere_hmi_profiles_v1';
const loadProfiles = () => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) return { ...structuredClone(PROFILE_DEFAULTS), ...JSON.parse(raw) };
  } catch {}
  return structuredClone(PROFILE_DEFAULTS);
};

const state = {
  profiles: loadProfiles(),
  activeProfileId: 'DRIVER_A',
  locale: 'en',
  lockoutEnabled: true,
  btConnected: true,
  scenario: 'PARKED_SHOWROOM',
  speedOverride: null,
  gearOverride: null,
  flPsiOverride: null,
  motorOverride: null,
  doorFlOpen: false,
  tick: 0,
  trackIdx: 0,
  queueFilter: '',
  playing: false,
  trackPosSec: 0,
  volume: 0.72,
  focusOwner: 'IDLE',
  duckDb: 0,
  ac: true,
  auto: true,
  recirc: false,
  frontDef: false,
  rearDef: false,
  activeAlerts: [],
  prevAlertCodes: new Set(),
  lastChimeCode: null,
  alertLog: [],
  history: [],
  reverseDistanceCm: 140,
};

const profile = () => state.profiles[state.activeProfileId];
const saveProfiles = () => { try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state.profiles)); } catch {} };
const $ = (id) => document.getElementById(id);

/* ---------------- Hybrid Audio Engine (Real MP3 + Local Panning + Brand Chimes) ---------------- */
let audioCtx = null, mediaEl = new Audio(), localSourceNode = null, localGainNode = null, localPannerNode = null;
mediaEl.preload = 'metadata';
let currentIsLocal = false;
let currentLoadedSrc = null;

function ensureAudioCtx() {
  if (!audioCtx) {
    const AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return false;
    audioCtx = new AC();
  }
  if (audioCtx.state === 'suspended') audioCtx.resume();
  return true;
}

// Separate element for CORS-enabled streams (Apple previews ACAO:* + local blob:) so StereoPanner works!
const localEl = new Audio();
localEl.crossOrigin = 'anonymous';
localEl.preload = 'auto';

function connectLocalGraph() {
  if (!ensureAudioCtx() || localSourceNode) return;
  localSourceNode = audioCtx.createMediaElementSource(localEl);
  localGainNode = audioCtx.createGain();
  localPannerNode = audioCtx.createStereoPanner();
  localSourceNode.connect(localGainNode);
  localGainNode.connect(localPannerNode);
  localPannerNode.connect(audioCtx.destination);
}

function activePlayer() {
  return currentIsLocal ? localEl : mediaEl;
}

function stopPlayback() {
  mediaEl.pause();
  localEl.pause();
}

function loadAndPlayCurrentTrack() {
  const trk = TRACKS[state.trackIdx];
  const useWebAudio = Boolean(trk.isLocal || trk.corsAudio);
  stopPlayback();
  currentIsLocal = useWebAudio;
  const el = activePlayer();
  if (currentLoadedSrc !== trk.url) {
    el.src = trk.url;
    currentLoadedSrc = trk.url;
    el.load();
  }
  if (useWebAudio) {
    connectLocalGraph();
  }
  updateAudioGain();
  el.play().catch((err) => {
    state.playing = false;
    state.focusOwner = 'IDLE';
    console.warn('Audio play blocked:', err);
    render();
  });
}

function updateAudioGain() {
  const speed = currentVehicle().speed;
  const { boostDb } = computeSdvc(speed, profile().sdvc);
  const sdvcMult = Math.pow(10, boostDb / 20);
  const duckMult = state.duckDb < 0 ? Math.pow(10, state.duckDb / 20) : 1;
  const targetVol = state.btConnected ? clamp(state.volume * sdvcMult * duckMult, 0.0, 1.0) : 0.0;

  if (currentIsLocal && localGainNode && localPannerNode && audioCtx) {
    localEl.volume = 1.0;
    localGainNode.gain.setTargetAtTime(state.playing ? targetVol : 0.0, audioCtx.currentTime, 0.08);
    localPannerNode.pan.setTargetAtTime(clamp(profile().focusX, -1, 1), audioCtx.currentTime, 0.08);
  } else {
    mediaEl.volume = state.playing ? targetVol : 0.0;
  }
}

[mediaEl, localEl].forEach((el) => {
  el.addEventListener('timeupdate', () => {
    if (el === activePlayer()) state.trackPosSec = el.currentTime || 0;
  });
  el.addEventListener('ended', () => {
    if (el !== activePlayer()) return;
    state.trackIdx = (state.trackIdx + 1) % TRACKS.length;
    state.trackPosSec = 0;
    currentLoadedSrc = null;
    if (state.playing) loadAndPlayCurrentTrack();
    render();
  });
});

function playBrandChime(brandKey = profile().brand, duckSource = 'SAFETY_CHIME', duckDb = -14) {
  state.focusOwner = duckSource;
  state.duckDb = duckDb;
  updateAudioGain();
  render();
  if (ensureAudioCtx()) {
    const b = BRANDS[brandKey] || BRANDS.studio_gold;
    const now = audioCtx.currentTime;
    b.ratios.forEach((r, idx) => {
      const osc = audioCtx.createOscillator();
      const g = audioCtx.createGain();
      osc.type = 'sine';
      osc.frequency.value = b.baseHz * r;
      g.gain.setValueAtTime(0.001, now + idx * 0.05);
      g.gain.exponentialRampToValueAtTime(0.11, now + idx * 0.05 + 0.03);
      g.gain.exponentialRampToValueAtTime(0.001, now + idx * 0.05 + 0.48);
      osc.connect(g);
      g.connect(audioCtx.destination);
      osc.start(now + idx * 0.05);
      osc.stop(now + idx * 0.05 + 0.52);
    });
  }
  setTimeout(() => {
    state.focusOwner = state.playing ? 'MEDIA_PLAYBACK' : 'IDLE';
    state.duckDb = 0;
    updateAudioGain();
    render();
  }, 1100);
}

/* ---------------- Formatting ---------------- */
const fmtSpeed = (kmh) => profile().metric ? `${Math.round(kmh)} km/h` : `${Math.round(kmh * 0.621371)} mph`;
const fmtDist = (km) => profile().metric ? `${km} km` : `${Math.round(km * 0.621371)} mi`;
const fmtTemp = (c) => profile().metric ? `${c.toFixed(1)}°C` : `${Math.round(c * 9 / 5 + 32)}°F`;
const fmtTime = (s) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;

function currentVehicle() {
  const base = SCENARIOS[state.scenario];
  const wave = Math.sin(state.tick * 0.45);
  const gear = state.gearOverride || base.gear;
  const speed = gear === 'PARK' ? 0 : gear === 'REVERSE' ? Math.min(20, state.speedOverride ?? 6) : Math.max(0, state.speedOverride ?? (base.speed + wave * base.amp));
  const tires = [...base.tires];
  if (state.flPsiOverride != null) tires[0] = state.flPsiOverride;
  const motor = state.motorOverride ?? (base.motor + wave * 1.1);
  return {
    speed, gear, soc: base.soc, rangeKm: Math.round(base.soc * 4.15),
    motor, outside: base.outside, tires, doorFlOpen: state.doorFlOpen,
    reverseDist: gear === 'REVERSE' ? clamp(Math.round(110 + wave * 70), 25, 200) : 180,
  };
}

/* ---------------- Simulation Loop (2 Hz) ---------------- */
function stepSimulation() {
  state.tick += 1;
  const v = currentVehicle();
  const isValet = state.activeProfileId === 'VALET';
  const alerts = evaluateAlerts(v, state.prevAlertCodes, isValet);
  const newCodes = new Set(alerts.map((a) => a.code));
  alerts.forEach((a) => {
    if (!state.prevAlertCodes.has(a.code)) {
      state.alertLog.unshift({ ...a, id: Date.now() + Math.random(), ack: false, ts: new Date().toISOString() });
      if (state.alertLog.length > 40) state.alertLog.pop();
    }
  });
  state.prevAlertCodes = newCodes;
  state.activeAlerts = alerts;
  const top = alerts[0];
  if (top && top.code !== state.lastChimeCode) {
    state.lastChimeCode = top.code;
    playBrandChime(profile().brand, 'SAFETY_CHIME', -14);
  } else if (!top) {
    state.lastChimeCode = null;
  }

  if (state.tick % 2 === 0) {
    state.history.push({ speed: v.speed, motor: v.motor });
    if (state.history.length > 36) state.history.shift();
  }
  if (state.playing) {
    state.trackPosSec = activePlayer().currentTime || state.trackPosSec;
  }
  updateAudioGain();
  render();
}

/* ---------------- Render ---------------- */
function render() {
  const p = profile();
  const v = currentVehicle();
  const trk = TRACKS[state.trackIdx];
  const isValet = state.activeProfileId === 'VALET';
  const movingLock = state.lockoutEnabled && v.speed > 0.5 && v.gear !== 'PARK';
  const eqLocked = movingLock || isValet;
  const sdvc = computeSdvc(v.speed, p.sdvc);
  const gains = calculateSpeakerGains(p.focusX, p.focusY, p.eq);

  // Brand & i18n
  document.documentElement.setAttribute('data-brand', p.brand);
  const dict = I18N[state.locale] || I18N.en;
  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const key = el.getAttribute('data-i18n');
    if (dict[key]) el.textContent = dict[key];
  });

  // Top bar
  const now = new Date();
  $('tvClock').textContent = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
  $('tvDate').textContent = now.toLocaleDateString([], { weekday: 'short', day: 'numeric', month: 'short' });
  $('tvOutsideTemp').textContent = fmtTemp(v.outside);
  $('chipScenario').textContent = SCENARIOS[state.scenario].label;
  $('chipBluetooth').textContent = state.btConnected ? 'BT Audio On' : 'BT Off';
  $('chipProfile').textContent = state.activeProfileId === 'DRIVER_A' ? 'Driver A' : state.activeProfileId === 'DRIVER_B' ? 'Driver B' : 'Valet Mode';
  $('btnAlertBadge').textContent = state.activeAlerts.length ? `⚠ ${state.activeAlerts.length}` : '✓';
  $('btnAlertBadge').className = state.activeAlerts.length ? 'pill pill-warn' : 'pill pill-ok';

  // Alert / lockout banner
  const banner = $('alertBanner');
  if (state.activeAlerts.length) {
    const top = state.activeAlerts[0];
    banner.className = `alert-banner ${top.severity.toLowerCase()}`;
    $('alertBannerText').textContent = `${top.severity} · ${top.msg}`;
  } else if (movingLock) {
    banner.className = 'alert-banner info';
    $('alertBannerText').textContent = 'Drive Lockout Active · Complex controls disabled while moving';
  } else if (isValet) {
    banner.className = 'alert-banner info';
    $('alertBannerText').textContent = 'Valet Mode Active · 60 km/h speed alert · Brand/EQ locked';
  } else {
    banner.className = 'alert-banner hidden';
  }

  // Dashboard
  const maxSpd = p.metric ? 180 : 115;
  const dispSpd = p.metric ? v.speed : v.speed * 0.621371;
  $('gaugeSpeed').textContent = Math.round(dispSpd);
  $('gaugeUnit').textContent = p.metric ? 'km/h' : 'mph';
  $('gaugeGear').textContent = v.gear[0];
  $('gaugeArc').style.strokeDashoffset = 440 - 440 * Math.min(1, dispSpd / maxSpd);
  $('dashAlertStatus').textContent = state.activeAlerts.length ? `${state.activeAlerts.length} Active Warning(s)` : 'All Systems Normal';
  $('dashAlertStatus').className = state.activeAlerts.length ? 'status-warn' : 'status-ok';
  $('dashBatteryPct').textContent = `${v.soc}%`;
  $('dashBatteryBar').style.width = `${v.soc}%`;
  $('dashRange').textContent = fmtDist(v.rangeKm);
  $('dashMotorTemp').textContent = fmtTemp(v.motor);
  const minPsi = Math.min(...v.tires);
  $('dashTpms').textContent = `Min ${minPsi.toFixed(1)} PSI`;
  $('dashTpms').className = minPsi < 28 ? 'mono caution-text' : 'mono ok-text';
  $('dashBrandTitle').textContent = BRANDS[p.brand].label;
  $('dashSdvcMeta').textContent = `SDVC +${sdvc.boostDb.toFixed(1)} dB · Cabin ${sdvc.noiseDba} dBA`;
  $('dashTrackTitle').textContent = trk.title;
  $('dashTrackArtist').textContent = trk.artist;
  $('btnDashPlay').textContent = state.playing ? 'Pause' : 'Play';
  $('dashDriverTemp').textContent = fmtTemp(p.drvTemp);
  $('dashClimateMeta').textContent = `${state.ac ? 'A/C ON' : 'A/C OFF'} · ${state.auto ? 'AUTO' : 'MAN'} · Fan ${p.fan}`;

  // Bottom dock
  $('dockDriverTemp').textContent = fmtTemp(p.drvTemp);
  $('dockTitle').textContent = trk.title;
  $('dockSub').textContent = state.duckDb < 0 ? `Ducked ${state.duckDb} dB · ${state.focusOwner}` : trk.artist;
  $('btnDockPlay').textContent = state.playing ? 'II' : '▶';

  // Media
  $('mediaRoute').textContent = state.btConnected ? 'Pixel 9 Pro (BT Audio) · LDAC Sim' : 'Bluetooth Disconnected';
  $('mediaArtLabel').textContent = trk.tag;
  const artImg = $('mediaArtImg');
  if (trk.artwork) {
    artImg.src = trk.artwork;
    artImg.classList.remove('hidden');
    $('mediaArtRing').classList.add('hidden');
    $('mediaArtLabel').classList.add('hidden');
  } else {
    artImg.classList.add('hidden');
    $('mediaArtRing').classList.remove('hidden');
    $('mediaArtLabel').classList.remove('hidden');
  }
  $('mediaTitle').textContent = trk.title;
  $('mediaArtist').textContent = trk.artist;
  $('mediaFocusPill').textContent = state.duckDb < 0
    ? `Focus: ${state.focusOwner} (Ducked ${state.duckDb} dB)`
    : `Focus: ${state.focusOwner} · SDVC +${sdvc.boostDb.toFixed(1)} dB`;
  // Duration & position synced to real preview/local audio metadata
  const dur = Number.isFinite(activePlayer().duration) && activePlayer().duration > 0 ? activePlayer().duration : 0;
  $('mediaPos').textContent = fmtTime(state.trackPosSec);
  $('mediaDur').textContent = dur > 0 ? fmtTime(dur) : '0:30';
  $('seekProgress').value = dur > 0 ? Math.round((state.trackPosSec / dur) * 100) : 0;
  $('btnMediaPlay').textContent = state.playing ? 'Pause' : 'Play';
  $('queueLockNote').classList.toggle('hidden', !movingLock);
  $('queueHeader').textContent = `Queue (${TRACKS.length})`;
  const q = state.queueFilter.trim().toLowerCase();
  const visibleTracks = TRACKS.map((t, i) => ({ t, i })).filter(({ t }) =>
    !q || t.title.toLowerCase().includes(q) || t.artist.toLowerCase().includes(q) || t.genre.toLowerCase().includes(q)
  );
  $('trackQueue').innerHTML = visibleTracks.map(({ t, i }) => `
    <li class="${i === state.trackIdx ? 'active' : ''}" data-trk="${i}" style="${movingLock ? 'opacity:0.45;pointer-events:none' : ''}">
      <div class="queue-row-left">
        ${t.artwork ? `<img class="queue-thumb" src="${t.artwork}" alt="" loading="lazy" />` : ''}
        <div class="truncate"><strong>${i === state.trackIdx ? '▶ ' : ''}${t.title}</strong><div class="muted small truncate">${t.artist}</div></div>
      </div>
      <div class="queue-row-actions">
        <span class="mono muted small">${t.isLocal ? 'LOC' : '0:30'}</span>
        ${t.storeUrl ? `<a class="ext-link" href="${t.storeUrl}" target="_blank" rel="noopener" title="Full track on Apple Music" onclick="event.stopPropagation()">↗</a>` : ''}
      </div>
    </li>`).join('');

  // Sound Stage
  const pad = $('cabinPad');
  pad.classList.toggle('locked', eqLocked);
  const px = 50 + p.focusX * 36;
  const py = 50 - p.focusY * 36;
  ['focalPuck', 'ripple1', 'ripple2'].forEach((id) => {
    $(id).style.left = `${px}%`;
    $(id).style.top = `${py}%`;
  });
  $('activeEqTitle').textContent = `${EQ_PRESETS[p.eq].label} · ${BRANDS[p.brand].label}`;
  $('speakerGains').innerHTML = [
    ['FL', gains.fl], ['FR', gains.fr], ['SUB', gains.sub],
    ['RL', gains.rl], ['RR', gains.rr], ['BAL', gains.balance],
  ].map(([k, val]) => `<div class="gain-cell"><div class="muted">${k}</div><strong>${k === 'BAL' ? val.toFixed(2) : `${val >= 0 ? '+' : ''}${val.toFixed(1)} dB`}</strong></div>`).join('');
  $('eqBars').innerHTML = EQ_PRESETS[p.eq].gains.map((g) => `<div class="eq-bar"><span style="height:${Math.round(((g + 6) / 12) * 100)}%"></span></div>`).join('');
  $('eqPresetRow').innerHTML = Object.entries(EQ_PRESETS).map(([k, info]) => `<button class="btn-chip ${p.eq === k ? 'active' : ''}" data-eq="${k}" ${eqLocked ? 'disabled' : ''}>${info.label}</button>`).join('');
  $('seekSdvc').value = Math.round(p.sdvc * 100);
  $('seekSdvc').disabled = eqLocked;
  $('sdvcReadout').textContent = `Boost: +${sdvc.boostDb.toFixed(1)} dB · Cabin Noise Est. ${sdvc.noiseDba} dBA`;

  // Vehicle
  $('vehSummary').textContent = `${fmtSpeed(v.speed)} · SOC ${v.soc}% · SOH 96% · ${fmtDist(v.rangeKm)} · ${fmtTemp(v.motor)}`;
  $('tpmsGrid').innerHTML = ['FL', 'FR', 'RL', 'RR'].map((lbl, i) => {
    const psi = v.tires[i];
    const cls = psi < 24 ? 'critical' : psi < 28 ? 'caution' : '';
    return `<div class="tpms-cell ${cls}"><span>${lbl}</span><strong>${psi.toFixed(1)} PSI</strong></div>`;
  }).join('');
  document.querySelectorAll('#gearRow button').forEach((b) => b.classList.toggle('active', b.dataset.gear === v.gear));
  $('lblSpeed').textContent = fmtSpeed(v.speed);
  $('lblFlPsi').textContent = `${v.tires[0].toFixed(1)} PSI`;
  $('lblMotorC').textContent = fmtTemp(v.motor);
  $('btnDoorFl').textContent = `FL Door: ${v.doorFlOpen ? 'OPEN' : 'CLOSED'}`;
  $('btnDoorFl').disabled = movingLock;
  drawSparkline();

  const frames = encodeCanFrames(v, p.drvTemp);
  $('canList').innerHTML = frames.map((f) => `<div class="can-row"><span class="accent-text">${f.id}</span><span>${f.name} · <span class="muted">[${f.hex}]</span></span><strong>${f.val}</strong></div>`).join('');
  $('alertLogList').innerHTML = state.alertLog.length
    ? state.alertLog.map((a) => `<li class="${a.severity === 'CRITICAL' ? 'critical' : ''}"><div><strong>${a.severity} · ${a.code}</strong><div class="muted small">Measured ${a.value.toFixed(1)} (Thresh ${a.threshold})</div></div><button class="btn-chip" data-ack="${a.id}" ${a.ack ? 'disabled' : ''}>${a.ack ? '✓' : 'Ack'}</button></li>`).join('')
    : '<li class="muted">No simulated alerts logged yet. Try switching scenario to Highway Alert!</li>';

  // Climate
  $('climDriverTemp').textContent = fmtTemp(p.drvTemp);
  $('climPassTemp').textContent = fmtTemp(p.passTemp);
  $('climFanLabel').textContent = `Fan Speed: ${p.fan} / 7`;
  $('seekFan').value = p.fan;
  $('btnSync').classList.toggle('active', p.sync);
  $('btnAc').classList.toggle('active', state.ac);
  $('btnAuto').classList.toggle('active', state.auto);
  $('btnRecirc').classList.toggle('active', state.recirc);
  $('btnFrontDef').classList.toggle('active', state.frontDef);
  $('btnRearDef').classList.toggle('active', state.rearDef);
  const heatLbl = ['OFF', 'LOW', 'MED', 'HIGH'];
  $('btnSeatDrv').textContent = `Driver Seat: ${heatLbl[p.drvSeat]}`;
  $('btnSeatPass').textContent = `Pass. Seat: ${heatLbl[p.passSeat]}`;

  // Studio
  document.querySelectorAll('.brand-card').forEach((c) => {
    c.classList.toggle('active', c.dataset.brand === p.brand);
    c.disabled = eqLocked;
  });
  $('btnUnitMetric').classList.toggle('active', p.metric);
  $('btnUnitImperial').classList.toggle('active', !p.metric);
  $('btnLangEn').classList.toggle('active', state.locale === 'en');
  $('btnLangDe').classList.toggle('active', state.locale === 'de');
  $('chkLockout').checked = state.lockoutEnabled;

  // Reverse overlay
  const showRev = v.gear === 'REVERSE';
  $('reverseOverlay').classList.toggle('hidden', !showRev);
  if (showRev) drawParkArc(v.reverseDist);
}

function drawSparkline() {
  const c = $('sparklineCanvas');
  const ctx = c.getContext('2d');
  const accent = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim();
  ctx.clearRect(0, 0, c.width, c.height);
  ctx.strokeStyle = '#252f42';
  ctx.beginPath(); ctx.moveTo(0, c.height / 2); ctx.lineTo(c.width, c.height / 2); ctx.stroke();
  if (state.history.length < 2) return;
  const plot = (vals, min, max, color) => {
    ctx.strokeStyle = color; ctx.lineWidth = 3; ctx.beginPath();
    vals.forEach((v, i) => {
      const x = (i / (vals.length - 1)) * c.width;
      const y = c.height - 8 - clamp((v - min) / (max - min), 0, 1) * (c.height - 16);
      if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
    });
    ctx.stroke();
  };
  plot(state.history.map((h) => h.speed), 0, 160, accent);
  plot(state.history.map((h) => h.motor), 30, 125, '#f59e0b');
}

function drawParkArc(cm) {
  const c = $('parkCanvas');
  const ctx = c.getContext('2d');
  ctx.clearRect(0, 0, c.width, c.height);
  const cx = c.width / 2, topY = 48;
  ctx.fillStyle = '#1a2130';
  ctx.beginPath(); ctx.roundRect(cx - 58, topY - 26, 116, 40, 14); ctx.fill();
  [150, 105, 65].forEach((thresh, idx) => {
    const r = 135 - idx * 34;
    ctx.strokeStyle = cm > thresh ? '#222b3b' : idx === 2 ? '#ef4444' : idx === 1 ? '#f59e0b' : '#34d399';
    ctx.lineWidth = 12; ctx.lineCap = 'round';
    ctx.beginPath(); ctx.arc(cx, topY, r, 0.22 * Math.PI, 0.78 * Math.PI); ctx.stroke();
  });
  ctx.fillStyle = '#f2f5fa'; ctx.font = '700 28px "Space Grotesk", sans-serif'; ctx.textAlign = 'center';
  ctx.fillText(`${cm} cm`, cx, c.height - 18);
}

/* ---------------- Controls ---------------- */
function setScreen(name) {
  document.querySelectorAll('.screen').forEach((s) => s.classList.toggle('active', s.id === `screen-${name}`));
  document.querySelectorAll('.rail-btn').forEach((b) => b.classList.toggle('active', b.dataset.screen === name));
}

function togglePlay() {
  state.playing = !state.playing;
  if (state.playing) { state.focusOwner = 'MEDIA_PLAYBACK'; loadAndPlayCurrentTrack(); }
  else { state.focusOwner = 'IDLE'; stopPlayback(); }
  updateAudioGain();
  render();
}

function adjustDriverTemp(delta) {
  const p = profile();
  p.drvTemp = clamp(p.drvTemp + delta, 16, 30);
  if (p.sync) p.passTemp = p.drvTemp;
  saveProfiles(); render();
}

function wireEvents() {
  // Showcase form factor switcher
  document.querySelectorAll('.form-switcher button').forEach((b) => {
    b.onclick = () => {
      document.documentElement.setAttribute('data-form', b.dataset.form);
      document.querySelectorAll('.form-switcher button').forEach((x) => x.classList.toggle('active', x === b));
    };
  });

  // Nav rail + dashboard shortcuts
  document.querySelectorAll('.rail-btn').forEach((b) => b.onclick = () => setScreen(b.dataset.screen));
  document.querySelectorAll('[data-jump]').forEach((el) => el.onclick = (e) => {
    if (e.target.closest('button')) return;
    setScreen(el.dataset.jump);
  });

  // Top bar
  $('chipScenario').onclick = () => {
    const keys = Object.keys(SCENARIOS);
    state.scenario = keys[(keys.indexOf(state.scenario) + 1) % keys.length];
    state.speedOverride = null; state.gearOverride = null; state.flPsiOverride = null; state.motorOverride = null;
    render();
  };
  $('chipBluetooth').onclick = () => { state.btConnected = !state.btConnected; updateAudioGain(); render(); };
  $('chipProfile').onclick = () => $('profileModal').classList.remove('hidden');
  $('btnVoiceAssist').onclick = () => $('voiceModal').classList.remove('hidden');
  $('btnAlertBadge').onclick = () => setScreen('vehicle');
  document.querySelectorAll('[data-close]').forEach((b) => b.onclick = () => $(b.dataset.close).classList.add('hidden'));

  // Media
  [$('btnDashPlay'), $('btnMediaPlay'), $('btnDockPlay')].forEach((b) => b.onclick = togglePlay);
  const nextTrk = () => {
    state.trackIdx = (state.trackIdx + 1) % TRACKS.length;
    state.trackPosSec = 0; currentLoadedSrc = null;
    if (state.playing) loadAndPlayCurrentTrack();
    render();
  };
  [$('btnDashNext'), $('btnMediaNext'), $('btnDockNext')].forEach((b) => b.onclick = nextTrk);
  $('btnMediaPrev').onclick = () => {
    state.trackIdx = (state.trackIdx - 1 + TRACKS.length) % TRACKS.length;
    state.trackPosSec = 0; currentLoadedSrc = null;
    if (state.playing) loadAndPlayCurrentTrack();
    render();
  };
  $('seekProgress').oninput = (e) => {
    const el = activePlayer();
    if (Number.isFinite(el.duration) && el.duration > 0) {
      el.currentTime = (e.target.value / 100) * el.duration;
      state.trackPosSec = el.currentTime;
    }
    render();
  };
  $('seekVolume').oninput = (e) => { state.volume = e.target.value / 100; updateAudioGain(); };
  $('queueSearch').oninput = (e) => { state.queueFilter = e.target.value; render(); };
  $('trackQueue').onclick = (e) => {
    if (e.target.closest('a.ext-link')) return;
    const li = e.target.closest('li[data-trk]');
    if (!li) return;
    state.trackIdx = Number(li.dataset.trk); state.trackPosSec = 0; currentLoadedSrc = null;
    state.playing = true; state.focusOwner = 'MEDIA_PLAYBACK'; loadAndPlayCurrentTrack(); render();
  };
  $('localAudioInput').onchange = (e) => {
    const files = Array.from(e.target.files || []);
    if (!files.length) return;
    const firstNewIdx = TRACKS.length;
    files.forEach((file, i) => {
      TRACKS.push({
        id: `local_${Date.now()}_${i}`,
        title: file.name.replace(/\.[^.]+$/, ''),
        artist: 'Local Audio (Stereo Pan Enabled)',
        genre: 'User File',
        tag: 'LOC',
        url: URL.createObjectURL(file),
        isLocal: true,
      });
    });
    state.trackIdx = firstNewIdx;
    state.trackPosSec = 0;
    currentLoadedSrc = null;
    state.playing = true;
    state.focusOwner = 'MEDIA_PLAYBACK';
    loadAndPlayCurrentTrack();
    render();
  };

  // Climate & Dock
  [$('btnDashTempMinus'), $('btnDockTempMinus'), $('btnClimDrvMinus')].forEach((b) => b.onclick = () => adjustDriverTemp(-0.5));
  [$('btnDashTempPlus'), $('btnDockTempPlus'), $('btnClimDrvPlus')].forEach((b) => b.onclick = () => adjustDriverTemp(0.5));
  $('btnClimPassMinus').onclick = () => { profile().passTemp = clamp(profile().passTemp - 0.5, 16, 30); profile().sync = false; saveProfiles(); render(); };
  $('btnClimPassPlus').onclick = () => { profile().passTemp = clamp(profile().passTemp + 0.5, 16, 30); profile().sync = false; saveProfiles(); render(); };
  $('seekFan').oninput = (e) => { profile().fan = Number(e.target.value); state.auto = false; saveProfiles(); render(); };
  $('btnSync').onclick = () => { profile().sync = !profile().sync; if (profile().sync) profile().passTemp = profile().drvTemp; saveProfiles(); render(); };
  $('btnAc').onclick = () => { state.ac = !state.ac; render(); };
  $('btnAuto').onclick = () => { state.auto = !state.auto; render(); };
  $('btnRecirc').onclick = () => { state.recirc = !state.recirc; render(); };
  $('btnFrontDef').onclick = () => { state.frontDef = !state.frontDef; render(); };
  $('btnRearDef').onclick = () => { state.rearDef = !state.rearDef; render(); };
  $('btnSeatDrv').onclick = () => { profile().drvSeat = (profile().drvSeat + 1) % 4; saveProfiles(); render(); };
  $('btnSeatPass').onclick = () => { profile().passSeat = (profile().passSeat + 1) % 4; saveProfiles(); render(); };

  // Sound Stage drag puck
  const pad = $('cabinPad');
  let dragging = false;
  const movePuck = (ev) => {
    if (pad.classList.contains('locked')) return;
    const rect = pad.getBoundingClientRect();
    profile().focusX = clamp(((ev.clientX - rect.left) / rect.width - 0.5) / 0.36, -1, 1);
    profile().focusY = clamp((0.5 - (ev.clientY - rect.top) / rect.height) / 0.36, -1, 1);
    saveProfiles(); updateAudioGain(); render();
  };
  pad.addEventListener('pointerdown', (e) => { dragging = true; pad.setPointerCapture(e.pointerId); movePuck(e); });
  pad.addEventListener('pointermove', (e) => { if (dragging) movePuck(e); });
  pad.addEventListener('pointerup', () => { dragging = false; });

  const stagePresets = { all: [0, 0], driver: [-0.55, 0.55], rear: [0, -0.65], studio: [0, 0.28] };
  document.querySelectorAll('[data-stage]').forEach((b) => b.onclick = () => {
    if (pad.classList.contains('locked')) return;
    [profile().focusX, profile().focusY] = stagePresets[b.dataset.stage];
    saveProfiles(); updateAudioGain(); render();
  });
  $('eqPresetRow').onclick = (e) => {
    const b = e.target.closest('[data-eq]');
    if (!b || b.disabled) return;
    profile().eq = b.dataset.eq; saveProfiles(); render();
  };
  $('seekSdvc').oninput = (e) => { profile().sdvc = e.target.value / 100; saveProfiles(); updateAudioGain(); render(); };
  $('btnPreviewChime').onclick = () => playBrandChime(profile().brand, 'SAFETY_CHIME', -14);

  // Vehicle Controls
  document.querySelectorAll('#gearRow button').forEach((b) => b.onclick = () => {
    state.gearOverride = b.dataset.gear;
    if (b.dataset.gear === 'PARK') state.speedOverride = 0;
    if (b.dataset.gear === 'REVERSE') playBrandChime(profile().brand, 'REVERSE_PARK_SENSOR', -9);
    render();
  });
  $('btnShiftPark').onclick = () => { state.gearOverride = 'PARK'; state.speedOverride = 0; render(); };
  $('seekSpeed').oninput = (e) => { state.speedOverride = Number(e.target.value); if (state.gearOverride === 'PARK' && state.speedOverride > 0) state.gearOverride = 'DRIVE'; render(); };
  $('seekFlPsi').oninput = (e) => { state.flPsiOverride = Number(e.target.value); render(); };
  $('seekMotor').oninput = (e) => { state.motorOverride = Number(e.target.value); render(); };
  $('btnDoorFl').onclick = () => { state.doorFlOpen = !state.doorFlOpen; render(); };
  $('btnToggleCan').onclick = () => $('canPanel').classList.toggle('hidden');
  $('btnReplayTrace').onclick = () => {
    const seq = [0, 28, 56, 88, 112, 74, 32, 0];
    seq.forEach((spd, idx) => setTimeout(() => { state.gearOverride = spd === 0 ? 'PARK' : 'DRIVE'; state.speedOverride = spd; render(); }, idx * 380));
  };
  $('alertLogList').onclick = (e) => {
    const b = e.target.closest('[data-ack]');
    if (!b) return;
    const item = state.alertLog.find((x) => String(x.id) === b.dataset.ack);
    if (item) { item.ack = true; render(); }
  };
  $('btnExportCsv').onclick = () => {
    const header = 'id,code,severity,message,measured_value,threshold_value,triggered_at_iso,acknowledged\n';
    const body = state.alertLog.map((a) => `${a.id},${a.code},${a.severity},"${a.msg}",${a.value},${a.threshold},${a.ts},${a.ack}`).join('\n');
    const blob = new Blob([header + body], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a'); a.href = url; a.download = 'autosphere_alerts.csv'; a.click();
    URL.revokeObjectURL(url);
  };

  // Studio & Settings
  document.querySelectorAll('.brand-card').forEach((c) => c.onclick = () => {
    if (c.disabled) return;
    profile().brand = c.dataset.brand;
    profile().eq = BRANDS[c.dataset.brand].defaultEq;
    saveProfiles(); playBrandChime(c.dataset.brand, 'SAFETY_CHIME', -14); render();
  });
  $('btnUnitMetric').onclick = () => { profile().metric = true; saveProfiles(); render(); };
  $('btnUnitImperial').onclick = () => { profile().metric = false; saveProfiles(); render(); };
  $('btnLangEn').onclick = () => { state.locale = 'en'; render(); };
  $('btnLangDe').onclick = () => { state.locale = 'de'; render(); };
  $('chkLockout').onchange = (e) => { state.lockoutEnabled = e.target.checked; render(); };

  // Profiles & Voice
  document.querySelectorAll('[data-profile]').forEach((b) => b.onclick = () => {
    state.activeProfileId = b.dataset.profile;
    $('profileModal').classList.add('hidden');
    render();
  });
  $('voiceBars').innerHTML = Array.from({ length: 9 }, (_, i) => `<span style="animation-delay:${i * 0.08}s"></span>`).join('');
  document.querySelectorAll('[data-voice]').forEach((b) => b.onclick = () => {
    const phrase = b.dataset.voice;
    $('voiceModal').classList.add('hidden');
    playBrandChime(profile().brand, 'SIM_VOICE_PROMPT', -12);
    const cmd = parseVoice(phrase);
    if (cmd.type === 'DRV_TEMP') { profile().drvTemp = cmd.value; if (profile().sync) profile().passTemp = cmd.value; saveProfiles(); }
    if (cmd.type === 'REAR_DEFROST') state.rearDef = cmd.enabled;
    if (cmd.type === 'BRAND' && state.activeProfileId !== 'VALET') { profile().brand = cmd.brand; profile().eq = BRANDS[cmd.brand].defaultEq; saveProfiles(); }
    if (cmd.type === 'NEXT') nextTrk();
    render();
  });
}

wireEvents();
render();
setInterval(stepSimulation, 500);
