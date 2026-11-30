/**
 * SprintBuilder — Focus Timer (Pomodoro)
 * Vanilla JS, no external dependencies.
 */
(() => {
  'use strict';

  /* ── DOM References ── */
  const display      = document.getElementById('focusTimerDisplay');
  const progressBar  = document.getElementById('focusProgressBar');
  const btnStart     = document.getElementById('btnFocusStart');
  const btnPause     = document.getElementById('btnFocusPause');
  const btnReset     = document.getElementById('btnFocusReset');
  const btnFocus     = document.getElementById('btnModeFocus');
  const btnBreak     = document.getElementById('btnModeBreak');
  const cycleInfo    = document.getElementById('focusCycleInfo');

  if (!display || !btnStart) return; // Not on the detail page

  /* ── State ── */
  const MODES = { FOCUS: 25, BREAK: 5 };
  let totalSeconds   = MODES.FOCUS * 60;
  let remaining      = totalSeconds;
  let intervalId     = null;
  let running        = false;
  let cycles         = 0;
  let currentMode    = 'FOCUS';

  /* ── Helpers ── */
  function pad(n) {
    return String(n).padStart(2, '0');
  }

  function render() {
    const mins = Math.floor(remaining / 60);
    const secs = remaining % 60;
    display.textContent = pad(mins) + ':' + pad(secs);

    const pct = totalSeconds > 0 ? (remaining / totalSeconds) * 100 : 0;
    progressBar.style.width = pct + '%';

    // Color coding
    if (currentMode === 'FOCUS') {
      progressBar.style.background = 'linear-gradient(90deg, #0071E3, #2997FF)';
    } else {
      progressBar.style.background = 'linear-gradient(90deg, #34C759, #30D158)';
    }
  }

  function updateCycleInfo() {
    cycleInfo.textContent = cycles === 1
      ? '1 ciclo completado'
      : cycles + ' ciclos completados';
  }

  function setMode(mode) {
    stop();
    currentMode = mode;
    totalSeconds = (mode === 'FOCUS' ? MODES.FOCUS : MODES.BREAK) * 60;
    remaining = totalSeconds;

    // Toggle active class
    btnFocus.classList.toggle('active', mode === 'FOCUS');
    btnBreak.classList.toggle('active', mode === 'BREAK');

    render();
  }

  /* ── Timer Control ── */
  function start() {
    if (running) return;
    if (remaining <= 0) {
      remaining = totalSeconds;
    }
    running = true;
    btnStart.disabled = true;
    btnPause.disabled = false;

    intervalId = window.setInterval(() => {
      remaining--;
      render();

      if (remaining <= 0) {
        stop();
        onComplete();
      }
    }, 1000);
  }

  function pause() {
    if (!running) return;
    running = false;
    window.clearInterval(intervalId);
    intervalId = null;
    btnStart.disabled = false;
    btnPause.disabled = true;
  }

  function stop() {
    pause();
    btnStart.disabled = false;
    btnPause.disabled = true;
  }

  function reset() {
    stop();
    remaining = totalSeconds;
    render();
  }

  function onComplete() {
    // Visual notification
    display.classList.add('sb-focus-complete-flash');
    window.setTimeout(() => {
      display.classList.remove('sb-focus-complete-flash');
    }, 2400);

    // Sound notification (Web Audio API — no external file)
    playNotificationSound();

    if (currentMode === 'FOCUS') {
      cycles++;
      updateCycleInfo();
    }

    // Reset for another cycle
    remaining = totalSeconds;
    render();
  }

  function playNotificationSound() {
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const freqs = [523.25, 659.25, 783.99]; // C5, E5, G5

      freqs.forEach((freq, i) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.value = freq;
        gain.gain.setValueAtTime(0.3, ctx.currentTime + i * 0.18);
        gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + i * 0.18 + 0.5);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(ctx.currentTime + i * 0.18);
        osc.stop(ctx.currentTime + i * 0.18 + 0.55);
      });
    } catch (_) {
      // Audio not available — skip silently
    }
  }

  /* ── Event Listeners ── */
  btnStart.addEventListener('click', start);
  btnPause.addEventListener('click', pause);
  btnReset.addEventListener('click', reset);
  btnFocus.addEventListener('click', () => setMode('FOCUS'));
  btnBreak.addEventListener('click', () => setMode('BREAK'));

  /* ── Custom mode buttons via data-minutes ── */
  [btnFocus, btnBreak].forEach((btn) => {
    const mins = parseInt(btn.getAttribute('data-minutes'), 10);
    if (!isNaN(mins) && mins > 0) {
      if (btn === btnFocus) MODES.FOCUS = mins;
      if (btn === btnBreak) MODES.BREAK = mins;
    }
  });

  /* ── Initial Render ── */
  render();
  updateCycleInfo();
})();
