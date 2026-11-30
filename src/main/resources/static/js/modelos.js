/**
 * ==========================================================================
 * SprintBuilder — Modelos POO, Herencia y Objetos Predefinidos (ES6+)
 * - Criterio 6: let/const, throw new Error defensivos, 0 break/continue en bucles
 * - Criterio 7: Date, Math, String, RegExp, Array (Array.from/filter/map/sort), Map, Set
 * - Criterio 9: Clase padre abstracta, 2 clases hijas con super()/getters/setters/toString()
 *               y clase gestora contenedora conectada con el DOM
 * ==========================================================================
 */
(() => {
    'use strict';

    /* ----------------------------------------------------------------------
       Criterio 7: Utilidades con Date, String y RegExp
       ---------------------------------------------------------------------- */
    const REGEX_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
    const REGEX_URL = /^https?:\/\/[^\s/$.?#].[^\s]*$/i;
    const REGEX_MENCION = /@([a-zA-Z0-9._+-]+)/g;

    function formatearMarcaTemporal(fecha = new Date()) {
        const instancia = fecha instanceof Date ? fecha : new Date(fecha);
        const hh = String(instancia.getHours()).padStart(2, '0');
        const mm = String(instancia.getMinutes()).padStart(2, '0');
        const ss = String(instancia.getSeconds()).padStart(2, '0');
        return `${hh}:${mm}:${ss}`;
    }

    function limpiarTexto(texto) {
        return typeof texto === 'string' ? texto.trim().replace(/\s+/g, ' ') : '';
    }

    function validarEmail(email) {
        return REGEX_EMAIL.test(limpiarTexto(email).toLowerCase());
    }

    function validarUrlOpcional(url) {
        const limpio = limpiarTexto(url);
        return limpio.length === 0 || REGEX_URL.test(limpio);
    }

    function extraerMenciones(texto) {
        const limpio = limpiarTexto(texto);
        const coincidencias = limpio.match(REGEX_MENCION) || [];
        return Array.from(new Set(coincidencias));
    }

    /* ----------------------------------------------------------------------
       Criterio 9.1: Clase padre abstracta (no instanciable directamente)
       ---------------------------------------------------------------------- */
    class ElementoSprint {
        constructor(id, titulo, fechaCreacion = new Date()) {
            if (this.constructor === ElementoSprint) {
                throw new Error('ElementoSprint es una clase abstracta y no puede instanciarse directamente.');
            }
            this.id = id;
            this.titulo = titulo;
            this._fechaCreacion = fechaCreacion instanceof Date ? fechaCreacion : new Date(fechaCreacion);
        }

        get id() {
            return this._id;
        }

        set id(valor) {
            if (valor === null || valor === undefined || String(valor).trim() === '') {
                throw new Error('El identificador del elemento es obligatorio.');
            }
            this._id = String(valor).trim();
        }

        get titulo() {
            return this._titulo;
        }

        set titulo(valor) {
            const limpio = limpiarTexto(valor);
            if (limpio.length === 0) {
                throw new Error('El título del elemento no puede estar vacío.');
            }
            this._titulo = limpio;
        }

        get fechaCreacion() {
            return this._fechaCreacion;
        }

        get horaFormateada() {
            return formatearMarcaTemporal(this._fechaCreacion);
        }

        toString() {
            return `[#${this.id}] ${this.titulo} (${this.horaFormateada})`;
        }
    }

    /* ----------------------------------------------------------------------
       Criterio 9.2 (Hija 1): TareaKanban
       ---------------------------------------------------------------------- */
    class TareaKanban extends ElementoSprint {
        constructor(id, titulo, prioridad, faseId, grupoId, responsable, completada = false) {
            super(id, titulo, new Date());
            this.prioridad = prioridad;
            this.faseId = faseId;
            this.grupoId = grupoId;
            this.responsable = responsable;
            this.completada = completada;
        }

        get prioridad() {
            return this._prioridad;
        }

        set prioridad(valor) {
            const permitidas = new Set(['BAJA', 'MEDIA', 'ALTA', 'URGENTE']);
            const normalizada = limpiarTexto(valor || 'MEDIA').toUpperCase();
            this._prioridad = permitidas.has(normalizada) ? normalizada : 'MEDIA';
        }

        get faseId() {
            return this._faseId;
        }

        set faseId(valor) {
            this._faseId = String(valor || '');
        }

        get grupoId() {
            return this._grupoId;
        }

        set grupoId(valor) {
            this._grupoId = String(valor || '');
        }

        get responsable() {
            return this._responsable;
        }

        set responsable(valor) {
            this._responsable = limpiarTexto(valor) || 'Sin asignar';
        }

        get completada() {
            return this._completada;
        }

        set completada(valor) {
            this._completada = Boolean(valor);
        }

        get pesoPrioridad() {
            const pesos = new Map([
                ['URGENTE', 4],
                ['ALTA', 3],
                ['MEDIA', 2],
                ['BAJA', 1]
            ]);
            return pesos.get(this.prioridad) || 0;
        }

        toString() {
            return `Tarea #${this.id}: "${this.titulo}" | Prioridad: ${this.prioridad} | Responsable: ${this.responsable} | Estado: ${this.completada ? 'Completada' : 'Activa'}`;
        }
    }

    /* ----------------------------------------------------------------------
       Criterio 9.2 (Hija 2): AvisoToast (conectada al Toast Stack de Bencho)
       ---------------------------------------------------------------------- */
    class AvisoToast extends ElementoSprint {
        constructor(id, titulo, mensaje, tipo = 'info') {
            super(id, titulo, new Date());
            this.mensaje = mensaje;
            this.tipo = tipo;
        }

        get mensaje() {
            return this._mensaje;
        }

        set mensaje(valor) {
            this._mensaje = limpiarTexto(valor);
        }

        get tipo() {
            return this._tipo;
        }

        set tipo(valor) {
            const validos = new Set(['info', 'success', 'warning', 'error']);
            const normalizado = limpiarTexto(valor).toLowerCase();
            this._tipo = validos.has(normalizado) ? normalizado : 'info';
        }

        toString() {
            return `[${this.tipo.toUpperCase()} · ${this.horaFormateada}] ${this.titulo}: ${this.mensaje}`;
        }
    }

    /* ----------------------------------------------------------------------
       Criterio 9.3: Clase gestora/contenedora con Map, Set y Array sin mutar
       ---------------------------------------------------------------------- */
    class GestorSprint {
        constructor(nombre = 'SprintBuilder') {
            this._nombre = limpiarTexto(nombre) || 'SprintBuilder';
            this._elementos = [];
            this._indicePorId = new Map();
            this._gruposUnicos = new Set();
        }

        get elementos() {
            return Array.from(this._elementos);
        }

        get total() {
            return this._elementos.length;
        }

        get gruposUnicos() {
            return Array.from(this._gruposUnicos);
        }

        agregar(elemento) {
            if (!(elemento instanceof ElementoSprint)) {
                throw new Error('Solo se pueden agregar instancias derivadas de ElementoSprint.');
            }
            if (!this._indicePorId.has(elemento.id)) {
                this._elementos.push(elemento);
                this._indicePorId.set(elemento.id, elemento);
                if (elemento instanceof TareaKanban && elemento.grupoId !== '') {
                    this._gruposUnicos.add(elemento.grupoId);
                }
            }
            return this.total;
        }

        obtenerPorId(id) {
            return this._indicePorId.get(String(id)) || null;
        }

        limpiar() {
            this._elementos = [];
            this._indicePorId.clear();
            this._gruposUnicos.clear();
        }

        /**
         * Filtra y ordena tareas sin mutar el array interno (Criterio 7: Array.from/filter/sort).
         */
        filtrarTareas({ texto = '', grupoId = '', prioridad = '' } = {}) {
            const consulta = limpiarTexto(texto).toLowerCase();
            const tareas = Array.from(this._elementos).filter((el) => el instanceof TareaKanban);

            return tareas
                .filter((t) => {
                    const coincideGrupo = grupoId === '' || t.grupoId === String(grupoId);
                    const coincidePrioridad = prioridad === '' || t.prioridad === String(prioridad);
                    const coincideTexto = consulta === ''
                        || t.titulo.toLowerCase().includes(consulta)
                        || t.responsable.toLowerCase().includes(consulta);
                    return coincideGrupo && coincidePrioridad && coincideTexto;
                })
                .sort((a, b) => b.pesoPrioridad - a.pesoPrioridad);
        }

        /**
         * Calcula métricas del tablero usando Math y Map (Criterio 7).
         */
        calcularEstadisticas() {
            const tareas = Array.from(this._elementos).filter((el) => el instanceof TareaKanban);
            const total = tareas.length;
            const completadas = tareas.filter((t) => t.completada).length;
            const urgentes = tareas.filter((t) => t.prioridad === 'URGENTE' && !t.completada).length;
            const porcentaje = total > 0 ? Math.round((completadas / total) * 100) : 0;

            const conteoPorPrioridad = new Map([
                ['URGENTE', 0],
                ['ALTA', 0],
                ['MEDIA', 0],
                ['BAJA', 0]
            ]);

            tareas.forEach((t) => {
                conteoPorPrioridad.set(t.prioridad, (conteoPorPrioridad.get(t.prioridad) || 0) + 1);
            });

            return {
                total,
                completadas,
                urgentes,
                porcentaje,
                conteoPorPrioridad
            };
        }
    }

    window.SprintModelos = {
        ElementoSprint,
        TareaKanban,
        AvisoToast,
        GestorSprint,
        util: {
            formatearMarcaTemporal,
            limpiarTexto,
            validarEmail,
            validarUrlOpcional,
            extraerMenciones
        }
    };

    console.info('[SprintModelos] Jerarquía POO (ElementoSprint -> TareaKanban / AvisoToast + GestorSprint) cargada.');
})();