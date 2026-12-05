/* ==========================================================================
   demo.js — fixture backend for preview mode.
   The WebUI is a static page, so opening it in a browser without a root host
   otherwise renders an empty panel. This mirrors poxd's line protocol closely
   enough that every screen, control and error path can be exercised off-device.
   Values are the begonia reference device (MT6785, POX 4.14.357).
   ========================================================================== */

(function (global) {
  'use strict';

  var support = {
    gaming_mode: 1, kprofiles_mode: 1, touch_boost: 1, touch_sensitivity: 1,
    sched_bore: 1, health_calibration: 1, opp_voltage_guard: 1, fast_charge: 1,
    charge_watt: 1, pd_watt: 1, bypass_charging: 1, charge_limit: 1,
    thermal_guard: 1, xswapd: 1, dt2w: 1, true_tone: 1, color_mode: 1,
    hbm_mode: 1, vibrator_strength: 1, audio_gain: 1, active_mic: 1,
    wakelock_blocker: 1, dynamic_fsync: 1, drive_droid: 0, camera: 1,
    torch_brightness: 1, network: 1, ttl64: 1, scheduler_flags: 1,
    memory_tuning: 1, read_ahead: 1, io_scheduler: 1, cpu_governor: 1, zram: 1
  };

  var values = {
    gaming_mode: '1',
    kprofiles_mode: '3',
    auto_kp: '0',
    touch_boost: '1',
    touch_sensitivity: '1',
    sched_bore: '1',
    burst_scale: '1280',
    burst_offset: '12',
    burst_inherit: '1',
    health_calibration: '1',
    opp_voltage_guard: '1',
    fast_charge: '1',
    charge_watt: '18',
    pd_min_watt: '5',
    pd_max_watt: '18',
    bypass_charging: '0',
    charge_limit: '85',
    thermal_guard: '1',
    temp_limit: '45',
    xswapd: '1',
    dt2w: '1',
    true_tone: '1',
    color_mode: '1',
    hbm_mode: '0',
    vibrator_strength: '80',
    headphone_gain: '2',
    mic_gain: '1',
    active_mic: '0',
    wakelock_blocker: '1',
    dynamic_fsync: '1',
    drive_droid: '0',
    camera_4k60: '1',
    camera_slog3: '0',
    torch_brightness: '60',
    tcp_congestion: 'bbr',
    ttl64: '0',
    wq_power: '1',
    walt_cpu: '1',
    walt_task: '1',
    cstate_aware: '1',
    swappiness: '100',
    vfs_pressure: '60',
    read_ahead: '512',
    io_scheduler: 'cfq',
    cpu_governor: 'schedutil',
    zram_size: '3072',
    io_available: 'noop deadline cfq',
    tcp_available: 'bbr cubic reno',
    gov_available: 'schedutil performance powersave ondemand'
  };

  var profiles = {
    'daily-90': '2026-11-28 21:14',
    'bench-max': '2026-11-30 02:41'
  };

  var nodes = [
    ['/proc/perfmgr/gaming_mode', 'writable', '1'],
    ['/sys/kernel/gaming_mode', 'missing', ''],
    ['/proc/perfmgr/fast_charge', 'writable', '1'],
    ['/proc/perfmgr/charge_watt', 'writable', '18'],
    ['/proc/perfmgr/pd_min_watt', 'writable', '5'],
    ['/proc/perfmgr/pd_max_watt', 'writable', '18'],
    ['/proc/perfmgr/battery_bypass', 'writable', '0'],
    ['/sys/kernel/battery_protection/bypass_mode', 'missing', ''],
    ['/proc/perfmgr/battery_limit', 'writable', '85'],
    ['/sys/kernel/battery_protection/charge_limit', 'missing', ''],
    ['/sys/kernel/battery_protection/thermal_guard', 'writable', '1'],
    ['/sys/kernel/battery_protection/temp_limit', 'writable', '45'],
    ['/proc/perfmgr/health_calibration', 'writable', '1'],
    ['/proc/perfmgr/opp_voltage_guard', 'writable', '1'],
    ['/proc/perfmgr/touch_game_mode', 'missing', ''],
    ['/proc/perfmgr/tchbst/user/usrtch', 'writable', 'enable 1'],
    ['/proc/perfmgr/touch_sensitivity', 'writable', '1'],
    ['/proc/perfmgr/headphone_gain', 'writable', '2'],
    ['/proc/perfmgr/mic_gain', 'writable', '1'],
    ['/proc/perfmgr/active_mic', 'writable', '0'],
    ['/proc/perfmgr/wakelock_blocker', 'writable', '1'],
    ['/proc/perfmgr/dt2w', 'writable', '1'],
    ['/proc/perfmgr/true_tone', 'writable', '1'],
    ['/proc/perfmgr/color_mode', 'writable', '1'],
    ['/proc/perfmgr/hbm_mode', 'writable', '0'],
    ['/proc/perfmgr/torch_brightness', 'writable', '60'],
    ['/proc/perfmgr/camera_4k60', 'writable', '1'],
    ['/proc/perfmgr/slog3', 'writable', '0'],
    ['/proc/perfmgr/dynamic_fsync', 'writable', '1'],
    ['/proc/perfmgr/usb_cdrom', 'missing', ''],
    ['/sys/kernel/sched_bore', 'writable', '1'],
    ['/sys/kernel/kprofiles/kp_mode', 'writable', '3'],
    ['/sys/kernel/sched_burst_penalty_scale', 'writable', '1280'],
    ['/sys/kernel/sched_burst_penalty_offset', 'writable', '12'],
    ['/sys/kernel/sched_burst_inherit_type', 'writable', '1'],
    ['/proc/perfmgr/boost_ctrl/eas_ctrl/perfserv_fg_boost', 'writable', '50'],
    ['/proc/perfmgr/syslimiter/syslimiter_144', 'writable', '1'],
    ['/sys/module/workqueue/parameters/power_efficient', 'writable', 'Y'],
    ['/proc/sys/net/ipv4/tcp_congestion_control', 'writable', 'bbr'],
    ['/proc/sys/kernel/sched_use_walt_cpu_util', 'writable', '1'],
    ['/proc/sys/kernel/sched_use_walt_task_util', 'writable', '1'],
    ['/proc/sys/kernel/sched_cstate_aware', 'writable', '1'],
    ['/proc/sys/vm/swappiness', 'writable', '100'],
    ['/sys/block/zram0/disksize', 'writable', '3221225472'],
    ['/sys/kernel/xswapd/enabled', 'writable', '1'],
    ['/dev/memcg/memory.xswapd.enable', 'missing', '']
  ];

  var presets = {
    powersave: { gaming_mode: '0', kprofiles_mode: '1', fast_charge: '0', charge_limit: '85' },
    balanced: { gaming_mode: '0', kprofiles_mode: '2', fast_charge: '1', charge_limit: '100' },
    gaming: { gaming_mode: '1', kprofiles_mode: '3', touch_boost: '1', sched_bore: '1' },
    extreme: { gaming_mode: '2', kprofiles_mode: '3', touch_sensitivity: '2', sched_bore: '1' },
    battery: { gaming_mode: '0', kprofiles_mode: '1', charge_limit: '80', swappiness: '60' },
    daily: { gaming_mode: '0', kprofiles_mode: '2', charge_limit: '90', thermal_guard: '1' }
  };

  var tick = 0;

  function kv(k, v) { return k + '=' + v + '\n'; }

  function status() {
    return kv('kernel', '4.14.357-Pox') +
      kv('variant', 'Pox') +
      kv('commit', 'a91f3c7') +
      kv('model', 'Redmi Note 8 Pro') +
      kv('device', 'begonia') +
      kv('soc', 'mt6785') +
      kv('android', '13') +
      kv('selinux', 'Enforcing') +
      kv('root', 'KernelSU') +
      kv('root_version', 'KernelSU 1.0.3') +
      kv('zygisk', '1') +
      kv('modules', '14') +
      kv('uptime', String(96400 + tick)) +
      kv('is_pox', '1');
  }

  function features() {
    return Object.keys(support).map(function (k) { return kv(k, support[k]); }).join('');
  }

  function state() {
    return Object.keys(values).map(function (k) { return kv(k, values[k]); }).join('');
  }

  function live() {
    tick += 2;
    var cpu = [1200, 980, 980, 860, 860, 860, 1420, 1420];
    return cpu.map(function (f, i) {
      return kv('cpu' + i, Math.max(400, f + ((tick * (i + 3)) % 260) - 130));
    }).join('') +
      kv('gpu_freq', String(565)) +
      kv('gpu_load', String(37 + (tick % 11))) +
      kv('ram_total', '5700') +
      kv('ram_used', String(3180 + (tick % 37))) +
      kv('load', '1.42') +
      kv('capacity', '84') +
      kv('battery_status', 'Charging') +
      kv('battery_temp', '338') +
      kv('battery_voltage', '4312000') +
      kv('battery_current', '2210000') +
      kv('battery_health', 'Good') +
      kv('battery_ac', '1') +
      kv('bypass_state', '0') +
      kv('zram_orig', '912345678') +
      kv('zram_compr', '301233445') +
      kv('thermal_zones', '34') +
      kv('soc_temp', '38200') +
      kv('ts', String(Math.floor(Date.now() / 1000)));
  }

  function battery() {
    return kv('capacity', '84') + kv('status', 'Charging') + kv('health', 'Good') +
      kv('present', '1') + kv('temp', '338') + kv('voltage_now', '4312000') +
      kv('current_now', '2210000') + kv('charge_counter', '3820000') +
      kv('cycle_count', '412') + kv('ac_online', '1') + kv('usb_online', '1') +
      kv('fast_charge', values.fast_charge) + kv('charge_watt', values.charge_watt) +
      kv('charge_limit', values.charge_limit) + kv('bypass', values.bypass_charging) +
      kv('temp_limit', values.temp_limit);
  }

  function read(path) {
    var known = {
      '/proc/perfmgr/pox_build': 'variant=Pox\ncommit=a91f3c7\nbuilt=2026-11-20\n',
      '/proc/version': 'Linux version 4.14.357-Pox (build@p ox) (gcc 12.2.0) #1 SMP PREEMPT\n',
      '/sys/block/zram0/mm_stat': '912345678 301233445 612345678 0 812345678 0 0\n'
    };
    return known[path] || 'demo fixture: node has no readable payload\n';
  }

  function applyPreset(id) {
    var p = presets[id];
    if (!p) return { out: kv('applied', '') + kv('ok', '0') + kv('error', 'unknown preset') };
    Object.keys(p).forEach(function (k) { values[k] = p[k]; });
    return { out: kv('applied', id) + kv('ok', '1') };
  }

  function handle(argv) {
    var cmd = argv[0] || '';
    var out = '';

    switch (cmd) {
      case 'status': out = status(); break;
      case 'features': out = features(); break;
      case 'get': out = state(); break;
      case 'live': out = live(); break;
      case 'battery': out = battery(); break;
      case 'nodes':
        out = nodes.map(function (n) {
          return 'node=' + n[0] + '|' + n[1] + '|' + n[2] + '\n';
        }).join('');
        break;
      case 'read':
        out = 'ok=1\n' + read(argv[1]).split('\n').filter(Boolean).map(function (l) {
          return 'line=' + l + '\n';
        }).join('');
        break;
      case 'set':
        if (!(argv[1] in values) && !(argv[1] in support)) {
          out = 'ok=0\nkey=' + argv[1] + '\nerror=kernel rejected the write\n';
          break;
        }
        values[argv[1]] = String(argv[2]);
        out = 'ok=1\nkey=' + argv[1] + '\nvalue=' + argv[2] + '\n';
        break;
      case 'preset':
        out = applyPreset(argv[1]).out;
        break;
      case 'profiles':
        out = Object.keys(profiles).map(function (n) {
          return 'profile=' + n + '|' + profiles[n] + '\n';
        }).join('');
        break;
      case 'profile-save':
        profiles[argv[1]] = new Date().toISOString().slice(0, 16).replace('T', ' ');
        out = 'ok=1\nprofile=' + argv[1] + '\n';
        break;
      case 'profile-apply':
        out = profiles[argv[1]] ? 'ok=1\nprofile=' + argv[1] + '\n' : 'ok=0\nerror=profile not found\n';
        break;
      case 'profile-delete':
        delete profiles[argv[1]];
        out = 'ok=1\n';
        break;
      case 'module-info':
        out = kv('id', 'pox_manager_webui') +
          kv('dir', '/data/adb/modules/pox_manager_webui') +
          kv('version', '2.1.0') + kv('versionCode', '15') +
          kv('author', 'POX Project') +
          kv('name', 'POX Kernel Manager WebUI') +
          kv('repo', 'POX-project/pox-kernel-manager') +
          kv('provider', 'KernelSU') + kv('installed', '1');
        break;
      case 'update-check':
        out = kv('ok', '0') + kv('error', 'preview mode — no network check') +
          kv('current', '2.1.0');
        break;
      case 'sha256':
        out = kv('ok', '1') + kv('sha256', '0000000000000000000000000000000000000000000000000000000000000000');
        break;
      case 'backup-boot':
        out = kv('ok', '1') + kv('path', '/data/adb/pox/backup/boot-20261205-101500.img') +
          kv('size', '67108864');
        break;
      case 'reset':
        out = kv('ok', '1');
        break;
      case 'export':
        out = 'report=POX Kernel Manager WebUI — diagnostics\n' +
          'report=--- state ---\n' + state().split('\n').filter(Boolean).map(function (l) {
            return 'report=' + l + '\n';
          }).join('');
        break;
      case 'flash':
        out = 'L|verifying package\nL|backing up boot partition\nL|preview mode — installer not executed\nok=0\nerror=preview mode\n';
        break;
      case 'reboot':
        out = kv('ok', '1');
        break;
      default:
        return { code: 127, out: 'error=unknown command\n', err: '' };
    }

    return { code: 0, out: out, err: '' };
  }

  /* poxd is invoked as `sh <path> <command> <args...>`; only the tail after the
     script path matters here. */
  function scriptIndex(parts) {
    for (var i = 0; i < parts.length; i++) {
      if (/\/poxd$/.test(parts[i])) return i;
    }
    return -1;
  }

  global.PoxDemo = {
    exec: function (command) {
      var parts = String(command).replace(/'/g, '').split(/\s+/).filter(Boolean);
      var i = scriptIndex(parts);
      if (i === -1) return { code: 127, out: '', err: 'not a poxd invocation' };
      return handle(parts.slice(i + 1));
    }
  };
})(window);
