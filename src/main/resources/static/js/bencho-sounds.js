/**
 * ==========================================================================
 * SprintBuilder — Motor de Micro-Sonidos Web Audio API (estilo bencho.dev)
 * - Activo por defecto en todas las vistas (salvo que el usuario lo silencie)
 * - Desbloqueo automático de AudioContext en el primer gesto del usuario
 * - Síntesis pura 0 archivos externos (tick, step, whoosh, success, error)
 * - Criterio 6: let/const, throw defensivos, 0 break/continue en bucles
 * ==========================================================================
 */
(() => {
    'use strict';

    const SOUND_STORAGE_KEY = 'sb_sound_preference';

    class MotorSonidosBencho {
        constructor() {
            const guardado = window.localStorage.getItem(SOUND_STORAGE_KEY);
            // Activo por defecto salvo que el usuario lo haya silenciado explícitamente
            this._activo = guardado !== 'off';
            this._contexto = null;
            this._ultimoPulsoMs = 0;
            this._instalarDesbloqueoGlobal();
            this._instalarSonidosGlobalesUi();
        }

        get activo() {
            return this._activo;
        }

        alternar() {
            this._activo = !this._activo;
            window.localStorage.setItem(SOUND_STORAGE_KEY, this._activo ? 'on' : 'off');
            if (this._activo) {
                this._asegurarContexto();
                this.reproducir('step', true);
            }
            console.info(`[BenchoSounds] Audio táctil ${this._activo ? 'activado' : 'silenciado'}.`);
            return this._activo;
        }

        _asegurarContexto() {
            const AudioCtx = window.AudioContext || window.webkitAudioContext;
            if (!AudioCtx) {
                return null;
            }
            if (!this._contexto) {
                this._contexto = new AudioCtx();
            }
            if (this._contexto.state === 'suspended') {
                this._contexto.resume().catch(() => {});
            }
            return this._contexto;
        }

        /**
         * Desbloquea el AudioContext en el primer gesto real del usuario (política del navegador).
         */
        _instalarDesbloqueoGlobal() {
            const desbloquear = () => {
                if (this._activo) {
                    this._asegurarContexto();
                }
            };
            window.addEventListener('pointerdown', desbloquear, { passive: true });
            window.addEventListener('keydown', desbloquear, { passive: true });
        }

        /**
         * Aplica micro-sonidos táctiles sutiles a todos los controles interactivos de cualquier vista.
         */
        _instalarSonidosGlobalesUi() {
            document.addEventListener('click', (evento) => {
                if (!this._activo) {
                    return;
                }
                const target = evento.target instanceof Element
                    ? evento.target.closest('button, a.btn, .sb-dock-item, .sb-filter-chip, .sb-segmented-btn, .sb-auth-google-btn, .accordion-button')
                    : null;

                if (!target || target.id === 'btnToggleSound') {
                    return;
                }
                this.reproducir('tick');
            }, { passive: true });

            document.addEventListener('show.bs.modal', () => {
                if (this._activo) {
                    this.reproducir('step');
                }
            });

            document.addEventListener('show.bs.offcanvas', () => {
                if (this._activo) {
                    this.reproducir('step');
                }
            });
        }

        /**
         * Sintetiza micro-sonidos sutiles: 'tick' | 'step' | 'whoosh' | 'success' | 'error'.
         */
        reproducir(tipo, forzar = false) {
            if (!this._activo) {
                return;
            }
            const ahoraMs = performance.now();
            if (!forzar && ahoraMs - this._ultimoPulsoMs < 42) {
                return;
            }
            this._ultimoPulsoMs = ahoraMs;

            const ctx = this._asegurarContexto();
            if (!ctx || ctx.state === 'suspended') {
                return;
            }

            const t = ctx.currentTime;

            switch (tipo) {
                case 'tick':
                    this._emitirPulso(ctx, 920, 620, 0.032, 0.028, 'sine', t);
                    break;
                case 'step':
                    this._emitirPulso(ctx, 500, 740, 0.042, 0.052, 'triangle', t);
                    break;
                case 'whoosh':
                    this._emitirPulso(ctx, 320, 640, 0.035, 0.18, 'sine', t);
                    this._emitirPulso(ctx, 480, 780, 0.025, 0.22, 'sine', t + 0.05);
                    break;
                case 'success':
                    this._emitirPulso(ctx, 523.25, 659.25, 0.052, 0.11, 'sine', t);
                    this._emitirPulso(ctx, 659.25, 783.99, 0.052, 0.15, 'sine', t + 0.085);
                    break;
                case 'error':
                    this._emitirPulso(ctx, 250, 165, 0.06, 0.13, 'sawtooth', t);
                    break;
                default:
                    throw new Error(`Tipo de micro-sonido no soportado: "${tipo}"`);
            }
        }

        _emitirPulso(ctx, freqInicio, freqFin, gananciaMax, duracion, tipoOnda, tiempoInicio) {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();

            osc.type = tipoOnda;
            osc.frequency.setValueAtTime(freqInicio, tiempoInicio);
            osc.frequency.exponentialRampToValueAtTime(Math.max(freqFin, 40), tiempoInicio + duracion);

            gain.gain.setValueAtTime(0.0001, tiempoInicio);
            gain.gain.exponentialRampToValueAtTime(gananciaMax, tiempoInicio + 0.007);
            gain.gain.exponentialRampToValueAtTime(0.0001, tiempoInicio + duracion);

            osc.connect(gain);
            gain.connect(ctx.destination);

            osc.start(tiempoInicio);
            osc.stop(tiempoInicio + duracion + 0.015);
        }
    }

    window.BenchoSounds = new MotorSonidosBencho();
    console.info(`[BenchoSounds] Motor Web Audio listo (activo por defecto: ${window.BenchoSounds.activo}).`);
})();