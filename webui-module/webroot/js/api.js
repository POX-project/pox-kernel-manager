/* ==========================================================================
   api.js — typed-ish wrappers over the poxd backend.
   Every call returns a plain object; callers never touch the raw shell.
   ========================================================================== */

(function (global) {
  'use strict';

  var B = global.PoxBridge;
  var POXD = B.moduleDir + '/bin/poxd';

  function run(args) {
    return B.poxd(args).then(function (res) {
      var parsed = B.parse(res.out);
      parsed.code = res.code;
      parsed.error = res.err;
      return parsed;
    });
  }

  function values(map) {
    var out = {};
    Object.keys(map).forEach(function (k) {
      var v = map[k];
      if (v === '1' || v === '0') out[k] = v === '1';
      else if (v !== '' && !isNaN(v) && v.indexOf('.') === -1) out[k] = parseInt(v, 10);
      else out[k] = v;
    });
    return out;
  }

  var Api = {
    status: function () {
      return run(['status']).then(function (r) { return values(r.map); });
    },

    features: function () {
      return run(['features']).then(function (r) {
        var out = {};
        Object.keys(r.map).forEach(function (k) { out[k] = r.map[k] === '1'; });
        return out;
      });
    },

    state: function () {
      return run(['get']);
    },

    set: function (key, value) {
      return run(['set', key, String(value)]).then(function (r) {
        return r.map.ok === '1';
      });
    },

    live: function () {
      return run(['live']).then(function (r) {
        var m = r.map;
        var n = {};
        Object.keys(m).forEach(function (k) {
          var v = m[k];
          n[k] = (v !== '' && !isNaN(v)) ? Number(v) : v;
        });
        return n;
      });
    },

    battery: function () {
      return run(['battery']).then(function (r) { return values(r.map); });
    },

    nodes: function () {
      return run(['nodes']).then(function (r) {
        return r.records.filter(function (x) { return x.kind === 'node'; }).map(function (x) {
          var parts = x.value.split('|');
          return { path: parts[0], state: parts[1], value: parts[2] || '' };
        });
      });
    },

    applyPreset: function (id) {
      return run(['preset', id]).then(function (r) { return r.map.applied || ''; });
    },

    profiles: function () {
      return run(['profiles']).then(function (r) {
        return r.records.filter(function (x) { return x.kind === 'profile'; }).map(function (x) {
          var p = x.value.split('|');
          return { name: p[0], created: p[1] || '' };
        });
      });
    },

    saveProfile: function (name) {
      return run(['profile-save', name]).then(function (r) { return r.map.ok === '1'; });
    },

    applyProfile: function (name) {
      return run(['profile-apply', name]).then(function (r) { return r.map.ok === '1'; });
    },

    deleteProfile: function (name) {
      return run(['profile-delete', name]).then(function (r) { return r.map.ok === '1'; });
    },

    readPath: function (path) {
      return run(['read', path]).then(function (r) {
        return r.records.filter(function (x) { return x.kind === 'line'; })
          .map(function (x) { return x.value; }).join('\n');
      });
    },

    reset: function () {
      return run(['reset']).then(function (r) { return r.map.ok === '1'; });
    },

    reboot: function (target) {
      return run(['reboot', target || 'system']);
    },

    exportReport: function () {
      return run(['export']).then(function (r) {
        return r.records.filter(function (x) { return x.kind === 'report'; })
          .map(function (x) { return x.value; }).join('\n');
      });
    },

    moduleInfo: function () {
      return run(['module-info']).then(function (r) { return r.map; });
    },

    updateCheck: function () {
      return run(['update-check']).then(function (r) { return r.map; });
    },

    sha256: function (path) {
      return run(['sha256', path]).then(function (r) { return r.map.sha256 || ''; });
    },

    installModule: function (zip) {
      return run(['module-install', zip]);
    },

    backupBoot: function () {
      return run(['backup-boot']).then(function (r) { return r.map; });
    },

    /* Fetch a package to local storage. Data() goes through poxd so the bytes
       land as root; when the ROM ships no curl/wget the WebUI streams the
       response body down in base64 chunks instead. */
    download: function (url, path, onProgress) {
      return run(['fetch', url, path]).then(function (r) {
        if (r.map.ok === '1') {
          if (onProgress) onProgress(100);
          return { path: path, size: parseInt(r.map.size || '0', 10) };
        }
        return streamDownload(url, path, onProgress);
      });
    }
  };

  function b64(bytes) {
    var chunk = '';
    for (var i = 0; i < bytes.length; i += 0x8000) {
      chunk += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
    }
    return btoa(chunk);
  }

  function streamDownload(url, path, onProgress) {
    return fetch(url, { cache: 'no-store' }).then(function (res) {
      if (!res.ok) throw new Error('HTTP ' + res.status);
      var total = Number(res.headers.get('content-length') || 0);
      var reader = res.body.getReader();
      var received = 0;
      var pending = '';

      return B.exec("rm -f '" + path + "'").then(function () {
        function pump() {
          return reader.read().then(function (step) {
            if (step.done) {
              if (pending) {
                return B.exec("printf '%s' '" + pending + "' | sh " + POXD + " put '" + path + "' >/dev/null");
              }
              return null;
            }
            received += step.value.length;
            pending += b64(step.value);
            if (onProgress && total) onProgress(Math.min(99, Math.round(received / total * 100)));
            if (pending.length >= 60000) {
              var chunk = pending.slice(0, 60000);
              pending = pending.slice(60000);
              return B.exec("printf '%s' '" + chunk + "' | sh " + POXD + " put '" + path + "' >/dev/null")
                .then(pump);
            }
            return pump();
          });
        }
        return pump();
      }).then(function () {
        if (onProgress) onProgress(100);
        return { path: path, size: received };
      });
    });
  }

  global.PoxApi = Api;
})(window);
