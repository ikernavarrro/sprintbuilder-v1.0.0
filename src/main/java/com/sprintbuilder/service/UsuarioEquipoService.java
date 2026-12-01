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
import com.sprintbuilder.dto.UsuarioEquipoRequestDTO;
import com.sprintbuilder.dto.UsuarioEquipoResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.UsuarioEquipoMapper;
import com.sprintbuilder.repository.EquipoRepository;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class UsuarioEquipoService {

    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipoRepository equipoRepository;
    private final NotificacionRepository notificacionRepository;
    private final UsuarioEquipoMapper usuarioEquipoMapper;

    public UsuarioEquipoService(
            UsuarioEquipoRepository usuarioEquipoRepository,
            UsuarioRepository usuarioRepository,
            EquipoRepository equipoRepository,
            NotificacionRepository notificacionRepository,
            UsuarioEquipoMapper usuarioEquipoMapper) {
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.usuarioRepository = usuarioRepository;
        this.equipoRepository = equipoRepository;
        this.notificacionRepository = notificacionRepository;
        this.usuarioEquipoMapper = usuarioEquipoMapper;
    }

    // Lista los miembros de un equipo (precargando datos de usuario con JOIN FETCH)
    @Transactional(readOnly = true)
    public List<UsuarioEquipoResponseDTO> listarMiembrosPorEquipo(Long idEquipo) {
        return usuarioEquipoMapper.toResponseDTOList(usuarioEquipoRepository.findByEquipoIdWithUsuario(idEquipo));
    }

    // Lista las pertenencias a equipos de un usuario (precargando Equipo con JOIN FETCH)
    @Transactional(readOnly = true)
    public List<UsuarioEquipoResponseDTO> listarEquiposPorUsuario(Long idUsuario) {
        return usuarioEquipoMapper.toResponseDTOList(usuarioEquipoRepository.findByUsuarioIdWithEquipo(idUsuario));
    }

    // Lista miembros de un equipo filtrados por rol
    @Transactional(readOnly = true)
    public List<UsuarioEquipoResponseDTO> listarPorEquipoYRol(Long idEquipo, RolEquipo rol) {
        return usuarioEquipoMapper.toResponseDTOList(usuarioEquipoRepository.findByEquipoIdAndRol(idEquipo, rol));
    }

    // Obtiene una pertenencia concreta por usuario y equipo
    @Transactional(readOnly = true)
    public UsuarioEquipoResponseDTO obtenerPorUsuarioYEquipo(Long idUsuario, Long idEquipo) {
        UsuarioEquipo ue = usuarioEquipoRepository.findByUsuarioIdAndEquipoId(idUsuario, idEquipo)
            .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no pertenece al equipo indicado."));
        return usuarioEquipoMapper.toResponseDTO(ue);
    }

    // Añade un usuario activo a un equipo activo y envía notificación EQUIPO
    @Transactional
    public UsuarioEquipoResponseDTO agregarMiembro(UsuarioEquipoRequestDTO dto, Long idUsuarioSolicitante) {
        validarPermisoGestorOAdmin(dto.idEquipo(), idUsuarioSolicitante);

        Usuario usuario = usuarioRepository.findById(dto.idUsuario())
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con ID: " + dto.idUsuario()));
        if (usuario.getRolSistema() != RolSistema.USUARIO) {
            throw new ReglaNegocioException("No se pueden añadir administradores ni moderadores a un equipo.");
        }
        
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new ReglaNegocioException("No se puede añadir un usuario inactivo a un equipo.");
        }

        Equipo equipo = equipoRepository.findById(dto.idEquipo())
            .orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + dto.idEquipo()));
        if (equipo.getEstado() != EstadoEquipo.ACTIVO) {
            throw new ReglaNegocioException("No se pueden añadir miembros a un equipo que no está ACTIVO.");
        }

        if (usuarioEquipoRepository.existsByUsuarioIdAndEquipoId(dto.idUsuario(), dto.idEquipo())) {
            throw new RecursoDuplicadoException("El usuario ya pertenece al equipo indicado.");
        }

        UsuarioEquipo ue = usuarioEquipoMapper.toEntity(dto);
        ue.setUsuario(usuario);
        ue.setEquipo(equipo);

        UsuarioEquipo guardado = usuarioEquipoRepository.save(ue);
        notificarEquipo(usuario, "Has sido añadido al equipo '" + equipo.getNombre() + "' con el rol " + guardado.getRol() + ".");
        return usuarioEquipoMapper.toResponseDTO(guardado);
    }

    // Cambia el rol de un miembro impidiendo degradar al último GESTOR del equipo
    @Transactional
    public UsuarioEquipoResponseDTO cambiarRol(Long idUsuarioEquipo, RolEquipo nuevoRol, Long idUsuarioSolicitante) {
        if (nuevoRol == null) {
            throw new ReglaNegocioException("El nuevo rol del miembro es obligatorio.");
        }

        UsuarioEquipo ue = usuarioEquipoRepository.findById(idUsuarioEquipo)
            .orElseThrow(() -> new RecursoNoEncontradoException("Membresía no encontrada con ID: " + idUsuarioEquipo));

        Long idEquipo = ue.getEquipo().getId();
        validarPermisoGestorOAdmin(idEquipo, idUsuarioSolicitante);

        if (ue.getRol() == RolEquipo.GESTOR && nuevoRol != RolEquipo.GESTOR) {
            long totalGestores = usuarioEquipoRepository.countByEquipoIdAndRol(idEquipo, RolEquipo.GESTOR);
            if (totalGestores <= 1) {
                throw new ReglaNegocioException("No se puede cambiar el rol del último GESTOR del equipo.");
            }
        }

        ue.setRol(nuevoRol);
        UsuarioEquipo guardado = usuarioEquipoRepository.save(ue);
        notificarEquipo(ue.getUsuario(), "Tu rol en el equipo '" + ue.getEquipo().getNombre() + "' ha cambiado a " + nuevoRol + ".");
        return usuarioEquipoMapper.toResponseDTO(guardado);
    }

    // Elimina un miembro del equipo impidiendo eliminar al último GESTOR y notifica al afectado
    @Transactional
    public void eliminarMiembro(Long idUsuario, Long idEquipo, Long idUsuarioSolicitante) {
        // Puede salir el propio usuario o expulsarlo un GESTOR/ADMIN
        if (idUsuarioSolicitante != null && !idUsuarioSolicitante.equals(idUsuario)) {
            validarPermisoGestorOAdmin(idEquipo, idUsuarioSolicitante);
        }

        UsuarioEquipo ue = usuarioEquipoRepository.findByUsuarioIdAndEquipoId(idUsuario, idEquipo)
            .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no pertenece al equipo indicado."));

        if (ue.getRol() == RolEquipo.GESTOR) {
            long totalGestores = usuarioEquipoRepository.countByEquipoIdAndRol(idEquipo, RolEquipo.GESTOR);
            if (totalGestores <= 1) {
                throw new ReglaNegocioException("No se puede eliminar al último GESTOR del equipo. Asigna antes otro GESTOR.");
            }
        }

        Usuario usuarioAfectado = ue.getUsuario();
        String nombreEquipo = ue.getEquipo().getNombre();

        usuarioEquipoRepository.delete(ue);
        if (Boolean.TRUE.equals(usuarioAfectado.getActivo())) {
            notificarEquipo(usuarioAfectado, "Has dejado de formar parte del equipo '" + nombreEquipo + "'.");
        }
    }

    private void validarPermisoGestorOAdmin(Long idEquipo, Long idUsuarioSolicitante) {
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
            throw new OperacionNoPermitidaException("Solo un GESTOR del equipo o un ADMIN puede gestionar miembros.");
        }
    }

    private void notificarEquipo(Usuario usuario, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setTipo(TipoNotificacion.EQUIPO);
        notificacion.setMensaje(mensaje);
        notificacion.setLeido(false);
        notificacionRepository.save(notificacion);
    }
}