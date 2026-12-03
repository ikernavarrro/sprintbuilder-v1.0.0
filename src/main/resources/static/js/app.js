/**
 * ==========================================================================
 * SprintBuilder — Controlador Principal Frontend Pro (Vanilla ES6+)
 * - Criterio 6: let/const, 0 break/continue en bucles, validaciones defensivas
 * - Criterio 7: Date, Math, String, RegExp, Array (sin mutar), Map, Set
 * - Criterio 8: DOM dinámico (0 inline handlers), eventos, validación BS5.3
 * - Criterio 9: Conecta GestorSprint y TareaKanban con Kanban + Filtros + Stats
 * ==========================================================================
 */
(() => {
    'use strict';

    const THEME_STORAGE_KEY = 'sb_theme_preference';
    const POMODORO_STORAGE_KEY = 'sb_pomodoro_state_v1';
    const FOCUS_RING_CIRCUMFERENCE = 2 * Math.PI * 108;
    const gestorTablero = new window.SprintModelos.GestorSprint('TableroActivo');
    const reduceMotionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');

    /* ----------------------------------------------------------------------
       Utilidades CSRF y manipulación segura del DOM
       ---------------------------------------------------------------------- */
    function obtenerCabecerasCsrf() {
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        const token = tokenMeta ? tokenMeta.getAttribute('content') : null;
        const headerName = headerMeta ? headerMeta.getAttribute('content') : null;
        return token && headerName ? { [headerName]: token } : {};
    }

    function vaciarContenedor(elemento) {
        if (!elemento) return;
        while (elemento.firstChild) {
            elemento.removeChild(elemento.firstChild);
        }
    }

    function esFaseFinalizadaNombre(nombre) {
        const limpio = (nombre || '').trim().toLowerCase();
        return limpio === 'finalizado' || limpio === 'completado' || limpio === 'hecho';
    }

    function aplicarEstadoCompletadoTarjeta(card, completada) {
        if (!card) return;
        card.classList.toggle('kanban-card-completed', completada);
        const titulo = card.querySelector('.kanban-card-title');
        if (titulo) {
            titulo.classList.toggle('text-decoration-line-through', completada);
            titulo.classList.toggle('text-secondary', completada);
            titulo.classList.toggle('text-body', !completada);
        }
        card.querySelectorAll('.sb-subtask-chip-link').forEach((subLink) => {
            subLink.classList.toggle('is-done', completada);
            const icono = subLink.querySelector('i');
            if (icono) {
                icono.className = completada
                    ? 'bi bi-check-circle-fill text-success flex-shrink-0'
                    : 'bi bi-circle text-secondary flex-shrink-0';
            }
        });
    }

    function posicionarBocadilloSobreBoton(popoverEl, botonEl) {
        if (!popoverEl || !botonEl) return;
        const btnRect = botonEl.getBoundingClientRect();
        const popRect = popoverEl.getBoundingClientRect();
        const margen = 12;
        const popAncho = popRect.width || 330;

        const centroBoton = btnRect.left + btnRect.width / 2;
        let izquierda = centroBoton - popAncho / 2;
        izquierda = Math.max(margen, Math.min(window.innerWidth - popAncho - margen, izquierda));

        const flechaX = Math.max(22, Math.min(popAncho - 22, centroBoton - izquierda));
        const bottomPx = Math.max(76, window.innerHeight - btnRect.top + 14);

        popoverEl.style.left = `${Math.round(izquierda)}px`;
        popoverEl.style.bottom = `${Math.round(bottomPx)}px`;
        popoverEl.style.setProperty('--arrow-x', `${Math.round(flechaX)}px`);
    }

    /* ----------------------------------------------------------------------
       1. Logos con respaldo + Telón Bencho + Loader Pro sincronizado
       ---------------------------------------------------------------------- */
    function iniciarLogosConRespaldo() {
        document.querySelectorAll('img[data-logo-fallback]').forEach((img) => {
            const fallbackId = img.dataset.logoFallback;
            const fallbackEl = fallbackId ? document.getElementById(fallbackId) : null;

            const mostrarRespaldo = () => {
                img.classList.add('d-none');
                if (fallbackEl) fallbackEl.classList.remove('d-none');
            };

            const mostrarImagen = () => {
                if (img.naturalWidth > 0) {
                    img.classList.remove('d-none');
                    if (fallbackEl) fallbackEl.classList.add('d-none');
                } else {
                    mostrarRespaldo();
                }
            };

            img.addEventListener('error', mostrarRespaldo);
            img.addEventListener('load', mostrarImagen);
            if (img.complete) mostrarImagen();
        });
    }

    function iniciarTelonBencho() {
        const telon = document.getElementById('sbAuthCurtain');
        const tarjeta = document.getElementById('sbAuthCard');
        if (!telon) return;
        if (reduceMotionQuery.matches) {
            telon.classList.add('is-gone');
            tarjeta?.classList.remove('is-waiting-curtain');
            return;
        }

        const esperaFuentes = document.fonts && document.fonts.ready
            ? Promise.race([document.fonts.ready, new Promise((r) => window.setTimeout(r, 320))])
            : Promise.resolve();

        esperaFuentes.then(() => {
            window.setTimeout(() => {
                window.requestAnimationFrame(() => {
                    telon.classList.add('is-lifted');
                    window.BenchoSounds?.reproducir('whoosh', true);
                    window.setTimeout(() => tarjeta?.classList.remove('is-waiting-curtain'), 120);
                    window.setTimeout(() => telon.classList.add('is-gone'), 860);
                });
            }, 620);
        });
    }

    function finalizarLoaderVistaPro() {
        const loader = document.getElementById('sbPageLoader');
        const revelarTodoALaVez = () => {
            document.querySelectorAll('[data-bencho-reveal]').forEach((el) => el.classList.add('is-revealed'));
            window.requestAnimationFrame(() => {
                document.body.classList.remove('sb-app-loading');
                if (loader) {
                    loader.classList.add('is-ready');
                    window.setTimeout(() => loader.classList.add('is-gone'), 460);
                }
            });
        };

        if (!loader || reduceMotionQuery.matches) {
            revelarTodoALaVez();
            return;
        }

        const esperaFuentes = document.fonts && document.fonts.ready
            ? Promise.race([document.fonts.ready, new Promise((r) => window.setTimeout(r, 240))])
            : Promise.resolve();

        esperaFuentes.then(() => window.setTimeout(revelarTodoALaVez, 210));
    }

    function iniciarBotonesOjoPassword() {
        document.querySelectorAll('[data-toggle-password]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const inputId = btn.dataset.togglePassword;
                const input = inputId ? document.getElementById(inputId) : null;
                if (!input) return;
                const esOculta = input.type === 'password';
                input.type = esOculta ? 'text' : 'password';
                const icono = btn.querySelector('i');
                if (icono) icono.className = esOculta ? 'bi bi-eye-fill' : 'bi bi-eye-slash-fill';
                btn.setAttribute('aria-pressed', String(esOculta));
            });
        });
    }

    /* ----------------------------------------------------------------------
       2. Tema, Sonido y Menú Responsivo "Más" del Dock
       ---------------------------------------------------------------------- */
    function actualizarUiTema(modo) {
        const esOscuro = modo === 'dark';
        document.documentElement.setAttribute('data-theme', esOscuro ? 'dark' : 'light');
        document.documentElement.setAttribute('data-bs-theme', esOscuro ? 'dark' : 'light');
        document.documentElement.style.backgroundColor = esOscuro ? '#0F172A' : '#F8FAFC';

        document.querySelectorAll('.js-toggle-theme').forEach((btn) => {
            const icono = btn.querySelector('i');
            const etiqueta = btn.querySelector('.js-theme-label');
            if (icono) icono.className = esOscuro ? 'bi bi-sun-fill' : 'bi bi-moon-stars-fill';
            if (etiqueta) etiqueta.textContent = esOscuro ? 'Claro' : 'Oscuro';
            btn.setAttribute('aria-pressed', String(esOscuro));
        });
    }

    function actualizarUiSonido(activo) {
        document.querySelectorAll('.js-toggle-sound').forEach((btn) => {
            btn.classList.toggle('is-sound-on', activo);
            btn.setAttribute('aria-pressed', String(activo));
            const icono = btn.querySelector('i');
            const estadoTxt = btn.querySelector('.js-sound-state');
            if (icono) icono.className = activo ? 'bi bi-volume-up-fill' : 'bi bi-volume-mute-fill';
            if (estadoTxt) estadoTxt.textContent = activo ? 'Activo' : 'Silencio';
        });
    }

    function iniciarTemaSonidoYMenuMovil() {
        actualizarUiTema(document.documentElement.getAttribute('data-theme') || 'light');

        document.querySelectorAll('.js-toggle-theme').forEach((btn) => {
            btn.addEventListener('click', () => {
                const actual = document.documentElement.getAttribute('data-theme');
                const siguiente = actual === 'dark' ? 'light' : 'dark';
                window.localStorage.setItem(THEME_STORAGE_KEY, siguiente);
                actualizarUiTema(siguiente);
                window.BenchoSounds?.reproducir('step', true);
            });
        });

        if (window.BenchoSounds) {
            actualizarUiSonido(window.BenchoSounds.activo);
            document.querySelectorAll('.js-toggle-sound').forEach((btn) => {
                btn.addEventListener('click', () => {
                    const activo = window.BenchoSounds.alternar();
                    actualizarUiSonido(activo);
                    window.BenchoMotion?.toast.mostrar(
                        'Micro-sonidos Bencho',
                        activo ? 'Sonido táctil activado en todas las vistas.' : 'Sonido táctil silenciado.',
                        'info',
                        2400
                    );
                });
            });
        }

        const btnMore = document.getElementById('btnDockMore');
        const popMore = document.getElementById('sbDockMorePopover');
        if (btnMore && popMore) {
            const cerrarMore = () => {
                popMore.classList.remove('is-open');
                btnMore.setAttribute('aria-expanded', 'false');
            };

            btnMore.addEventListener('click', (evento) => {
                evento.stopPropagation();
                document.getElementById('sbFocusPopover')?.classList.remove('is-open');
                const abrir = !popMore.classList.contains('is-open');
                if (abrir) posicionarBocadilloSobreBoton(popMore, btnMore);
                popMore.classList.toggle('is-open', abrir);
                btnMore.setAttribute('aria-expanded', String(abrir));
            });

            popMore.addEventListener('click', (evento) => {
                if (evento.target.closest('[data-bs-toggle], [data-open-space-selector]')) cerrarMore();
            });

            document.addEventListener('click', (evento) => {
                if (!popMore.classList.contains('is-open')) return;
                if (!popMore.contains(evento.target) && !btnMore.contains(evento.target)) cerrarMore();
            });

            window.addEventListener('resize', () => {
                if (popMore.classList.contains('is-open')) {
                    if (window.innerWidth >= 768) cerrarMore();
                    else posicionarBocadilloSobreBoton(popMore, btnMore);
                }
            });
        }
    }

    /* ----------------------------------------------------------------------
       3. Validación de Formularios Bootstrap 5.3 + RegExp
       ---------------------------------------------------------------------- */
    function validarCampoIndividual(campo) {
        const { validarEmail, validarUrlOpcional, limpiarTexto } = window.SprintModelos.util;
        let esValido = campo.checkValidity();

        if (esValido && campo.type === 'email' && campo.value.trim() !== '') {
            esValido = validarEmail(campo.value);
        } else if (esValido && campo.type === 'url' && campo.value.trim() !== '') {
            esValido = validarUrlOpcional(campo.value);
        } else if (esValido && campo.dataset.minChars) {
            const min = Number.parseInt(campo.dataset.minChars, 10);
            if (Number.isFinite(min) && campo.value.trim() !== '') {
                esValido = limpiarTexto(campo.value).length >= min;
            }
        }

        campo.classList.toggle('is-valid', esValido && campo.value.trim() !== '');
        campo.classList.toggle('is-invalid', !esValido);
        return esValido;
    }

    function enlazarValidacionEnContenedor(raiz) {
        if (!raiz) return;
        raiz.querySelectorAll('form.needs-validation').forEach((form) => {
            if (form.dataset.sbValBound === 'true') return;
            form.dataset.sbValBound = 'true';

            const campos = form.querySelectorAll('input, select, textarea');
            campos.forEach((campo) => {
                campo.addEventListener('blur', () => {
                    if (form.classList.contains('was-validated') || campo.value.trim() !== '') {
                        validarCampoIndividual(campo);
                    }
                });
            });

            form.addEventListener('submit', (evento) => {
                const passOpcional = form.querySelector('input[data-optional-password="true"]');
                if (passOpcional && passOpcional.value.trim() === '') passOpcional.disabled = true;

                let todosValidos = true;
                campos.forEach((campo) => {
                    if (!campo.disabled && campo.type !== 'hidden' && !validarCampoIndividual(campo)) {
                        todosValidos = false;
                    }
                });

                form.classList.add('was-validated');
                if (!todosValidos) {
                    evento.preventDefault();
                    evento.stopPropagation();
                    if (passOpcional) passOpcional.disabled = false;
                    window.BenchoMotion?.toast.mostrar('Revisa el formulario', 'Corrige los campos marcados antes de enviar.', 'warning');
                } else {
                    window.BenchoSounds?.reproducir('step', true);
                }
            });
        });
    }

    /* ----------------------------------------------------------------------
       4. Card Swap Login / Registro + Confirmaciones + Apertura Tarea AJAX
       ---------------------------------------------------------------------- */
    function iniciarAuthCardSwap() {
        const panelLogin = document.getElementById('authPanelLogin');
        const panelRegistro = document.getElementById('authPanelRegistro');
        const tituloEl = document.getElementById('authCardTitle');
        const subtituloEl = document.getElementById('authCardSubtitle');
        const card = document.getElementById('sbAuthCard');
        if (!panelLogin || !panelRegistro || !card) return;

        function activarModo(modo, animar) {
            const esRegistro = modo === 'registro';
            panelLogin.classList.toggle('d-none', esRegistro);
            panelRegistro.classList.toggle('d-none', !esRegistro);

            if (tituloEl) tituloEl.textContent = esRegistro ? 'Crea tu cuenta' : 'Inicia sesión con tu correo';
            if (subtituloEl) {
                subtituloEl.textContent = esRegistro
                    ? 'Únete a SprintBuilder para organizar equipos, tableros y sprints.'
                    : 'Organiza tus equipos, tableros Kanban y entregas en un solo lugar.';
            }

            if (animar) {
                window.BenchoMotion?.animarSwapPanel(esRegistro ? panelRegistro : panelLogin);
                window.BenchoSounds?.reproducir('step', true);
            }
        }

        document.querySelectorAll('[data-switch-auth]').forEach((enlace) => {
            enlace.addEventListener('click', (evento) => {
                evento.preventDefault();
                activarModo(enlace.dataset.switchAuth || 'login', true);
            });
        });

        activarModo(card.dataset.initialMode || 'login', false);
    }

    function iniciarConfirmaciones() {
        const modalEl = document.getElementById('sbConfirmModal');
        if (!modalEl || !window.bootstrap) return;

        const mensajeEl = document.getElementById('sbConfirmModalMessage');
        const btnAceptar = document.getElementById('sbConfirmModalAccept');
        const modalBootstrap = window.bootstrap.Modal.getOrCreateInstance(modalEl);
        let formularioPendiente = null;

        document.addEventListener('submit', (evento) => {
            const form = evento.target;
            if (!(form instanceof HTMLFormElement)) return;
            const textoConfirm = form.dataset.confirm;
            if (!textoConfirm || form.dataset.sbConfirmed === 'true') {
                delete form.dataset.sbConfirmed;
                return;
            }
            evento.preventDefault();
            formularioPendiente = form;
            if (mensajeEl) mensajeEl.textContent = textoConfirm;
            modalBootstrap.show();
        });

        btnAceptar?.addEventListener('click', () => {
            if (!formularioPendiente) return;
            const objetivo = formularioPendiente;
            formularioPendiente = null;
            modalBootstrap.hide();
            objetivo.dataset.sbConfirmed = 'true';
            if (objetivo.classList.contains('js-chat-ajax-form') || objetivo.classList.contains('js-notif-ajax-form')) {
                objetivo.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
            } else {
                objetivo.submit();
            }
        });

        modalEl.addEventListener('hidden.bs.modal', () => { formularioPendiente = null; });
    }

    let cargandoModalTarea = false;

    function limpiarParametroTareaDeUrl() {
        const url = new URL(window.location.href);
        if (url.searchParams.has('tareaId')) {
            url.searchParams.delete('tareaId');
            window.history.replaceState({}, '', url.pathname + (url.searchParams.toString() ? `?${url.searchParams.toString()}` : ''));
        }
    }

    function prepararModalDetalleTarea(modalEl) {
        if (!modalEl || !window.bootstrap) return;
        enlazarValidacionEnContenedor(modalEl);

        modalEl.querySelectorAll('.js-open-task-modal').forEach((enlace) => {
            enlace.addEventListener('click', (evento) => {
                evento.preventDefault();
                const destino = enlace.getAttribute('href');
                if (destino) abrirDetalleTareaSinRecarga(destino);
            });
        });

        modalEl.addEventListener('hidden.bs.modal', limpiarParametroTareaDeUrl, { once: true });
    }

    async function abrirDetalleTareaSinRecarga(urlDestino) {
        if (!urlDestino || cargandoModalTarea || !window.bootstrap) {
            if (urlDestino) window.location.href = urlDestino;
            return;
        }
        cargandoModalTarea = true;

        try {
            const respuesta = await fetch(urlDestino, { headers: { Accept: 'text/html' } });
            if (!respuesta.ok) {
                window.location.href = urlDestino;
                return;
            }
            const html = await respuesta.text();
            const doc = new DOMParser().parseFromString(html, 'text/html');
            const nuevoModal = doc.getElementById('sbDetalleTareaModal');

            if (!nuevoModal) {
                window.location.href = urlDestino;
                return;
            }

            const previo = document.getElementById('sbDetalleTareaModal');
            if (previo) {
                const instPrevia = window.bootstrap.Modal.getInstance(previo);
                if (instPrevia) {
                    instPrevia.hide();
                    instPrevia.dispose();
                }
                previo.parentNode?.removeChild(previo);
                document.querySelectorAll('.modal-backdrop').forEach((b) => b.parentNode?.removeChild(b));
                document.body.classList.remove('modal-open');
                document.body.style.removeProperty('padding-right');
            }

            const host = document.getElementById('sbDynamicModalHost') || document.body;
            const modalImportado = document.importNode(nuevoModal, true);
            modalImportado.removeAttribute('data-auto-open');
            host.appendChild(modalImportado);

            prepararModalDetalleTarea(modalImportado);
            window.history.replaceState({}, '', urlDestino);
            window.bootstrap.Modal.getOrCreateInstance(modalImportado).show();
        } catch (_err) {
            window.location.href = urlDestino;
        } finally {
            cargandoModalTarea = false;
        }
    }

    /* ----------------------------------------------------------------------
       5. Selector Visual de Espacios (Entrada fluida Hub + Dock)
       ---------------------------------------------------------------------- */
    function iniciarSelectorVisualEspacio() {
        const overlay = document.getElementById('sbSpaceSelectorOverlay');
        const inputEquipoTablero = document.getElementById('wsTbEquipoId');

        document.querySelectorAll('[data-set-board-team-id]').forEach((btn) => {
            btn.addEventListener('click', () => {
                if (inputEquipoTablero && btn.dataset.setBoardTeamId) {
                    inputEquipoTablero.value = btn.dataset.setBoardTeamId;
                }
            });
        });

        if (!overlay) return;

        const btnCerrar = document.getElementById('btnCloseSpaceSelector');
        const btnHubNewBoard = document.getElementById('btnHubNewBoard');
        const botonesEquipo = overlay.querySelectorAll('[data-hub-team-id]');
        const panelesTableros = overlay.querySelectorAll('[data-hub-boards-for]');
        const abrirTriggers = document.querySelectorAll('[data-open-space-selector]');

        function actualizarBotonNuevoTableroHub(btnEquipo) {
            if (!btnHubNewBoard || !btnEquipo) return;
            const puedeGestionar = btnEquipo.dataset.hubTeamManageable === 'true';
            const estaActivo = btnEquipo.dataset.hubTeamActive === 'true';
            const idEquipo = btnEquipo.dataset.hubTeamId || '';

            btnHubNewBoard.classList.toggle('d-none', !(puedeGestionar && estaActivo));
            btnHubNewBoard.dataset.setBoardTeamId = idEquipo;
            if (inputEquipoTablero && idEquipo) inputEquipoTablero.value = idEquipo;
        }

        function seleccionarEquipoHub(teamId, animar) {
            let botonActivo = null;
            botonesEquipo.forEach((btn) => {
                const coincide = btn.dataset.hubTeamId === String(teamId);
                btn.classList.toggle('is-selected', coincide);
                if (coincide) botonActivo = btn;
            });

            if (botonActivo) actualizarBotonNuevoTableroHub(botonActivo);

            panelesTableros.forEach((panel) => {
                const esElMismo = panel.dataset.hubBoardsFor === String(teamId);
                panel.classList.toggle('d-none', !esElMismo);
                if (esElMismo && animar) window.BenchoMotion?.animarSwapPanel(panel);
            });
        }

        function abrirOverlay() {
            document.body.classList.add('sb-hub-open');
            window.requestAnimationFrame(() => {
                overlay.classList.add('is-open');
                overlay.setAttribute('aria-hidden', 'false');
            });
            window.BenchoSounds?.reproducir('step', true);
        }

        function cerrarOverlay() {
            overlay.classList.remove('is-open');
            overlay.setAttribute('aria-hidden', 'true');
            document.body.classList.remove('sb-hub-open', 'sb-hub-entering');
            const url = new URL(window.location.href);
            if (url.searchParams.has('selector')) {
                url.searchParams.delete('selector');
                window.history.replaceState({}, '', url.pathname + (url.searchParams.toString() ? `?${url.searchParams.toString()}` : ''));
            }
            window.requestAnimationFrame(() => actualizarEstadisticasCabecera());
        }

        botonesEquipo.forEach((btn) => {
            btn.addEventListener('click', () => {
                seleccionarEquipoHub(btn.dataset.hubTeamId || '', true);
                window.BenchoSounds?.reproducir('tick');
            });
        });

        btnHubNewBoard?.addEventListener('click', () => {
            if (inputEquipoTablero && btnHubNewBoard.dataset.setBoardTeamId) {
                inputEquipoTablero.value = btnHubNewBoard.dataset.setBoardTeamId;
            }
        });

        abrirTriggers.forEach((btn) => btn.addEventListener('click', abrirOverlay));
        btnCerrar?.addEventListener('click', cerrarOverlay);

        document.addEventListener('keydown', (evento) => {
            const hayModalAbierto = document.querySelector('.modal.show');
            if (evento.key === 'Escape' && overlay.classList.contains('is-open') && btnCerrar && !hayModalAbierto) {
                cerrarOverlay();
            }
        });

        const inicialSeleccionado = overlay.querySelector('[data-hub-team-id].is-selected') || botonesEquipo[0];
        if (inicialSeleccionado) actualizarBotonNuevoTableroHub(inicialSeleccionado);

        if (overlay.dataset.autoOpen === 'true') {
            document.body.classList.add('sb-hub-open');
            const activarEntradaFluida = () => {
                window.requestAnimationFrame(() => {
                    window.requestAnimationFrame(() => {
                        document.body.classList.remove('sb-hub-entering');
                        overlay.classList.add('is-open');
                        overlay.setAttribute('aria-hidden', 'false');
                        window.BenchoSounds?.reproducir('whoosh', true);
                    });
                });
            };

            if (reduceMotionQuery.matches) {
                document.body.classList.remove('sb-hub-entering');
                overlay.classList.add('is-open');
                overlay.setAttribute('aria-hidden', 'false');
            } else {
                const esperaFuentes = document.fonts && document.fonts.ready
                    ? Promise.race([document.fonts.ready, new Promise((r) => window.setTimeout(r, 180))])
                    : Promise.resolve();
                esperaFuentes.then(activarEntradaFluida);
            }
        } else {
            document.body.classList.remove('sb-hub-entering');
        }
    }

    /* ----------------------------------------------------------------------
       6. Kanban: Estadísticas + Filtros + Grupos + Drag/Click + Subtareas
       ---------------------------------------------------------------------- */
    function iniciarAccesosDirectosPestanasModal() {
        let pestanaPendiente = null;
        let focoPendiente = null;

        document.addEventListener('click', (evento) => {
            const btn = evento.target instanceof Element ? evento.target.closest('[data-open-tab]') : null;
            if (!btn) return;
            pestanaPendiente = btn.dataset.openTab || null;
            focoPendiente = btn.dataset.focusInput || null;
        }, true);

        document.querySelectorAll('.modal').forEach((modalEl) => {
            modalEl.addEventListener('show.bs.modal', () => {
                if (!window.bootstrap) return;
                const objetivo = pestanaPendiente
                    ? modalEl.querySelector(`[data-bs-target="${pestanaPendiente}"]`)
                    : null;

                if (objetivo) {
                    window.bootstrap.Tab.getOrCreateInstance(objetivo).show();
                } else {
                    const algunaActiva = modalEl.querySelector('.tab-pane.active.show');
                    const primeraTab = modalEl.querySelector('[data-bs-toggle="tab"]');
                    if (!algunaActiva && primeraTab) {
                        window.bootstrap.Tab.getOrCreateInstance(primeraTab).show();
                    }
                }
            });

            modalEl.addEventListener('shown.bs.modal', () => {
                if (focoPendiente) {
                    const campo = modalEl.querySelector(focoPendiente);
                    campo?.focus();
                }
                pestanaPendiente = null;
                focoPendiente = null;
            });
        });
    }

    function sincronizarModeloKanbanDesdeDom() {
        const { TareaKanban } = window.SprintModelos;
        const tarjetas = document.querySelectorAll('#kanbanBoard .kanban-card');
        gestorTablero.limpiar();

        tarjetas.forEach((card) => {
            const tarea = new TareaKanban(
                card.dataset.tareaId || '0',
                card.dataset.nombre || 'Tarea sin título',
                card.dataset.prioridad || 'MEDIA',
                card.dataset.faseId || '',
                card.dataset.grupoId || '',
                card.dataset.responsable || 'Sin asignar',
                card.classList.contains('kanban-card-completed')
            );
            gestorTablero.agregar(tarea);
        });

        actualizarEstadisticasCabecera();
    }

    function actualizarEstadisticasCabecera() {
        const stats = gestorTablero.calcularEstadisticas();
        const pctEl = document.getElementById('sbStatPct');
        const barEl = document.getElementById('sbStatProgressBar');
        const doneEl = document.getElementById('sbStatDoneTotal');
        const urgEl = document.getElementById('sbStatUrgent');
        const blqEl = document.getElementById('sbStatBlocked');

        if (pctEl) pctEl.textContent = `${stats.porcentaje}%`;
        if (barEl) {
            barEl.classList.toggle('is-complete', stats.porcentaje === 100 && stats.total > 0);
            window.requestAnimationFrame(() => {
                barEl.style.transform = `scaleX(${(stats.porcentaje / 100).toFixed(3)})`;
            });
        }
        if (doneEl) doneEl.textContent = `${stats.completadas}/${stats.total}`;
        if (urgEl) urgEl.textContent = String(stats.urgentes);

        if (blqEl) {
            let bloqueadas = 0;
            document.querySelectorAll('#kanbanBoard .kanban-column-body').forEach((cuerpo) => {
                const nombre = (cuerpo.dataset.faseNombre || '').trim().toLowerCase();
                if (nombre === 'bloqueado') bloqueadas += cuerpo.querySelectorAll('.kanban-card').length;
            });
            blqEl.textContent = String(bloqueadas);
        }
    }

    function refrescarColumnasKanban() {
        document.querySelectorAll('#kanbanBoard .kanban-column').forEach((col) => {
            const cuerpo = col.querySelector('.kanban-column-body');
            const contadorEl = col.querySelector('.kanban-count');
            const badgeWip = col.querySelector('.kanban-wip-badge');
            const vacioEl = col.querySelector('.kanban-empty-placeholder');
            if (!cuerpo) return;

            const tarjetas = Array.from(cuerpo.querySelectorAll('.kanban-card'));
            const total = tarjetas.length;
            const visibles = tarjetas.filter((c) => !c.classList.contains('d-none')).length;

            if (contadorEl) contadorEl.textContent = String(total);

            const limiteWip = col.dataset.wip ? Number.parseInt(col.dataset.wip, 10) : null;
            const excede = Number.isFinite(limiteWip) && limiteWip > 0 && total > limiteWip;
            const enLimite = Number.isFinite(limiteWip) && limiteWip > 0 && total === limiteWip;

            col.classList.toggle('wip-exceeded', excede);

            if (badgeWip) {
                badgeWip.classList.remove('badge-prioridad-URGENTE', 'badge-prioridad-MEDIA', 'badge-estado-INACTIVO');
                if (excede) badgeWip.classList.add('badge-prioridad-URGENTE');
                else if (enLimite) badgeWip.classList.add('badge-prioridad-MEDIA');
                else badgeWip.classList.add('badge-estado-INACTIVO');
            }

            if (vacioEl) vacioEl.classList.toggle('d-none', visibles > 0);
        });
    }

    function ejecutarFlipEnColumna(cuerpo, mutacionDom) {
        if (!cuerpo || reduceMotionQuery.matches) {
            mutacionDom();
            return;
        }
        const tarjetas = Array.from(cuerpo.querySelectorAll('.kanban-card'));
        const posicionesAntes = new Map();
        tarjetas.forEach((el) => posicionesAntes.set(el, el.getBoundingClientRect().top));

        mutacionDom();

        tarjetas.forEach((el) => {
            const topAntes = posicionesAntes.get(el);
            if (topAntes !== undefined) {
                const deltaY = topAntes - el.getBoundingClientRect().top;
                if (Math.abs(deltaY) > 1 && typeof el.animate === 'function') {
                    el.animate(
                        [{ transform: `translate3d(0, ${deltaY}px, 0)` }, { transform: 'translate3d(0, 0, 0)' }],
                        { duration: 240, easing: 'cubic-bezier(0.22, 1, 0.36, 1)' }
                    );
                }
            }
        });
    }

    function ordenarColumnasVisualmente(criterio) {
        const pesos = new Map([['URGENTE', 4], ['ALTA', 3], ['MEDIA', 2], ['BAJA', 1]]);

        document.querySelectorAll('#kanbanBoard .kanban-column-body').forEach((cuerpo) => {
            const placeholderVacio = cuerpo.querySelector('.kanban-empty-placeholder');
            const tarjetas = Array.from(cuerpo.querySelectorAll('.kanban-card'));

            const ordenadas = Array.from(tarjetas).sort((a, b) => {
                if (criterio === 'prioridad') return (pesos.get(b.dataset.prioridad || 'MEDIA') || 0) - (pesos.get(a.dataset.prioridad || 'MEDIA') || 0);
                if (criterio === 'fecha') return (a.dataset.fechaLimite || '9999-12-31T23:59').localeCompare(b.dataset.fechaLimite || '9999-12-31T23:59');
                if (criterio === 'nombre') return (a.dataset.nombre || '').localeCompare(b.dataset.nombre || '', 'es');
                return Number.parseInt(a.dataset.orden || '999', 10) - Number.parseInt(b.dataset.orden || '999', 10);
            });

            ejecutarFlipEnColumna(cuerpo, () => {
                ordenadas.forEach((card) => {
                    if (placeholderVacio) cuerpo.insertBefore(card, placeholderVacio);
                    else cuerpo.appendChild(card);
                });
            });
        });
    }

    function iniciarFiltrosLimpiosKanban(boardEl) {
        iniciarAccesosDirectosPestanasModal();

        const inputTexto = document.getElementById('kanbanFilterText');
        const chkMias = document.getElementById('kanbanFilterMine');
        const chkPendientes = document.getElementById('kanbanFilterHideDone');
        const btnReset = document.getElementById('kanbanFilterReset');
        const badgeActivos = document.getElementById('kanbanActiveFilterBadge');
        const tagsResumen = document.getElementById('kanbanActiveFilterTags');
        const contadorFiltros = document.getElementById('kanbanFilterCount');
        const chipsPrioridad = document.querySelectorAll('[data-filter-priority]');
        const opcionesOrden = document.querySelectorAll('[data-sort-value]');
        const labelOrden = document.getElementById('kanbanSortLabel');
        const opcionesGrupo = document.querySelectorAll('[data-group-filter-id]');
        const btnGrupo = document.getElementById('kanbanGroupDropdownBtn');
        const labelGrupo = document.getElementById('kanbanGroupLabel');
        const idUsuarioActual = boardEl.dataset.usuarioActualId || '';

        let prioridadActiva = '';
        let grupoActivoId = '';
        let grupoActivoNombre = 'Todos los grupos';
        let ordenActual = 'manual';

        function actualizarContadoresGrupos() {
            const conteoPorGrupo = new Map();
            const tarjetas = boardEl.querySelectorAll('.kanban-card');
            tarjetas.forEach((card) => {
                const gId = card.dataset.grupoId || '';
                if (gId !== '') conteoPorGrupo.set(gId, (conteoPorGrupo.get(gId) || 0) + 1);
            });

            document.querySelectorAll('[data-group-count-for]').forEach((badge) => {
                const targetId = badge.dataset.groupCountFor || '';
                badge.textContent = targetId === '' ? String(tarjetas.length) : String(conteoPorGrupo.get(targetId) || 0);
            });
        }

        function pintarTagsActivos(soloMias, ocultarDone) {
            if (!tagsResumen) return;
            vaciarContenedor(tagsResumen);

            const etiquetas = [];
            if (prioridadActiva) etiquetas.push(`Prioridad: ${prioridadActiva}`);
            if (soloMias) etiquetas.push('Solo mías');
            if (ocultarDone) etiquetas.push('Pendientes');

            etiquetas.forEach((txt) => {
                const span = document.createElement('span');
                span.className = 'sb-active-filter-tag';
                span.textContent = txt;
                tagsResumen.appendChild(span);
            });

            tagsResumen.classList.toggle('d-none', etiquetas.length === 0);
        }

        function aplicarFiltros() {
            const texto = inputTexto ? inputTexto.value : '';
            const soloMias = Boolean(chkMias && chkMias.checked);
            const ocultarCompletadas = Boolean(chkPendientes && chkPendientes.checked);

            const coincidencias = gestorTablero.filtrarTareas({ texto, grupoId: grupoActivoId, prioridad: prioridadActiva });
            const idsVisibles = new Set(coincidencias.map((t) => t.id));

            let mostradas = 0;
            const tarjetas = boardEl.querySelectorAll('.kanban-card');

            tarjetas.forEach((card) => {
                const cumpleBase = idsVisibles.has(String(card.dataset.tareaId || ''));
                const cumpleMias = !soloMias || (card.dataset.asignadoId || '') === idUsuarioActual;
                const cumpleDone = !ocultarCompletadas || !card.classList.contains('kanban-card-completed');
                const visible = cumpleBase && cumpleMias && cumpleDone;

                card.classList.toggle('d-none', !visible);
                if (visible) mostradas += 1;
            });

            const cuentaMenuFiltros = [prioridadActiva !== '', soloMias, ocultarCompletadas].filter(Boolean).length;
            const hayCualquierFiltro = cuentaMenuFiltros > 0 || grupoActivoId !== '' || texto.trim() !== '';

            if (labelGrupo) labelGrupo.textContent = grupoActivoNombre;
            btnGrupo?.classList.toggle('is-filtered', grupoActivoId !== '');

            if (badgeActivos) {
                badgeActivos.textContent = String(cuentaMenuFiltros);
                badgeActivos.classList.toggle('d-none', cuentaMenuFiltros === 0);
            }
            if (btnReset) btnReset.classList.toggle('d-none', !hayCualquierFiltro);
            if (contadorFiltros) {
                contadorFiltros.textContent = hayCualquierFiltro ? `${mostradas} de ${tarjetas.length}` : `${tarjetas.length} tareas`;
            }

            pintarTagsActivos(soloMias, ocultarCompletadas);
            refrescarColumnasKanban();
        }

        opcionesGrupo.forEach((opt) => {
            opt.addEventListener('click', () => {
                grupoActivoId = opt.dataset.groupFilterId || '';
                grupoActivoNombre = opt.dataset.groupFilterName || 'Todos los grupos';
                opcionesGrupo.forEach((o) => o.classList.toggle('is-selected', o === opt));
                window.BenchoSounds?.reproducir('step', true);
                aplicarFiltros();
            });
        });

        chipsPrioridad.forEach((chip) => {
            chip.addEventListener('click', () => {
                prioridadActiva = chip.dataset.filterPriority || '';
                chipsPrioridad.forEach((c) => c.classList.toggle('is-active', c === chip));
                aplicarFiltros();
            });
        });

        chkMias?.addEventListener('change', aplicarFiltros);
        chkPendientes?.addEventListener('change', aplicarFiltros);
        inputTexto?.addEventListener('input', aplicarFiltros);

        opcionesOrden.forEach((opt) => {
            opt.addEventListener('click', () => {
                ordenActual = opt.dataset.sortValue || 'manual';
                opcionesOrden.forEach((o) => o.classList.toggle('is-selected', o === opt));
                if (labelOrden) labelOrden.textContent = opt.dataset.sortLabel || 'Manual';
                ordenarColumnasVisualmente(ordenActual);
                window.BenchoSounds?.reproducir('step', true);
            });
        });

        btnReset?.addEventListener('click', () => {
            if (inputTexto) inputTexto.value = '';
            if (chkMias) chkMias.checked = false;
            if (chkPendientes) chkPendientes.checked = false;
            prioridadActiva = '';
            grupoActivoId = '';
            grupoActivoNombre = 'Todos los grupos';
            ordenActual = 'manual';

            opcionesGrupo.forEach((o) => o.classList.toggle('is-selected', (o.dataset.groupFilterId || '') === ''));
            chipsPrioridad.forEach((c) => c.classList.toggle('is-active', (c.dataset.filterPriority || '') === ''));
            opcionesOrden.forEach((o) => o.classList.toggle('is-selected', (o.dataset.sortValue || '') === 'manual'));
            if (labelOrden) labelOrden.textContent = 'Manual';
            ordenarColumnasVisualmente('manual');
            aplicarFiltros();
        });

        document.addEventListener('keydown', (evento) => {
            const etiqueta = document.activeElement ? document.activeElement.tagName : '';
            const escribiendo = etiqueta === 'INPUT' || etiqueta === 'TEXTAREA' || etiqueta === 'SELECT';
            if (evento.key === '/' && !escribiendo && inputTexto && !document.body.classList.contains('sb-hub-open')) {
                evento.preventDefault();
                inputTexto.focus();
            }
        });

        actualizarContadoresGrupos();
        aplicarFiltros();
    }

    function iniciarPointerDragYClickKanban(boardEl) {
        const tableroActivo = boardEl.dataset.tableroActivo === 'true';
        boardEl.addEventListener('dragstart', (evento) => evento.preventDefault());

        let estado = null;
        let bloqueadoPorRed = false;
        let suprimirClickHasta = 0;

        boardEl.addEventListener('click', (evento) => {
            if (Date.now() < suprimirClickHasta) {
                evento.preventDefault();
                evento.stopPropagation();
                return;
            }

            const btnSubToggle = evento.target.closest('.sb-subtasks-toggle');
            if (btnSubToggle) {
                evento.preventDefault();
                evento.stopPropagation();
                const bloque = btnSubToggle.closest('.sb-card-subtasks');
                const lista = bloque?.querySelector('.sb-subtasks-list');
                if (bloque && lista) {
                    const abierta = bloque.classList.toggle('is-expanded');
                    lista.classList.toggle('d-none', !abierta);
                    btnSubToggle.setAttribute('aria-expanded', String(abierta));
                    window.BenchoSounds?.reproducir('tick');
                }
                return;
            }

            const linkSubtarea = evento.target.closest('.sb-subtask-chip-link');
            if (linkSubtarea) {
                evento.preventDefault();
                evento.stopPropagation();
                window.BenchoSounds?.reproducir('tick');
                abrirDetalleTareaSinRecarga(linkSubtarea.getAttribute('href'));
                return;
            }

            if (evento.target.closest('button, select, input, textarea, form')) return;

            const card = evento.target.closest('.kanban-card');
            if (!card || !card.dataset.tareaUrl) return;
            evento.preventDefault();
            window.BenchoSounds?.reproducir('tick');
            abrirDetalleTareaSinRecarga(card.dataset.tareaUrl);
        });

        if (!tableroActivo) return;

        function encontrarColumnaBajoPuntero(x, y) {
            const columnas = Array.from(boardEl.querySelectorAll('.kanban-column'));
            let encontrada = null;
            let indice = 0;
            while (indice < columnas.length && !encontrada) {
                const rect = columnas[indice].getBoundingClientRect();
                if (x >= rect.left && x <= rect.right && y >= rect.top && y <= rect.bottom) {
                    encontrada = columnas[indice];
                }
                indice += 1;
            }
            return encontrada;
        }

        function encontrarSiguienteTarjeta(cuerpo, clientY) {
            const candidatas = Array.from(cuerpo.querySelectorAll('.kanban-card:not(.d-none)'));
            let siguiente = null;
            let indice = 0;
            while (indice < candidatas.length && !siguiente) {
                const rect = candidatas[indice].getBoundingClientRect();
                if (clientY < rect.top + rect.height / 2) {
                    siguiente = candidatas[indice];
                }
                indice += 1;
            }
            return siguiente;
        }

        function aplicarAutoScrollArrastre() {
            if (!estado || !estado.arrastrando) return;
            const px = estado.ultimoClientX;
            const py = estado.ultimoClientY;

            const boardRect = boardEl.getBoundingClientRect();
            const margenH = 56;
            if (px < boardRect.left + margenH) {
                const intensidad = (boardRect.left + margenH - px) / margenH;
                boardEl.scrollLeft -= Math.ceil(intensidad * 14);
            } else if (px > boardRect.right - margenH) {
                const intensidad = (px - (boardRect.right - margenH)) / margenH;
                boardEl.scrollLeft += Math.ceil(intensidad * 14);
            }

            const columna = encontrarColumnaBajoPuntero(px, py);
            if (columna) {
                const cuerpo = columna.querySelector('.kanban-column-body');
                if (cuerpo && cuerpo.scrollHeight > cuerpo.clientHeight) {
                    const colRect = cuerpo.getBoundingClientRect();
                    const margenV = 64;
                    if (py < colRect.top + margenV) {
                        const intensidad = (colRect.top + margenV - py) / margenV;
                        cuerpo.scrollTop -= Math.ceil(intensidad * 12);
                    } else if (py > colRect.bottom - margenV) {
                        const intensidad = (py - (colRect.bottom - margenV)) / margenV;
                        cuerpo.scrollTop += Math.ceil(intensidad * 12);
                    }
                }
            }
        }

        function actualizarSlotDestino(clientX, clientY) {
            if (!estado || !estado.arrastrando) return;
            const columna = encontrarColumnaBajoPuntero(clientX, clientY);
            boardEl.querySelectorAll('.kanban-column.drag-over').forEach((c) => {
                if (c !== columna) c.classList.remove('drag-over');
            });

            if (columna) {
                columna.classList.add('drag-over');
                const cuerpo = columna.querySelector('.kanban-column-body');
                if (cuerpo) {
                    const siguiente = encontrarSiguienteTarjeta(cuerpo, clientY);
                    const placeholderVacio = cuerpo.querySelector('.kanban-empty-placeholder');
                    const nodoReferencia = siguiente || placeholderVacio || null;

                    if (estado.slot.parentElement !== cuerpo || estado.slot.nextSibling !== nodoReferencia) {
                        ejecutarFlipEnColumna(cuerpo, () => {
                            if (nodoReferencia) cuerpo.insertBefore(estado.slot, nodoReferencia);
                            else cuerpo.appendChild(estado.slot);
                        });
                        window.BenchoSounds?.reproducir('tick');
                    }
                }
            }
        }

        function bucleFisicoArrastre() {
            if (!estado || !estado.arrastrando) return;

            aplicarAutoScrollArrastre();
            actualizarSlotDestino(estado.ultimoClientX, estado.ultimoClientY);

            const dx = estado.objetivoX - estado.actualX;
            const dy = estado.objetivoY - estado.actualY;

            estado.actualX += dx * 0.36;
            estado.actualY += dy * 0.36;
            const inclinacionObjetivo = Math.max(-5.5, Math.min(5.5, dx * 0.24));
            estado.inclinacion += (inclinacionObjetivo - estado.inclinacion) * 0.25;

            estado.card.style.transform =
                `translate3d(${estado.actualX.toFixed(1)}px, ${estado.actualY.toFixed(1)}px, 0) rotate(${estado.inclinacion.toFixed(2)}deg) scale(1.03)`;

            estado.rafId = window.requestAnimationFrame(bucleFisicoArrastre);
        }

        function iniciarArrastreFisico() {
            if (!estado || estado.arrastrando) return;
            const { card } = estado;
            const rect = card.getBoundingClientRect();
            estado.rect = rect;
            estado.actualX = rect.left;
            estado.actualY = rect.top;
            estado.objetivoX = estado.ultimoClientX - estado.offsetX;
            estado.objetivoY = estado.ultimoClientY - estado.offsetY;
            estado.arrastrando = true;

            card.classList.remove('is-touch-pressing');
            document.body.classList.add('sb-is-dragging-card');
            window.getSelection?.()?.removeAllRanges();
            if (navigator.vibrate) navigator.vibrate(14);
            window.BenchoSounds?.reproducir('tick', true);

            const slot = document.createElement('div');
            slot.className = 'kanban-drop-slot';
            slot.style.height = `${Math.round(rect.height)}px`;
            estado.slot = slot;

            estado.origenCuerpo.insertBefore(slot, card);
            document.body.appendChild(card);

            card.classList.add('kanban-card-floating');
            card.style.width = `${rect.width}px`;
            card.style.transform = `translate3d(${rect.left}px, ${rect.top}px, 0) scale(1.03)`;

            if (!reduceMotionQuery.matches) {
                estado.rafId = window.requestAnimationFrame(bucleFisicoArrastre);
            }
        }

        function limpiarTimerTactil() {
            if (estado && estado.touchTimer) {
                window.clearTimeout(estado.touchTimer);
                estado.touchTimer = null;
            }
            estado?.card?.classList.remove('is-touch-pressing');
        }

        function moverPuntero(evento) {
            if (!estado || evento.pointerId !== estado.pointerId) return;
            estado.ultimoClientX = evento.clientX;
            estado.ultimoClientY = evento.clientY;

            const dist = Math.hypot(evento.clientX - estado.inicioX, evento.clientY - estado.inicioY);

            if (!estado.arrastrando) {
                if (estado.esTactil && !estado.desdeHandle) {
                    if (dist > 10) {
                        limpiarTimerTactil();
                        soltarPuntero(evento);
                    }
                    return;
                }
                if (dist < 6) return;
                limpiarTimerTactil();
                iniciarArrastreFisico();
            }

            evento.preventDefault();
            estado.objetivoX = evento.clientX - estado.offsetX;
            estado.objetivoY = evento.clientY - estado.offsetY;

            if (reduceMotionQuery.matches) {
                estado.card.style.transform = `translate3d(${estado.objetivoX}px, ${estado.objetivoY}px, 0)`;
                aplicarAutoScrollArrastre();
                actualizarSlotDestino(evento.clientX, evento.clientY);
            }
        }

        async function persistirMovimientoYOrden(card, cuerpoDestino, origenCuerpo, origenSiguiente, completadaAnterior) {
            const tareaId = card.dataset.tareaId;
            const nuevaFaseId = cuerpoDestino.dataset.faseId;
            const tarjetasDestino = Array.from(cuerpoDestino.querySelectorAll('.kanban-card'));
            const nuevoOrden = tarjetasDestino.indexOf(card) + 1;

            const cambiaColumna = cuerpoDestino !== origenCuerpo;
            const mismoLugar = !cambiaColumna && Number.parseInt(card.dataset.orden || '0', 10) === nuevoOrden;
            if (!tareaId || !nuevaFaseId || mismoLugar) return;

            if (cambiaColumna) {
                const esFinal = esFaseFinalizadaNombre(cuerpoDestino.dataset.faseNombre);
                aplicarEstadoCompletadoTarjeta(card, esFinal);
                const modeloPrev = gestorTablero.obtenerPorId(tareaId);
                if (modeloPrev) modeloPrev.completada = esFinal;
                actualizarEstadisticasCabecera();
            }

            bloqueadoPorRed = true;
            card.classList.add('opacity-75');

            try {
                const csrfHeaders = obtenerCabecerasCsrf();
                const respuesta = await fetch(
                    `/api/tareas/${encodeURIComponent(tareaId)}/fase?idNuevaFase=${encodeURIComponent(nuevaFaseId)}&nuevoOrden=${encodeURIComponent(nuevoOrden)}`,
                    { method: 'PATCH', headers: { Accept: 'application/json', ...csrfHeaders } }
                );
                const datos = await respuesta.json().catch(() => ({}));

                if (respuesta.ok) {
                    card.dataset.faseId = nuevaFaseId;
                    card.dataset.orden = String(nuevoOrden);
                    const selectMovil = card.querySelector('select[name="idNuevaFase"]');
                    if (selectMovil) selectMovil.value = nuevaFaseId;

                    const completadaServidor = Boolean(datos.fechaCompletada);
                    aplicarEstadoCompletadoTarjeta(card, completadaServidor);

                    const modeloTarea = gestorTablero.obtenerPorId(tareaId);
                    if (modeloTarea) {
                        modeloTarea.faseId = nuevaFaseId;
                        modeloTarea.completada = completadaServidor;
                    }

                    const promesasHermanas = [];
                    tarjetasDestino.forEach((hermana, idx) => {
                        const ordenEsperado = idx + 1;
                        if (hermana !== card && Number.parseInt(hermana.dataset.orden || '0', 10) !== ordenEsperado) {
                            hermana.dataset.orden = String(ordenEsperado);
                            promesasHermanas.push(
                                fetch(
                                    `/api/tareas/${encodeURIComponent(hermana.dataset.tareaId)}/fase?idNuevaFase=${encodeURIComponent(nuevaFaseId)}&nuevoOrden=${encodeURIComponent(ordenEsperado)}`,
                                    { method: 'PATCH', headers: { Accept: 'application/json', ...csrfHeaders } }
                                )
                            );
                        }
                    });
                    if (promesasHermanas.length > 0) await Promise.allSettled(promesasHermanas);

                    refrescarColumnasKanban();
                    actualizarEstadisticasCabecera();
                    window.BenchoMotion?.toast.mostrar('Orden y fase guardados', `"${card.dataset.nombre || 'Tarea'}" actualizada (#${nuevoOrden}).`, 'success', 2500);
                } else {
                    aplicarEstadoCompletadoTarjeta(card, completadaAnterior);
                    const modeloRevert = gestorTablero.obtenerPorId(tareaId);
                    if (modeloRevert) modeloRevert.completada = completadaAnterior;
                    ejecutarFlipEnColumna(origenCuerpo, () => {
                        if (origenSiguiente && origenCuerpo.contains(origenSiguiente)) origenCuerpo.insertBefore(card, origenSiguiente);
                        else {
                            const ph = origenCuerpo.querySelector('.kanban-empty-placeholder');
                            if (ph) origenCuerpo.insertBefore(card, ph);
                            else origenCuerpo.appendChild(card);
                        }
                    });
                    refrescarColumnasKanban();
                    actualizarEstadisticasCabecera();
                    window.BenchoMotion?.toast.mostrar('Movimiento bloqueado', datos.error || 'No se pudo mover la tarea (límite WIP).', 'error', 5000);
                }
            } catch (_err) {
                aplicarEstadoCompletadoTarjeta(card, completadaAnterior);
                if (origenSiguiente && origenCuerpo.contains(origenSiguiente)) origenCuerpo.insertBefore(card, origenSiguiente);
                else origenCuerpo.appendChild(card);
                refrescarColumnasKanban();
                actualizarEstadisticasCabecera();
                window.BenchoMotion?.toast.mostrar('Error de red', 'No se pudo guardar el movimiento.', 'error');
            } finally {
                card.classList.remove('opacity-75');
                bloqueadoPorRed = false;
            }
        }

        function soltarPuntero(evento) {
            if (estado && evento && evento.pointerId !== undefined && evento.pointerId !== estado.pointerId) return;

            window.removeEventListener('pointermove', moverPuntero);
            window.removeEventListener('pointerup', soltarPuntero);
            window.removeEventListener('pointercancel', soltarPuntero);

            if (!estado) return;
            limpiarTimerTactil();

            const captura = estado;
            estado = null;
            document.body.classList.remove('sb-is-dragging-card');

            if (captura.rafId) window.cancelAnimationFrame(captura.rafId);
            boardEl.querySelectorAll('.kanban-column.drag-over').forEach((c) => c.classList.remove('drag-over'));
            if (!captura.arrastrando) return;
            suprimirClickHasta = Date.now() + 300;

            const { card, slot, origenCuerpo, origenSiguiente, completadaAnterior } = captura;
            const cuerpoDestino = slot.parentElement || origenCuerpo;
            const slotRect = slot.getBoundingClientRect();

            const finalizarAterrizaje = () => {
                card.classList.remove('kanban-card-floating');
                card.style.width = '';
                card.style.transform = '';
                if (slot.parentElement) {
                    slot.parentElement.insertBefore(card, slot);
                    slot.parentElement.removeChild(slot);
                } else {
                    cuerpoDestino.appendChild(card);
                }
                refrescarColumnasKanban();
                persistirMovimientoYOrden(card, cuerpoDestino, origenCuerpo, origenSiguiente, completadaAnterior);
            };

            if (!reduceMotionQuery.matches && typeof card.animate === 'function') {
                const anim = card.animate(
                    [
                        { transform: card.style.transform },
                        { transform: `translate3d(${slotRect.left}px, ${slotRect.top}px, 0) rotate(0deg) scale(1)` }
                    ],
                    { duration: 190, easing: 'cubic-bezier(0.22, 1, 0.36, 1)', fill: 'forwards' }
                );
                anim.onfinish = () => {
                    anim.cancel();
                    finalizarAterrizaje();
                };
            } else {
                finalizarAterrizaje();
            }
        }

        boardEl.addEventListener('pointerdown', (evento) => {
            if (bloqueadoPorRed) return;
            if (evento.pointerType === 'mouse' && evento.button !== 0) return;
            if (evento.target.closest('button, select, input, textarea, form, .sb-subtask-chip-link')) return;

            const card = evento.target.closest('.kanban-card');
            if (!card) return;
            const origenCuerpo = card.closest('.kanban-column-body');
            if (!origenCuerpo) return;

            const esTactil = evento.pointerType === 'touch' || evento.pointerType === 'pen';
            const desdeHandle = Boolean(evento.target.closest('.kanban-drag-handle'));
            const rect = card.getBoundingClientRect();

            estado = {
                pointerId: evento.pointerId,
                esTactil,
                desdeHandle,
                card,
                origenCuerpo,
                origenSiguiente: card.nextSibling,
                completadaAnterior: card.classList.contains('kanban-card-completed'),
                rect,
                inicioX: evento.clientX,
                inicioY: evento.clientY,
                ultimoClientX: evento.clientX,
                ultimoClientY: evento.clientY,
                offsetX: evento.clientX - rect.left,
                offsetY: evento.clientY - rect.top,
                actualX: rect.left,
                actualY: rect.top,
                objetivoX: rect.left,
                objetivoY: rect.top,
                inclinacion: 0,
                arrastrando: false,
                slot: null,
                rafId: null,
                touchTimer: null
            };

            if (esTactil && !desdeHandle) {
                card.classList.add('is-touch-pressing');
                estado.touchTimer = window.setTimeout(() => {
                    if (estado && !estado.arrastrando) iniciarArrastreFisico();
                }, 220);
            }

            window.addEventListener('pointermove', moverPuntero, { passive: false });
            window.addEventListener('pointerup', soltarPuntero);
            window.addEventListener('pointercancel', soltarPuntero);
        });

        boardEl.querySelectorAll('.js-mobile-move-select').forEach((sel) => {
            sel.addEventListener('change', () => {
                if (sel.form) {
                    window.BenchoSounds?.reproducir('step', true);
                    sel.form.submit();
                }
            });
        });
    }

    function iniciarKanban() {
        const boardEl = document.getElementById('kanbanBoard');
        if (!boardEl) return;
        sincronizarModeloKanbanDesdeDom();
        refrescarColumnasKanban();
        iniciarFiltrosLimpiosKanban(boardEl);
        iniciarPointerDragYClickKanban(boardEl);

        const listaGrupos = document.getElementById('sbGruposReorderList');
        if (listaGrupos) {
            listaGrupos.addEventListener('click', (evento) => {
                const btnSubir = evento.target.closest('.js-grupo-up');
                const btnBajar = evento.target.closest('.js-grupo-down');
                const fila = evento.target.closest('.sb-grupo-reorder-item');
                if (!fila) return;
                if (btnSubir && fila.previousElementSibling) {
                    listaGrupos.insertBefore(fila, fila.previousElementSibling);
                    window.BenchoSounds?.reproducir('step', true);
                } else if (btnBajar && fila.nextElementSibling) {
                    listaGrupos.insertBefore(fila.nextElementSibling, fila);
                    window.BenchoSounds?.reproducir('step', true);
                }
            });
        }
    }

    /* ----------------------------------------------------------------------
       7. Chat Ultra-Fluido con Pickers Visuales @Personas y #Tareas
       ---------------------------------------------------------------------- */
    function estilizarMencionesChat(contenedor) {
        if (!contenedor) return;
        const patron = /(@[a-zA-Z0-9._+-]+)/g;
        contenedor.querySelectorAll('.js-chat-text').forEach((p) => {
            if (p.dataset.mentionsParsed === 'true') return;
            p.dataset.mentionsParsed = 'true';
            const partes = (p.textContent || '').split(patron);
            vaciarContenedor(p);
            partes.forEach((parte) => {
                if (parte.startsWith('@') && parte.length > 1) {
                    const chip = document.createElement('span');
                    chip.className = 'sb-mention-chip';
                    chip.textContent = parte;
                    p.appendChild(chip);
                } else {
                    p.appendChild(document.createTextNode(parte));
                }
            });
        });
    }

    function iniciarChatFluido() {
        const offcanvas = document.getElementById('sbChatOffcanvas');
        if (!offcanvas) return;

        const stream = document.getElementById('sbChatStream');
        const inputMsg = document.getElementById('sbChatInput');
        const inputBuscar = document.getElementById('sbChatSearch');
        const pickerPersonas = document.getElementById('sbChatMentionPicker');
        const pickerTareas = document.getElementById('sbChatTaskPicker');
        const btnAbrirPersonas = document.getElementById('btnChatMentionPicker');
        const btnAbrirTareas = document.getElementById('btnChatTaskPicker');
        const hiddenTaskInput = document.getElementById('sbChatTaskInput');
        const attachedTaskBox = document.getElementById('sbChatAttachedTask');
        const attachedTaskName = document.getElementById('sbChatAttachedTaskName');
        const attachedTaskPrio = document.getElementById('sbChatAttachedTaskPrio');
        const btnRemoveTask = document.getElementById('btnRemoveAttachedTask');

        estilizarMencionesChat(stream);

        function cerrarPickers() {
            pickerPersonas?.classList.remove('is-open');
            pickerTareas?.classList.remove('is-open');
            btnAbrirPersonas?.classList.remove('is-active');
            btnAbrirTareas?.classList.remove('is-active');
        }

        function filtrarPicker(pickerEl, consulta) {
            if (!pickerEl) return;
            const q = (consulta || '').trim().toLowerCase();
            pickerEl.querySelectorAll('.sb-chat-picker-item').forEach((item) => {
                const texto = (item.dataset.search || item.textContent || '').toLowerCase();
                item.classList.toggle('d-none', q !== '' && !texto.includes(q));
            });
        }

        function limpiarTareaAdjunta() {
            if (hiddenTaskInput) hiddenTaskInput.value = '';
            attachedTaskBox?.classList.add('d-none');
        }

        function adjuntarTareaVisual(id, nombre, prioridad) {
            if (hiddenTaskInput) hiddenTaskInput.value = id;
            if (attachedTaskName) attachedTaskName.textContent = nombre;
            if (attachedTaskPrio) {
                attachedTaskPrio.textContent = prioridad || 'TAREA';
                attachedTaskPrio.className = `sb-pill-badge badge-prioridad-${prioridad || 'MEDIA'}`;
            }
            attachedTaskBox?.classList.remove('d-none');
            cerrarPickers();
            inputMsg?.focus();
            window.BenchoSounds?.reproducir('step', true);
        }

        btnAbrirPersonas?.addEventListener('click', () => {
            const estabaAbierto = pickerPersonas?.classList.contains('is-open');
            cerrarPickers();
            if (!estabaAbierto && pickerPersonas) {
                filtrarPicker(pickerPersonas, '');
                pickerPersonas.classList.add('is-open');
                btnAbrirPersonas.classList.add('is-active');
            }
        });

        btnAbrirTareas?.addEventListener('click', () => {
            const estabaAbierto = pickerTareas?.classList.contains('is-open');
            cerrarPickers();
            if (!estabaAbierto && pickerTareas) {
                filtrarPicker(pickerTareas, '');
                pickerTareas.classList.add('is-open');
                btnAbrirTareas.classList.add('is-active');
            }
        });

        btnRemoveTask?.addEventListener('click', limpiarTareaAdjunta);

        pickerPersonas?.addEventListener('click', (evento) => {
            const item = evento.target.closest('.sb-chat-picker-item');
            if (!item || !inputMsg) return;
            const handle = item.dataset.mentionHandle || '';
            const actual = inputMsg.value;
            if (/(?:^|\s)@[^\s]*$/.test(actual)) inputMsg.value = actual.replace(/@[^\s]*$/, `@${handle} `);
            else inputMsg.value = `${actual.trim().length > 0 ? `${actual.trim()} ` : ''}@${handle} `;
            cerrarPickers();
            inputMsg.focus();
        });

        pickerTareas?.addEventListener('click', (evento) => {
            const item = evento.target.closest('.sb-chat-picker-item');
            if (!item) return;
            if (inputMsg && /(?:^|\s)#[^\s]*$/.test(inputMsg.value)) {
                inputMsg.value = inputMsg.value.replace(/#[^\s]*$/, '').trimEnd();
                if (inputMsg.value.length > 0) inputMsg.value += ' ';
            }
            adjuntarTareaVisual(item.dataset.taskId || '', item.dataset.taskName || 'Tarea', item.dataset.taskPrio || 'MEDIA');
        });

        inputMsg?.addEventListener('input', () => {
            const val = inputMsg.value;
            const matchPersona = val.match(/(?:^|\s)@([^\s]*)$/);
            const matchTarea = val.match(/(?:^|\s)#([^\s]*)$/);

            if (matchPersona && pickerPersonas) {
                pickerTareas?.classList.remove('is-open');
                btnAbrirTareas?.classList.remove('is-active');
                filtrarPicker(pickerPersonas, matchPersona[1]);
                pickerPersonas.classList.add('is-open');
                btnAbrirPersonas?.classList.add('is-active');
            } else if (matchTarea && pickerTareas) {
                pickerPersonas?.classList.remove('is-open');
                btnAbrirPersonas?.classList.remove('is-active');
                filtrarPicker(pickerTareas, matchTarea[1]);
                pickerTareas.classList.add('is-open');
                btnAbrirTareas?.classList.add('is-active');
            } else {
                cerrarPickers();
            }
        });

        inputMsg?.addEventListener('keydown', (evento) => { if (evento.key === 'Escape') cerrarPickers(); });

        offcanvas.addEventListener('shown.bs.offcanvas', () => {
            if (stream) stream.scrollTop = stream.scrollHeight;
            inputMsg?.focus();
        });
        offcanvas.addEventListener('hidden.bs.offcanvas', cerrarPickers);

        stream?.addEventListener('click', (evento) => {
            const linkTarea = evento.target.closest('.sb-chat-task-card');
            if (!linkTarea) return;
            const href = linkTarea.getAttribute('href');
            if (href && document.getElementById('kanbanBoard')) {
                evento.preventDefault();
                window.bootstrap?.Offcanvas.getInstance(offcanvas)?.hide();
                abrirDetalleTareaSinRecarga(href);
            }
        });

        inputBuscar?.addEventListener('input', () => {
            const q = inputBuscar.value.trim().toLowerCase();
            if (!stream) return;
            stream.querySelectorAll('.sb-chat-row').forEach((fila) => {
                fila.classList.toggle('d-none', q !== '' && !(fila.textContent || '').toLowerCase().includes(q));
            });
        });

        offcanvas.addEventListener('submit', async (evento) => {
            const form = evento.target;
            if (!(form instanceof HTMLFormElement) || !form.classList.contains('js-chat-ajax-form')) return;
            if (form.dataset.confirm && form.dataset.sbConfirmed !== 'true') return;
            if (!form.checkValidity()) return;

            evento.preventDefault();
            const btnSubmit = form.querySelector('button[type="submit"]');
            if (btnSubmit) btnSubmit.disabled = true;

            try {
                const respuesta = await fetch(form.action, {
                    method: 'POST',
                    body: new FormData(form),
                    headers: { ...obtenerCabecerasCsrf() }
                });

                if (respuesta.ok) {
                    const html = await respuesta.text();
                    const doc = new DOMParser().parseFromString(html, 'text/html');
                    const nuevoStream = doc.getElementById('sbChatStream');

                    if (nuevoStream && stream) {
                        vaciarContenedor(stream);
                        Array.from(nuevoStream.childNodes).forEach((nodo) => stream.appendChild(document.importNode(nodo, true)));
                        estilizarMencionesChat(stream);
                        if (stream.lastElementChild) window.BenchoMotion?.animarSwapPanel(stream.lastElementChild);
                        stream.scrollTop = stream.scrollHeight;
                    }

                    if (form.id === 'sbChatSendForm') {
                        form.reset();
                        limpiarTareaAdjunta();
                        cerrarPickers();
                        form.classList.remove('was-validated');
                        form.querySelectorAll('.is-valid, .is-invalid').forEach((el) => el.classList.remove('is-valid', 'is-invalid'));
                        inputMsg?.focus();
                    }
                    window.BenchoSounds?.reproducir('success', true);
                } else {
                    window.BenchoMotion?.toast.mostrar('Chat', 'No se pudo procesar el mensaje.', 'error');
                }
            } catch (_err) {
                window.BenchoMotion?.toast.mostrar('Error de conexión', 'No se pudo enviar el mensaje.', 'error');
            } finally {
                if (btnSubmit) btnSubmit.disabled = false;
            }
        });
    }

    /* ----------------------------------------------------------------------
       8. Notificaciones Bandeja Pro (AJAX sin recarga)
       ---------------------------------------------------------------------- */
    function iniciarNotificacionesPro() {
        const offcanvas = document.getElementById('sbNotificacionesOffcanvas');
        if (!offcanvas) return;

        function sincronizarBadgeDock(nuevoDoc) {
            const nuevoBadge = nuevoDoc.querySelector('#sbDockNotifBtn .sb-dock-badge');
            const btnDock = document.getElementById('sbDockNotifBtn');
            if (!btnDock) return;

            const actualBadge = btnDock.querySelector('.sb-dock-badge');
            if (nuevoBadge) {
                if (actualBadge) actualBadge.textContent = nuevoBadge.textContent;
                else btnDock.appendChild(document.importNode(nuevoBadge, true));
            } else if (actualBadge) {
                actualBadge.parentNode?.removeChild(actualBadge);
            }
        }

        function reemplazarContenidoNotificaciones(html) {
            const doc = new DOMParser().parseFromString(html, 'text/html');
            const nuevoCuerpo = doc.getElementById('sbNotifAjaxRoot');
            const cuerpoActual = document.getElementById('sbNotifAjaxRoot');
            if (nuevoCuerpo && cuerpoActual) {
                vaciarContenedor(cuerpoActual);
                Array.from(nuevoCuerpo.childNodes).forEach((n) => cuerpoActual.appendChild(document.importNode(n, true)));
            }

            const nuevoContador = doc.getElementById('sbNotifSubtitle');
            const contadorActual = document.getElementById('sbNotifSubtitle');
            if (nuevoContador && contadorActual) contadorActual.textContent = nuevoContador.textContent;

            const nuevoBtnTodas = doc.getElementById('sbNotifMarkAllWrap');
            const btnTodasActual = document.getElementById('sbNotifMarkAllWrap');
            if (nuevoBtnTodas && btnTodasActual) {
                vaciarContenedor(btnTodasActual);
                Array.from(nuevoBtnTodas.childNodes).forEach((n) => btnTodasActual.appendChild(document.importNode(n, true)));
            }

            sincronizarBadgeDock(doc);
        }

        offcanvas.addEventListener('click', async (evento) => {
            const linkFiltro = evento.target.closest('.js-notif-filter');
            if (!linkFiltro) return;
            evento.preventDefault();
            try {
                const resp = await fetch(linkFiltro.href, { headers: { Accept: 'text/html' } });
                if (resp.ok) {
                    reemplazarContenidoNotificaciones(await resp.text());
                    window.BenchoSounds?.reproducir('tick');
                }
            } catch (_err) {
                window.location.href = linkFiltro.href;
            }
        });

        offcanvas.addEventListener('submit', async (evento) => {
            const form = evento.target;
            if (!(form instanceof HTMLFormElement) || !form.classList.contains('js-notif-ajax-form')) return;
            if (form.dataset.confirm && form.dataset.sbConfirmed !== 'true') return;

            evento.preventDefault();
            try {
                const resp = await fetch(form.action, {
                    method: 'POST',
                    body: new FormData(form),
                    headers: { ...obtenerCabecerasCsrf() }
                });
                if (resp.ok) {
                    reemplazarContenidoNotificaciones(await resp.text());
                    window.BenchoSounds?.reproducir('step', true);
                }
            } catch (_err) {
                form.submit();
            }
        });
    }

    /* ----------------------------------------------------------------------
       9. Pomodoro Bocadillo Anclado al Timer + Modo Focus+ Pantalla Completa
       ---------------------------------------------------------------------- */
    function iniciarPomodoroDockYFocusPlus() {
        const popover = document.getElementById('sbFocusPopover');
        const btnDock = document.getElementById('btnDockFocus');
        const overlayPlus = document.getElementById('sbFocusPlusOverlay');
        if (!popover || !btnDock) return;

        const display = document.getElementById('focusTimerDisplay');
        const barra = document.getElementById('focusProgressFill');
        const dockLabel = document.getElementById('dockFocusLabel');
        const btnClosePop = document.getElementById('btnFocusClose');
        const btnEnterPlus = document.getElementById('btnEnterFocusPlus');
        const btnExitPlus = document.getElementById('btnExitFocusPlus');
        const plusDigits = document.getElementById('focusPlusDigits');
        const plusModeTag = document.getElementById('focusPlusModeTag');
        const plusRing = document.getElementById('focusPlusRingProgress');
        const inputFocusMin = document.getElementById('focusMinutesInput');
        const inputBreakMin = document.getElementById('breakMinutesInput');

        if (plusRing) {
            plusRing.style.strokeDasharray = `${FOCUS_RING_CIRCUMFERENCE.toFixed(2)}`;
        }

        const DEFECTO = {
            mode: 'FOCUS',
            focusMinutes: 25,
            breakMinutes: 5,
            running: false,
            endTimestamp: null,
            remainingSeconds: 25 * 60,
            cycles: 0
        };

        function cargarEstado() {
            try {
                const raw = window.localStorage.getItem(POMODORO_STORAGE_KEY);
                if (!raw) return { ...DEFECTO };
                const parsed = JSON.parse(raw);
                return {
                    mode: parsed.mode === 'BREAK' ? 'BREAK' : 'FOCUS',
                    focusMinutes: Math.max(1, Math.min(180, Number(parsed.focusMinutes) || 25)),
                    breakMinutes: Math.max(1, Math.min(60, Number(parsed.breakMinutes) || 5)),
                    running: Boolean(parsed.running),
                    endTimestamp: parsed.endTimestamp ? Number(parsed.endTimestamp) : null,
                    remainingSeconds: Number.isFinite(Number(parsed.remainingSeconds)) ? Number(parsed.remainingSeconds) : 25 * 60,
                    cycles: Number.isFinite(Number(parsed.cycles)) ? Number(parsed.cycles) : 0
                };
            } catch (_e) {
                return { ...DEFECTO };
            }
        }

        let state = cargarEstado();
        let tickInterval = null;

        function guardarEstado() {
            try { window.localStorage.setItem(POMODORO_STORAGE_KEY, JSON.stringify(state)); } catch (_e) {}
        }

        function segundosTotalesModo() {
            return (state.mode === 'FOCUS' ? state.focusMinutes : state.breakMinutes) * 60;
        }

        function segundosRestantesActuales() {
            if (state.running && state.endTimestamp) {
                return Math.max(0, Math.ceil((state.endTimestamp - Date.now()) / 1000));
            }
            return Math.max(0, state.remainingSeconds);
        }

        function formatearTiempo(seg) {
            const m = String(Math.floor(seg / 60)).padStart(2, '0');
            const s = String(seg % 60).padStart(2, '0');
            return `${m}:${s}`;
        }

        function pintar() {
            const rest = segundosRestantesActuales();
            const total = segundosTotalesModo();
            const ratio = total > 0 ? Math.min(1, Math.max(0, rest / total)) : 0;
            const textoTiempo = formatearTiempo(rest);

            if (display) display.textContent = textoTiempo;
            if (plusDigits) plusDigits.textContent = textoTiempo;
            if (barra) barra.style.transform = `scaleX(${ratio.toFixed(4)})`;
            if (plusRing) plusRing.style.strokeDashoffset = `${(FOCUS_RING_CIRCUMFERENCE * (1 - ratio)).toFixed(2)}`;
            if (plusModeTag) plusModeTag.textContent = state.mode === 'FOCUS' ? 'Sesión de enfoque profundo' : 'Descanso activo';

            document.querySelectorAll('.js-focus-mode-btn').forEach((b) => {
                b.classList.toggle('is-active', b.dataset.focusMode === state.mode);
            });

            if (inputFocusMin && document.activeElement !== inputFocusMin) inputFocusMin.value = String(state.focusMinutes);
            if (inputBreakMin && document.activeElement !== inputBreakMin) inputBreakMin.value = String(state.breakMinutes);

            document.querySelectorAll('.js-focus-start-pause').forEach((btn) => {
                btn.innerHTML = state.running
                    ? '<i class="bi bi-pause-fill me-1"></i>Pausar'
                    : '<i class="bi bi-play-fill me-1"></i>Iniciar';
            });

            const textoCiclos = state.cycles === 1 ? '1 ciclo hoy' : `${state.cycles} ciclos hoy`;
            document.querySelectorAll('.js-focus-cycle-info').forEach((el) => {
                el.textContent = textoCiclos;
            });

            btnDock.classList.toggle('is-focus-running', state.running);
            if (dockLabel) dockLabel.textContent = state.running ? textoTiempo : 'Focus';

            document.querySelectorAll('[data-focus-preset]').forEach((chip) => {
                const mins = Number.parseInt(chip.dataset.focusPreset || '0', 10);
                chip.classList.toggle('is-active', state.mode === 'FOCUS' && state.focusMinutes === mins);
            });
        }

        function completarCicloSiVencio() {
            if (!state.running || !state.endTimestamp) return;
            if (Date.now() >= state.endTimestamp) {
                state.running = false;
                state.endTimestamp = null;
                if (state.mode === 'FOCUS') {
                    state.cycles += 1;
                    state.mode = 'BREAK';
                } else {
                    state.mode = 'FOCUS';
                }
                state.remainingSeconds = segundosTotalesModo();
                guardarEstado();
                window.BenchoSounds?.reproducir('success', true);
                window.BenchoMotion?.toast.mostrar(
                    'Temporizador Focus',
                    state.mode === 'BREAK' ? 'Bloque completado. Hora de descansar.' : 'Descanso finalizado. Listo para enfocar.',
                    'success',
                    5200
                );
            }
        }

        function asegurarIntervalo() {
            if (tickInterval) return;
            tickInterval = window.setInterval(() => {
                if (state.running) {
                    completarCicloSiVencio();
                    pintar();
                } else {
                    window.clearInterval(tickInterval);
                    tickInterval = null;
                }
            }, 500);
        }

        function aplicarMinutos(tipo, valor) {
            const min = tipo === 'FOCUS'
                ? Math.max(1, Math.min(180, Number.parseInt(valor, 10) || 25))
                : Math.max(1, Math.min(60, Number.parseInt(valor, 10) || 5));

            if (tipo === 'FOCUS') state.focusMinutes = min;
            else state.breakMinutes = min;

            if (!state.running && state.mode === tipo) state.remainingSeconds = min * 60;
            guardarEstado();
            pintar();
        }

        function alternarPopover(forzarEstado) {
            const abrir = typeof forzarEstado === 'boolean' ? forzarEstado : !popover.classList.contains('is-open');
            if (abrir) {
                document.getElementById('sbDockMorePopover')?.classList.remove('is-open');
                posicionarBocadilloSobreBoton(popover, btnDock);
                window.BenchoSounds?.reproducir('step', true);
            }
            popover.classList.toggle('is-open', abrir);
            btnDock.setAttribute('aria-expanded', String(abrir));
        }

        function alternarFocusPlus(abrir) {
            if (!overlayPlus) return;
            if (abrir) {
                alternarPopover(false);
                overlayPlus.classList.add('is-open');
                overlayPlus.setAttribute('aria-hidden', 'false');
                document.body.style.overflow = 'hidden';
                window.BenchoSounds?.reproducir('whoosh', true);
            } else {
                overlayPlus.classList.remove('is-open');
                overlayPlus.setAttribute('aria-hidden', 'true');
                document.body.style.overflow = '';
                window.BenchoSounds?.reproducir('step', true);
            }
        }

        btnDock.addEventListener('click', (evento) => {
            evento.stopPropagation();
            alternarPopover();
        });

        btnClosePop?.addEventListener('click', () => alternarPopover(false));
        btnEnterPlus?.addEventListener('click', () => alternarFocusPlus(true));
        btnExitPlus?.addEventListener('click', () => alternarFocusPlus(false));

        document.addEventListener('click', (evento) => {
            if (!popover.classList.contains('is-open')) return;
            if (!popover.contains(evento.target) && !btnDock.contains(evento.target)) alternarPopover(false);
        });

        document.addEventListener('keydown', (evento) => {
            if (evento.key === 'Escape') {
                if (overlayPlus?.classList.contains('is-open')) alternarFocusPlus(false);
                else if (popover.classList.contains('is-open')) alternarPopover(false);
            }
        });

        window.addEventListener('resize', () => {
            if (popover.classList.contains('is-open')) posicionarBocadilloSobreBoton(popover, btnDock);
        });

        document.querySelectorAll('.js-focus-start-pause').forEach((btn) => {
            btn.addEventListener('click', () => {
                if (state.running) {
                    state.remainingSeconds = segundosRestantesActuales();
                    state.running = false;
                    state.endTimestamp = null;
                } else {
                    const segs = state.remainingSeconds > 0 ? state.remainingSeconds : segundosTotalesModo();
                    state.running = true;
                    state.endTimestamp = Date.now() + segs * 1000;
                    asegurarIntervalo();
                }
                guardarEstado();
                pintar();
                window.BenchoSounds?.reproducir('step', true);
            });
        });

        document.querySelectorAll('.js-focus-reset').forEach((btn) => {
            btn.addEventListener('click', () => {
                state.running = false;
                state.endTimestamp = null;
                state.remainingSeconds = segundosTotalesModo();
                guardarEstado();
                pintar();
            });
        });

        document.querySelectorAll('.js-focus-mode-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                state.mode = btn.dataset.focusMode === 'BREAK' ? 'BREAK' : 'FOCUS';
                state.running = false;
                state.endTimestamp = null;
                state.remainingSeconds = segundosTotalesModo();
                guardarEstado();
                pintar();
            });
        });

        document.querySelectorAll('[data-focus-preset]').forEach((chip) => {
            chip.addEventListener('click', () => {
                const mins = Number.parseInt(chip.dataset.focusPreset || '25', 10);
                state.mode = 'FOCUS';
                state.focusMinutes = mins;
                state.running = false;
                state.endTimestamp = null;
                state.remainingSeconds = mins * 60;
                guardarEstado();
                pintar();
            });
        });

        popover.querySelectorAll('[data-focus-step]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const tipo = btn.dataset.focusTarget === 'BREAK' ? 'BREAK' : 'FOCUS';
                const delta = Number.parseInt(btn.dataset.focusStep || '0', 10);
                aplicarMinutos(tipo, (tipo === 'FOCUS' ? state.focusMinutes : state.breakMinutes) + delta);
            });
        });

        inputFocusMin?.addEventListener('change', () => aplicarMinutos('FOCUS', inputFocusMin.value));
        inputBreakMin?.addEventListener('change', () => aplicarMinutos('BREAK', inputBreakMin.value));

        window.addEventListener('storage', (ev) => {
            if (ev.key === POMODORO_STORAGE_KEY) {
                state = cargarEstado();
                if (state.running) asegurarIntervalo();
                pintar();
            }
        });

        completarCicloSiVencio();
        if (state.running) asegurarIntervalo();
        pintar();
    }

    /* ----------------------------------------------------------------------
       10. Auto-aperturas, selectores auto-navegación y Flash Toasts
       ---------------------------------------------------------------------- */
    function iniciarAperturasYUtilidades() {
        const params = new URLSearchParams(window.location.search);
        const mapaQuery = new Map([
            ['perfil', { id: 'sbPerfilModal', tipo: 'modal' }],
            ['chat', { id: 'sbChatOffcanvas', tipo: 'offcanvas' }],
            ['notificaciones', { id: 'sbNotificacionesOffcanvas', tipo: 'offcanvas' }]
        ]);

        mapaQuery.forEach((cfg, clave) => {
            if (params.get(clave) === '1' && window.bootstrap) {
                const el = document.getElementById(cfg.id);
                if (el) {
                    if (cfg.tipo === 'modal') window.bootstrap.Modal.getOrCreateInstance(el).show();
                    else window.bootstrap.Offcanvas.getOrCreateInstance(el).show();
                }
            }
        });

        const modalAuto = document.querySelector('.modal[data-auto-open="true"]');
        if (modalAuto && window.bootstrap) {
            prepararModalDetalleTarea(modalAuto);
            window.bootstrap.Modal.getOrCreateInstance(modalAuto).show();
        }

        document.querySelectorAll('.js-auto-navigate').forEach((select) => {
            select.addEventListener('change', () => {
                if (select.value) {
                    window.BenchoSounds?.reproducir('step', true);
                    window.location.href = select.value;
                }
            });
        });

        document.querySelectorAll('[data-flash-toast]').forEach((alerta) => {
            const tipo = alerta.dataset.flashToast || 'info';
            const texto = alerta.textContent ? alerta.textContent.trim() : '';
            if (texto !== '') {
                window.BenchoMotion?.toast.mostrar(tipo === 'error' ? 'Aviso del sistema' : 'Completado', texto, tipo, 4200);
            }
        });
    }

    /* ----------------------------------------------------------------------
       11. Analítica Avanzada con Chart.js (Usuarios y Moderadores)
       ---------------------------------------------------------------------- */
    function iniciarEstadisticasAvanzadas() {
        const modalEl = document.getElementById('sbEstadisticasModal');
        if (!modalEl) return;

        const selGrupo = document.getElementById('statsFilterGroup');
        const selPrio = document.getElementById('statsFilterPriority');
        const selAsignado = document.getElementById('statsFilterAssignee');
        const selEstado = document.getElementById('statsFilterStatus');
        const btnReset = document.getElementById('statsFilterReset');

        const charts = { phases: null, priorities: null, assignees: null, groups: null };

        function leerTareasDelTablero() {
            const lista = [];
            const ahora = new Date();
            document.querySelectorAll('.kanban-column').forEach((col) => {
                const cuerpo = col.querySelector('.kanban-column-body');
                const faseNombre = (cuerpo?.dataset.faseNombre || col.querySelector('h2, h4')?.textContent || 'Fase').trim();

                col.querySelectorAll('.kanban-card').forEach((card) => {
                    const fechaStr = card.dataset.fechaLimite || '';
                    const fechaLimite = fechaStr ? new Date(fechaStr) : null;
                    const completada = card.classList.contains('kanban-card-completed');
                    const vencida = Boolean(!completada && fechaLimite && !Number.isNaN(fechaLimite.getTime()) && fechaLimite < ahora);

                    lista.push({
                        nombre: card.dataset.nombre || 'Tarea',
                        fase: faseNombre,
                        prioridad: (card.dataset.prioridad || 'MEDIA').toUpperCase(),
                        grupo: (card.dataset.grupoNombre || 'Sin grupo').trim(),
                        responsable: (card.dataset.responsable || '').trim() || 'Sin asignar',
                        completada,
                        vencida,
                        bloqueada: faseNombre.toLowerCase() === 'bloqueado'
                    });
                });
            });
            return lista;
        }

        function poblarSelectOpciones(selectEl, etiquetaBase, valores) {
            if (!selectEl) return;
            const actual = selectEl.value;
            vaciarContenedor(selectEl);
            const optBase = document.createElement('option');
            optBase.value = '';
            optBase.textContent = etiquetaBase;
            selectEl.appendChild(optBase);

            Array.from(valores).sort((a, b) => a.localeCompare(b, 'es')).forEach((v) => {
                const opt = document.createElement('option');
                opt.value = v;
                opt.textContent = v;
                selectEl.appendChild(opt);
            });
            selectEl.value = Array.from(valores).includes(actual) ? actual : '';
        }

        function destruirGraficos() {
            Object.keys(charts).forEach((k) => {
                if (charts[k]) {
                    charts[k].destroy();
                    charts[k] = null;
                }
            });
        }

        function renderizarEstadisticas() {
            const todas = leerTareasDelTablero();
            const gVal = selGrupo ? selGrupo.value : '';
            const pVal = selPrio ? selPrio.value : '';
            const aVal = selAsignado ? selAsignado.value : '';
            const eVal = selEstado ? selEstado.value : '';

            const filtradas = todas.filter((t) => {
                if (gVal && t.grupo !== gVal) return false;
                if (pVal && t.prioridad !== pVal) return false;
                if (aVal && t.responsable !== aVal) return false;
                if (eVal === 'COMPLETADA' && !t.completada) return false;
                if (eVal === 'PENDIENTE' && t.completada) return false;
                if (eVal === 'VENCIDA' && !t.vencida) return false;
                return true;
            });

            btnReset?.classList.toggle('d-none', !(gVal || pVal || aVal || eVal));

            const total = filtradas.length;
            const done = filtradas.filter((t) => t.completada).length;
            const pct = total > 0 ? Math.round((done / total) * 100) : 0;
            const urgentes = filtradas.filter((t) => t.prioridad === 'URGENTE').length;
            const bloqueadas = filtradas.filter((t) => t.bloqueada).length;
            const vencidas = filtradas.filter((t) => t.vencida).length;

            const setText = (id, val) => {
                const el = document.getElementById(id);
                if (el) el.textContent = String(val);
            };
            setText('stKpiTotal', total);
            setText('stKpiPct', `${pct}%`);
            setText('stKpiDone', done);
            setText('stKpiUrgent', urgentes);
            setText('stKpiBlocked', bloqueadas);
            setText('stKpiOverdue', vencidas);

            if (typeof window.Chart !== 'function') return;
            destruirGraficos();

            const esOscuro = document.documentElement.getAttribute('data-theme') === 'dark';
            const colorTexto = esOscuro ? '#CBD5E1' : '#475569';
            const colorGrid = esOscuro ? 'rgba(148, 163, 184, 0.14)' : 'rgba(15, 23, 42, 0.08)';

            const mapaFases = new Map();
            filtradas.forEach((t) => mapaFases.set(t.fase, (mapaFases.get(t.fase) || 0) + 1));
            const ctxPhases = document.getElementById('sbChartPhases');
            if (ctxPhases) {
                charts.phases = new window.Chart(ctxPhases, {
                    type: 'doughnut',
                    data: {
                        labels: Array.from(mapaFases.keys()),
                        datasets: [{
                            data: Array.from(mapaFases.values()),
                            backgroundColor: ['#4385C6', '#1A5296', '#F59E0B', '#10B981', '#0EA5E9', '#95CAF5'],
                            borderWidth: 0
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        cutout: '64%',
                        plugins: { legend: { position: 'bottom', labels: { color: colorTexto, boxWidth: 10, padding: 12 } } }
                    }
                });
            }

            const ordenPrio = ['URGENTE', 'ALTA', 'MEDIA', 'BAJA'];
            const datosPrio = ordenPrio.map((p) => filtradas.filter((t) => t.prioridad === p).length);
            const ctxPrio = document.getElementById('sbChartPriorities');
            if (ctxPrio) {
                charts.priorities = new window.Chart(ctxPrio, {
                    type: 'bar',
                    data: {
                        labels: ordenPrio,
                        datasets: [{
                            label: 'Tareas',
                            data: datosPrio,
                            backgroundColor: ['#EF4444', '#EA580C', '#F59E0B', '#0EA5E9'],
                            borderRadius: 8,
                            maxBarThickness: 38
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: { legend: { display: false } },
                        scales: {
                            x: { ticks: { color: colorTexto }, grid: { display: false } },
                            y: { beginAtZero: true, ticks: { stepSize: 1, color: colorTexto }, grid: { color: colorGrid } }
                        }
                    }
                });
            }

            const mapaResp = new Map();
            filtradas.forEach((t) => {
                const entry = mapaResp.get(t.responsable) || { done: 0, active: 0 };
                if (t.completada) entry.done += 1;
                else entry.active += 1;
                mapaResp.set(t.responsable, entry);
            });
            const labelsResp = Array.from(mapaResp.keys());
            const ctxResp = document.getElementById('sbChartAssignees');
            if (ctxResp) {
                charts.assignees = new window.Chart(ctxResp, {
                    type: 'bar',
                    data: {
                        labels: labelsResp,
                        datasets: [
                            { label: 'Completadas', data: labelsResp.map((r) => mapaResp.get(r).done), backgroundColor: '#10B981', borderRadius: 6 },
                            { label: 'Activas', data: labelsResp.map((r) => mapaResp.get(r).active), backgroundColor: '#4385C6', borderRadius: 6 }
                        ]
                    },
                    options: {
                        indexAxis: 'y',
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: { legend: { position: 'bottom', labels: { color: colorTexto, boxWidth: 10 } } },
                        scales: {
                            x: { stacked: true, beginAtZero: true, ticks: { stepSize: 1, color: colorTexto }, grid: { color: colorGrid } },
                            y: { stacked: true, ticks: { color: colorTexto }, grid: { display: false } }
                        }
                    }
                });
            }

            const mapaGrupos = new Map();
            filtradas.forEach((t) => {
                const entry = mapaGrupos.get(t.grupo) || { done: 0, active: 0 };
                if (t.completada) entry.done += 1;
                else entry.active += 1;
                mapaGrupos.set(t.grupo, entry);
            });
            const labelsGrupos = Array.from(mapaGrupos.keys());
            const ctxGrupos = document.getElementById('sbChartGroups');
            if (ctxGrupos) {
                charts.groups = new window.Chart(ctxGrupos, {
                    type: 'bar',
                    data: {
                        labels: labelsGrupos,
                        datasets: [
                            { label: 'Completadas', data: labelsGrupos.map((g) => mapaGrupos.get(g).done), backgroundColor: '#1A5296', borderRadius: 6 },
                            { label: 'Pendientes', data: labelsGrupos.map((g) => mapaGrupos.get(g).active), backgroundColor: '#95CAF5', borderRadius: 6 }
                        ]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: { legend: { position: 'bottom', labels: { color: colorTexto, boxWidth: 10 } } },
                        scales: {
                            x: { stacked: true, ticks: { color: colorTexto }, grid: { display: false } },
                            y: { stacked: true, beginAtZero: true, ticks: { stepSize: 1, color: colorTexto }, grid: { color: colorGrid } }
                        }
                    }
                });
            }
        }

        modalEl.addEventListener('shown.bs.modal', () => {
            const todas = leerTareasDelTablero();
            poblarSelectOpciones(selGrupo, 'Grupo: Todos', new Set(todas.map((t) => t.grupo)));
            poblarSelectOpciones(selAsignado, 'Responsable: Todos', new Set(todas.map((t) => t.responsable)));
            renderizarEstadisticas();
        });

        modalEl.addEventListener('hidden.bs.modal', destruirGraficos);

        [selGrupo, selPrio, selAsignado, selEstado].forEach((sel) => {
            sel?.addEventListener('change', () => {
                window.BenchoSounds?.reproducir('tick');
                renderizarEstadisticas();
            });
        });

        btnReset?.addEventListener('click', () => {
            if (selGrupo) selGrupo.value = '';
            if (selPrio) selPrio.value = '';
            if (selAsignado) selAsignado.value = '';
            if (selEstado) selEstado.value = '';
            window.BenchoSounds?.reproducir('step', true);
            renderizarEstadisticas();
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        const ejecutarSeguro = (nombre, fn) => {
            try {
                fn();
            } catch (err) {
                console.error(`[SprintBuilder] Error en ${nombre}:`, err);
            }
        };

        ejecutarSeguro('logos', iniciarLogosConRespaldo);
        ejecutarSeguro('telon', iniciarTelonBencho);
        ejecutarSeguro('passwordToggle', iniciarBotonesOjoPassword);
        ejecutarSeguro('temaSonidoDock', iniciarTemaSonidoYMenuMovil);
        ejecutarSeguro('validacion', () => enlazarValidacionEnContenedor(document));
        ejecutarSeguro('authSwap', iniciarAuthCardSwap);
        ejecutarSeguro('confirmaciones', iniciarConfirmaciones);
        ejecutarSeguro('espacios', iniciarSelectorVisualEspacio);
        ejecutarSeguro('kanban', iniciarKanban);
        ejecutarSeguro('chat', iniciarChatFluido);
        ejecutarSeguro('notificaciones', iniciarNotificacionesPro);
        ejecutarSeguro('pomodoro', iniciarPomodoroDockYFocusPlus);
        ejecutarSeguro('estadisticas', iniciarEstadisticasAvanzadas);
        ejecutarSeguro('utilidades', iniciarAperturasYUtilidades);
        ejecutarSeguro('motion', () => window.BenchoMotion?.iniciar());
        ejecutarSeguro('loader', finalizarLoaderVistaPro);

        console.info(
            `[SprintBuilder] Interfaz Pro lista (${window.SprintModelos?.util?.formatearMarcaTemporal?.() || ''}).`
        );
    });
})();

