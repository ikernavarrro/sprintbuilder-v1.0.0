package com.sprintbuilder.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.domain.GrupoTarea;
import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.domain.TablerosFases;
import com.sprintbuilder.domain.Tarea;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.Prioridad;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.TareaMapper;
import com.sprintbuilder.repository.FaseRepository;
import com.sprintbuilder.repository.GrupoTareaRepository;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.TableroGrupoRepository;
import com.sprintbuilder.repository.TablerosFasesRepository;
import com.sprintbuilder.repository.TareaRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;
import com.sprintbuilder.repository.MensajeRepository;

@Service
public class TareaService {

    private final TareaRepository tareaRepository;
    private final GrupoTareaRepository grupoTareaRepository;
    private final FaseRepository faseRepository;
    private final UsuarioRepository usuarioRepository;
    private final TableroGrupoRepository tableroGrupoRepository;
    private final TablerosFasesRepository tablerosFasesRepository;
    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final NotificacionRepository notificacionRepository;
    private final MensajeRepository mensajeRepository;
    private final TareaMapper tareaMapper;

    public TareaService(
            TareaRepository tareaRepository,
            GrupoTareaRepository grupoTareaRepository,
            FaseRepository faseRepository,
            UsuarioRepository usuarioRepository,
            TableroGrupoRepository tableroGrupoRepository,
            TablerosFasesRepository tablerosFasesRepository,
            UsuarioEquipoRepository usuarioEquipoRepository,
            NotificacionRepository notificacionRepository,
            MensajeRepository mensajeRepository,
            TareaMapper tareaMapper) {
        this.tareaRepository = tareaRepository;
        this.grupoTareaRepository = grupoTareaRepository;
        this.faseRepository = faseRepository;
        this.usuarioRepository = usuarioRepository;
        this.tableroGrupoRepository = tableroGrupoRepository;
        this.tablerosFasesRepository = tablerosFasesRepository;
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.notificacionRepository = notificacionRepository;
        this.mensajeRepository = mensajeRepository;
        this.tareaMapper = tareaMapper;
    }

    @Transactional(readOnly = true)
    public TareaResponseDTO obtenerPorId(Long id) {
        return tareaMapper.toResponseDTO(buscarEntidadPorId(id));
    }

    @Transactional(readOnly = true)
    public List<TareaResponseDTO> listarPorTablero(Long idTablero) {
        return tareaMapper.toResponseDTOList(tareaRepository.findByTableroIdOrderByOrdenAsc(idTablero));
    }

    @Transactional(readOnly = true)
    public List<TareaResponseDTO> listarPorGrupo(Long idGrupoTarea) {
        return tareaMapper.toResponseDTOList(tareaRepository.findByGrupoTareaIdOrderByOrdenAsc(idGrupoTarea));
    }

    @Transactional(readOnly = true)
    public List<TareaResponseDTO> listarPrincipalesPorGrupo(Long idGrupoTarea) {
        return tareaMapper.toResponseDTOList(tareaRepository.findByGrupoTareaIdAndTareaPadreIsNullOrderByOrdenAsc(idGrupoTarea));
    }

    @Transactional(readOnly = true)
    public List<TareaResponseDTO> listarPorGrupoYFase(Long idGrupoTarea, Long idFase) {
        return tareaMapper.toResponseDTOList(tareaRepository.findByGrupoTareaIdAndFaseIdOrderByOrdenAsc(idGrupoTarea, idFase));
    }

    @Transactional(readOnly = true)
    public List<TareaResponseDTO> listarSubtareas(Long idTareaPadre) {
        return tareaMapper.toResponseDTOList(tareaRepository.findByTareaPadreIdOrderByOrdenAsc(idTareaPadre));
    }

    @Transactional(readOnly = true)
    public List<TareaResponseDTO> listarPorUsuarioAsignado(Long idUsuarioAsignado) {
        return tareaMapper.toResponseDTOList(tareaRepository.findByUsuarioAsignadoIdOrderByFechaLimiteAsc(idUsuarioAsignado));
    }

    @Transactional
    public TareaResponseDTO crear(TareaRequestDTO dto) {
        GrupoTarea grupo = grupoTareaRepository.findById(dto.idGrupoTarea())
            .orElseThrow(() -> new RecursoNoEncontradoException("Grupo de tareas no encontrado con ID: " + dto.idGrupoTarea()));

        List<Tablero> tablerosDelGrupo = obtenerTablerosDelGrupoYValidarAbiertos(grupo.getId());
        Tarea padre = resolverYValidarTareaPadre(null, dto.idTareaPadre(), grupo.getId());

        Fase fase = (padre != null)
            ? padre.getFase()
            : faseRepository.findById(dto.idFase())
                .orElseThrow(() -> new RecursoNoEncontradoException("Fase no encontrada con ID: " + dto.idFase()));

        validarFaseDisponibleEnTableros(tablerosDelGrupo, fase);
        validarLimiteWipParaEntrada(tablerosDelGrupo, fase);

        Usuario asignado = resolverYValidarAsignado(dto.idUsuarioAsignado(), tablerosDelGrupo);

        if (dto.fechaLimite() != null && dto.fechaLimite().isBefore(LocalDateTime.now().minusMinutes(1))) {
            throw new ReglaNegocioException("La fecha límite de la tarea no puede ser anterior a la fecha de creación.");
        }

        Tarea tarea = tareaMapper.toEntity(dto);
        tarea.setNombre(dto.nombre().trim());
        tarea.setGrupoTarea(grupo);
        tarea.setFase(fase);
        tarea.setUsuarioAsignado(asignado);
        tarea.setTareaPadre(padre);
        tarea.setOrden(dto.orden() != null
            ? dto.orden()
            : tareaRepository.findMaxOrdenByGrupoTareaIdAndFaseId(grupo.getId(), fase.getId()) + 1);

        if (esFaseFinalizada(fase)) {
            tarea.setFechaCompletada(LocalDateTime.now());
        }

        Tarea guardada = tareaRepository.save(tarea);

        if (asignado != null) {
            notificar(asignado, TipoNotificacion.TAREA_ASIGNADA,
                "Se te ha asignado la tarea '" + guardada.getNombre() + "'.");
        }
        emitirAlertasSiCorresponde(guardada, tablerosDelGrupo, fase, true);

        return tareaMapper.toResponseDTO(guardada);
    }

    @Transactional
    public TareaResponseDTO actualizar(Long id, TareaRequestDTO dto) {
        Tarea tarea = buscarEntidadPorId(id);

        Long idGrupoAnterior = tarea.getGrupoTarea().getId();
        Long idFaseAnterior = tarea.getFase().getId();
        Long idAsignadoAnterior = (tarea.getUsuarioAsignado() != null) ? tarea.getUsuarioAsignado().getId() : null;
        Prioridad prioridadAnterior = tarea.getPrioridad();

        obtenerTablerosDelGrupoYValidarAbiertos(idGrupoAnterior);

        GrupoTarea nuevoGrupo = grupoTareaRepository.findById(dto.idGrupoTarea())
            .orElseThrow(() -> new RecursoNoEncontradoException("Grupo de tareas no encontrado con ID: " + dto.idGrupoTarea()));

        List<Tablero> tablerosDestino = obtenerTablerosDelGrupoYValidarAbiertos(nuevoGrupo.getId());
        Tarea nuevoPadre = resolverYValidarTareaPadre(id, dto.idTareaPadre(), nuevoGrupo.getId());

        Fase nuevaFase = (nuevoPadre != null)
            ? nuevoPadre.getFase()
            : faseRepository.findById(dto.idFase())
                .orElseThrow(() -> new RecursoNoEncontradoException("Fase no encontrada con ID: " + dto.idFase()));

        validarFaseDisponibleEnTableros(tablerosDestino, nuevaFase);

        boolean cambiaDeFase = !idFaseAnterior.equals(nuevaFase.getId());
        boolean cambiaDeFaseOGrupo = cambiaDeFase || !idGrupoAnterior.equals(nuevoGrupo.getId());
        if (cambiaDeFaseOGrupo) {
            validarLimiteWipParaEntrada(tablerosDestino, nuevaFase);
        }

        Usuario nuevoAsignado = resolverYValidarAsignado(dto.idUsuarioAsignado(), tablerosDestino);

        if (dto.fechaLimite() != null && tarea.getFechaCreacion() != null
                && dto.fechaLimite().isBefore(tarea.getFechaCreacion())) {
            throw new ReglaNegocioException("La fecha límite no puede ser anterior a la fecha de creación de la tarea.");
        }

        tarea.setNombre(dto.nombre().trim());
        tarea.setDescripcion(dto.descripcion());
        tarea.setPrioridad(dto.prioridad());
        tarea.setFechaLimite(dto.fechaLimite());
        tarea.setGrupoTarea(nuevoGrupo);
        tarea.setFase(nuevaFase);
        tarea.setUsuarioAsignado(nuevoAsignado);
        tarea.setTareaPadre(nuevoPadre);

        if (dto.orden() != null) {
            tarea.setOrden(dto.orden());
        } else if (cambiaDeFaseOGrupo) {
            tarea.setOrden(tareaRepository.findMaxOrdenByGrupoTareaIdAndFaseId(nuevoGrupo.getId(), nuevaFase.getId()) + 1);
        }

        actualizarFechaCompletadaPorFase(tarea, nuevaFase, cambiaDeFase);
        Tarea guardada = tareaRepository.save(tarea);

        if (cambiaDeFase && nuevoPadre == null) {
            sincronizarFaseSubtareas(guardada, nuevaFase);
        }

        if (nuevoAsignado != null && !nuevoAsignado.getId().equals(idAsignadoAnterior)) {
            notificar(nuevoAsignado, TipoNotificacion.TAREA_ASIGNADA,
                "Se te ha asignado la tarea '" + guardada.getNombre() + "'.");
        }
        boolean pasaAUrgente = guardada.getPrioridad() == Prioridad.URGENTE && prioridadAnterior != Prioridad.URGENTE;
        if (cambiaDeFaseOGrupo || pasaAUrgente) {
            emitirAlertasSiCorresponde(guardada, tablerosDestino, nuevaFase, pasaAUrgente);
        }

        return tareaMapper.toResponseDTO(guardada);
    }

    @Transactional
    public TareaResponseDTO moverAFase(Long idTarea, Long idNuevaFase, Integer nuevoOrden) {
        Tarea tarea = buscarEntidadPorId(idTarea);
        List<Tablero> tableros = obtenerTablerosDelGrupoYValidarAbiertos(tarea.getGrupoTarea().getId());

        if (tarea.getTareaPadre() != null && !tarea.getTareaPadre().getFase().getId().equals(idNuevaFase)) {
            throw new ReglaNegocioException("Una subtarea debe permanecer siempre en la misma fase que su tarea padre.");
        }

        Fase nuevaFase = faseRepository.findById(idNuevaFase)
            .orElseThrow(() -> new RecursoNoEncontradoException("Fase no encontrada con ID: " + idNuevaFase));

        validarFaseDisponibleEnTableros(tableros, nuevaFase);

        boolean cambiaFase = !tarea.getFase().getId().equals(idNuevaFase);
        if (cambiaFase) {
            validarLimiteWipParaEntrada(tableros, nuevaFase);
        }

        Long idFaseAnterior = tarea.getFase().getId();
        tarea.setFase(nuevaFase);
        tarea.setOrden(nuevoOrden != null && nuevoOrden > 0
            ? nuevoOrden
            : tareaRepository.findMaxOrdenByGrupoTareaIdAndFaseId(tarea.getGrupoTarea().getId(), idNuevaFase) + 1);

        actualizarFechaCompletadaPorFase(tarea, nuevaFase, cambiaFase);
        Tarea guardada = tareaRepository.save(tarea);

        if (cambiaFase) {
            if (guardada.getTareaPadre() == null) {
                sincronizarFaseSubtareas(guardada, nuevaFase);
            }
            compactarOrdenCelda(tarea.getGrupoTarea().getId(), idFaseAnterior);
            emitirAlertasSiCorresponde(guardada, tableros, nuevaFase, false);
        }

        return tareaMapper.toResponseDTO(guardada);
    }

    @Transactional
    public TareaResponseDTO completarTarea(Long idTarea) {
        Tarea tarea = buscarEntidadPorId(idTarea);
        obtenerTablerosDelGrupoYValidarAbiertos(tarea.getGrupoTarea().getId());
        tarea.setFechaCompletada(LocalDateTime.now());
        return tareaMapper.toResponseDTO(tareaRepository.save(tarea));
    }

    @Transactional
    public TareaResponseDTO reabrirTarea(Long idTarea) {
        Tarea tarea = buscarEntidadPorId(idTarea);
        obtenerTablerosDelGrupoYValidarAbiertos(tarea.getGrupoTarea().getId());
        tarea.setFechaCompletada(null);
        return tareaMapper.toResponseDTO(tareaRepository.save(tarea));
    }

    // Elimina primero todas las subtareas dependientes para evitar fallos de clave foránea
    @Transactional
    public void eliminar(Long idTarea) {
        Tarea tarea = buscarEntidadPorId(idTarea);
        obtenerTablerosDelGrupoYValidarAbiertos(tarea.getGrupoTarea().getId());

        Long idGrupo = tarea.getGrupoTarea().getId();
        Long idFase = tarea.getFase().getId();

        eliminarConSubtareas(tarea);
        compactarOrdenCelda(idGrupo, idFase);
    }

    private void eliminarConSubtareas(Tarea tarea) {
        List<Tarea> subtareas = tareaRepository.findByTareaPadreIdOrderByOrdenAsc(tarea.getId());
        for (Tarea sub : subtareas) {
            eliminarConSubtareas(sub);
        }
        // Desvincula la tarea de cualquier mensaje del chat antes de eliminarla
        mensajeRepository.desvincularTarea(tarea.getId());
        tareaRepository.delete(tarea);
        tareaRepository.flush();
    }

    private void sincronizarFaseSubtareas(Tarea padre, Fase nuevaFase) {
        List<Tarea> subtareas = tareaRepository.findByTareaPadreIdOrderByOrdenAsc(padre.getId());
        for (Tarea sub : subtareas) {
            if (!sub.getFase().getId().equals(nuevaFase.getId())) {
                sub.setFase(nuevaFase);
                actualizarFechaCompletadaPorFase(sub, nuevaFase, true);
                tareaRepository.save(sub);
            }
        }
    }

    private Tarea buscarEntidadPorId(Long id) {
        return tareaRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tarea no encontrada con ID: " + id));
    }

    private List<Tablero> obtenerTablerosDelGrupoYValidarAbiertos(Long idGrupoTarea) {
        List<TableroGrupo> relaciones = tableroGrupoRepository.findByGrupoTareaId(idGrupoTarea);
        List<Tablero> tableros = relaciones.stream().map(TableroGrupo::getTablero).toList();
        for (Tablero tablero : tableros) {
            if (tablero.getEstado() == EstadoTablero.CERRADO) {
                throw new ReglaNegocioException("El tablero '" + tablero.getTitulo() + "' está CERRADO (modo solo lectura).");
            }
        }
        return tableros;
    }

    private void validarFaseDisponibleEnTableros(List<Tablero> tableros, Fase fase) {
        for (Tablero tablero : tableros) {
            boolean disponible = tablerosFasesRepository.existsByTableroIdAndFaseId(tablero.getId(), fase.getId());
            if (!disponible) {
                throw new ReglaNegocioException("La fase '" + fase.getNombre()
                    + "' no está configurada en el tablero '" + tablero.getTitulo() + "'.");
            }
        }
    }

    private void validarLimiteWipParaEntrada(List<Tablero> tableros, Fase fase) {
        for (Tablero tablero : tableros) {
            TablerosFases tf = tablerosFasesRepository.findByTableroIdAndFaseId(tablero.getId(), fase.getId())
                .orElseThrow(() -> new ReglaNegocioException("La fase '" + fase.getNombre() + "' no pertenece al tablero."));
            if (tf.getLimiteWip() != null) {
                long actuales = tareaRepository.countByTableroIdAndFaseId(tablero.getId(), fase.getId());
                if (actuales >= tf.getLimiteWip()) {
                    throw new ReglaNegocioException("Límite WIP superado en la fase '" + fase.getNombre()
                        + "' del tablero '" + tablero.getTitulo() + "' (máximo " + tf.getLimiteWip()
                        + " tareas). La operación no se puede realizar.");
                }
            }
        }
    }

    private Usuario resolverYValidarAsignado(Long idUsuarioAsignado, List<Tablero> tableros) {
        if (idUsuarioAsignado == null) {
            return null;
        }
        Usuario usuario = usuarioRepository.findById(idUsuarioAsignado)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario asignado no encontrado con ID: " + idUsuarioAsignado));
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new ReglaNegocioException("No se puede asignar una tarea a un usuario inactivo.");
        }
        for (Tablero tablero : tableros) {
            Long idEquipo = tablero.getEquipo().getId();
            if (!usuarioEquipoRepository.existsByUsuarioIdAndEquipoId(usuario.getId(), idEquipo)) {
                throw new ReglaNegocioException("El usuario asignado debe pertenecer al equipo '"
                    + tablero.getEquipo().getNombre() + "' del tablero.");
            }
        }
        return usuario;
    }

    private Tarea resolverYValidarTareaPadre(Long idTareaActual, Long idTareaPadre, Long idGrupoTarea) {
        if (idTareaPadre == null) {
            return null;
        }
        if (idTareaActual != null && idTareaActual.equals(idTareaPadre)) {
            throw new ReglaNegocioException("Una tarea no puede ser subtarea de sí misma.");
        }
        Tarea padre = buscarEntidadPorId(idTareaPadre);
        if (padre.getTareaPadre() != null) {
            throw new ReglaNegocioException("No se puede crear una subtarea dentro de otra subtarea.");
        }
        if (idTareaActual != null && !tareaRepository.findByTareaPadreIdOrderByOrdenAsc(idTareaActual).isEmpty()) {
            throw new ReglaNegocioException("Una tarea que ya tiene subtareas no puede convertirse en subtarea.");
        }
        if (!padre.getGrupoTarea().getId().equals(idGrupoTarea)) {
            throw new ReglaNegocioException("La tarea padre debe pertenecer al mismo grupo de tareas.");
        }
        return padre;
    }

    private void actualizarFechaCompletadaPorFase(Tarea tarea, Fase nuevaFase, boolean cambiaFase) {
        if (!cambiaFase) {
            return;
        }
        if (esFaseFinalizada(nuevaFase)) {
            if (tarea.getFechaCompletada() == null) {
                tarea.setFechaCompletada(LocalDateTime.now());
            }
        } else if (tarea.getFechaCompletada() != null) {
            tarea.setFechaCompletada(null);
        }
    }

    private boolean esFaseFinalizada(Fase fase) {
        String nombre = fase.getNombre().trim().toLowerCase();
        return nombre.equals("finalizado") || nombre.equals("completado") || nombre.equals("hecho");
    }

    private void compactarOrdenCelda(Long idGrupoTarea, Long idFase) {
        List<Tarea> tareas = tareaRepository.findByGrupoTareaIdAndFaseIdOrderByOrdenAsc(idGrupoTarea, idFase);
        for (int i = 0; i < tareas.size(); i++) {
            int nuevoOrden = i + 1;
            if (!tareas.get(i).getOrden().equals(nuevoOrden)) {
                tareas.get(i).setOrden(nuevoOrden);
                tareaRepository.save(tareas.get(i));
            }
        }
    }

    private void emitirAlertasSiCorresponde(Tarea tarea, List<Tablero> tableros, Fase fase, boolean alertaUrgente) {
        if (alertaUrgente && tarea.getPrioridad() == Prioridad.URGENTE) {
            if (tarea.getUsuarioAsignado() != null) {
                notificar(tarea.getUsuarioAsignado(), TipoNotificacion.ALERTA,
                    "La tarea '" + tarea.getNombre() + "' tiene prioridad URGENTE.");
            }
            notificarGestoresDeTableros(tableros, "Alerta: la tarea '" + tarea.getNombre() + "' ha sido marcada como URGENTE.");
        }

        if (fase.getNombre().trim().equalsIgnoreCase("Bloqueado")) {
            notificarGestoresDeTableros(tableros,
                "Bloqueo detectado: la tarea '" + tarea.getNombre() + "' ha pasado a la fase Bloqueado.");
        }

        for (Tablero tablero : tableros) {
            TablerosFases tf = tablerosFasesRepository.findByTableroIdAndFaseId(tablero.getId(), fase.getId()).orElse(null);
            if (tf != null && tf.getLimiteWip() != null) {
                long total = tareaRepository.countByTableroIdAndFaseId(tablero.getId(), fase.getId());
                if (total == tf.getLimiteWip()) {
                    notificarGestoresDeTableros(List.of(tablero),
                        "Límite WIP alcanzado (" + total + "/" + tf.getLimiteWip() + ") en la fase '"
                            + fase.getNombre() + "' del tablero '" + tablero.getTitulo() + "'.");
                }
            }
        }
    }

    private void notificarGestoresDeTableros(List<Tablero> tableros, String mensaje) {
        for (Tablero tablero : tableros) {
            List<UsuarioEquipo> gestores = usuarioEquipoRepository.findByEquipoIdAndRol(
                tablero.getEquipo().getId(), RolEquipo.GESTOR);
            for (UsuarioEquipo ue : gestores) {
                if (Boolean.TRUE.equals(ue.getUsuario().getActivo())) {
                    notificar(ue.getUsuario(), TipoNotificacion.ALERTA, mensaje);
                }
            }
        }
    }

    private void notificar(Usuario usuario, TipoNotificacion tipo, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setTipo(tipo);
        notificacion.setMensaje(mensaje);
        notificacion.setLeido(false);
        notificacionRepository.save(notificacion);
    }
}