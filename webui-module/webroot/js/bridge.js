/* ==========================================================================
   bridge.js — root execution adapter.
   KernelSU and APatch/FolkPatch expose `ksu` to the WebUI host. The shape of
   `exec` differs across versions, so this wraps every variant behind one
   promise, serialises calls (the bridge is not re-entrant on older builds) and
   falls back to a fixture backend when the page is opened outside the host.
   ========================================================================== */

(function (global) {
  'use strict';

  var MODULE_ID = 'pox_manager_webui';
  var MODULE_DIR = '/data/adb/modules/' + MODULE_ID;
  var POXD = MODULE_DIR + '/bin/poxd';

  var api =
    global.ksu ||
    global.apatch ||
    global.kernelPatch ||
    global.webui ||
    null;

  function hasBridge() {
    return !!(api && (typeof api.exec === 'function' || typeof api.execRoot === 'function'));
  }

  /* One in-flight call at a time. Two concurrent execs on KernelSU 0.9.x
     interleave their stdout, which corrupts every key=value frame. */
  var chain = Promise.resolve();

  function serialise(task) {
    var run = chain.then(task, task);
    chain = run.catch(function () {});
    return run;
  }

  function normalise(res) {
    if (res == null) return { code: 0, out: '', err: '' };
    if (typeof res === 'string') return { code: 0, out: res, err: '' };
    return {
      code: typeof res.errno === 'number' ? res.errno : (typeof res.code === 'number' ? res.code : 0),
      out: res.stdout != null ? String(res.stdout) : (res.out != null ? String(res.out) : ''),
      err: res.stderr != null ? String(res.stderr) : (res.err != null ? String(res.err) : '')
    };
  }

  function execRaw(command) {
    return serialise(function () {
      return new Promise(function (resolve, reject) {
        if (!hasBridge()) {
          resolve(global.PoxDemo ? global.PoxDemo.exec(command) : { code: 127, out: '', err: 'no bridge' });
          return;
        }

        var settled = false;
        function done(res) {
          if (settled) return;
          settled = true;
          resolve(normalise(res));
        }

        var callback = function (errno, stdout, stderr) {
          done({ errno: errno, stdout: stdout, stderr: stderr });
        };

        try {
          var fn = typeof api.exec === 'function' ? api.exec.bind(api) : api.execRoot.bind(api);
          var ret;

          // KernelSU 1.x accepts (cmd, opts, cb); 0.9.x accepts (cmd, cb).
          if (fn.length >= 3) {
            ret = fn(command, { cwd: '/' }, callback);
          } else {
            ret = fn(command, callback);
          }

          if (ret && typeof ret.then === 'function') {
            ret.then(done, reject);
          } else if (ret && typeof ret === 'object' && ('errno' in ret || 'stdout' in ret)) {
            done(ret);
          } else {
            // Callback-only implementation. Guard against a host that accepts the
            // call but never invokes the callback for empty output.
            setTimeout(function () {
              if (!settled) done({ errno: 0, stdout: '', stderr: '' });
            }, 15000);
          }
        } catch (e) {
          reject(e);
        }
      });
    });
  }

  /* Run poxd. Arguments are validated against a conservative charset before
     they reach the shell — the backend does its own checks, but a path or a
     profile name should never be able to smuggle a second command. */
  function poxd(args) {
    var safe = [];
    (args || []).forEach(function (a) {
      a = String(a);
      if (!/^[A-Za-z0-9_./:@%+=, -]*$/.test(a)) {
        throw new Error('rejected argument: ' + a);
      }
      safe.push("'" + a.replace(/'/g, '') + "'");
    });
    var cmd = 'sh ' + POXD + (safe.length ? ' ' + safe.join(' ') : '');
    return execRaw(cmd);
  }

  /* Parse the line-oriented backend output into a map plus ordered records. */
  function parse(text) {
    var map = {};
    var records = [];
    String(text || '').split('\n').forEach(function (line) {
      line = line.replace(/\r$/, '');
      if (!line) return;
      var i = line.indexOf('=');
      if (i <= 0) {
        records.push({ raw: line });
        return;
      }
      var k = line.slice(0, i);
      var v = line.slice(i + 1);
      /* Repeated keys become ordered records; a map would keep only the last
         line of a node dump or a diagnostics report. */
      if (k === 'node' || k === 'profile' || k === 'line' || k === 'report') {
        records.push({ kind: k, value: v });
      } else {
        map[k] = v;
      }
    });
    return { map: map, records: records, raw: text };
  }

  function toast(message) {
    if (api && typeof api.toast === 'function') {
      try { api.toast(String(message)); } catch (e) { /* host refused; the UI toast still fires */ }
    }
  }

  global.PoxBridge = {
    available: hasBridge,
    exec: execRaw,
    poxd: poxd,
    parse: parse,
    toast: toast,
    moduleDir: MODULE_DIR,
    moduleId: MODULE_ID
  };
})(window);
