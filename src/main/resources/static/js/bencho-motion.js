/**
 * ==========================================================================
 * SprintBuilder — Bloques de Micro-Interacción estilo bencho.dev (60 FPS GPU)
 * Implementa 4 bloques portados a Vanilla JS + Físicas de resorte (Math + rAF/WAAPI):
 *  1. BenchoToastStack   — Notificaciones apilables con física elástica
 *  2. BenchoRollingCounter — Contadores numéricos con IntersectionObserver
 *  3. BenchoMagnetic     — Botones/píldoras con atracción magnética por resorte
 *  4. BenchoCardSwap     — Transición fluida entre paneles + Reveal observer
 * Cumple Criterios 6, 7 y 8 (GPU-only transform/opacity, prefers-reduced-motion)
 * ==========================================================================
 */
(() => {
    'use strict';

    const reduceMotionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    const debeReducirMovimiento = () => reduceMotionQuery.matches;

    /* ----------------------------------------------------------------------
       1. BenchoToastStack (apilable, física elástica WAAPI, conectado a AvisoToast)
       ---------------------------------------------------------------------- */
    class BenchoToastStack {
        constructor() {
            this._contenedor = null;
            this._activos = [];
            this._secuencia = 1;
            this._maxVisibles = 3;
        }

        _asegurarContenedor() {
            if (this._contenedor && document.body.contains(this._contenedor)) {
                return this._contenedor;
            }
            const existente = document.getElementById('benchoToastStack');
            if (existente) {
                this._contenedor = existente;
                return this._contenedor;
            }
            const div = document.createElement('div');
            div.id = 'benchoToastStack';
            div.className = 'bencho-toast-stack';
            div.setAttribute('aria-live', 'polite');
            div.setAttribute('aria-atomic', 'false');
            document.body.appendChild(div);
            this._contenedor = div;
            return div;
        }

        mostrar(titulo, mensaje, tipo = 'info', duracionMs = 4600) {
            const contenedor = this._asegurarContenedor();
            const { AvisoToast } = window.SprintModelos;
            const id = `toast-${this._secuencia}`;
            this._secuencia += 1;

            const modelo = new AvisoToast(id, titulo, mensaje, tipo);
            const nodo = this._crearNodoToast(modelo);

            contenedor.appendChild(nodo);
            this._activos.unshift({ id: modelo.id, nodo, modelo });

            if (!debeReducirMovimiento() && typeof nodo.animate === 'function') {
                nodo.animate(
                    [
                        { opacity: 0, transform: 'translate3d(0, 26px, 0) scale(0.92)' },
                        { opacity: 1, transform: 'translate3d(0, 0, 0) scale(1)' }
                    ],
                    { duration: 340, easing: 'cubic-bezier(0.34, 1.45, 0.64, 1)', fill: 'forwards' }
                );
            }

            if (window.BenchoSounds) {
                if (modelo.tipo === 'success') {
                    window.BenchoSounds.reproducir('success');
                } else if (modelo.tipo === 'error') {
                    window.BenchoSounds.reproducir('error');
                } else {
                    window.BenchoSounds.reproducir('tick');
                }
            }

            while (this._activos.length > this._maxVisibles) {
                const sobrante = this._activos.pop();
                if (sobrante) {
                    this._retirarNodo(sobrante.nodo);
                }
            }

            this._recalcularPila();

            window.setTimeout(() => {
                this.cerrar(modelo.id);
            }, duracionMs);

            return modelo;
        }

        cerrar(id) {
            const indice = this._activos.findIndex((item) => item.id === id);
            if (indice === -1) {
                return;
            }
            const [eliminado] = this._activos.splice(indice, 1);
            this._retirarNodo(eliminado.nodo);
            this._recalcularPila();
        }

        _retirarNodo(nodo) {
            if (!nodo || !nodo.parentNode) {
                return;
            }
            if (!debeReducirMovimiento() && typeof nodo.animate === 'function') {
                const anim = nodo.animate(
                    [
                        { opacity: 1, transform: nodo.style.transform || 'translate3d(0, 0, 0) scale(1)' },
                        { opacity: 0, transform: 'translate3d(18px, 8px, 0) scale(0.94)' }
                    ],
                    { duration: 200, easing: 'ease-out', fill: 'forwards' }
                );
                anim.onfinish = () => {
                    if (nodo.parentNode) {
                        nodo.parentNode.removeChild(nodo);
                    }
                };
            } else {
                nodo.parentNode.removeChild(nodo);
            }
        }

        _recalcularPila() {
            this._activos.forEach((item, idx) => {
                const desplazamientoY = -(idx * 14);
                const escala = Math.max(0.88, 1 - idx * 0.045);
                const opacidad = Math.max(0.55, 1 - idx * 0.16);
                item.nodo.style.zIndex = String(100 - idx);
                item.nodo.style.transform = `translate3d(0, ${desplazamientoY}px, 0) scale(${escala})`;
                item.nodo.style.opacity = String(opacidad);
            });
        }

        _crearNodoToast(modelo) {
            const card = document.createElement('div');
            card.className = 'bencho-toast-item d-flex align-items-start gap-2';
            card.dataset.toastId = modelo.id;

            const mapaIconos = new Map([
                ['success', 'bi-check-circle-fill text-success'],
                ['error', 'bi-exclamation-octagon-fill text-danger'],
                ['warning', 'bi-exclamation-triangle-fill text-warning'],
                ['info', 'bi-info-circle-fill text-primary']
            ]);

            const icono = document.createElement('i');
            icono.className = `bi ${mapaIconos.get(modelo.tipo) || 'bi-info-circle-fill text-primary'} fs-5 flex-shrink-0 mt-1`;

            const cuerpo = document.createElement('div');
            cuerpo.className = 'flex-grow-1 min-w-0';

            const cabecera = document.createElement('div');
            cabecera.className = 'd-flex align-items-center justify-content-between gap-2';

            const tituloEl = document.createElement('strong');
            tituloEl.className = 'small';
            tituloEl.textContent = modelo.titulo;

            const horaEl = document.createElement('span');
            horaEl.className = 'text-secondary';
            horaEl.style.fontSize = '0.7rem';
            horaEl.textContent = modelo.horaFormateada;

            cabecera.appendChild(tituloEl);
            cabecera.appendChild(horaEl);

            const textoEl = document.createElement('p');
            textoEl.className = 'mb-0 small text-secondary text-break';
            textoEl.textContent = modelo.mensaje;

            cuerpo.appendChild(cabecera);
            cuerpo.appendChild(textoEl);

            const btnCerrar = document.createElement('button');
            btnCerrar.type = 'button';
            btnCerrar.className = 'btn-close btn-sm ms-1';
            btnCerrar.setAttribute('aria-label', 'Cerrar notificación');
            btnCerrar.addEventListener('click', () => {
                this.cerrar(modelo.id);
            });

            card.appendChild(icono);
            card.appendChild(cuerpo);
            card.appendChild(btnCerrar);

            return card;
        }
    }

    /* ----------------------------------------------------------------------
       2. BenchoRollingCounter (física suave con Math + rAF + IntersectionObserver)
       ---------------------------------------------------------------------- */
    function animarRollingCounter(elemento) {
        if (!elemento || elemento.dataset.counterDone === 'true') {
            return;
        }
        elemento.dataset.counterDone = 'true';

        const objetivo = Number.parseInt(elemento.dataset.rollingCounter || elemento.textContent || '0', 10);
        const sufijo = elemento.dataset.counterSuffix || '';

        if (!Number.isFinite(objetivo) || debeReducirMovimiento() || objetivo === 0) {
            elemento.textContent = `${Number.isFinite(objetivo) ? objetivo : 0}${sufijo}`;
            return;
        }

        const duracion = 680;
        const inicio = performance.now();

        function paso(ahora) {
            const progreso = Math.min(1, (ahora - inicio) / duracion);
            const curva = 1 - Math.pow(1 - progreso, 3);
            const valorActual = Math.round(objetivo * curva);
            elemento.textContent = `${valorActual}${sufijo}`;

            if (progreso < 1) {
                window.requestAnimationFrame(paso);
            } else {
                elemento.textContent = `${objetivo}${sufijo}`;
            }
        }

        window.requestAnimationFrame(paso);
    }

    function iniciarRollingCounters() {
        const contadores = document.querySelectorAll('[data-rolling-counter]');
        if (contadores.length === 0) {
            return;
        }

        if (!('IntersectionObserver' in window) || debeReducirMovimiento()) {
            contadores.forEach((el) => animarRollingCounter(el));
            return;
        }

        const observador = new IntersectionObserver(
            (entradas) => {
                entradas.forEach((entrada) => {
                    if (entrada.isIntersecting) {
                        animarRollingCounter(entrada.target);
                        observador.unobserve(entrada.target);
                    }
                });
            },
            { threshold: 0.2 }
        );

        contadores.forEach((el) => observador.observe(el));
    }

    /* ----------------------------------------------------------------------
       3. BenchoMagnetic (física de muelle stiffness/damping con requestAnimationFrame)
       ---------------------------------------------------------------------- */
    function iniciarEfectoMagnetico() {
        if (debeReducirMovimiento() || window.matchMedia('(pointer: coarse)').matches) {
            return;
        }

        const elementos = document.querySelectorAll('[data-magnetic]');
        elementos.forEach((el) => {
            const fuerza = Number.parseFloat(el.dataset.magneticStrength || '0.22');
            let objetivoX = 0;
            let objetivoY = 0;
            let actualX = 0;
            let actualY = 0;
            let velX = 0;
            let velY = 0;
            let rafId = null;

            const rigidez = 0.18;
            const amortiguacion = 0.72;

            function simularMuelle() {
                const fuerzaX = (objetivoX - actualX) * rigidez;
                const fuerzaY = (objetivoY - actualY) * rigidez;

                velX = (velX + fuerzaX) * amortiguacion;
                velY = (velY + fuerzaY) * amortiguacion;

                actualX += velX;
                actualY += velY;

                el.style.transform = `translate3d(${actualX.toFixed(2)}px, ${actualY.toFixed(2)}px, 0)`;

                const reposo = Math.abs(velX) < 0.04
                    && Math.abs(velY) < 0.04
                    && Math.abs(objetivoX - actualX) < 0.08
                    && Math.abs(objetivoY - actualY) < 0.08;

                if (!reposo) {
                    rafId = window.requestAnimationFrame(simularMuelle);
                } else {
                    el.style.transform = objetivoX === 0 && objetivoY === 0 ? '' : `translate3d(${objetivoX}px, ${objetivoY}px, 0)`;
                    rafId = null;
                }
            }

            el.addEventListener('pointermove', (evento) => {
                const rect = el.getBoundingClientRect();
                const centroX = rect.left + rect.width / 2;
                const centroY = rect.top + rect.height / 2;
                objetivoX = Math.max(-10, Math.min(10, (evento.clientX - centroX) * fuerza));
                objetivoY = Math.max(-8, Math.min(8, (evento.clientY - centroY) * fuerza));
                if (!rafId) {
                    rafId = window.requestAnimationFrame(simularMuelle);
                }
            });

            el.addEventListener('pointerleave', () => {
                objetivoX = 0;
                objetivoY = 0;
                if (!rafId) {
                    rafId = window.requestAnimationFrame(simularMuelle);
                }
            });
        });
    }

    /* ----------------------------------------------------------------------
       4. BenchoCardSwap y Reveal por IntersectionObserver (solo transform + opacity)
       ---------------------------------------------------------------------- */
    function animarSwapPanel(panel) {
        if (!panel || debeReducirMovimiento() || typeof panel.animate !== 'function') {
            return;
        }
        panel.animate(
            [
                { opacity: 0, transform: 'translate3d(0, 12px, 0) scale(0.985)' },
                { opacity: 1, transform: 'translate3d(0, 0, 0) scale(1)' }
            ],
            { duration: 280, easing: 'cubic-bezier(0.22, 1, 0.36, 1)', fill: 'forwards' }
        );
    }

    function iniciarRevealObserver() {
        const nodos = document.querySelectorAll('[data-bencho-reveal]');
        if (nodos.length === 0) {
            return;
        }

        if (!('IntersectionObserver' in window) || debeReducirMovimiento()) {
            nodos.forEach((n) => n.classList.add('is-revealed'));
            return;
        }

        const observador = new IntersectionObserver(
            (entradas) => {
                entradas.forEach((entrada) => {
                    if (entrada.isIntersecting) {
                        entrada.target.classList.add('is-revealed');
                        observador.unobserve(entrada.target);
                    }
                });
            },
            { threshold: 0.08 }
        );

        nodos.forEach((n) => observador.observe(n));
    }

    const toastStack = new BenchoToastStack();

    window.BenchoMotion = {
        toast: toastStack,
        animarSwapPanel,
        animarRollingCounter,
        iniciar: () => {
            iniciarRevealObserver();
            iniciarRollingCounters();
            iniciarEfectoMagnetico();
            console.info('[BenchoMotion] Micro-interacciones 60 FPS inicializadas.');
        }
    };
})();