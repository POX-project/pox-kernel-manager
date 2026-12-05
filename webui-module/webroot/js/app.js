/* ==========================================================================
   app.js — POX WebUI.
   One router, one render pass, delegated events. Views are plain functions
   returning markup; there is no component framework in the module and there
   is not going to be one.
   ========================================================================== */

(function (global) {
  'use strict';

  var Api = global.PoxApi;
  var B = global.PoxBridge;

  /* --- icons ------------------------------------------------------------- */

  var I = {
    dashboard: '<path d="M3 13h8V3H3zM13 21h8v-8h-8zM3 21h8v-6H3zM13 3v8h8V3z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/>',
    tuning: '<path d="M4 6h16M4 12h16M4 18h16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><circle cx="9" cy="6" r="2.2" fill="currentColor"/><circle cx="15" cy="12" r="2.2" fill="currentColor"/><circle cx="7" cy="18" r="2.2" fill="currentColor"/>',
    presets: '<path d="M12 3l2.4 6.2L21 12l-6.6 2.8L12 21l-2.4-6.2L3 12l6.6-2.8z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>',
    charging: '<rect x="2" y="7" width="17" height="10" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.7"/><path d="M21.5 10.5v3" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><path d="M10.5 9l-2 3h3l-2 3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>',
    diagnostics: '<path d="M3 12h4l2.5 6 4-14 2.5 8h5" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    updater: '<path d="M12 20V6m0 0l-5 5m5-5l5 5" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/><path d="M4 20h16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/>',
    settings: '<circle cx="12" cy="12" r="3.2" fill="none" stroke="currentColor" stroke-width="1.7"/><path d="M12 2.5v3M12 18.5v3M21.5 12h-3M5.5 12h-3M18.7 5.3l-2.1 2.1M7.4 16.6l-2.1 2.1M18.7 18.7l-2.1-2.1M7.4 7.4L5.3 5.3" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/>',
    refresh: '<path d="M20 11a8 8 0 1 0-2.3 6.4M20 5v6h-6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>',
    warn: '<path d="M12 3l9.5 17H2.5L12 3z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M12 9v5M12 17v.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
    check: '<path d="M4 12.5l5 5L20 6.5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>',
    copy: '<rect x="8" y="8" width="12" height="12" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2" fill="none" stroke="currentColor" stroke-width="1.6"/>',
    cpu: '<rect x="6" y="6" width="12" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M9 2v4M15 2v4M9 18v4M15 18v4M2 9h4M2 15h4M18 9h4M18 15h4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/>',
    gpu: '<rect x="2" y="6" width="20" height="12" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.6"/><circle cx="9" cy="12" r="2.6" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M16 9v6" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/>',
    ram: '<rect x="3" y="7" width="18" height="10" rx="2" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M7 11v2M11 11v2M15 11v2M19 11v2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/>',
    battery: '<rect x="2" y="7" width="17" height="10" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M21.5 10.5v3" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><rect x="4.5" y="9.5" width="7" height="5" rx="1" fill="currentColor"/>',
    temp: '<path d="M12 3a2.5 2.5 0 0 0-2.5 2.5v8a4.5 4.5 0 1 0 5 0v-8A2.5 2.5 0 0 0 12 3z" fill="none" stroke="currentColor" stroke-width="1.6"/><circle cx="12" cy="17" r="2" fill="currentColor"/>',
    clock: '<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M12 7v5l3 2" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/>',
    terminal: '<rect x="2.5" y="4" width="19" height="16" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M7 9l3 3-3 3M13 15h4" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    download: '<path d="M12 4v11m0 0l-4-4m4 4l4-4M4 20h16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    shield: '<path d="M12 3l7 3v6c0 4.2-2.9 7.8-7 9-4.1-1.2-7-4.8-7-9V6l7-3z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>'
  };

  function icon(name, cls) {
    return '<svg viewBox="0 0 24 24" aria-hidden="true"' + (cls ? ' class="' + cls + '"' : '') + '>' + (I[name] || '') + '</svg>';
  }

  /* --- state -------------------------------------------------------------- */

  var state = {
    screen: 'dashboard',
    status: {},
    features: {},
    values: {},
    live: {},
    theme: localStorage.getItem('pox.theme') || 'indigo',
    interval: parseInt(localStorage.getItem('pox.interval') || '2000', 10),
    busy: false,
    lastRefresh: 0,
    profiles: [],
    kernelReleases: [],
    updateInfo: null,
    consoleLines: []
  };

  var THEMES = [
    { id: 'indigo', label: 'Indigo', hint: 'Navy field, mint accent — the site default' },
    { id: 'light', label: 'Light', hint: 'Paper field, navy ink, coral accent' },
    { id: 'mint', label: 'Mint', hint: 'Mint field, navy ink' },
    { id: 'material-dark', label: 'Material Dark', hint: 'Neutral M3 dark surfaces, mint accent' },
    { id: 'glass', label: 'Liquid Glass', hint: 'Apple-inspired frosted layers over a living field' }
  ];

  var NAV = [
    { id: 'dashboard', label: 'Dashboard', icon: 'dashboard' },
    { id: 'tuning', label: 'Tuning', icon: 'tuning' },
    { id: 'presets', label: 'Presets', icon: 'presets' },
    { id: 'charging', label: 'Charging', icon: 'charging' },
    { id: 'diagnostics', label: 'Diagnostics', icon: 'diagnostics' },
    { id: 'updater', label: 'Updater', icon: 'updater' },
    { id: 'settings', label: 'Settings', icon: 'settings' }
  ];

  /* --- helpers ------------------------------------------------------------ */

  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  function clamp(n, lo, hi) { return Math.min(hi, Math.max(lo, n)); }

  function fmtBytes(b) {
    b = Number(b) || 0;
    if (b >= 1073741824) return (b / 1073741824).toFixed(2) + ' GB';
    if (b >= 1048576) return (b / 1048576).toFixed(1) + ' MB';
    if (b >= 1024) return Math.round(b / 1024) + ' KB';
    return b + ' B';
  }

  function fmtUptime(sec) {
    sec = Number(sec) || 0;
    var d = Math.floor(sec / 86400);
    var h = Math.floor((sec % 86400) / 3600);
    var m = Math.floor((sec % 3600) / 60);
    if (d) return d + 'd ' + h + 'h';
    if (h) return h + 'h ' + m + 'm';
    return m + 'm';
  }

  function toast(msg) {
    var el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.add('show');
    B.toast(msg);
    clearTimeout(toast._t);
    toast._t = setTimeout(function () { el.classList.remove('show'); }, 2200);
  }

  function setTheme(id) {
    state.theme = id;
    localStorage.setItem('pox.theme', id);
    document.documentElement.setAttribute('data-theme', id);
    var meta = document.querySelector('meta[name="theme-color"]');
    if (meta) {
      meta.setAttribute('content', getComputedStyle(document.documentElement).getPropertyValue('--bg').trim());
    }
  }

  /* --- data loading ------------------------------------------------------- */

  function refreshAll() {
    return Promise.all([Api.status(), Api.features(), Api.state()]).then(function (res) {
      state.status = res[0];
      state.features = res[1];
      var parsed = res[2];
      state.values = parsed.map;
      state.lastRefresh = Date.now();
    }).catch(function (e) {
      console.error(e);
      toast('Backend error: ' + e.message);
    });
  }

  function refreshLive() {
    if (document.hidden) return Promise.resolve();
    return Api.live().then(function (l) {
      state.live = l;
      if (state.screen === 'dashboard' || state.screen === 'charging') paintLive();
    }).catch(function () { /* a failed poll is not worth a toast */ });
  }

  /* Only the numbers get patched on a poll; re-rendering the whole view at
     2 Hz would blow away focus, scroll and any open select. */
  function paintLive() {
    var l = state.live;
    document.querySelectorAll('[data-live]').forEach(function (el) {
      var key = el.getAttribute('data-live');
      var val = l[key];
      if (val == null) return;
      var suffix = el.getAttribute('data-suffix') || '';
      var fmt = el.getAttribute('data-format');
      if (fmt === 'uptime') el.textContent = fmtUptime(val);
      else if (fmt === 'temp10') el.textContent = (Number(val) / 10).toFixed(1);
      else el.textContent = val + suffix;
    });
    document.querySelectorAll('[data-live-w]').forEach(function (el) {
      var key = el.getAttribute('data-live-w');
      var max = Number(el.getAttribute('data-max')) || 100;
      var val = Number(l[key]) || 0;
      el.style.width = clamp(val / max * 100, 0, 100) + '%';
    });
    document.querySelectorAll('[data-live-ring]').forEach(function (el) {
      var r = Number(el.getAttribute('r')) || 54;
      var c = 2 * Math.PI * r;
      var pct = clamp(Number(l[el.getAttribute('data-live-ring')]) || 0, 0, 100);
      el.setAttribute('stroke-dasharray', c.toFixed(1));
      el.setAttribute('stroke-dashoffset', (c - pct / 100 * c).toFixed(1));
    });
  }

  /* --- shared markup ------------------------------------------------------ */

  function sectionHead(title, sub) {
    return '<div class="section-head">' +
      '<div class="eyebrow">POX</div>' +
      '<h1 class="section-title">' + esc(title) + '</h1>' +
      (sub ? '<p class="section-sub">' + esc(sub) + '</p>' : '') +
      '</div><hr class="rule">';
  }

  function chip(text, kind) {
    return '<span class="pill' + (kind ? ' pill-' + kind : '') + '">' + esc(text) + '</span>';
  }

  // Panel identity comes from the installed module.prop, never from the kernel
  // variant. Falls back to the package version this build was cut from.
  var PANEL_VERSION = '2.5.0';
  function modVersion() {
    var m = state.moduleInfo || {};
    return m.version || PANEL_VERSION;
  }

  function statCard(label, value, sub, iconName, opts) {
    opts = opts || {};
    return '<article class="card' + (opts.click ? ' click' : '') + '"' + (opts.act ? ' data-act="' + opts.act + '"' : '') + '>' +
      '<div class="card-label"><span>' + esc(label) + '</span>' + icon(iconName) + '</div>' +
      '<div class="card-value"' + (opts.live ? ' data-live="' + opts.live + '"' : '') +
        (opts.suffix ? ' data-suffix="' + esc(opts.suffix) + '"' : '') + '>' + value + '</div>' +
      (sub ? '<div class="card-sub">' + sub + '</div>' : '') +
      (opts.meter != null
        ? '<div class="meter' + (opts.meter > 85 ? ' hot' : '') + '"><i data-live-w="' + (opts.meterKey || '') + '" data-max="' + (opts.meterMax || 100) + '" style="width:' + clamp(opts.meter, 0, 100) + '%"></i></div>'
        : '') +
      '</article>';
  }

  /* --- dashboard ---------------------------------------------------------- */

  function viewDashboard() {
    var s = state.status || {};
    var v = state.values || {};
    var l = state.live || {};

    var rootOk = s.root && s.root !== 'Unknown';
    var chips = [
      chip(s.root || 'Root', rootOk ? 'accent' : 'quiet'),
      chip('SELinux: ' + (s.selinux || '?'), s.selinux === 'Enforcing' ? 'accent' : 'quiet'),
      chip(s.zygisk === 1 || s.zygisk === '1' ? 'Zygisk' : 'No Zygisk', s.zygisk === 1 || s.zygisk === '1' ? 'accent' : 'quiet'),
      chip((s.modules || 0) + ' modules', 'quiet')
    ].join('');

    var battery = Number(l.capacity) || 0;
    var ramUsed = Number(l.ram_used) || 0;
    var ramTotal = Number(l.ram_total) || 0;
    var ramPct = ramTotal ? Math.round(ramUsed / ramTotal * 100) : 0;

    return '' +
      '<section class="hero">' +
        '<div class="hero-top">' +
          '<div class="hero-word">POX</div>' +
          '<div style="text-align:right;display:grid;gap:6px;justify-items:end">' +
            chip('v' + modVersion(), 'hot') +
            chip(s.device || 'device', 'quiet') +
          '</div>' +
        '</div>' +
        '<div class="hero-tag">kernel control panel<span class="caret"></span></div>' +
        '<div class="hero-meta">' +
          '<div class="meta-line"><span class="meta-key">Kernel</span><b>' + esc(s.kernel || '—') + '</b></div>' +
          '<div class="meta-line"><span class="meta-key">Variant</span><b>' + esc(s.variant || '—') + (s.commit ? ' · ' + esc(s.commit) : '') + '</b></div>' +
          '<div class="meta-line"><span class="meta-key">Device</span><b>' + esc(s.model || '—') + ' (' + esc(s.device || '—') + ') · ' + esc(s.soc || '—') + '</b></div>' +
          '<div class="meta-line"><span class="meta-key">Uptime</span><b><span data-live="uptime" data-format="uptime">' + fmtUptime(s.uptime) + '</span> · Android ' + esc(s.android || '—') + '</b></div>' +
        '</div>' +
        '<div class="chips">' + chips + '</div>' +
      '</section>' +
      '<hr class="rule">' +
      '<section class="section">' +
        '<div class="grid grid-4">' +
          statCard('CPU load', '<span data-live="load">' + (l.load || '0.00') + '</span>', esc(v.cpu_governor || 'schedutil') + ' governor', 'cpu') +
          statCard('RAM', ramUsed + ' <small>/ ' + ramTotal + ' MB</small>', ramPct + '% in use', 'ram', { meter: ramPct, meterKey: 'ram_used', meterMax: ramTotal || 100 }) +
          statCard('Battery', '<span data-live="capacity">' + battery + '</span><small> %</small>', esc(l.battery_status || '—'), 'battery', { meter: battery, meterKey: 'capacity', meterMax: 100 }) +
          statCard('SoC temp', (Number(l.soc_temp) ? Math.round(Number(l.soc_temp) / 10) : '—') + '<small> °C</small>', 'thermal zone 0', 'temp') +
        '</div>' +
      '</section>' +
      '<section class="section">' +
        sectionHead('Clusters', 'Live per-core frequency across the little and big clusters.') +
        '<div class="grid grid-2" style="margin-top:14px">' +
          '<article class="card">' +
            '<div class="card-label"><span>Little · A55 ×6</span>' + icon('cpu') + '</div>' +
            '<div class="grid grid-3" style="margin-top:12px;gap:8px">' +
              coreCells(0, 6) +
            '</div>' +
          '</article>' +
          '<article class="card">' +
            '<div class="card-label"><span>Big · A76 ×2</span>' + icon('cpu') + '</div>' +
            '<div class="grid grid-2" style="margin-top:12px;gap:8px">' +
              coreCells(6, 8) +
            '</div>' +
          '</article>' +
        '</div>' +
      '</section>' +
      '<section class="section">' +
        sectionHead('Quick actions', 'Jump straight into the controls that matter on a daily basis.') +
        '<div class="btn-row">' +
          '<button class="btn primary" data-act="preset" data-id="gaming">' + icon('presets') + ' Gaming mode</button>' +
          '<button class="btn" data-act="preset" data-id="balanced">Balanced</button>' +
          '<button class="btn" data-act="preset" data-id="battery">Battery saver</button>' +
          '<button class="btn" data-act="goto" data-id="tuning">All tuning</button>' +
        '</div>' +
      '</section>';
  }

  function coreCells(from, to) {
    var out = '';
    var l = state.live;
    for (var i = from; i < to; i++) {
      var f = Number(l['cpu' + i]) || 0;
      out += '<div class="core-cell card flat" style="padding:10px;border-radius:12px">' +
        '<div class="card-label" style="font-size:8px"><span>CPU ' + i + '</span></div>' +
        '<div class="card-value" style="font-size:17px;margin-top:2px"><span data-live="cpu' + i + '">' + f + '</span><small> MHz</small></div>' +
        '</div>';
    }
    return out;
  }

  /* --- tuning ------------------------------------------------------------- */

  var TUNING = [
    {
      title: 'Performance',
      sub: 'Kernel-level governor, profile and scheduler behaviour.',
      items: [
        { key: 'gaming_mode', feat: 'gaming_mode', title: 'Gaming mode', desc: 'EAS boost level and FPSGO touch boost, applied together.', kind: 'seg', options: [{ v: -1, l: 'Powersave' }, { v: 0, l: 'Balanced' }, { v: 1, l: 'Gaming' }, { v: 2, l: 'Extreme' }] },
        { key: 'kprofiles_mode', feat: 'kprofiles_mode', title: 'Kprofiles', desc: 'Stock scaling profile override.', kind: 'seg', options: [{ v: 0, l: 'Off' }, { v: 1, l: 'Battery' }, { v: 2, l: 'Balanced' }, { v: 3, l: 'Perf' }, { v: 4, l: 'Custom' }] },
        { key: 'auto_kp', feat: 'kprofiles_mode', title: 'Automatic kprofiles', desc: 'Let the kernel pick a profile from the foreground app.', kind: 'bool' },
        { key: 'sched_bore', feat: 'sched_bore', title: 'BORE scheduler', desc: 'Burst-oriented task placement for UI responsiveness.', kind: 'bool' },
        { key: 'burst_scale', feat: 'sched_bore', title: 'Burst penalty scale', desc: 'How hard the scheduler penalises bursty wakeups.', kind: 'slider', min: 0, max: 2048, step: 64, unit: '' },
        { key: 'burst_offset', feat: 'sched_bore', title: 'Burst penalty offset', desc: 'Constant subtracted from the burst score.', kind: 'slider', min: 0, max: 100, step: 1, unit: '' },
        { key: 'burst_inherit', feat: 'sched_bore', title: 'Burst inherit type', desc: 'Which scheduler entity a waking task inherits from.', kind: 'seg', options: [{ v: 0, l: 'None' }, { v: 1, l: 'Parent' }, { v: 2, l: 'Task' }] }
      ]
    },
    {
      title: 'Touch & display',
      sub: 'Panel behaviour, refresh handling and haptics.',
      items: [
        { key: 'touch_boost', feat: 'touch_boost', title: 'Touch boost', desc: 'Raise the OPP ceiling while a finger is on the panel.', kind: 'bool' },
        { key: 'touch_sensitivity', feat: 'touch_sensitivity', title: 'Touch sensitivity', desc: 'Higher values trade ghost touches for speed.', kind: 'seg', options: [{ v: 0, l: 'Stock' }, { v: 1, l: 'High' }, { v: 2, l: 'Max' }] },
        { key: 'dt2w', feat: 'dt2w', title: 'Double tap to wake', desc: 'Wake on a double tap without touching the power key.', kind: 'bool' },
        { key: 'true_tone', feat: 'true_tone', title: 'True Tone', desc: 'Adaptive white balance from the ambient sensor.', kind: 'bool' },
        { key: 'color_mode', feat: 'color_mode', title: 'Colour mode', desc: 'Panel gamut and saturation preset.', kind: 'seg', options: [{ v: 0, l: 'Standard' }, { v: 1, l: 'Vivid' }, { v: 2, l: 'sRGB' }, { v: 3, l: 'Cinema' }] },
        { key: 'hbm_mode', feat: 'hbm_mode', title: 'High brightness', desc: 'Force the panel into HBM for outdoor legibility.', kind: 'seg', options: [{ v: 0, l: 'Auto' }, { v: 1, l: 'On' }, { v: 2, l: 'Off' }] },
        { key: 'torch_brightness', feat: 'torch_brightness', title: 'Flashlight overdrive', desc: 'LED current ceiling above the vendor default.', kind: 'slider', min: 0, max: 100, step: 5, unit: '%' }
      ]
    },
    {
      title: 'Battery guard',
      sub: 'Charge control, bypass and thermal ceilings.',
      items: [
        { key: 'fast_charge', feat: 'fast_charge', title: 'Fast charging', desc: 'Enable the vendor quick-charge path.', kind: 'bool' },
        { key: 'charge_watt', feat: 'charge_watt', title: 'Charge wattage', desc: 'Ceiling negotiated over USB-PD.', kind: 'slider', min: 5, max: 18, step: 1, unit: ' W' },
        { key: 'bypass_charging', feat: 'bypass_charging', title: 'Bypass charging', desc: 'Run from the charger without cycling the cell.', kind: 'bool' },
        { key: 'charge_limit', feat: 'charge_limit', title: 'Charge limit', desc: 'Stop charging at this state of charge.', kind: 'slider', min: 40, max: 100, step: 5, unit: '%' },
        { key: 'thermal_guard', feat: 'thermal_guard', title: 'Thermal guard', desc: 'Throttle charging before the cell gets hot.', kind: 'bool' },
        { key: 'temp_limit', feat: 'thermal_guard', title: 'Temperature ceiling', desc: 'Charging stops at this cell temperature.', kind: 'slider', min: 35, max: 60, step: 1, unit: ' °C' },
        { key: 'health_calibration', feat: 'health_calibration', title: 'Health calibration', desc: 'Adapt OPP ceilings to the measured cell degradation.', kind: 'seg', options: [{ v: 0, l: 'Off' }, { v: 1, l: 'Auto' }, { v: 2, l: 'Guard' }, { v: 3, l: 'Longevity' }] },
        { key: 'opp_voltage_guard', feat: 'opp_voltage_guard', title: 'OPP voltage guard', desc: 'Block brownout reboots under heavy load with a tired cell.', kind: 'bool' }
      ]
    },
    {
      title: 'Audio & haptics',
      sub: 'Gain staging and actuator drive.',
      items: [
        { key: 'headphone_gain', feat: 'audio_gain', title: 'Headphone gain', desc: 'Extra gain on the analogue headphone path.', kind: 'slider', min: -10, max: 10, step: 1, unit: ' dB' },
        { key: 'mic_gain', feat: 'audio_gain', title: 'Microphone gain', desc: 'Capture gain stage for the built-in mic.', kind: 'slider', min: 0, max: 3, step: 1, unit: '' },
        { key: 'active_mic', feat: 'active_mic', title: 'Active microphone', desc: 'Pick which mic array is used for calls.', kind: 'seg', options: [{ v: 0, l: 'Default' }, { v: 1, l: 'Primary' }, { v: 2, l: 'Secondary' }] },
        { key: 'vibrator_strength', feat: 'vibrator_strength', title: 'Vibrator strength', desc: 'Actuator drive as a percentage of the hardware maximum.', kind: 'slider', min: 0, max: 100, step: 5, unit: '%' },
        { key: 'wakelock_blocker', feat: 'wakelock_blocker', title: 'Wakelock blocker', desc: 'Refuse the kernel’s own opportunistic wakelocks.', kind: 'bool' }
      ]
    },
    {
      title: 'Camera & media',
      sub: 'Sensor modes exposed by the vendor kernel.',
      items: [
        { key: 'camera_4k60', feat: 'camera', title: '4K60 capture', desc: 'Unlock the 4K 60 fps recording mode.', kind: 'bool' },
        { key: 'camera_slog3', feat: 'camera', title: 'Sony S-Log3', desc: 'Flat log profile for grading in post.', kind: 'bool' }
      ]
    },
    {
      title: 'Network',
      sub: 'Congestion control and tethering behaviour.',
      items: [
        { key: 'tcp_congestion', feat: 'network', title: 'TCP congestion control', desc: 'This kernel exposes the algorithms listed below.', kind: 'select', source: 'tcp_available' },
        { key: 'ttl64', feat: 'ttl64', title: 'Tethering TTL 64', desc: 'Rewrite the outbound TTL so carriers treat tethered traffic as handset traffic.', kind: 'bool' }
      ]
    },
    {
      title: 'Memory & storage',
      sub: 'VM behaviour, block queue and CPU governor.',
      items: [
        { key: 'swappiness', feat: 'memory_tuning', title: 'Swappiness', desc: 'How eagerly anonymous pages move to zram.', kind: 'slider', min: 0, max: 200, step: 5, unit: '' },
        { key: 'vfs_pressure', feat: 'memory_tuning', title: 'VFS cache pressure', desc: 'Reclaim aggressiveness for inode and dentry cache.', kind: 'slider', min: 10, max: 200, step: 5, unit: '' },
        { key: 'read_ahead', feat: 'read_ahead', title: 'Read-ahead', desc: 'Block queue read-ahead in kilobytes.', kind: 'slider', min: 16, max: 2048, step: 16, unit: ' KB' },
        { key: 'io_scheduler', feat: 'io_scheduler', title: 'I/O scheduler', desc: 'Queue scheduler for the primary block device.', kind: 'select', source: 'io_available' },
        { key: 'cpu_governor', feat: 'cpu_governor', title: 'CPU governor', desc: 'Scaling governor applied to every policy.', kind: 'select', source: 'gov_available' },
        { key: 'zram_size', feat: 'zram', title: 'ZRAM size', desc: 'Swap area size; changing this reinitialises zram0.', kind: 'slider', min: 512, max: 6144, step: 256, unit: ' MB' }
      ]
    }
  ];

  function listOf(raw) {
    return String(raw || '').split(/\s+/).filter(Boolean);
  }

  function control(item, value, enabled) {
    var dis = enabled ? '' : ' disabled';

    if (item.kind === 'bool') {
      var on = value === '1' || value === 1 || value === true;
      return '<button class="switch" role="switch" aria-checked="' + (on ? 'true' : 'false') + '"' +
        ' data-set="' + item.key + '" data-kind="bool"' + dis + '></button>';
    }

    if (item.kind === 'seg') {
      var cur = String(value);
      return '<div class="seg">' + item.options.map(function (o) {
        return '<button data-set="' + item.key + '" data-kind="int" data-val="' + o.v + '"' +
          ' aria-pressed="' + (String(o.v) === cur ? 'true' : 'false') + '"' + dis + '>' + esc(o.l) + '</button>';
      }).join('') + '</div>';
    }

    if (item.kind === 'slider') {
      var n = Number(value);
      if (isNaN(n)) n = item.min;
      return '<div class="slider-wrap">' +
        '<input type="range" min="' + item.min + '" max="' + item.max + '" step="' + item.step + '" value="' + n + '"' +
        ' data-set="' + item.key + '" data-kind="int" data-unit="' + esc(item.unit || '') + '"' + dis + '>' +
        '<span class="slider-val" data-for="' + item.key + '">' + n + esc(item.unit || '') + '</span>' +
        '</div>';
    }

    if (item.kind === 'select') {
      var opts = listOf(state.values[item.source]);
      var val = String(value || '');
      return '<select class="select" data-set="' + item.key + '" data-kind="string"' + dis + '>' +
        opts.map(function (o) {
          return '<option value="' + esc(o) + '"' + (o === val ? ' selected' : '') + '>' + esc(o) + '</option>';
        }).join('') +
        '</select>';
    }

    return '';
  }

  function viewTuning() {
    var html = sectionHead('Tuning', 'Every interface the running kernel actually exposes. Anything this build lacks is shown disabled with the reason instead of silently failing writes.');

    var unsupported = Object.keys(state.features).filter(function (k) { return !state.features[k]; });

    TUNING.forEach(function (group) {
      html += '<section class="section"><div class="eyebrow">' + esc(group.title) + '</div>' +
        '<h2 class="section-title" style="font-size:clamp(20px,3.6vw,26px)">' + esc(group.title) + '</h2>' +
        '<p class="section-sub">' + esc(group.sub) + '</p>' +
        '<div class="card" style="margin-top:14px">' +
        group.items.map(function (item) {
          var supported = state.features[item.feat] !== false;
          var val = state.values[item.key];
          return '<div class="row' + (supported ? '' : ' disabled') + '">' +
            '<div class="row-main">' +
              '<div class="row-title">' + esc(item.title) +
                (supported ? '' : '<span class="tag">unsupported</span>') + '</div>' +
              '<div class="row-desc">' + esc(item.desc) + '</div>' +
            '</div>' +
            '<div class="row-control">' + control(item, val, supported) + '</div>' +
            '</div>';
        }).join('') +
        '</div></section>';
    });

    if (unsupported.length) {
      html += '<section class="section"><div class="eyebrow">Not present</div>' +
        '<h2 class="section-title" style="font-size:20px">Unavailable interfaces</h2>' +
        '<div class="chips" style="margin-top:12px">' +
        unsupported.map(function (k) { return chip(k.replace(/_/g, ' '), 'quiet'); }).join('') +
        '</div></section>';
    }

    return html;
  }

  /* --- presets ------------------------------------------------------------ */

  var PRESETS = [
    { id: 'powersave', name: 'Powersave', desc: 'Lowest clocks, fast charge off, 85% charge cap. Meant for a phone that lives in a bag.', meta: 'Gaming mode −1 · Kprofiles battery' },
    { id: 'balanced', name: 'Balanced', desc: 'Stock scaling with a 100% cap. The safe reset point.', meta: 'Gaming mode 0 · Kprofiles balanced' },
    { id: 'gaming', name: 'Gaming', desc: 'EAS boost 50, touch boost on, BORE enabled, no charge cap.', meta: 'Gaming mode 1 · Kprofiles performance' },
    { id: 'extreme', name: 'Extreme', desc: 'EAS boost 100 with max touch OPP. Heat is expected and the thermal guard stays armed.', meta: 'Gaming mode 2 · touch sensitivity max' },
    { id: 'battery', name: 'Battery saver', desc: '80% cap, WALT-aware scheduling, aggressive zram behaviour.', meta: '80% cap · WALT + C-state aware' },
    { id: 'daily', name: 'Daily driver', desc: 'Balanced with a 90% cap, thermal guard at 45 °C and BORE enabled.', meta: '90% cap · thermal 45 °C' }
  ];

  function viewPresets() {
    var html = sectionHead('Presets', 'One tap writes a whole set of nodes at once. Every value is still editable individually afterwards.');

    html += '<section class="section"><div class="grid grid-3">' +
      PRESETS.map(function (p) {
        return '<button class="preset" data-act="preset" data-id="' + p.id + '">' +
          '<span class="p-name">' + esc(p.name) + '</span>' +
          '<span class="p-desc">' + esc(p.desc) + '</span>' +
          '<span class="p-meta">' + esc(p.meta) + '</span>' +
          '</button>';
      }).join('') +
      '</div></section>';

    html += '<section class="section">' +
      sectionHead('Custom profiles', 'Snapshot the current state, then restore it after a reboot or a kernel flash.') +
      '<div class="card" style="margin-top:14px;padding:16px">' +
        '<div class="row" style="border-bottom:0;padding-top:0">' +
          '<div class="row-main">' +
            '<div class="row-title">Save current state</div>' +
            '<div class="row-desc">Stored under /data/adb/pox/profiles and re-applied at boot by the service script.</div>' +
          '</div>' +
          '<div class="row-control">' +
            '<input class="select" id="profileName" placeholder="profile name" style="max-width:150px" maxlength="32">' +
            '<button class="btn sm primary" data-act="profile-save">Save</button>' +
          '</div>' +
        '</div>' +
        (state.profiles.length
          ? state.profiles.map(function (p) {
              return '<div class="row">' +
                '<div class="row-main">' +
                  '<div class="row-title">' + esc(p.name) + '</div>' +
                  '<div class="row-desc">' + esc(p.created || 'saved profile') + '</div>' +
                '</div>' +
                '<div class="row-control">' +
                  '<button class="btn sm primary" data-act="profile-apply" data-id="' + esc(p.name) + '">Apply</button>' +
                  '<button class="btn sm ghost" data-act="profile-delete" data-id="' + esc(p.name) + '">Delete</button>' +
                '</div></div>';
            }).join('')
          : '<div class="empty" style="margin-top:12px">No saved profiles yet.</div>') +
      '</div></section>';

    return html;
  }

  /* --- charging ----------------------------------------------------------- */

  function viewCharging() {
    var l = state.live || {};
    var pct = clamp(Number(l.capacity) || 0, 0, 100);
    var R = 54;
    var C = 2 * Math.PI * R;
    var offset = C - (pct / 100) * C;
    var v = state.values || {};

    var tempC = Number(l.battery_temp) ? (Number(l.battery_temp) / 10).toFixed(1) : '—';
    var volt = Number(l.battery_voltage) ? (Number(l.battery_voltage) / 1000000).toFixed(2) : '—';
    var amps = Number(l.battery_current) ? (Number(l.battery_current) / 1000).toFixed(0) : '—';
    var watts = (Number(l.battery_voltage) && Number(l.battery_current))
      ? ((Number(l.battery_voltage) / 1000000) * (Number(l.battery_current) / 1000000) * 1000).toFixed(1)
      : '—';

    return sectionHead('Charging', 'Live fuel-gauge telemetry and the kernel-side charge guard.') +
      '<section class="section">' +
        '<div class="card" style="padding:20px">' +
          '<div class="ring-wrap">' +
            '<div class="ring">' +
              '<svg viewBox="0 0 120 120"><circle class="track" cx="60" cy="60" r="' + R + '"/>' +
              '<circle class="fill" id="chargeRing" cx="60" cy="60" r="' + R + '" data-live-ring="capacity" stroke-dasharray="' + C.toFixed(1) + '" stroke-dashoffset="' + offset.toFixed(1) + '"/></svg>' +
              '<div class="ring-label"><div class="ring-pct" data-live="capacity">' + pct + '</div><div class="ring-unit">percent</div></div>' +
            '</div>' +
            '<div class="ring-side">' +
              '<div class="ring-stat"><span>Status</span><span>' + esc(l.battery_status || '—') + '</span></div>' +
              '<div class="ring-stat"><span>Cell temp</span><span><span data-live="battery_temp" data-format="temp10">' + tempC + '</span> °C</span></div>' +
              '<div class="ring-stat"><span>Voltage</span><span>' + volt + ' V</span></div>' +
              '<div class="ring-stat"><span>Current</span><span>' + amps + ' mA</span></div>' +
              '<div class="ring-stat"><span>Power</span><span>' + watts + ' W</span></div>' +
              '<div class="ring-stat"><span>Bypass</span><span>' + (v.bypass_charging === '1' || v.bypass_charging === 1 ? 'Engaged' : 'Off') + '</span></div>' +
            '</div>' +
          '</div>' +
        '</div>' +
      '</section>' +
      '<section class="section">' +
        sectionHead('Charge control', 'These write straight to the perfmgr battery nodes.') +
        '<div class="card" style="margin-top:14px">' +
          chargeRows() +
        '</div>' +
      '</section>';
  }

  function chargeRows() {
    var items = [
      { key: 'fast_charge', feat: 'fast_charge', title: 'Fast charging', desc: 'Vendor quick-charge path.', kind: 'bool' },
      { key: 'charge_watt', feat: 'charge_watt', title: 'Charge wattage', desc: 'USB-PD ceiling.', kind: 'slider', min: 5, max: 18, step: 1, unit: ' W' },
      { key: 'bypass_charging', feat: 'bypass_charging', title: 'Bypass charging', desc: 'Run the phone from the charger without cycling the cell.', kind: 'bool' },
      { key: 'charge_limit', feat: 'charge_limit', title: 'Charge limit', desc: 'Stop at this state of charge.', kind: 'slider', min: 40, max: 100, step: 5, unit: '%' },
      { key: 'thermal_guard', feat: 'thermal_guard', title: 'Thermal guard', desc: 'Suspend charging above the ceiling below.', kind: 'bool' },
      { key: 'temp_limit', feat: 'thermal_guard', title: 'Temperature ceiling', desc: 'Cell temperature that triggers the guard.', kind: 'slider', min: 35, max: 60, step: 1, unit: ' °C' }
    ];
    return items.map(function (item) {
      var supported = state.features[item.feat] !== false;
      return '<div class="row' + (supported ? '' : ' disabled') + '">' +
        '<div class="row-main"><div class="row-title">' + esc(item.title) + '</div>' +
        '<div class="row-desc">' + esc(item.desc) + '</div></div>' +
        '<div class="row-control">' + control(item, state.values[item.key], supported) + '</div></div>';
    }).join('');
  }

  /* --- diagnostics -------------------------------------------------------- */

  function viewDiagnostics() {
    var s = state.status || {};
    var nodes = state.nodesCache || [];

    var html = sectionHead('Diagnostics', 'What the running kernel actually exports, read straight from the nodes instead of an assumed support matrix.');

    html += '<section class="section"><div class="grid grid-2">' +
      '<article class="card"><div class="card-label"><span>Root environment</span>' + icon('shield') + '</div>' +
        '<div class="ring-side" style="margin-top:12px">' +
          '<div class="ring-stat"><span>Provider</span><span>' + esc(s.root || '—') + '</span></div>' +
          '<div class="ring-stat"><span>Version</span><span>' + esc(s.root_version || '—') + '</span></div>' +
          '<div class="ring-stat"><span>SELinux</span><span>' + esc(s.selinux || '—') + '</span></div>' +
          '<div class="ring-stat"><span>Modules</span><span>' + esc(s.modules || 0) + '</span></div>' +
        '</div></article>' +
      '<article class="card"><div class="card-label"><span>Kernel</span>' + icon('terminal') + '</div>' +
        '<div class="ring-side" style="margin-top:12px">' +
          '<div class="ring-stat"><span>Release</span><span>' + esc(s.kernel || '—') + '</span></div>' +
          '<div class="ring-stat"><span>Variant</span><span>' + esc(s.variant || '—') + '</span></div>' +
          '<div class="ring-stat"><span>Commit</span><span>' + esc(s.commit || '—') + '</span></div>' +
          '<div class="ring-stat"><span>Uptime</span><span>' + fmtUptime(s.uptime) + '</span></div>' +
        '</div></article>' +
      '</div>' +
      '<div class="btn-row">' +
        '<button class="btn" data-act="diag-refresh">' + icon('refresh') + ' Re-read nodes</button>' +
        '<button class="btn" data-act="diag-export">' + icon('copy') + ' Copy report</button>' +
        '<button class="btn ghost" data-act="backup-boot">Backup boot partition</button>' +
      '</div>' +
      '</section>';

    html += '<section class="section">' +
      '<div class="eyebrow">Node matrix</div>' +
      '<div class="card" style="margin-top:12px;padding:4px 14px">' +
        '<table class="table"><thead><tr><th>Node</th><th>State</th><th>Value</th></tr></thead><tbody>' +
        (nodes.length
          ? nodes.map(function (n) {
              return '<tr><td>' + esc(n.path) + '</td>' +
                '<td><span class="dot ' + (n.state === 'missing' ? 'miss' : 'ok') + '"></span>' + esc(n.state) + '</td>' +
                '<td class="mono-dim">' + esc(n.value) + '</td></tr>';
            }).join('')
          : '<tr><td colspan="3" class="mono-dim" style="padding:18px">Run a re-read to populate the matrix.</td></tr>') +
        '</tbody></table>' +
      '</div></section>';

    return html;
  }

  /* --- updater ------------------------------------------------------------ */

  function viewUpdater() {
    var info = state.updateInfo;
    var mod = state.moduleInfo || {};

    var html = sectionHead('Updater', 'Module self-update, kernel packages and a live install console.');

    html += '<section class="section">' +
      '<div class="eyebrow">Module</div>' +
      '<h2 class="section-title" style="font-size:clamp(22px,4vw,30px)">POX Kernel Manager WebUI</h2>' +
      '<div class="card" style="margin-top:14px;padding:16px">' +
        '<div class="ring-side">' +
          '<div class="ring-stat"><span>Installed</span><span>v' + esc(mod.version || '—') + ' (' + esc(mod.versionCode || '—') + ')</span></div>' +
          '<div class="ring-stat"><span>Latest</span><span>' + (info && info.tag ? esc(info.tag) : 'not checked') + '</span></div>' +
          '<div class="ring-stat"><span>Package</span><span>' + esc(info && info.asset_name ? info.asset_name : '—') + '</span></div>' +
        '</div>' +
        (info && info.ok === '1' && info.asset_url
          ? '<div class="btn-row">' +
              '<button class="btn primary" data-act="module-download">' + icon('download') + ' Download &amp; install</button>' +
              '<span class="mono-dim" style="align-self:center">' + fmtBytes(Number(info.asset_size) || 0) + '</span>' +
            '</div>'
          : '<div class="btn-row"><button class="btn primary" data-act="module-check">' + icon('refresh') + ' Check for updates</button></div>') +
        '<p class="row-desc" style="margin-top:12px">Updates apply in place: the backend and this panel are read from the module directory on every request, so the new build is live as soon as it lands. Only boot hooks wait for the next boot. The root manager\'s own update badge clears on the next reboot, since it works from a staged copy.</p>' +
      '</div>' +
      '</section>';

    html += '<section class="section">' +
      '<div class="eyebrow">Kernel</div>' +
      '<h2 class="section-title" style="font-size:clamp(22px,4vw,30px)">POX kernel builds</h2>' +
      '<div class="btn-row" style="margin-top:10px">' +
        '<button class="btn" data-act="kernel-check">' + icon('refresh') + ' Fetch releases</button>' +
      '</div>' +
      '<div style="margin-top:14px">' +
        (state.kernelReleases.length
          ? state.kernelReleases.map(function (r) {
              return '<div class="card" style="margin-bottom:10px;padding:14px">' +
                '<div class="card-label"><span>' + esc(r.tag) + '</span><span class="mono-dim">' + esc(r.date || '') + '</span></div>' +
                '<div class="row-title" style="margin-top:6px">' + esc(r.name) + '</div>' +
                r.assets.slice(0, 3).map(function (a) {
                  return '<div class="row" style="min-height:0;padding:10px 0">' +
                    '<div class="row-main"><div class="row-title" style="font-size:12px;font-weight:500">' + esc(a.name) + '</div>' +
                    '<div class="row-desc">' + fmtBytes(a.size) + '</div></div>' +
                    '<div class="row-control"><button class="btn sm" data-act="kernel-flash" data-url="' + esc(a.url) + '" data-name="' + esc(a.name) + '">Flash</button></div>' +
                    '</div>';
                }).join('') +
              '</div>';
            }).join('')
          : '<div class="empty">No releases loaded. Fetch to query the POX kernel repository.</div>') +
      '</div>' +
      '</section>';

    html += '<section class="section">' +
      '<div class="eyebrow">Console</div>' +
      '<div class="console" id="console">' + (state.consoleLines.length ? state.consoleLines.map(function (l) {
        return '<div class="' + (l.kind ? 'l-' + l.kind : '') + '">' + esc(l.text) + '</div>';
      }).join('') : '<div class="mono-dim">Idle. Operations print here.</div>') + '</div>' +
      '</section>';

    return html;
  }

  /* --- settings ----------------------------------------------------------- */

  function viewSettings() {
    var mod = state.moduleInfo || {};
    return sectionHead('Settings', 'Appearance, refresh behaviour and module bookkeeping.') +
      '<section class="section">' +
        '<div class="eyebrow">Appearance</div>' +
        '<h2 class="section-title" style="font-size:24px">Theme</h2>' +
        '<div class="grid grid-2" style="margin-top:14px">' +
        THEMES.map(function (t) {
          return '<button class="preset" data-act="theme" data-id="' + t.id + '" data-active="' + (state.theme === t.id ? '1' : '0') + '">' +
            '<span class="p-name">' + esc(t.label) + '</span>' +
            '<span class="p-desc">' + esc(t.hint) + '</span>' +
            '</button>';
        }).join('') +
        '</div>' +
      '</section>' +
      '<section class="section">' +
        '<div class="eyebrow">Behaviour</div>' +
        '<div class="card" style="margin-top:12px">' +
          '<div class="row">' +
            '<div class="row-main"><div class="row-title">Live refresh</div>' +
            '<div class="row-desc">How often the dashboard polls CPU, memory and battery.</div></div>' +
            '<div class="row-control"><select class="select" data-setting="interval">' +
              [1000, 2000, 3000, 5000, 10000].map(function (ms) {
                return '<option value="' + ms + '"' + (state.interval === ms ? ' selected' : '') + '>' + (ms / 1000) + ' s</option>';
              }).join('') +
            '</select></div>' +
          '</div>' +
          '<div class="row">' +
            '<div class="row-main"><div class="row-title">Reset tuning</div>' +
            '<div class="row-desc">Clears the persisted profile. Nodes stay where they are until the next write or reboot.</div></div>' +
            '<div class="row-control"><button class="btn sm" data-act="reset">Reset</button></div>' +
          '</div>' +
          '<div class="row">' +
            '<div class="row-main"><div class="row-title">Reboot</div>' +
            '<div class="row-desc">The service script replays the saved profile once the system is back up.</div></div>' +
            '<div class="row-control">' +
              '<button class="btn sm" data-act="reboot" data-id="system">System</button>' +
              '<button class="btn sm ghost" data-act="reboot" data-id="recovery">Recovery</button>' +
            '</div>' +
          '</div>' +
        '</div>' +
      '</section>' +
      '<section class="section">' +
        '<div class="eyebrow">Module</div>' +
        '<div class="card" style="margin-top:12px">' +
          '<div class="ring-side">' +
            '<div class="ring-stat"><span>ID</span><span>' + esc(B.moduleId) + '</span></div>' +
            '<div class="ring-stat"><span>Version</span><span>' + esc(mod.version || '—') + ' (' + esc(mod.versionCode || '—') + ')</span></div>' +
            '<div class="ring-stat"><span>Path</span><span>' + esc(B.moduleDir) + '</span></div>' +
            '<div class="ring-stat"><span>Backend</span><span>' + (B.available() ? 'root bridge' : 'demo fixtures') + '</span></div>' +
          '</div>' +
        '</div>' +
      '</section>';
  }

  /* --- type-in ------------------------------------------------------------- */

  // Every page types itself in, top-down, once per screen change. Re-renders
  // caused by a control (a switch, a slider commit) do not replay it, or the
  // panel would flicker while the user is working.
  var typeRun = 0;
  var lastTypedScreen = null;

  function reducedMotion() {
    return window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  }

  function typePage(root) {
    if (!root || reducedMotion()) return;
    var run = ++typeRun;

    var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
      acceptNode: function (n) {
        if (!n.nodeValue || !n.nodeValue.trim()) return NodeFilter.FILTER_REJECT;
        var p = n.parentElement;
        if (!p) return NodeFilter.FILTER_REJECT;
        var tag = p.tagName.toLowerCase();
        if (tag === 'script' || tag === 'style' || tag === 'svg' || tag === 'textarea' || tag === 'option') {
          return NodeFilter.FILTER_REJECT;
        }
        // Live telemetry is repainted by the polling loop, and the console is a
        // log: typing over either just fights the code that owns them.
        if (p.closest('.console, [data-live], .toast, .skip, .caret')) return NodeFilter.FILTER_REJECT;
        return NodeFilter.FILTER_ACCEPT;
      }
    });

    var queue = [];
    var index = 0;
    while (walker.nextNode()) {
      var node = walker.currentNode;
      queue.push({
        node: node,
        full: node.nodeValue,
        start: Math.min(index * 22, 320),
        chars: node.nodeValue.length
      });
      node.nodeValue = '';
      index++;
    }
    if (!queue.length) return;

    // Hold each parent's current height so the page does not jump upward while
    // lines are still being typed into it.
    queue.forEach(function (q) {
      var p = q.node.parentElement;
      if (p && !p.dataset.typedMinH) {
        var h = p.getBoundingClientRect().height;
        if (h > 0) {
          p.dataset.typedMinH = '1';
          p.style.minHeight = h + 'px';
          setTimeout(function () {
            if (p.dataset.typedMinH) {
              p.style.minHeight = '';
              delete p.dataset.typedMinH;
            }
          }, 1400);
        }
      }
    });

    var MS_PER_CHAR = 7;
    var t0 = performance.now();

    function step(now) {
      if (run !== typeRun) return;
      var done = true;
      for (var i = 0; i < queue.length; i++) {
        var q = queue[i];
        var elapsed = now - t0 - q.start;
        if (elapsed <= 0) { done = false; continue; }
        var count = Math.min(q.chars, Math.floor(elapsed / MS_PER_CHAR));
        if (count < q.chars) done = false;
        q.node.nodeValue = q.full.slice(0, count);
      }
      if (!done) requestAnimationFrame(step);
    }
    requestAnimationFrame(step);
  }

  /* --- render ------------------------------------------------------------- */

  function renderRail() {
    var rail = document.getElementById('rail');
    rail.innerHTML = NAV.map(function (n) {
      return '<button class="rail-item" data-act="goto" data-id="' + n.id + '"' +
        (state.screen === n.id ? ' aria-current="page"' : '') + '>' +
        icon(n.icon) + '<span>' + esc(n.label) + '</span></button>';
    }).join('');
  }

  function render() {
    var view = document.getElementById('view');
    var html = '';

    switch (state.screen) {
      case 'tuning': html = viewTuning(); break;
      case 'presets': html = viewPresets(); break;
      case 'charging': html = viewCharging(); break;
      case 'diagnostics': html = viewDiagnostics(); break;
      case 'updater': html = viewUpdater(); break;
      case 'settings': html = viewSettings(); break;
      default: html = viewDashboard();
    }

    if (!B.available()) {
      html = '<div class="banner">' + icon('warn') +
        '<div><b>Preview mode.</b> No root bridge detected. The panel is rendering fixture data. Open this page from the module list in KernelSU, APatch or FolkPatch for live control.</div></div>' + html;
    }

    view.innerHTML = html;

    // Restart the entrance animation so every screen assembles instead of
    // snapping into place. Forcing a reflow between the two classes is what
    // lets the keyframes run again on a re-render of the same screen.
    view.classList.remove('view-enter');
    void view.offsetWidth;
    view.classList.add('view-enter');

    renderRail();
    paintLive();

    // Type the page in once per screen change. `lastTypedScreen` is updated
    // before the animation runs so a second render of the same screen (a
    // toggle, a slider commit) leaves the already-typed text alone. Nothing
    // types before the first backend read lands.
    if (state.screen !== lastTypedScreen && state.status && Object.keys(state.status).length) {
      lastTypedScreen = state.screen;
      typePage(view);
    }

    var pill = document.getElementById('versionPill');
    if (pill) pill.textContent = 'v' + modVersion();

    var sub = document.getElementById('brandSub');
    if (sub) sub.textContent = (state.screen === 'dashboard' ? 'KERNEL CONTROL' : state.screen.toUpperCase());
  }

  function goto(screen) {
    state.screen = screen;
    render();
    window.scrollTo({ top: 0, behavior: 'instant' in window ? 'instant' : 'auto' });
    if (screen === 'diagnostics') loadNodes();
    if (screen === 'presets') loadProfiles();
    if (screen === 'updater') loadModuleInfo();
  }

  /* --- actions ------------------------------------------------------------ */

  function setValue(key, value, el) {
    var prev = state.values[key];
    state.values[key] = value;

    Api.set(key, value).then(function (ok) {
      if (!ok) {
        state.values[key] = prev;
        toast('Kernel rejected ' + key);
      } else {
        toast(key.replace(/_/g, ' ') + ' → ' + value);
      }
      render();
    }).catch(function (e) {
      state.values[key] = prev;
      toast('Write failed: ' + e.message);
      render();
    });

    if (el && el.classList.contains('switch')) {
      el.setAttribute('aria-checked', String(value === 1 || value === '1'));
    }
  }

  function toggle(key) {
    var cur = state.values[key];
    var on = cur === '1' || cur === 1 || cur === true;
    setValue(key, on ? 0 : 1);
  }

  function loadNodes() {
    Api.nodes().then(function (n) {
      state.nodesCache = n;
      if (state.screen === 'diagnostics') render();
    });
  }

  function loadProfiles() {
    Api.profiles().then(function (p) {
      state.profiles = p;
      if (state.screen === 'presets') render();
    });
  }

  function loadModuleInfo() {
    Api.moduleInfo().then(function (m) {
      state.moduleInfo = m;
      if (state.screen === 'updater' || state.screen === 'settings') render();
    });
  }

  function log(text, kind) {
    state.consoleLines.push({ text: text, kind: kind || '' });
    if (state.consoleLines.length > 400) state.consoleLines.shift();
    var box = document.getElementById('console');
    if (box) {
      box.insertAdjacentHTML('beforeend', '<div class="' + (kind ? 'l-' + kind : '') + '">' + esc(text) + '</div>');
      box.scrollTop = box.scrollHeight;
    }
  }

  function checkModuleUpdate() {
    log('checking module releases', 'head');
    Api.updateCheck().then(function (info) {
      state.updateInfo = info;
      if (info.ok === '1') {
        log('latest ' + info.tag + ' — ' + (info.asset_name || 'no package'), 'ok');
      } else {
        log('check failed: ' + (info.error || 'unknown'), 'err');
      }
      if (state.screen === 'updater') render();
    }).catch(function (e) { log('check failed: ' + e.message, 'err'); });
  }

  function installModuleUpdate() {
    var info = state.updateInfo;
    if (!info || !info.asset_url) return;
    var dest = '/data/local/tmp/' + (info.asset_name || 'pox_webui.zip');
    goto('updater');
    log('downloading ' + info.asset_name, 'head');

    Api.download(info.asset_url, dest, function (p) {
      if (p % 10 === 0) log('downloaded ' + p + '%');
    }).then(function (res) {
      log('stored ' + fmtBytes(res.size) + ' at ' + dest, 'ok');
      log('handing to the root manager', 'head');
      return Api.installModule(dest);
    }).then(function (r) {
      var map = r.map || {};
      if (map.ok === '1') {
        var live = map.reboot === '0';
        log('installed via ' + (map.method === 'self' ? 'in-place update' : (map.method || 'module manager')) +
          ' — v' + (map.version || '?'), 'ok');
        if (live) {
          log('applied live, no reboot needed', 'ok');
          toast('Updated to v' + (map.version || '') + ' — reloading panel');
          setTimeout(reloadPanel, 900);
        } else {
          log('reboot to finish the update', 'ok');
          toast('Update installed — reboot to apply');
        }
      } else {
        log('install failed: ' + (map.error || 'unknown'), 'err');
        toast('Install failed');
      }
    }).catch(function (e) {
      log('update failed: ' + e.message, 'err');
      toast('Update failed');
    });
  }

  // The panel ships from the same directory the update just overwrote, so a
  // reload is the whole apply step. The query string defeats the host's cache.
  function reloadPanel() {
    var url = location.pathname;
    if (location.protocol === 'http:' || location.protocol === 'https:') {
      url += '?build=' + Date.now();
    }
    location.replace(url);
  }

  function fetchKernelReleases() {
    log('querying POX kernel releases', 'head');
    fetch('https://api.github.com/repos/POX-project/pox-begonia-kernel/releases?per_page=8', { headers: { Accept: 'application/vnd.github+json' } })
      .then(function (r) { return r.json(); })
      .then(function (list) {
        state.kernelReleases = (Array.isArray(list) ? list : []).map(function (rel) {
          return {
            tag: rel.tag_name,
            name: rel.name || rel.tag_name,
            date: (rel.published_at || '').slice(0, 10),
            assets: (rel.assets || []).filter(function (a) { return /\.zip$/i.test(a.name) && !/latest/i.test(a.name); })
              .map(function (a) { return { name: a.name, size: a.size, url: a.browser_download_url, digest: a.digest || '' }; })
          };
        }).filter(function (r) { return r.assets.length; });
        log(state.kernelReleases.length + ' releases with packages', 'ok');
        render();
      })
      .catch(function (e) {
        log('release fetch failed: ' + e.message, 'err');
      });
  }

  function flashKernel(url, name) {
    var dest = '/data/local/tmp/' + name;
    log('downloading ' + name, 'head');
    Api.download(url, dest, function (p) { if (p % 20 === 0) log('download ' + p + '%'); })
      .then(function () {
        log('backing up boot partition', 'head');
        return Api.backupBoot();
      })
      .then(function (b) {
        log(b.ok === '1' ? 'backup at ' + b.path : 'backup failed — continuing', b.ok === '1' ? 'ok' : 'err');
        log('running AnyKernel3 installer', 'head');
        // Flash output streams line by line; poxd returns the whole transcript.
        return B.poxd(['flash', dest]);
      })
      .then(function (res) {
        B.parse(res.out).records.forEach(function (r) {
          if (r.raw && r.raw.indexOf('L|') === 0) log(r.raw.slice(2), /fail|error/i.test(r.raw) ? 'err' : '');
        });
        var map = B.parse(res.out).map;
        if (map.ok === '1') {
          log('kernel flashed — reboot to boot the new image', 'ok');
          toast('Kernel flashed');
        } else {
          log('flash failed', 'err');
          toast('Flash failed');
        }
      })
      .catch(function (e) { log('flash failed: ' + e.message, 'err'); });
  }

  /* --- events ------------------------------------------------------------- */

  document.addEventListener('click', function (e) {
    var el = e.target.closest('[data-act]');

    // switch toggles carry data-set, handled below
    var sw = e.target.closest('.switch[data-set]');
    if (sw && !sw.disabled) { toggle(sw.getAttribute('data-set')); return; }

    var seg = e.target.closest('.seg button[data-set]');
    if (seg && !seg.disabled) {
      var kind = seg.getAttribute('data-kind');
      var val = kind === 'int' ? parseInt(seg.getAttribute('data-val'), 10) : seg.getAttribute('data-val');
      setValue(seg.getAttribute('data-set'), val, seg);
      return;
    }

    if (!el) return;
    var act = el.getAttribute('data-act');
    var id = el.getAttribute('data-id');

    switch (act) {
      case 'goto': goto(id); break;
      case 'theme': setTheme(id); render(); break;
      case 'preset':
        Api.applyPreset(id).then(function (name) {
          toast((name || id) + ' applied');
          return refreshAll();
        }).then(render);
        break;
      case 'profile-save':
        var input = document.getElementById('profileName');
        var name = input ? input.value.trim() : '';
        if (!name) { toast('Name the profile first'); break; }
        Api.saveProfile(name).then(function (ok) {
          toast(ok ? 'Profile saved' : 'Save failed');
          loadProfiles();
        });
        break;
      case 'profile-apply':
        Api.applyProfile(id).then(function (ok) {
          toast(ok ? 'Profile applied' : 'Apply failed');
          return refreshAll();
        }).then(render);
        break;
      case 'profile-delete':
        Api.deleteProfile(id).then(function () { toast('Deleted'); loadProfiles(); });
        break;
      case 'diag-refresh': loadNodes(); toast('Re-reading nodes'); break;
      case 'diag-export':
        Api.exportReport().then(function (txt) {
          navigator.clipboard.writeText(txt).then(function () { toast('Report copied'); }, function () { toast('Clipboard blocked'); });
        });
        break;
      case 'backup-boot':
        Api.backupBoot().then(function (r) { toast(r.ok === '1' ? 'Backup written' : 'Backup failed'); });
        break;
      case 'module-check': checkModuleUpdate(); break;
      case 'module-download': installModuleUpdate(); break;
      case 'kernel-check': fetchKernelReleases(); break;
      case 'kernel-flash':
        if (confirm('Flash ' + el.getAttribute('data-name') + '?\n\nThe current boot partition is backed up first. A bad kernel can prevent boot.')) {
          flashKernel(el.getAttribute('data-url'), el.getAttribute('data-name'));
        }
        break;
      case 'reset':
        if (confirm('Clear the saved profile?')) Api.reset().then(function () { toast('Profile cleared'); });
        break;
      case 'reboot':
        if (confirm('Reboot now?')) Api.reboot(id);
        break;
    }
  });

  document.addEventListener('change', function (e) {
    var sel = e.target.closest('select[data-set]');
    if (sel) { setValue(sel.getAttribute('data-set'), sel.value); return; }

    var rng = e.target.closest('input[type="range"][data-set]');
    if (rng) {
      var key = rng.getAttribute('data-set');
      var val = parseInt(rng.value, 10);
      setValue(key, val);
      return;
    }

    var setting = e.target.closest('[data-setting]');
    if (setting) {
      if (setting.getAttribute('data-setting') === 'interval') {
        state.interval = parseInt(setting.value, 10);
        localStorage.setItem('pox.interval', String(state.interval));
        startPolling();
        toast('Refresh set to ' + state.interval / 1000 + ' s');
      }
    }
  });

  document.addEventListener('input', function (e) {
    var rng = e.target.closest('input[type="range"][data-set]');
    if (!rng) return;
    var key = rng.getAttribute('data-set');
    var label = document.querySelector('[data-for="' + key + '"]');
    if (label) label.textContent = rng.value + (rng.getAttribute('data-unit') || '');
  });

  document.addEventListener('visibilitychange', function () {
    if (!document.hidden) refreshLive();
  });

  document.getElementById('refreshBtn').addEventListener('click', function () {
    var btn = this;
    btn.classList.add('spin');
    refreshAll().then(function () {
      return refreshLive();
    }).then(function () {
      render();
      btn.classList.remove('spin');
      toast('Refreshed');
    });
  });

  /* --- boot --------------------------------------------------------------- */

  var pollTimer = null;

  function startPolling() {
    if (pollTimer) clearInterval(pollTimer);
    pollTimer = setInterval(refreshLive, state.interval);
  }

  function boot() {
    setTheme(state.theme);

    // Render the shell immediately; the first backend read lands a moment later.
    render();

    refreshAll().then(function () {
      render();
      return Promise.all([Api.live(), Api.moduleInfo(), Api.profiles()]);
    }).then(function (res) {
      state.live = res[0];
      state.moduleInfo = res[1];
      state.profiles = res[2];
      render();
      startPolling();
    }).catch(function (e) {
      console.error('boot failed', e);
      toast('Could not reach the backend');
      startPolling();
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})(window);
