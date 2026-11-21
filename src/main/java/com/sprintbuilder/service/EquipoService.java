package com.sprintbuilder.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Equipo;
import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.EquipoMapper;
import com.sprintbuilder.repository.EquipoRepository;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class EquipoService {

    private final EquipoRepository equipoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final NotificacionRepository notificacionRepository;
    private final EquipoMapper equipoMapper;

    public EquipoService(
            EquipoRepository equipoRepository,
            UsuarioRepository usuarioRepository,
            UsuarioEquipoRepository usuarioEquipoRepository,
            NotificacionRepository notificacionRepository,
            EquipoMapper equipoMapper) {
        this.equipoRepository = equipoRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.notificacionRepository = notificacionRepository;
        this.equipoMapper = equipoMapper;
    }

    // Lista todos los equipos del sistema
    @Transactional(readOnly = true)
    public List<EquipoResponseDTO> listarTodos() {
        return equipoMapper.toResponseDTOList(equipoRepository.findAll());
    }

    // Busca un equipo por su ID
    @Transactional(readOnly = true)
    public EquipoResponseDTO obtenerPorId(Long id) {
        return equipoMapper.toResponseDTO(buscarEntidadPorId(id));
    }

    // Lista los equipos creados por un usuario concreto
    @Transactional(readOnly = true)
    public List<EquipoResponseDTO> listarPorCreador(Long idUsuarioCreador) {
        return equipoMapper.toResponseDTOList(equipoRepository.findByUsuarioCreadorId(idUsuarioCreador));
    }

    // Lista los equipos a los que pertenece un usuario como miembro
    @Transactional(readOnly = true)
    public List<EquipoResponseDTO> listarPorMiembro(Long idUsuario) {
        return equipoMapper.toResponseDTOList(equipoRepository.findEquiposByUsuarioMiembroId(idUsuario));
    }

    // Lista los equipos de un usuario filtrados por estado
    @Transactional(readOnly = true)
    public List<EquipoResponseDTO> listarPorMiembroYEstado(Long idUsuario, EstadoEquipo estado) {
        return equipoMapper.toResponseDTOList(equipoRepository.findEquiposByUsuarioMiembroIdAndEstado(idUsuario, estado));
    }

    // Busca equipos por coincidencia parcial en el nombre
    @Transactional(readOnly = true)
    public List<EquipoResponseDTO> buscarPorNombre(String nombre) {
        return equipoMapper.toResponseDTOList(equipoRepository.findByNombreContainingIgnoreCase(nombre));
    }

    // Crea un equipo y registra automáticamente al usuario creador como GESTOR en UsuarioEquipo
    @Transactional
    public EquipoResponseDTO crear(EquipoRequestDTO dto) {
        Usuario creador = usuarioRepository.findById(dto.idUsuarioCreador())
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario creador no encontrado con ID: " + dto.idUsuarioCreador()));

        if (!Boolean.TRUE.equals(creador.getActivo())) {
            throw new ReglaNegocioException("Un usuario inactivo no puede crear equipos.");
        }

        Equipo equipo = equipoMapper.toEntity(dto);
        equipo.setNombre(dto.nombre().trim());
        equipo.setUsuarioCreador(creador);
        equipo.setEstado(dto.estado() != null ? dto.estado() : EstadoEquipo.ACTIVO);

        Equipo guardado = equipoRepository.save(equipo);

        // Alta automática del creador como miembro GESTOR del equipo
        UsuarioEquipo membresiaCreador = new UsuarioEquipo();
        membresiaCreador.setUsuario(creador);
        membresiaCreador.setEquipo(guardado);
        membresiaCreador.setRol(RolEquipo.GESTOR);
        usuarioEquipoRepository.save(membresiaCreador);

        notificar(creador, "Has creado el equipo '" + guardado.getNombre() + "' y has sido asignado como GESTOR.");
        return equipoMapper.toResponseDTO(guardado);
    }

    // Actualiza un equipo validando permisos (GESTOR del equipo o ADMIN) y notificando cambios de estado
    @Transactional
    public EquipoResponseDTO actualizar(Long id, EquipoRequestDTO dto, Long idUsuarioSolicitante) {
        Equipo equipo = buscarEntidadPorId(id);
        validarPermisoGestion(id, idUsuarioSolicitante);

        EstadoEquipo estadoAnterior = equipo.getEstado();
        equipo.setNombre(dto.nombre().trim());
        equipo.setLogoUrl(dto.logoUrl());
        if (dto.estado() != null) {
            equipo.setEstado(dto.estado());
        }

        Equipo guardado = equipoRepository.save(equipo);

        if (dto.estado() != null && dto.estado() != estadoAnterior) {
            notificarAMiembros(guardado, "El estado del equipo '" + guardado.getNombre() + "' ha cambiado a " + guardado.getEstado() + ".");
        }
        return equipoMapper.toResponseDTO(guardado);
    }

    // Cambia únicamente el estado del equipo (ACTIVO, INACTIVO, ARCHIVADO)
    @Transactional
    public EquipoResponseDTO cambiarEstado(Long id, EstadoEquipo nuevoEstado, Long idUsuarioSolicitante) {
        if (nuevoEstado == null) {
            throw new ReglaNegocioException("El nuevo estado del equipo es obligatorio.");
        }
        Equipo equipo = buscarEntidadPorId(id);
        validarPermisoGestion(id, idUsuarioSolicitante);

        if (equipo.getEstado() != nuevoEstado) {
            equipo.setEstado(nuevoEstado);
            equipo = equipoRepository.save(equipo);
            notificarAMiembros(equipo, "El estado del equipo '" + equipo.getNombre() + "' ha cambiado a " + nuevoEstado + ".");
        }
        return equipoMapper.toResponseDTO(equipo);
    }

    // Elimina un equipo (solo GESTOR o ADMIN)
    @Transactional
    public void eliminar(Long id, Long idUsuarioSolicitante) {
        Equipo equipo = buscarEntidadPorId(id);
        validarPermisoGestion(id, idUsuarioSolicitante);
        equipoRepository.delete(equipo);
    }

    private Equipo buscarEntidadPorId(Long id) {
        return equipoRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + id));
    }

    private void validarPermisoGestion(Long idEquipo, Long idUsuarioSolicitante) {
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
            throw new OperacionNoPermitidaException("Solo un GESTOR del equipo o un ADMIN puede modificar este equipo.");
        }
    }

    private void notificarAMiembros(Equipo equipo, String mensaje) {
        List<UsuarioEquipo> miembros = usuarioEquipoRepository.findByEquipoIdWithUsuario(equipo.getId());
        for (UsuarioEquipo ue : miembros) {
            if (Boolean.TRUE.equals(ue.getUsuario().getActivo())) {
                notificar(ue.getUsuario(), mensaje);
            }
        }
    }

    private void notificar(Usuario usuario, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setTipo(TipoNotificacion.EQUIPO);
        notificacion.setMensaje(mensaje);
        notificacion.setLeido(false);
        notificacionRepository.save(notificacion);
    }
}