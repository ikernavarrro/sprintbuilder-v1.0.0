package com.sprintbuilder.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Equipo;
import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.TablerosFases;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.TableroMapper;
import com.sprintbuilder.repository.EquipoRepository;
import com.sprintbuilder.repository.FaseRepository;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.TableroRepository;
import com.sprintbuilder.repository.TablerosFasesRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class TableroService {

    // Plantilla estándar de columnas definida en RF-06 del MVP
    private static final List<String> FASES_PLANTILLA_KANBAN = List.of(
        "Pendiente",
        "En Proceso",
        "Bloqueado",
        "Finalizado"
    );

    private final TableroRepository tableroRepository;
    private final EquipoRepository equipoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final FaseRepository faseRepository;
    private final TablerosFasesRepository tablerosFasesRepository;
    private final NotificacionRepository notificacionRepository;
    private final TableroMapper tableroMapper;

    public TableroService(
            TableroRepository tableroRepository,
            EquipoRepository equipoRepository,
            UsuarioRepository usuarioRepository,
            UsuarioEquipoRepository usuarioEquipoRepository,
            FaseRepository faseRepository,
            TablerosFasesRepository tablerosFasesRepository,
            NotificacionRepository notificacionRepository,
            TableroMapper tableroMapper) {
        this.tableroRepository = tableroRepository;
        this.equipoRepository = equipoRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.faseRepository = faseRepository;
        this.tablerosFasesRepository = tablerosFasesRepository;
        this.notificacionRepository = notificacionRepository;
        this.tableroMapper = tableroMapper;
    }

    // Lista todos los tableros de un equipo ordenados por última actualización
    @Transactional(readOnly = true)
    public List<TableroResponseDTO> listarPorEquipo(Long idEquipo) {
        return tableroMapper.toResponseDTOList(tableroRepository.findByEquipoIdOrderByFechaActualizacionDesc(idEquipo));
    }

    // Lista los tableros de un equipo filtrados por estado (ACTIVO o CERRADO)
    @Transactional(readOnly = true)
    public List<TableroResponseDTO> listarPorEquipoYEstado(Long idEquipo, EstadoTablero estado) {
        return tableroMapper.toResponseDTOList(tableroRepository.findByEquipoIdAndEstado(idEquipo, estado));
    }

    // Busca un tablero por su ID
    @Transactional(readOnly = true)
    public TableroResponseDTO obtenerPorId(Long id) {
        return tableroMapper.toResponseDTO(buscarEntidadPorId(id));
    }

    // Busca tableros por coincidencia parcial en el título
    @Transactional(readOnly = true)
    public List<TableroResponseDTO> buscarPorTitulo(String titulo) {
        return tableroMapper.toResponseDTOList(tableroRepository.findByTituloContainingIgnoreCase(titulo));
    }

    // Opción 1: Crea un tablero vacío desde cero (sin fases iniciales)
    @Transactional
    public TableroResponseDTO crearDesdeCero(TableroRequestDTO dto, Long idUsuarioSolicitante) {
        Tablero guardado = crearTableroBase(dto, idUsuarioSolicitante);
        return tableroMapper.toResponseDTO(guardado);
    }

    // Opción 2: Crea un tablero precargando la plantilla Kanban (Pendiente, En Proceso, Bloqueado, Finalizado)
    @Transactional
    public TableroResponseDTO crearConPlantilla(TableroRequestDTO dto, Long idUsuarioSolicitante) {
        Tablero guardado = crearTableroBase(dto, idUsuarioSolicitante);

        int orden = 1;
        for (String nombreFase : FASES_PLANTILLA_KANBAN) {
            Fase fase = faseRepository.findByNombreIgnoreCase(nombreFase)
                .orElseGet(() -> {
                    Fase nueva = new Fase();
                    nueva.setNombre(nombreFase);
                    return faseRepository.save(nueva);
                });

            TablerosFases tf = new TablerosFases();
            tf.setTablero(guardado);
            tf.setFase(fase);
            tf.setLimiteWip(null);
            tf.setOrden(orden++);
            tablerosFasesRepository.save(tf);
        }

        return tableroMapper.toResponseDTO(guardado);
    }

    // Actualiza datos del tablero bloqueando la edición si el tablero está CERRADO (solo lectura)
    @Transactional
    public TableroResponseDTO actualizar(Long id, TableroRequestDTO dto, Long idUsuarioSolicitante) {
        Tablero tablero = buscarEntidadPorId(id);
        validarPermisoMiembroGestorOAdmin(tablero.getEquipo().getId(), idUsuarioSolicitante);

        if (tablero.getEstado() == EstadoTablero.CERRADO) {
            throw new ReglaNegocioException("El tablero está CERRADO (modo solo lectura). Reábrelo antes de modificarlo.");
        }

        validarFechas(dto.fechaInicio(), dto.fechaFin());

        tablero.setTitulo(dto.titulo().trim());
        tablero.setDescripcion(dto.descripcion());
        tablero.setFechaInicio(dto.fechaInicio());
        tablero.setFechaFin(dto.fechaFin());

        return tableroMapper.toResponseDTO(tableroRepository.save(tablero));
    }

    // Cierra un tablero pasándolo a modo solo lectura y notifica al equipo
    @Transactional
    public TableroResponseDTO cerrarTablero(Long id, Long idUsuarioSolicitante) {
        Tablero tablero = buscarEntidadPorId(id);
        validarPermisoMiembroGestorOAdmin(tablero.getEquipo().getId(), idUsuarioSolicitante);

        if (tablero.getEstado() == EstadoTablero.CERRADO) {
            throw new ReglaNegocioException("El tablero ya se encuentra cerrado.");
        }

        tablero.setEstado(EstadoTablero.CERRADO);
        Tablero guardado = tableroRepository.save(tablero);
        notificarEquipo(guardado.getEquipo().getId(),
            "El tablero '" + guardado.getTitulo() + "' ha sido CERRADO (modo solo lectura).");
        return tableroMapper.toResponseDTO(guardado);
    }

    // Reabre un tablero cerrado para volver a permitir edición
    @Transactional
    public TableroResponseDTO reabrirTablero(Long id, Long idUsuarioSolicitante) {
        Tablero tablero = buscarEntidadPorId(id);
        validarPermisoMiembroGestorOAdmin(tablero.getEquipo().getId(), idUsuarioSolicitante);

        if (tablero.getEstado() == EstadoTablero.ACTIVO) {
            throw new ReglaNegocioException("El tablero ya se encuentra activo.");
        }

        tablero.setEstado(EstadoTablero.ACTIVO);
        Tablero guardado = tableroRepository.save(tablero);
        notificarEquipo(guardado.getEquipo().getId(),
            "El tablero '" + guardado.getTitulo() + "' ha sido REABIERTO.");
        return tableroMapper.toResponseDTO(guardado);
    }

    // Elimina un tablero (solo GESTOR del equipo o ADMIN)
    @Transactional
    public void eliminar(Long id, Long idUsuarioSolicitante) {
        Tablero tablero = buscarEntidadPorId(id);
        validarPermisoMiembroGestorOAdmin(tablero.getEquipo().getId(), idUsuarioSolicitante);
        tableroRepository.delete(tablero);
    }

    private Tablero crearTableroBase(TableroRequestDTO dto, Long idUsuarioSolicitante) {
        validarPermisoMiembroGestorOAdmin(dto.idEquipo(), idUsuarioSolicitante);
        validarFechas(dto.fechaInicio(), dto.fechaFin());

        Equipo equipo = equipoRepository.findById(dto.idEquipo())
            .orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + dto.idEquipo()));
        if (equipo.getEstado() != EstadoEquipo.ACTIVO) {
            throw new ReglaNegocioException("Solo se pueden crear tableros en equipos en estado ACTIVO.");
        }

        Tablero tablero = tableroMapper.toEntity(dto);
        tablero.setTitulo(dto.titulo().trim());
        tablero.setEquipo(equipo);
        tablero.setEstado(dto.estado() != null ? dto.estado() : EstadoTablero.ACTIVO);

        Tablero guardado = tableroRepository.save(tablero);
        notificarEquipo(equipo.getId(), "Se ha creado el nuevo tablero '" + guardado.getTitulo() + "' en el equipo '" + equipo.getNombre() + "'.");
        return guardado;
    }

    private Tablero buscarEntidadPorId(Long id) {
        return tableroRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + id));
    }

    private void validarFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaInicio != null && fechaFin != null && fechaFin.isBefore(fechaInicio)) {
            throw new ReglaNegocioException("La fecha de fin del tablero no puede ser anterior a la fecha de inicio.");
        }
    }

    private void validarPermisoMiembroGestorOAdmin(Long idEquipo, Long idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null) {
            return;
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario solicitante no encontrado con ID: " + idUsuarioSolicitante));
        if (solicitante.getRolSistema() == RolSistema.ADMIN) {
            return;
        }
        boolean esGestor = usuarioEquipoRepository.findByUsuarioIdAndEquipoId(idUsuarioSolicitante, idEquipo)
            .map(ue -> ue.getRol() == RolEquipo.GESTOR)
            .orElse(false);
        if (!esGestor) {
            throw new OperacionNoPermitidaException("Solo un GESTOR del equipo o un ADMIN puede gestionar tableros.");
        }
    }

    private void notificarEquipo(Long idEquipo, String mensaje) {
        List<UsuarioEquipo> miembros = usuarioEquipoRepository.findByEquipoIdWithUsuario(idEquipo);
        for (UsuarioEquipo ue : miembros) {
            if (Boolean.TRUE.equals(ue.getUsuario().getActivo())) {
                Notificacion notificacion = new Notificacion();
                notificacion.setUsuario(ue.getUsuario());
                notificacion.setTipo(TipoNotificacion.EQUIPO);
                notificacion.setMensaje(mensaje);
                notificacion.setLeido(false);
                notificacionRepository.save(notificacion);
            }
        }
    }
}