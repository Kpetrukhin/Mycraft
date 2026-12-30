/*
 * Isolated J2ME (CLDC 1.1 / MIDP 2.0) runtime for MyCraft web preview.
 * Strictly read-only access to ../src/*.java and ../*.png.
 */
(function (global) {
  'use strict';

  var J = {};

  // ---- Numeric / Type helpers ----
  J.toByte = function (v) {
    return ((v | 0) << 24) >> 24;
  };
  J.toInt = function (v) {
    return v | 0;
  };
  J.imul = Math.imul || function (a, b) {
    var aHi = (a >>> 16) & 0xffff;
    var aLo = a & 0xffff;
    var bHi = (b >>> 16) & 0xffff;
    var bLo = b & 0xffff;
    return ((aLo * bLo) + (((aHi * bLo + aLo * bHi) << 16) >>> 0)) | 0;
  };
  J.idiv = function (a, b) {
    a = a | 0;
    b = b | 0;
    if (b === 0) throw new Error('ArithmeticException: / by zero');
    return (a / b) | 0;
  };
  J.irem = function (a, b) {
    a = a | 0;
    b = b | 0;
    if (b === 0) throw new Error('ArithmeticException: / by zero');
    return (a % b) | 0;
  };

  // ---- Array helpers ----
  J.newArray = function (elemType, dims, depth) {
    depth = depth || 0;
    var len = dims[depth] | 0;
    if (len < 0) throw new Error('NegativeArraySizeException: ' + len);
    if (depth === dims.length - 1) {
      if (elemType === 'byte') return new Int8Array(len);
      if (elemType === 'int') return new Int32Array(len);
      if (elemType === 'float') return new Float32Array(len);
      if (elemType === 'double') return new Float64Array(len);
      if (elemType === 'boolean') return new Array(len).fill(false);
      if (elemType === 'long') return new Array(len).fill(0);
      return new Array(len).fill(null);
    }
    var arr = new Array(len);
    for (var i = 0; i < len; i++) {
      arr[i] = J.newArray(elemType, dims, depth + 1);
    }
    return arr;
  };

  J.initTypedArray = function (elemType, values) {
    if (elemType === 'byte') {
      var b = new Int8Array(values.length);
      for (var i = 0; i < values.length; i++) b[i] = J.toByte(values[i]);
      return b;
    }
    if (elemType === 'int') {
      var a = new Int32Array(values.length);
      for (var i = 0; i < values.length; i++) a[i] = values[i] | 0;
      return a;
    }
    if (elemType === 'float') {
      var f = new Float32Array(values.length);
      for (var i = 0; i < values.length; i++) f[i] = values[i];
      return f;
    }
    return values.slice();
  };

  J.arraycopy = function (src, srcPos, dst, dstPos, len) {
    srcPos = srcPos | 0;
    dstPos = dstPos | 0;
    len = len | 0;
    if (src === dst && dstPos > srcPos) {
      for (var i = len - 1; i >= 0; i--) dst[dstPos + i] = src[srcPos + i];
    } else {
      for (var i = 0; i < len; i++) dst[dstPos + i] = src[srcPos + i];
    }
  };

  // ---- String helpers ----
  J.strEq = function (a, b) {
    if (a === null || a === undefined) return false;
    return String(a) === String(b);
  };
  J.strEqIgnoreCase = function (a, b) {
    if (a === null || a === undefined || b === null || b === undefined) return false;
    return String(a).toLowerCase() === String(b).toLowerCase();
  };
  J.strVal = function (v) {
    if (v === null || v === undefined) return 'null';
    return String(v);
  };

  // ---- Timing / Sleep ----
  J.sleep = function (ms) {
    return new Promise(function (resolve) {
      setTimeout(resolve, ms > 0 ? ms : 0);
    });
  };

  // ---- CLDC 1.1: java.lang.* ----
  var JMath = {
    abs: function (x) { return Math.abs(x); },
    min: function (a, b) { return a < b ? a : b; },
    max: function (a, b) { return a > b ? a : b; },
    sin: function (x) { return Math.sin(x); },
    cos: function (x) { return Math.cos(x); },
    sqrt: function (x) { return Math.sqrt(x); },
    floor: function (x) { return Math.floor(x); },
    ceil: function (x) { return Math.ceil(x); },
    PI: Math.PI
  };

  var JSystem = {
    currentTimeMillis: function () { return Date.now(); },
    arraycopy: J.arraycopy
  };

  var JInteger = {
    parseInt: function (s) {
      if (s === null || s === undefined) throw new Error('NumberFormatException');
      var t = String(s).trim();
      if (!/^[+-]?\d+$/.test(t)) throw new Error('NumberFormatException: ' + t);
      return parseInt(t, 10) | 0;
    }
  };

  // ---- CLDC 1.1: java.util.Vector ----
  function JVector() {
    this._arr = [];
  }
  JVector.prototype.addElement = function (obj) { this._arr.push(obj); };
  JVector.prototype.elementAt = function (idx) { return this._arr[idx | 0]; };
  JVector.prototype.removeElementAt = function (idx) { this._arr.splice(idx | 0, 1); };
  JVector.prototype.removeAllElements = function () { this._arr.length = 0; };
  JVector.prototype.size = function () { return this._arr.length | 0; };

  // ---- CLDC 1.1: java.util.Hashtable ----
  function JHashtable() {
    this._map = Object.create(null);
  }
  JHashtable.prototype.get = function (k) {
    var key = String(k);
    return Object.prototype.hasOwnProperty.call(this._map, key) ? this._map[key] : null;
  };
  JHashtable.prototype.put = function (k, v) {
    this._map[String(k)] = v;
    return v;
  };
  JHashtable.prototype.clear = function () {
    this._map = Object.create(null);
  };

  // ---- CLDC 1.1: java.util.Random ----
  function JRandom(seed) {
    var s = (seed === undefined) ? (Date.now() ^ (Math.random() * 0x7fffffff)) : seed;
    this._seed = (Math.floor(s) & 0x7fffffff) || 123456789;
  }
  JRandom.prototype._next = function (bits) {
    // Fast xorshift32 (works reliably in JS without BigInt overhead)
    var x = this._seed | 0;
    x ^= x << 13;
    x ^= x >>> 17;
    x ^= x << 5;
    this._seed = x || 1;
    return (x >>> (32 - bits)) | 0;
  };
  JRandom.prototype.nextInt = function (bound) {
    if (bound === undefined) return this._next(32);
    bound = bound | 0;
    if (bound <= 0) throw new Error('IllegalArgumentException: bound must be positive');
    return ((this._next(31) & 0x7fffffff) % bound) | 0;
  };
  JRandom.prototype.nextFloat = function () {
    return (this._next(24) & 0xffffff) / 16777216.0;
  };

  // ---- CLDC 1.1: java.io.ByteArrayOutputStream ----
  function JByteArrayOutputStream() {
    this._bytes = [];
  }
  JByteArrayOutputStream.prototype.write = function (b) {
    this._bytes.push(b & 0xff);
  };
  JByteArrayOutputStream.prototype.toByteArray = function () {
    var out = new Int8Array(this._bytes.length);
    for (var i = 0; i < this._bytes.length; i++) {
      out[i] = J.toByte(this._bytes[i]);
    }
    return out;
  };

  // ---- CLDC 1.1: java.io.ByteArrayInputStream ----
  function JByteArrayInputStream(buf) {
    this._buf = buf || new Int8Array(0);
    this._pos = 0;
  }
  JByteArrayInputStream.prototype.read = function () {
    if (this._pos >= this._buf.length) return -1;
    return this._buf[this._pos++] & 0xff;
  };
  JByteArrayInputStream.prototype.available = function () {
    return Math.max(0, this._buf.length - this._pos);
  };
  JByteArrayInputStream.prototype.reset = function () {
    this._pos = 0;
  };
  JByteArrayInputStream.prototype.close = function () {};

  // ---- CLDC 1.1: monitor object (wait / notify) ----
  function JObject() {
    this._waiters = [];
  }
  JObject.prototype.wait = function () {
    var self = this;
    return new Promise(function (resolve) {
      self._waiters.push(resolve);
    });
  };
  JObject.prototype.notify = function () {
    if (this._waiters.length > 0) {
      var resolve = this._waiters.shift();
      resolve();
    }
  };
  JObject.prototype.notifyAll = function () {
    while (this._waiters.length > 0) {
      var resolve = this._waiters.shift();
      resolve();
    }
  };
  J.JObject = JObject;

  // ---- MMAPI (JSR-135): javax.microedition.media.* with Web Audio 1-note MIDI synth ----
  var audioCtx = null;
  var noiseBuffer = null;

  function ensureAudioCtx() {
    var AC = (typeof window !== 'undefined') ? (window.AudioContext || window.webkitAudioContext) : null;
    if (!AC) return null;
    if (!audioCtx) {
      try {
        audioCtx = new AC();
      } catch (e) {
        return null;
      }
    }
    if (audioCtx.state === 'suspended') {
      try { audioCtx.resume(); } catch (e) {}
    }
    if (!noiseBuffer && audioCtx) {
      var len = Math.floor(audioCtx.sampleRate * 0.6);
      noiseBuffer = audioCtx.createBuffer(1, len, audioCtx.sampleRate);
      var data = noiseBuffer.getChannelData(0);
      for (var i = 0; i < len; i++) data[i] = Math.random() * 2 - 1;
    }
    return audioCtx;
  }
  J.unlockAudio = ensureAudioCtx;

  function midiNoteToFreq(note) {
    return 440 * Math.pow(2, (note - 69) / 12);
  }

  function parseOneNoteMidi(buf) {
    if (!buf || buf.length < 32) return null;
    var statusProg = buf[23] & 0xff;
    var ch = statusProg & 0x0f;
    var instrument = buf[24] & 0x7f;
    var note = buf[27] & 0x7f;
    var vel = buf[28] & 0x7f;
    var ticks = buf[29] & 0xff;
    // 1 tick ~ 5.2ms at 120 BPM, 96 PPQ
    var durSec = Math.max(0.025, (ticks * 0.0052));
    return { isDrum: ch === 9, instrument: instrument, note: note, vel: vel / 127, durSec: durSec };
  }

  function JVolumeControl(player) {
    this._player = player;
    this._level = 80;
  }
  JVolumeControl.prototype.setLevel = function (level) {
    this._level = Math.max(0, Math.min(100, level | 0));
    if (this._player && this._player._gainNode && audioCtx) {
      this._player._gainNode.gain.setValueAtTime((this._level / 100) * 0.35, audioCtx.currentTime);
    }
    return this._level;
  };
  JVolumeControl.prototype.getLevel = function () {
    return this._level;
  };

  J.getResourceAsStream = function (path) {
    if (!path) return null;
    return { _resourcePath: String(path), _isResource: true };
  };

  function JPlayer(stream, mimeType) {
    this._bytes = (stream && stream._buf) ? new Int8Array(stream._buf) : new Int8Array(0);
    this._resourcePath = (stream && stream._isResource) ? stream._resourcePath : null;
    this._startMicros = 0;
    this._mimeType = mimeType;
    this._volCtrl = new JVolumeControl(this);
    this._nodes = [];
    this._gainNode = null;
    this._closed = false;
  }
  JPlayer.prototype.realize = function () {};
  JPlayer.prototype.prefetch = function () {};
  JPlayer.prototype.setMediaTime = function (micros) {
    this._startMicros = Number(micros) || 0;
    return this._startMicros;
  };
  JPlayer.prototype.getControl = function (name) {
    if (String(name).indexOf('VolumeControl') !== -1) return this._volCtrl;
    return null;
  };
  var amrRawCache = Object.create(null);
  var amrBufferCache = Object.create(null);
  var amrPendingFetch = Object.create(null);

  function amrPathToWavUrl(resPath) {
    var clean = String(resPath || '').replace(/^\/+/, '');
    var m = clean.match(/^fx\/([a-zA-Z0-9_-]+)\.amr$/i);
    if (!m) return null;
    return '/web_preview/amr-wav/' + m[1] + '.wav';
  }

  function fetchAmrRaw(resPath) {
    var key = String(resPath || '');
    if (amrRawCache[key]) return Promise.resolve(amrRawCache[key]);
    if (amrPendingFetch[key]) return amrPendingFetch[key];
    var url = amrPathToWavUrl(key);
    if (!url || typeof fetch !== 'function') return Promise.resolve(null);
    amrPendingFetch[key] = fetch(url + '?v=' + Date.now(), { cache: 'no-store' })
      .then(function (resp) {
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        return resp.arrayBuffer();
      })
      .then(function (buf) {
        amrRawCache[key] = buf;
        delete amrPendingFetch[key];
        return buf;
      })
      .catch(function (err) {
        delete amrPendingFetch[key];
        console.warn('AMR load failed for', key, err);
        return null;
      });
    return amrPendingFetch[key];
  }

  function getDecodedAmrBuffer(ctx, resPath) {
    var key = String(resPath || '');
    if (amrBufferCache[key]) return Promise.resolve(amrBufferCache[key]);
    return fetchAmrRaw(key).then(function (raw) {
      if (!raw) return null;
      if (amrBufferCache[key]) return amrBufferCache[key];
      return new Promise(function (resolve) {
        try {
          var copy = raw.slice(0);
          var p = ctx.decodeAudioData(
            copy,
            function (decoded) {
              amrBufferCache[key] = decoded;
              resolve(decoded);
            },
            function () {
              resolve(null);
            }
          );
          if (p && typeof p.then === 'function') {
            p.then(function (decoded) {
              amrBufferCache[key] = decoded;
              resolve(decoded);
            }).catch(function () {
              resolve(null);
            });
          }
        } catch (e) {
          resolve(null);
        }
      });
    });
  }

  J.preloadAmr = function (paths) {
    if (!paths || !paths.length) return Promise.resolve();
    return Promise.all(paths.map(fetchAmrRaw));
  };

  JPlayer.prototype._startAmrBuffer = function (ctx, audioBuf) {
    if (this._closed || !audioBuf) return;
    var now = ctx.currentTime;
    var offsetSec = Math.max(0, (this._startMicros || 0) / 1000000);
    if (offsetSec >= audioBuf.duration) return;
    var masterGain = ctx.createGain();
    var volScale = Math.max(0.0001, Math.min(1.0, this._volCtrl._level / 100));
    masterGain.gain.setValueAtTime(volScale, now);
    masterGain.connect(ctx.destination);
    this._gainNode = masterGain;

    var src = ctx.createBufferSource();
    src.buffer = audioBuf;
    src.connect(masterGain);
    src.start(now, offsetSec);
    this._nodes.push(src);
  };

  JPlayer.prototype._playAmrReal = function (ctx) {
    var self = this;
    var path = self._resourcePath || '';
    if (!path) return;
    if (amrBufferCache[path]) {
      self._startAmrBuffer(ctx, amrBufferCache[path]);
      return;
    }
    getDecodedAmrBuffer(ctx, path).then(function (decoded) {
      if (!self._closed && decoded) {
        self._startAmrBuffer(ctx, decoded);
      }
    });
  };

  JPlayer.prototype.start = function () {
    if (this._closed) return;
    var ctx = ensureAudioCtx();
    if (!ctx) return;
    if (this._mimeType === 'audio/amr') {
      this._playAmrReal(ctx);
      return;
    }
    var parsed = parseOneNoteMidi(this._bytes);
    if (!parsed) return;

    var now = ctx.currentTime;
    var dur = parsed.durSec;
    var masterGain = ctx.createGain();
    var volScale = (this._volCtrl._level / 100) * parsed.vel * 0.35;
    masterGain.gain.setValueAtTime(Math.max(0.0001, volScale), now);
    masterGain.gain.exponentialRampToValueAtTime(0.0001, now + dur + 0.04);
    masterGain.connect(ctx.destination);
    this._gainNode = masterGain;

    if (parsed.isDrum) {
      if (parsed.note === 36) {
        // Bass Drum (hit)
        var osc = ctx.createOscillator();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(140, now);
        osc.frequency.exponentialRampToValueAtTime(42, now + dur + 0.03);
        osc.connect(masterGain);
        osc.start(now);
        osc.stop(now + dur + 0.05);
        this._nodes.push(osc);
      } else {
        // Filtered noise (step / break / eat)
        var src = ctx.createBufferSource();
        src.buffer = noiseBuffer;
        var filter = ctx.createBiquadFilter();
        if (parsed.note >= 42) {
          filter.type = 'highpass';
          filter.frequency.setValueAtTime(2400, now);
        } else if (parsed.note >= 39) {
          filter.type = 'bandpass';
          filter.frequency.setValueAtTime(520 + (parsed.note - 39) * 140, now);
          filter.Q.setValueAtTime(1.4, now);
        } else {
          filter.type = 'lowpass';
          filter.frequency.setValueAtTime(1100 + (parsed.note - 37) * 220, now);
        }
        src.connect(filter);
        filter.connect(masterGain);
        src.start(now);
        src.stop(now + dur + 0.03);
        this._nodes.push(src);
      }
    } else if (parsed.instrument === 122) {
      // Seashore (splash / swim)
      var isSwim = parsed.note < 55;
      var splashSrc = ctx.createBufferSource();
      splashSrc.buffer = noiseBuffer;
      var sFilter = ctx.createBiquadFilter();
      sFilter.type = 'bandpass';
      sFilter.frequency.setValueAtTime(isSwim ? (420 + (parsed.note - 48) * 60) : (900 + (parsed.note - 55) * 90), now);
      sFilter.frequency.exponentialRampToValueAtTime(isSwim ? 180 : 320, now + dur + 0.06);
      sFilter.Q.setValueAtTime(isSwim ? 1.1 : 0.7, now);
      splashSrc.connect(sFilter);
      sFilter.connect(masterGain);
      splashSrc.start(now);
      splashSrc.stop(now + dur + 0.08);
      this._nodes.push(splashSrc);
    } else {
      var freq = midiNoteToFreq(parsed.note);
      var mOsc = ctx.createOscillator();
      if (parsed.instrument === 81) {
        // Sawtooth: longer pitch-dropping groan for zombie, short sharp tone for hurt
        mOsc.type = 'sawtooth';
        mOsc.frequency.setValueAtTime(freq, now);
        mOsc.frequency.exponentialRampToValueAtTime(freq * (dur > 0.12 ? 0.78 : 0.65), now + dur);
      } else if (parsed.instrument === 105) {
        // Banjo / Plucked: chicken cluck
        mOsc.type = 'triangle';
        mOsc.frequency.setValueAtTime(freq * 1.25, now);
        mOsc.frequency.exponentialRampToValueAtTime(freq * 0.85, now + dur);
      } else if (parsed.instrument === 58) {
        // Tuba / Low Brass: pig oink
        mOsc.type = 'sawtooth';
        var oinkFilter = ctx.createBiquadFilter();
        oinkFilter.type = 'lowpass';
        oinkFilter.frequency.setValueAtTime(340, now);
        mOsc.frequency.setValueAtTime(freq * 0.9, now);
        mOsc.frequency.exponentialRampToValueAtTime(freq * 1.35, now + dur * 0.55);
        mOsc.frequency.exponentialRampToValueAtTime(freq * 0.82, now + dur);
        mOsc.connect(oinkFilter);
        oinkFilter.connect(masterGain);
        mOsc.start(now);
        mOsc.stop(now + dur + 0.05);
        this._nodes.push(mOsc);
        return;
      } else if (parsed.instrument === 88) {
        mOsc.type = 'triangle';
        mOsc.frequency.setValueAtTime(freq, now);
        mOsc.frequency.exponentialRampToValueAtTime(freq * 1.5, now + dur);
      } else if (parsed.instrument === 115) {
        mOsc.type = 'triangle';
        mOsc.frequency.setValueAtTime(freq * 1.15, now);
        mOsc.frequency.exponentialRampToValueAtTime(freq * 0.72, now + dur);
      } else {
        mOsc.type = 'sine';
        mOsc.frequency.setValueAtTime(freq, now);
      }
      mOsc.connect(masterGain);
      mOsc.start(now);
      mOsc.stop(now + dur + 0.06);
      this._nodes.push(mOsc);
    }
  };
  JPlayer.prototype.stop = function () {
    for (var i = 0; i < this._nodes.length; i++) {
      try { this._nodes[i].stop(); } catch (e) {}
    }
    this._nodes.length = 0;
  };
  JPlayer.prototype.close = function () {
    this._closed = true;
    this.stop();
    if (this._gainNode) {
      try { this._gainNode.disconnect(); } catch (e) {}
      this._gainNode = null;
    }
  };

  var JManager = {
    createPlayer: function (stream, type) {
      return new JPlayer(stream, type);
    }
  };

  // ---- java.lang.Thread ----
  function JThread(target) {
    this._target = target;
  }
  JThread.prototype.start = function () {
    var t = this._target;
    setTimeout(function () {
      if (t && typeof t.run === 'function') {
        var res = t.run();
        if (res && typeof res.catch === 'function') {
          res.catch(function (err) {
            if (J.onRuntimeError) J.onRuntimeError(err);
            else console.error(err);
          });
        }
      }
    }, 0);
  };
  JThread.sleep = function (ms) {
    return J.sleep(ms);
  };

  // ---- RecordStore (localStorage-backed multi-record RMS) ----
  var RMS_PREFIX = 'mycraft_j2me_rms_';
  function getMemoryStore() {
    if (!J._memRms) J._memRms = Object.create(null);
    return J._memRms;
  }
  function rmsGetRaw(name) {
    try {
      return global.localStorage.getItem(RMS_PREFIX + name);
    } catch (e) {
      return getMemoryStore()[name] || null;
    }
  }
  function rmsSetRaw(name, val) {
    try {
      global.localStorage.setItem(RMS_PREFIX + name, val);
    } catch (e) {
      getMemoryStore()[name] = val;
    }
  }
  function rmsRemoveRaw(name) {
    try {
      global.localStorage.removeItem(RMS_PREFIX + name);
    } catch (e) {
      delete getMemoryStore()[name];
    }
  }
  function rmsListKeys() {
    var out = [];
    try {
      for (var i = 0; i < global.localStorage.length; i++) {
        var k = global.localStorage.key(i);
        if (k && k.indexOf(RMS_PREFIX) === 0) out.push(k.substring(RMS_PREFIX.length));
      }
    } catch (e) {
      var mem = getMemoryStore();
      for (var mk in mem) out.push(mk);
    }
    return out;
  }
  function bytesToB64(byteArr) {
    var bin = '';
    for (var i = 0; i < byteArr.length; i++) bin += String.fromCharCode(byteArr[i] & 0xff);
    return (typeof btoa === 'function') ? btoa(bin) : Buffer.from(byteArr).toString('base64');
  }
  function b64ToBytes(b64) {
    if (b64 === null || b64 === undefined) return null;
    var bin = (typeof atob === 'function') ? atob(b64) : Buffer.from(b64, 'base64').toString('binary');
    var out = new Int8Array(bin.length);
    for (var i = 0; i < bin.length; i++) out[i] = J.toByte(bin.charCodeAt(i));
    return out;
  }
  function rmsLoadStore(name) {
    var raw = rmsGetRaw(name);
    if (!raw) return null;
    if (raw.charAt(0) === '{') {
      try {
        var parsed = JSON.parse(raw);
        if (parsed && typeof parsed === 'object' && parsed.records) {
          return {
            nextId: Math.max(1, parsed.nextId | 0),
            records: parsed.records
          };
        }
      } catch (e) {}
    }
    // Backward compatibility with legacy single-record base64 entries
    return { nextId: 2, records: { '1': raw } };
  }
  function rmsSaveStore(name, store) {
    rmsSetRaw(name, JSON.stringify(store));
  }
  function rmsSortedIds(store) {
    var ids = [];
    for (var k in store.records) {
      if (Object.prototype.hasOwnProperty.call(store.records, k)) {
        ids.push(parseInt(k, 10));
      }
    }
    ids.sort(function (a, b) { return a - b; });
    return ids;
  }
  function sliceBytes(data, offset, numBytes) {
    var len = Math.max(0, numBytes | 0);
    var off = offset | 0;
    var slice = new Int8Array(len);
    for (var i = 0; i < len; i++) slice[i] = data[off + i];
    return slice;
  }

  function JRecordStoreFullException(msg) {
    this.name = 'RecordStoreFullException';
    this.message = msg || 'RecordStore full';
    this.stack = (new Error(this.message)).stack;
  }
  JRecordStoreFullException.prototype = Object.create(Error.prototype);
  JRecordStoreFullException.prototype.constructor = JRecordStoreFullException;
  JRecordStoreFullException.prototype.toString = function () {
    return 'javax.microedition.rms.RecordStoreFullException' + (this.message ? ': ' + this.message : '');
  };

  function rmsTotalUsedBytes(excludeName) {
    var total = 0;
    var keys = rmsListKeys();
    for (var i = 0; i < keys.length; i++) {
      var k = keys[i];
      if (excludeName && k === excludeName) continue;
      var st = rmsLoadStore(k);
      if (!st) continue;
      var ids = rmsSortedIds(st);
      for (var j = 0; j < ids.length; j++) {
        var b = b64ToBytes(st.records[String(ids[j])]);
        if (b) total += b.length;
      }
    }
    return total;
  }

  function JRecordStore(name) {
    this._name = name;
    this._closed = false;
  }
  JRecordStore._quotaBytes = 0;     // 0 = unlimited in browser; set to e.g. 32768 to test Nokia S40 limits
  JRecordStore._maxRecordBytes = 0; // 0 = unlimited in browser; set to e.g. 2048 to test record size limits
  JRecordStore.listRecordStores = function () {
    var list = rmsListKeys();
    return list.length > 0 ? list : null;
  };
  JRecordStore.deleteRecordStore = function (name) {
    rmsRemoveRaw(name);
  };
  JRecordStore.openRecordStore = function (name, createIfNecessary) {
    var store = rmsLoadStore(name);
    if (!store) {
      if (!createIfNecessary) {
        throw new Error('RecordStoreNotFoundException: ' + name);
      }
      rmsSaveStore(name, { nextId: 1, records: {} });
    }
    return new JRecordStore(name);
  };
  JRecordStore.prototype.getNumRecords = function () {
    var store = rmsLoadStore(this._name);
    if (!store) return 0;
    return rmsSortedIds(store).length;
  };
  JRecordStore.prototype.getNextRecordID = function () {
    var store = rmsLoadStore(this._name);
    return store ? store.nextId : 1;
  };
  JRecordStore.prototype.addRecord = function (data, offset, numBytes) {
    var len = Math.max(0, numBytes | 0);
    if (JRecordStore._maxRecordBytes > 0 && len > JRecordStore._maxRecordBytes) {
      throw new JRecordStoreFullException('Record exceeds ' + JRecordStore._maxRecordBytes + 'B');
    }
    if (JRecordStore._quotaBytes > 0 && rmsTotalUsedBytes() + len > JRecordStore._quotaBytes) {
      throw new JRecordStoreFullException('RMS quota exceeded');
    }
    var store = rmsLoadStore(this._name) || { nextId: 1, records: {} };
    var id = store.nextId++;
    store.records[String(id)] = bytesToB64(sliceBytes(data, offset, numBytes));
    rmsSaveStore(this._name, store);
    return id;
  };
  JRecordStore.prototype.setRecord = function (recordId, newData, offset, numBytes) {
    var store = rmsLoadStore(this._name);
    var key = String(recordId | 0);
    if (!store || !Object.prototype.hasOwnProperty.call(store.records, key)) {
      throw new Error('InvalidRecordIDException: ' + recordId);
    }
    var len = Math.max(0, numBytes | 0);
    if (JRecordStore._maxRecordBytes > 0 && len > JRecordStore._maxRecordBytes) {
      throw new JRecordStoreFullException('Record exceeds ' + JRecordStore._maxRecordBytes + 'B');
    }
    var oldBytes = b64ToBytes(store.records[key]);
    var oldLen = oldBytes ? oldBytes.length : 0;
    if (JRecordStore._quotaBytes > 0 && rmsTotalUsedBytes() - oldLen + len > JRecordStore._quotaBytes) {
      throw new JRecordStoreFullException('RMS quota exceeded');
    }
    store.records[key] = bytesToB64(sliceBytes(newData, offset, numBytes));
    rmsSaveStore(this._name, store);
  };
  JRecordStore.prototype.getRecordSize = function (recordId) {
    var rec = this.getRecord(recordId);
    return rec ? rec.length : 0;
  };
  JRecordStore.prototype.getRecord = function (recordId) {
    var store = rmsLoadStore(this._name);
    if (!store) throw new Error('InvalidRecordIDException: ' + recordId);
    var id = (recordId === undefined) ? 1 : (recordId | 0);
    var key = String(id);
    if (!Object.prototype.hasOwnProperty.call(store.records, key)) {
      throw new Error('InvalidRecordIDException: ' + id);
    }
    return b64ToBytes(store.records[key]);
  };
  JRecordStore.prototype.deleteRecord = function (recordId) {
    var store = rmsLoadStore(this._name);
    var key = String(recordId | 0);
    if (!store || !Object.prototype.hasOwnProperty.call(store.records, key)) {
      throw new Error('InvalidRecordIDException: ' + recordId);
    }
    delete store.records[key];
    rmsSaveStore(this._name, store);
  };
  JRecordStore.prototype.enumerateRecords = function () {
    var store = rmsLoadStore(this._name);
    var ids = store ? rmsSortedIds(store) : [];
    var idx = 0;
    return {
      hasNextElement: function () { return idx < ids.length; },
      nextRecordId: function () {
        if (idx >= ids.length) throw new Error('InvalidRecordIDException');
        return ids[idx++];
      },
      destroy: function () { idx = ids.length; }
    };
  };
  JRecordStore.prototype.getSizeAvailable = function () {
    if (JRecordStore._quotaBytes > 0) {
      return Math.max(0, JRecordStore._quotaBytes - rmsTotalUsedBytes());
    }
    return 1048576;
  };
  JRecordStore.prototype.closeRecordStore = function () {
    this._closed = true;
  };

  // ---- MIDP 2.0 UI: Font ----
  function JFont(face, style, size) {
    this.face = face;
    this.style = style;
    this.size = size;
    this.pxSize = (size === JFont.SIZE_SMALL) ? 9 : ((size === JFont.SIZE_LARGE) ? 14 : 11);
    this.css = (this.pxSize) + 'px "Courier New", monospace';
  }
  JFont.FACE_SYSTEM = 0;
  JFont.STYLE_PLAIN = 0;
  JFont.SIZE_SMALL = 8;
  JFont.SIZE_MEDIUM = 0;
  JFont.SIZE_LARGE = 16;
  JFont._default = new JFont(0, 0, 0);
  JFont._small = new JFont(0, 0, 8);
  JFont._large = new JFont(0, 0, 16);
  JFont.getFont = function (face, style, size) {
    if (size === JFont.SIZE_SMALL) return JFont._small;
    if (size === JFont.SIZE_LARGE) return JFont._large;
    return JFont._default;
  };
  JFont.getDefaultFont = function () {
    return JFont._default;
  };

  // ---- MIDP 2.0 UI: Image ----
  var preloadedImages = Object.create(null);

  function JImage(w, h, pixels, htmlCanvas) {
    this._w = w | 0;
    this._h = h | 0;
    this._pixels = pixels; // Int32Array of ARGB
    this._canvas = htmlCanvas || null;
  }
  JImage.prototype.getWidth = function () { return this._w; };
  JImage.prototype.getHeight = function () { return this._h; };
  JImage.prototype.getRGB = function (rgbData, offset, scanlength, x, y, width, height) {
    offset = offset | 0;
    scanlength = scanlength | 0;
    x = x | 0;
    y = y | 0;
    width = width | 0;
    height = height | 0;
    var src = this._pixels;
    for (var row = 0; row < height; row++) {
      var sy = y + row;
      if (sy < 0 || sy >= this._h) continue;
      var sOff = sy * this._w + x;
      var dOff = offset + row * scanlength;
      for (var col = 0; col < width; col++) {
        var sx = x + col;
        if (sx < 0 || sx >= this._w) continue;
        rgbData[dOff + col] = src[sOff + col];
      }
    }
  };
  JImage.prototype._ensureCanvas = function () {
    if (this._canvas) return this._canvas;
    var c = document.createElement('canvas');
    c.width = this._w;
    c.height = this._h;
    var ctx = c.getContext('2d');
    var imgData = ctx.createImageData(this._w, this._h);
    var data = imgData.data;
    var src = this._pixels;
    for (var i = 0; i < src.length; i++) {
      var argb = src[i];
      var o = i * 4;
      data[o] = (argb >>> 16) & 0xff;
      data[o + 1] = (argb >>> 8) & 0xff;
      data[o + 2] = argb & 0xff;
      data[o + 3] = (argb >>> 24) & 0xff;
    }
    ctx.putImageData(imgData, 0, 0);
    this._canvas = c;
    return c;
  };
  JImage.createImage = function (path) {
    var key = String(path).replace(/^\/+/, '');
    if (preloadedImages[key]) return preloadedImages[key];
    throw new Error('Image not found: ' + path);
  };
  JImage.createRGBImage = function (rgb, width, height, processAlpha) {
    width = width | 0;
    height = height | 0;
    var out = new Int32Array(width * height);
    for (var i = 0; i < out.length; i++) {
      var c = rgb[i] | 0;
      out[i] = processAlpha ? c : (0xff000000 | (c & 0x00ffffff)) | 0;
    }
    return new JImage(width, height, out, null);
  };

  J.registerImage = function (name, htmlImg) {
    var w = htmlImg.naturalWidth || htmlImg.width;
    var h = htmlImg.naturalHeight || htmlImg.height;
    var c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    var ctx = c.getContext('2d');
    ctx.drawImage(htmlImg, 0, 0);
    var data = ctx.getImageData(0, 0, w, h).data;
    var px = new Int32Array(w * h);
    for (var i = 0; i < px.length; i++) {
      var o = i * 4;
      px[i] = ((data[o + 3] << 24) | (data[o] << 16) | (data[o + 1] << 8) | data[o + 2]) | 0;
    }
    preloadedImages[name] = new JImage(w, h, px, c);
  };

  // ---- MIDP 2.0 UI: Graphics ----
  function JGraphics(canvasEl) {
    this._canvas = canvasEl;
    this._ctx = canvasEl ? canvasEl.getContext('2d') : null;
    if (this._ctx) this._ctx.imageSmoothingEnabled = false;
    this._color = '#ffffff';
    this._font = JFont.getDefaultFont();
    this._imgData = null;
    this._imgW = 0;
    this._imgH = 0;
    this._clipX = 0;
    this._clipY = 0;
    this._clipW = canvasEl ? canvasEl.width : 240;
    this._clipH = canvasEl ? canvasEl.height : 320;
    this._clipped = false;
  }
  JGraphics.prototype.getClipX = function () { return this._clipX; };
  JGraphics.prototype.getClipY = function () { return this._clipY; };
  JGraphics.prototype.getClipWidth = function () { return this._clipW; };
  JGraphics.prototype.getClipHeight = function () { return this._clipH; };
  JGraphics.prototype.setClip = function (x, y, w, h) {
    this._clipX = x | 0;
    this._clipY = y | 0;
    this._clipW = Math.max(0, w | 0);
    this._clipH = Math.max(0, h | 0);
    if (!this._ctx) return;
    if (this._clipped) {
      this._ctx.restore();
      this._clipped = false;
    }
    var fullW = this._canvas ? this._canvas.width : this._clipW;
    var fullH = this._canvas ? this._canvas.height : this._clipH;
    if (this._clipX !== 0 || this._clipY !== 0 || this._clipW !== fullW || this._clipH !== fullH) {
      this._ctx.save();
      this._ctx.beginPath();
      this._ctx.rect(this._clipX, this._clipY, this._clipW, this._clipH);
      this._ctx.clip();
      this._clipped = true;
    }
  };
  JGraphics.HCENTER = 1;
  JGraphics.VCENTER = 2;
  JGraphics.LEFT = 4;
  JGraphics.RIGHT = 8;
  JGraphics.TOP = 16;
  JGraphics.BOTTOM = 32;

  JGraphics.prototype.setColor = function (rgb) {
    var r = (rgb >>> 16) & 0xff;
    var g = (rgb >>> 8) & 0xff;
    var b = rgb & 0xff;
    this._color = 'rgb(' + r + ',' + g + ',' + b + ')';
    if (this._ctx) {
      this._ctx.fillStyle = this._color;
      this._ctx.strokeStyle = this._color;
    }
  };
  JGraphics.prototype.setFont = function (font) {
    this._font = font || JFont.getDefaultFont();
    if (this._ctx) this._ctx.font = this._font.css;
  };
  JGraphics.prototype.fillRect = function (x, y, w, h) {
    if (!this._ctx) return;
    this._ctx.fillStyle = this._color;
    this._ctx.fillRect(x | 0, y | 0, w | 0, h | 0);
  };
  JGraphics.prototype.drawRect = function (x, y, w, h) {
    if (!this._ctx) return;
    this._ctx.strokeStyle = this._color;
    this._ctx.lineWidth = 1;
    this._ctx.strokeRect((x | 0) + 0.5, (y | 0) + 0.5, w | 0, h | 0);
  };
  JGraphics.prototype.drawLine = function (x1, y1, x2, y2) {
    if (!this._ctx) return;
    this._ctx.strokeStyle = this._color;
    this._ctx.lineWidth = 1;
    this._ctx.beginPath();
    this._ctx.moveTo((x1 | 0) + 0.5, (y1 | 0) + 0.5);
    this._ctx.lineTo((x2 | 0) + 0.5, (y2 | 0) + 0.5);
    this._ctx.stroke();
  };
  JGraphics.prototype.drawString = function (str, x, y, anchor) {
    if (!this._ctx) return;
    var text = (str === null || str === undefined) ? '' : String(str);
    this._ctx.fillStyle = this._color;
    this._ctx.font = this._font.css;
    if ((anchor & JGraphics.HCENTER) !== 0) this._ctx.textAlign = 'center';
    else if ((anchor & JGraphics.RIGHT) !== 0) this._ctx.textAlign = 'right';
    else this._ctx.textAlign = 'left';

    if ((anchor & JGraphics.VCENTER) !== 0) this._ctx.textBaseline = 'middle';
    else if ((anchor & JGraphics.BOTTOM) !== 0) this._ctx.textBaseline = 'bottom';
    else this._ctx.textBaseline = 'top';

    this._ctx.fillText(text, Math.round(x), Math.round(y));
  };
  JGraphics.prototype.drawImage = function (img, x, y, anchor) {
    if (!this._ctx || !img) return;
    var c = img._ensureCanvas();
    var dx = x | 0;
    var dy = y | 0;
    if ((anchor & JGraphics.HCENTER) !== 0) dx -= (img._w >> 1);
    else if ((anchor & JGraphics.RIGHT) !== 0) dx -= img._w;
    if ((anchor & JGraphics.VCENTER) !== 0) dy -= (img._h >> 1);
    else if ((anchor & JGraphics.BOTTOM) !== 0) dy -= img._h;
    this._ctx.imageSmoothingEnabled = false;
    this._ctx.drawImage(c, dx, dy);
  };
  JGraphics.prototype.drawRGB = function (rgbData, offset, scanlength, x, y, width, height, processAlpha) {
    if (!this._ctx) return;
    width = width | 0;
    height = height | 0;
    offset = offset | 0;
    scanlength = scanlength | 0;
    x = x | 0;
    y = y | 0;
    if (!this._imgData || this._imgW !== width || this._imgH !== height) {
      this._imgData = this._ctx.createImageData(width, height);
      this._imgW = width;
      this._imgH = height;
    }
    var dst = this._imgData.data;
    var di = 0;
    for (var row = 0; row < height; row++) {
      var sOff = offset + row * scanlength;
      for (var col = 0; col < width; col++) {
        var c = rgbData[sOff + col];
        dst[di] = (c >>> 16) & 0xff;
        dst[di + 1] = (c >>> 8) & 0xff;
        dst[di + 2] = c & 0xff;
        dst[di + 3] = processAlpha ? ((c >>> 24) & 0xff) : 255;
        di += 4;
      }
    }
    this._ctx.putImageData(this._imgData, x, y);
  };

  // ---- MIDP 2.0 UI: Canvas ----
  function JCanvas() {
    this._width = J.screenWidth;
    this._height = J.screenHeight;
    this._graphics = new JGraphics(J.canvasEl);
    J._activeCanvas = this;
  }
  JCanvas.UP = 1;
  JCanvas.DOWN = 6;
  JCanvas.LEFT = 2;
  JCanvas.RIGHT = 5;
  JCanvas.FIRE = 8;
  JCanvas.KEY_NUM0 = 48;
  JCanvas.KEY_NUM1 = 49;
  JCanvas.KEY_NUM2 = 50;
  JCanvas.KEY_NUM3 = 51;
  JCanvas.KEY_NUM4 = 52;
  JCanvas.KEY_NUM5 = 53;
  JCanvas.KEY_NUM6 = 54;
  JCanvas.KEY_NUM7 = 55;
  JCanvas.KEY_NUM8 = 56;
  JCanvas.KEY_NUM9 = 57;
  JCanvas.KEY_STAR = 42;
  JCanvas.KEY_POUND = 35;
  JCanvas.KEY_UP = -1;
  JCanvas.KEY_DOWN = -2;
  JCanvas.KEY_LEFT = -3;
  JCanvas.KEY_RIGHT = -4;
  JCanvas.KEY_FIRE = -5;
  JCanvas.KEY_LEFT_SOFT = -6;
  JCanvas.KEY_RIGHT_SOFT = -7;

  JCanvas.prototype.getWidth = function () { return J.screenWidth | 0; };
  JCanvas.prototype.getHeight = function () { return J.screenHeight | 0; };
  JCanvas.prototype.setFullScreenMode = function () {};
  JCanvas.prototype.getGameAction = function (keyCode) {
    if (keyCode === -1) return JCanvas.UP;
    if (keyCode === -2) return JCanvas.DOWN;
    if (keyCode === -3) return JCanvas.LEFT;
    if (keyCode === -4) return JCanvas.RIGHT;
    if (keyCode === -5) return JCanvas.FIRE;
    return 0;
  };
  JCanvas.prototype.repaint = function () {
    if (!J._currentDisplayable || J._currentDisplayable === this) {
      if (this._graphics._canvas !== J.canvasEl) {
        this._graphics = new JGraphics(J.canvasEl);
      }
      if (typeof this.paint === 'function') {
        this.paint(this._graphics);
      }
    }
  };
  JCanvas.prototype.serviceRepaints = function () {};
  JCanvas.prototype.paint = function () {};
  JCanvas.prototype.keyPressed = function () {};
  JCanvas.prototype.keyRepeated = function () {};
  JCanvas.prototype.keyReleased = function () {};

  // ---- MIDP 2.0 UI: Command, TextField, TextBox, Display, MIDlet ----
  function JCommand(label, commandType, priority) {
    this.label = label;
    this.commandType = commandType;
    this.priority = priority;
  }
  JCommand.OK = 4;
  JCommand.CANCEL = 3;

  var JTextField = {
    ANY: 0,
    NUMERIC: 2
  };

  function JTextBox(title, text, maxSize, constraints) {
    this.title = title;
    this._text = (text === null || text === undefined) ? '' : String(text);
    this.maxSize = maxSize | 0;
    this.constraints = constraints | 0;
    this._commands = [];
    this._listener = null;
  }
  JTextBox.prototype.addCommand = function (cmd) { this._commands.push(cmd); };
  JTextBox.prototype.setCommandListener = function (l) { this._listener = l; };
  JTextBox.prototype.getString = function () { return this._text; };
  JTextBox.prototype._setValue = function (val) { this._text = String(val); };

  function JDisplay() {}
  JDisplay.getDisplay = function () { return new JDisplay(); };
  JDisplay.prototype.setCurrent = function (displayable) {
    J._currentDisplayable = displayable;
    if (displayable instanceof JTextBox) {
      if (J.onShowTextBox) J.onShowTextBox(displayable);
    } else {
      if (J.onHideTextBox) J.onHideTextBox();
      if (displayable && typeof displayable.repaint === 'function') {
        displayable.repaint();
      }
    }
  };

  function JMIDlet() {}
  JMIDlet.prototype.notifyDestroyed = function () {
    if (J.onDestroyed) J.onDestroyed();
  };

  // Hooks assigned by app.js
  J.screenWidth = 240;
  J.screenHeight = 320;
  J.canvasEl = null;
  J._activeCanvas = null;
  J._currentDisplayable = null;
  J.onShowTextBox = null;
  J.onHideTextBox = null;
  J.onDestroyed = null;
  J.onRuntimeError = null;

  J.stdClasses = {
    Math: JMath,
    System: JSystem,
    Integer: JInteger,
    Vector: JVector,
    Hashtable: JHashtable,
    Random: JRandom,
    ByteArrayOutputStream: JByteArrayOutputStream,
    ByteArrayInputStream: JByteArrayInputStream,
    Manager: JManager,
    Player: JPlayer,
    VolumeControl: JVolumeControl,
    Thread: JThread,
    RecordStore: JRecordStore,
    RecordStoreFullException: JRecordStoreFullException,
    Font: JFont,
    Image: JImage,
    Graphics: JGraphics,
    Canvas: JCanvas,
    Command: JCommand,
    TextField: JTextField,
    TextBox: JTextBox,
    Display: JDisplay,
    MIDlet: JMIDlet
  };

  J.setScreenSize = function (w, h) {
    J.screenWidth = w | 0;
    J.screenHeight = h | 0;
    if (J.canvasEl) {
      J.canvasEl.width = J.screenWidth;
      J.canvasEl.height = J.screenHeight;
      var ctx = J.canvasEl.getContext('2d');
      if (ctx) ctx.imageSmoothingEnabled = false;
    }
    if (J._activeCanvas) {
      J._activeCanvas._graphics = new JGraphics(J.canvasEl);
      if (J._currentDisplayable === J._activeCanvas || !J._currentDisplayable) {
        J._activeCanvas.repaint();
      }
    }
  };

  global.J2ME = J;
})(typeof window !== 'undefined' ? window : globalThis);
