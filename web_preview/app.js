/*
 * Bootstrapper for the isolated MyCraft J2ME web emulator.
 * Fetches ../src/*.java and ../*.png read-only, compiles them in-browser,
 * and connects the stylized Nokia keypad and PC keyboard.
 */
(function () {
  'use strict';

  var JAVA_FILES = [
    'GameCanvas.java',
    'MainMidlet.java',
    'MenuUI.java',
    'Mob.java',
    'Renderer3D.java',
    'SoundManager.java',
    'WorldGen.java'
  ];

  var ATLAS_FILES = [
    'blocks.png',
    'blocksa.png',
    'items.png',
    'mobs.png',
    'player.png',
    'wall.png'
  ];

  var statusEl = document.getElementById('status');
  var loadingOverlay = document.getElementById('loadingOverlay');
  var loadingText = document.getElementById('loadingText');
  var screenWrap = document.getElementById('screenWrap');
  var screenCanvas = document.getElementById('screen');
  var reloadBtn = document.getElementById('reloadBtn');

  var tbOverlay = document.getElementById('textBoxOverlay');
  var tbTitle = document.getElementById('textBoxTitle');
  var tbInput = document.getElementById('textBoxInput');
  var tbCancel = document.getElementById('textBoxCancel');

  var activeMidlet = null;
  var activeTextBox = null;
  var defaultEn = false;
  var repeatTimers = Object.create(null);
  var pressedKeys = Object.create(null);

  function setStatus(text, kind) {
    statusEl.textContent = text;
    statusEl.className = 'status-pill' + (kind ? ' ' + kind : '');
  }

  function showError(msg) {
    loadingOverlay.classList.remove('hidden');
    loadingText.textContent = msg;
    setStatus('Ошибка запуска', 'err');
  }

  function loadImage(name) {
    return new Promise(function (resolve, reject) {
      var img = new Image();
      img.onload = function () { resolve({ name: name, img: img }); };
      img.onerror = function () { reject(new Error('Не удалось загрузить ../' + name)); };
      img.src = '../' + name + '?v=' + Date.now();
    });
  }

  function fetchJava(name) {
    return fetch('../src/' + name + '?v=' + Date.now(), { cache: 'no-store' })
      .then(function (resp) {
        if (!resp.ok) throw new Error('HTTP ' + resp.status + ' при чтении ../src/' + name);
        return resp.text();
      })
      .then(function (code) {
        return { name: name, code: code };
      });
  }

  function stopCurrentMidlet() {
    if (activeMidlet && typeof activeMidlet.destroyApp === 'function') {
      try { activeMidlet.destroyApp(true); } catch (e) {}
    }
    if (window.J2ME._activeCanvas) {
      window.J2ME._activeCanvas.running = false;
    }
    activeMidlet = null;
    window.J2ME._activeCanvas = null;
    window.J2ME._currentDisplayable = null;
    hideTextBox();
  }

  function hideTextBox() {
    activeTextBox = null;
    tbOverlay.classList.add('hidden');
    tbInput.blur();
  }

  function showTextBox(tb) {
    activeTextBox = tb;
    tbTitle.textContent = tb.title || 'Ввод';
    tbInput.value = tb.getString() || '';
    tbInput.maxLength = tb.maxSize > 0 ? tb.maxSize : 120;
    tbInput.inputMode = (tb.constraints === window.J2ME.stdClasses.TextField.NUMERIC) ? 'numeric' : 'text';
    tbOverlay.classList.remove('hidden');
    setTimeout(function () {
      tbInput.focus();
      tbInput.setSelectionRange(tbInput.value.length, tbInput.value.length);
    }, 20);
  }

  function completeTextBox(ok) {
    var tb = activeTextBox;
    if (!tb) return;
    tb._setValue(tbInput.value);
    hideTextBox();
    if (tb._listener && tb._commands.length > 0) {
      var cmd = ok ? tb._commands[0] : (tb._commands[1] || tb._commands[0]);
      tb._listener.commandAction(cmd, tb);
    }
  }

  tbOverlay.addEventListener('submit', function (e) {
    e.preventDefault();
    completeTextBox(true);
  });
  tbCancel.addEventListener('click', function () {
    completeTextBox(false);
  });

  // Wire J2ME runtime hooks
  window.J2ME.canvasEl = screenCanvas;
  window.J2ME.onShowTextBox = showTextBox;
  window.J2ME.onHideTextBox = hideTextBox;
  window.J2ME.onDestroyed = function () {
    setStatus('MIDlet остановлен (нажми Перезагрузить)', '');
  };
  window.J2ME.onRuntimeError = function (err) {
    console.error('J2ME Runtime Error:', err);
    setStatus('Ошибка: ' + (err && err.message ? err.message : err), 'err');
  };

  function boot() {
    stopCurrentMidlet();
    loadingOverlay.classList.remove('hidden');
    loadingText.textContent = 'Загрузка ../src/*.java и ../*.png…';
    setStatus('Загрузка…', '');

    Promise.all([
      Promise.all(ATLAS_FILES.map(loadImage)),
      Promise.all(JAVA_FILES.map(fetchJava))
    ])
      .then(function (results) {
        var loadedImgs = results[0];
        var sources = results[1];

        for (var i = 0; i < loadedImgs.length; i++) {
          window.J2ME.registerImage(loadedImgs[i].name, loadedImgs[i].img);
        }
        if (typeof window.J2ME.preloadAmr === 'function') {
          window.J2ME.preloadAmr(['/fx/chicken.amr', '/fx/pig.amr', '/fx/zombie.amr']);
        }

        loadingText.textContent = 'Компиляция ' + sources.length + ' файлов Java → JS…';
        var patchedSources = sources.map(function (src) {
          if (src.name !== 'MenuUI.java') return src;
          return {
            name: src.name,
            code: src.code.replace(
              /public\s+static\s+final\s+boolean\s+DEFAULT_EN\s*=\s*(?:true|false)\s*;/,
              'public static final boolean DEFAULT_EN = ' + (defaultEn ? 'true' : 'false') + ';'
            )
          };
        });
        var compiled = window.J2MECompiler.compileSources(patchedSources);
        var factory = new Function('J', compiled.js);
        var classes = factory(window.J2ME);

        var midlet = new classes.MainMidlet();
        activeMidlet = midlet;
        loadingOverlay.classList.add('hidden');
        midlet.startApp();
        setStatus(sources.length + '/' + sources.length + ' .java · ' + (defaultEn ? 'ENG' : 'RUS') + ' · J2ME готов', 'ok');
      })
      .catch(function (err) {
        console.error(err);
        showError(
          (err && err.message ? err.message : String(err)) +
          '. Откройте web_preview/index.html через HTTP-сервер.'
        );
      });
  }

  // Resolution switcher
  var resButtons = document.querySelectorAll('.res-btn');
  for (var ri = 0; ri < resButtons.length; ri++) {
    resButtons[ri].addEventListener('click', function () {
      for (var k = 0; k < resButtons.length; k++) resButtons[k].classList.remove('active');
      this.classList.add('active');
      var parts = this.getAttribute('data-res').split('x');
      var w = parseInt(parts[0], 10);
      var h = parseInt(parts[1], 10);
      screenWrap.style.width = w + 'px';
      screenWrap.style.height = h + 'px';
      window.J2ME.setScreenSize(w, h);
    });
  }

  // Language switcher (sets MenuUI.DEFAULT_EN before compiling/reloading src)
  var langButtons = document.querySelectorAll('.lang-btn');
  for (var li = 0; li < langButtons.length; li++) {
    langButtons[li].addEventListener('click', function () {
      var nextEn = this.getAttribute('data-lang') === 'en';
      for (var k = 0; k < langButtons.length; k++) langButtons[k].classList.remove('active');
      this.classList.add('active');
      if (nextEn !== defaultEn) {
        defaultEn = nextEn;
        boot();
      }
    });
  }

  reloadBtn.addEventListener('click', boot);

  // Key dispatching with hold/repeat support
  function dispatchKeyDown(keyCode) {
    if (window.J2ME && typeof window.J2ME.unlockAudio === 'function') {
      window.J2ME.unlockAudio();
    }
    if (activeTextBox) return;
    if (pressedKeys[keyCode]) return;
    pressedKeys[keyCode] = true;
    var canvas = window.J2ME._activeCanvas;
    if (canvas && typeof canvas.keyPressed === 'function') {
      try { canvas.keyPressed(keyCode); } catch (e) { window.J2ME.onRuntimeError(e); }
    }
    repeatTimers[keyCode] = setInterval(function () {
      var c = window.J2ME._activeCanvas;
      if (!activeTextBox && c && typeof c.keyRepeated === 'function') {
        try { c.keyRepeated(keyCode); } catch (e) { window.J2ME.onRuntimeError(e); }
      }
    }, 90);
  }

  function dispatchKeyUp(keyCode) {
    if (!pressedKeys[keyCode]) return;
    delete pressedKeys[keyCode];
    if (repeatTimers[keyCode]) {
      clearInterval(repeatTimers[keyCode]);
      delete repeatTimers[keyCode];
    }
    var canvas = window.J2ME._activeCanvas;
    if (canvas && typeof canvas.keyReleased === 'function') {
      try { canvas.keyReleased(keyCode); } catch (e) { window.J2ME.onRuntimeError(e); }
    }
  }

  // Clickable Nokia keypad buttons
  var keyButtons = document.querySelectorAll('[data-key]');
  function setBtnVisual(keyCode, active) {
    for (var i = 0; i < keyButtons.length; i++) {
      if (parseInt(keyButtons[i].getAttribute('data-key'), 10) === keyCode) {
        keyButtons[i].classList.toggle('pressed', active);
      }
    }
  }
  for (var bi = 0; bi < keyButtons.length; bi++) {
    (function (btn) {
      var kc = parseInt(btn.getAttribute('data-key'), 10);
      var down = function (e) {
        e.preventDefault();
        btn.classList.add('pressed');
        dispatchKeyDown(kc);
      };
      var up = function (e) {
        e.preventDefault();
        btn.classList.remove('pressed');
        dispatchKeyUp(kc);
      };
      btn.addEventListener('pointerdown', down);
      btn.addEventListener('pointerup', up);
      btn.addEventListener('pointerleave', up);
      btn.addEventListener('pointercancel', up);
    })(keyButtons[bi]);
  }

  // PC keyboard mapping
  function mapPcKey(e) {
    var k = e.key;
    var code = e.code;
    if (k === 'ArrowUp') return -1;
    if (k === 'ArrowDown') return -2;
    if (k === 'ArrowLeft') return -3;
    if (k === 'ArrowRight') return -4;
    if (k === 'Enter' || k === ' ' || code === 'NumpadEnter') return -5;
    if (k === 'Escape' || k === '#' || k === 'p' || k === 'P') return 35;
    if (k === '*' || k === 'e' || k === 'E' || k === 'i' || k === 'I') return 42;
    if (k === 'r' || k === 'R' || k === 'Tab' || k === 'F2') return -7;
    if (k === 'w' || k === 'W') return 50; // 2
    if (k === 'a' || k === 'A') return 52; // 4
    if (k === 's' || k === 'S') return 53; // 5
    if (k === 'd' || k === 'D') return 54; // 6
    if (k === 'q' || k === 'Q') return 49; // 1
    if (k === 'f' || k === 'F') return 51; // 3
    if (k >= '0' && k <= '9') return 48 + (k.charCodeAt(0) - 48);
    return null;
  }

  window.addEventListener('keydown', function (e) {
    if (activeTextBox) {
      if (e.key === 'Escape') {
        e.preventDefault();
        completeTextBox(false);
      }
      return;
    }
    var kc = mapPcKey(e);
    if (kc !== null) {
      e.preventDefault();
      setBtnVisual(kc, true);
      dispatchKeyDown(kc);
    }
  });

  window.addEventListener('keyup', function (e) {
    var kc = mapPcKey(e);
    if (kc !== null) {
      setBtnVisual(kc, false);
      dispatchKeyUp(kc);
    }
  });

  window.addEventListener('blur', function () {
    for (var kc in pressedKeys) {
      var n = parseInt(kc, 10);
      setBtnVisual(n, false);
      dispatchKeyUp(n);
    }
  });

  document.addEventListener('visibilitychange', function () {
    if (document.hidden && window.J2ME._activeCanvas && typeof window.J2ME._activeCanvas.hideNotify === 'function') {
      try { window.J2ME._activeCanvas.hideNotify(); } catch (e) {}
    }
  });

  boot();
})();
