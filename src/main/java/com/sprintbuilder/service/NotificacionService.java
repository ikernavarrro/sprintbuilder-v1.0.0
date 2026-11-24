package com.sprintbuilder.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.NotificacionRequestDTO;
import com.sprintbuilder.dto.NotificacionResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.NotificacionMapper;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class NotificacionService {

    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionMapper notificacionMapper;

    public NotificacionService(
            NotificacionRepository notificacionRepository,
            UsuarioRepository usuarioRepository,
            NotificacionMapper notificacionMapper) {
        this.notificacionRepository = notificacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionMapper = notificacionMapper;
    }

    // Lista todas las notificaciones de un usuario ordenadas de la más reciente a la más antigua
    @Transactional(readOnly = true)
    public List<NotificacionResponseDTO> listarPorUsuario(Long idUsuario) {
        return notificacionMapper.toResponseDTOList(
            notificacionRepository.findByUsuarioIdOrderByFechaNotificacionDesc(idUsuario)
        );
    }

    // Lista las notificaciones de un usuario filtrando por estado de lectura (leido = true/false)
    @Transactional(readOnly = true)
    public List<NotificacionResponseDTO> listarPorUsuarioYLeido(Long idUsuario, Boolean leido) {
        return notificacionMapper.toResponseDTOList(
            notificacionRepository.findByUsuarioIdAndLeidoOrderByFechaNotificacionDesc(idUsuario, leido)
        );
    }

    // Lista las notificaciones de un usuario filtrando por tipo (SISTEMA, TAREA_ASIGNADA, MENCION, COMENTARIO, EQUIPO, ALERTA)
    @Transactional(readOnly = true)
    public List<NotificacionResponseDTO> listarPorUsuarioYTipo(Long idUsuario, TipoNotificacion tipo) {
        return notificacionMapper.toResponseDTOList(
            notificacionRepository.findByUsuarioIdAndTipoOrderByFechaNotificacionDesc(idUsuario, tipo)
        );
    }

    // Cuenta cuántas notificaciones sin leer tiene el usuario (para el indicador de la barra superior)
    @Transactional(readOnly = true)
    public long contarNoLeidas(Long idUsuario) {
        return notificacionRepository.countByUsuarioIdAndLeidoFalse(idUsuario);
    }

    // Crea y persiste una notificación para un usuario activo
    @Transactional
    public NotificacionResponseDTO crear(NotificacionRequestDTO dto) {
        Usuario destinatario = usuarioRepository.findById(dto.idUsuario())
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario destinatario no encontrado con ID: " + dto.idUsuario()));

        if (!Boolean.TRUE.equals(destinatario.getActivo())) {
            throw new ReglaNegocioException("No se pueden enviar notificaciones a un usuario inactivo.");
        }

        Notificacion notificacion = notificacionMapper.toEntity(dto);
        notificacion.setMensaje(dto.mensaje().trim());
        notificacion.setUsuario(destinatario);

        return notificacionMapper.toResponseDTO(notificacionRepository.save(notificacion));
    }

    // Marca una notificación concreta como leída verificando que pertenezca al usuario solicitante
    @Transactional
    public NotificacionResponseDTO marcarComoLeida(Long idNotificacion, Long idUsuarioSolicitante) {
        Notificacion notificacion = notificacionRepository.findById(idNotificacion)
            .orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada con ID: " + idNotificacion));

        if (idUsuarioSolicitante != null && !notificacion.getUsuario().getId().equals(idUsuarioSolicitante)) {
            throw new OperacionNoPermitidaException("No puedes modificar notificaciones de otro usuario.");
        }

        notificacion.setLeido(true);
        return notificacionMapper.toResponseDTO(notificacionRepository.save(notificacion));
    }

    // Marca masivamente como leídas todas las notificaciones pendientes de un usuario
    @Transactional
    public int marcarTodasComoLeidas(Long idUsuario) {
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new RecursoNoEncontradoException("Usuario no encontrado con ID: " + idUsuario);
        }
        return notificacionRepository.marcarTodasComoLeidasPorUsuario(idUsuario);
    }

    // Elimina una notificación verificando pertenencia al usuario
    @Transactional
    public void eliminar(Long idNotificacion, Long idUsuarioSolicitante) {
        Notificacion notificacion = notificacionRepository.findById(idNotificacion)
            .orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada con ID: " + idNotificacion));

        if (idUsuarioSolicitante != null && !notificacion.getUsuario().getId().equals(idUsuarioSolicitante)) {
            throw new OperacionNoPermitidaException("No puedes eliminar notificaciones de otro usuario.");
        }

        notificacionRepository.delete(notificacion);
    }
}