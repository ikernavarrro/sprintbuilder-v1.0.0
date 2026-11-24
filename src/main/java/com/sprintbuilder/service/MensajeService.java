package com.sprintbuilder.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Equipo;
import com.sprintbuilder.domain.Mensaje;
import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.domain.Tarea;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.MensajeRequestDTO;
import com.sprintbuilder.dto.MensajeResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.MensajeMapper;
import com.sprintbuilder.repository.EquipoRepository;
import com.sprintbuilder.repository.MensajeRepository;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.TableroGrupoRepository;
import com.sprintbuilder.repository.TareaRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class MensajeService {

    private static final Pattern PATRON_MENCION = Pattern.compile("@([\\w.+-]+(?:@[\\w.-]+)?)");

    private final MensajeRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipoRepository equipoRepository;
    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final TareaRepository tareaRepository;
    private final TableroGrupoRepository tableroGrupoRepository;
    private final NotificacionRepository notificacionRepository;
    private final MensajeMapper mensajeMapper;

    public MensajeService(
            MensajeRepository mensajeRepository,
            UsuarioRepository usuarioRepository,
            EquipoRepository equipoRepository,
            UsuarioEquipoRepository usuarioEquipoRepository,
            TareaRepository tareaRepository,
            TableroGrupoRepository tableroGrupoRepository,
            NotificacionRepository notificacionRepository,
            MensajeMapper mensajeMapper) {
        this.mensajeRepository = mensajeRepository;
        this.usuarioRepository = usuarioRepository;
        this.equipoRepository = equipoRepository;
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.tareaRepository = tareaRepository;
        this.tableroGrupoRepository = tableroGrupoRepository;
        this.notificacionRepository = notificacionRepository;
        this.mensajeMapper = mensajeMapper;
    }

    // Lista el chat de un equipo del más reciente al más antiguo (con autor y tarea precargados)
    @Transactional(readOnly = true)
    public List<MensajeResponseDTO> listarPorEquipoDesc(Long idEquipo) {
        return mensajeMapper.toResponseDTOList(
            mensajeRepository.findByEquipoIdWithDetailsOrderByFechaPublicacionDesc(idEquipo)
        );
    }

    // Lista el chat de un equipo en orden cronológico (útil para pintar el chat de arriba abajo)
    @Transactional(readOnly = true)
    public List<MensajeResponseDTO> listarPorEquipoAsc(Long idEquipo) {
        return mensajeMapper.toResponseDTOList(mensajeRepository.findByEquipoIdOrderByFechaPublicacionAsc(idEquipo));
    }

    // Lista los mensajes que etiquetan una tarea concreta
    @Transactional(readOnly = true)
    public List<MensajeResponseDTO> listarPorTareaEtiquetada(Long idTarea) {
        return mensajeMapper.toResponseDTOList(
            mensajeRepository.findByTareaEtiquetadaIdOrderByFechaPublicacionDesc(idTarea)
        );
    }

    // Publica un mensaje validando pertenencia del autor y de la tarea etiquetada al mismo equipo
    @Transactional
    public MensajeResponseDTO publicar(MensajeRequestDTO dto) {
        Usuario autor = usuarioRepository.findById(dto.idUsuarioAutor())
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario autor no encontrado con ID: " + dto.idUsuarioAutor()));
        if (!Boolean.TRUE.equals(autor.getActivo())) {
            throw new ReglaNegocioException("Un usuario inactivo no puede enviar mensajes.");
        }

        Equipo equipo = equipoRepository.findById(dto.idEquipo())
            .orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + dto.idEquipo()));
        if (equipo.getEstado() != EstadoEquipo.ACTIVO) {
            throw new ReglaNegocioException("No se pueden enviar mensajes a un equipo que no está ACTIVO.");
        }

        if (!usuarioEquipoRepository.existsByUsuarioIdAndEquipoId(autor.getId(), equipo.getId())) {
            throw new OperacionNoPermitidaException("Solo los miembros del equipo pueden publicar mensajes en su chat.");
        }

        Tarea tareaEtiquetada = resolverYValidarTareaEnEquipo(dto.idTareaEtiquetada(), equipo.getId());

        Mensaje mensaje = mensajeMapper.toEntity(dto);
        mensaje.setTexto(dto.texto().trim());
        mensaje.setUsuarioAutor(autor);
        mensaje.setEquipo(equipo);
        mensaje.setTareaEtiquetada(tareaEtiquetada);

        Mensaje guardado = mensajeRepository.save(mensaje);

        Set<Long> notificados = notificarMencionesEnEquipo(equipo, autor, guardado.getTexto());
        if (tareaEtiquetada != null && tareaEtiquetada.getUsuarioAsignado() != null) {
            Usuario asignado = tareaEtiquetada.getUsuarioAsignado();
            if (Boolean.TRUE.equals(asignado.getActivo())
                    && !asignado.getId().equals(autor.getId())
                    && !notificados.contains(asignado.getId())) {
                notificar(asignado, TipoNotificacion.MENCION,
                    autor.getNombre() + " ha etiquetado tu tarea '" + tareaEtiquetada.getNombre()
                        + "' en el chat del equipo '" + equipo.getNombre() + "'.");
            }
        }

        return mensajeMapper.toResponseDTO(guardado);
    }

    // Edita el texto de un mensaje registrando automáticamente fechaEdicion
    @Transactional
    public MensajeResponseDTO editar(Long idMensaje, String nuevoTexto, Long idTareaEtiquetada, Long idUsuarioSolicitante) {
        if (nuevoTexto == null || nuevoTexto.isBlank()) {
            throw new ReglaNegocioException("El texto del mensaje no puede estar vacío.");
        }

        Mensaje mensaje = mensajeRepository.findById(idMensaje)
            .orElseThrow(() -> new RecursoNoEncontradoException("Mensaje no encontrado con ID: " + idMensaje));

        validarPermisoEdicion(mensaje, idUsuarioSolicitante);
        Tarea tareaEtiquetada = resolverYValidarTareaEnEquipo(idTareaEtiquetada, mensaje.getEquipo().getId());

        mensaje.setTexto(nuevoTexto.trim());
        mensaje.setTareaEtiquetada(tareaEtiquetada);
        mensaje.setFechaEdicion(LocalDateTime.now());

        return mensajeMapper.toResponseDTO(mensajeRepository.save(mensaje));
    }

    // Elimina un mensaje (autor, GESTOR del equipo o ADMIN/MODERADOR)
    @Transactional
    public void eliminar(Long idMensaje, Long idUsuarioSolicitante) {
        Mensaje mensaje = mensajeRepository.findById(idMensaje)
            .orElseThrow(() -> new RecursoNoEncontradoException("Mensaje no encontrado con ID: " + idMensaje));

        validarPermisoEliminacion(mensaje, idUsuarioSolicitante);
        mensajeRepository.delete(mensaje);
    }

    private Tarea resolverYValidarTareaEnEquipo(Long idTareaEtiquetada, Long idEquipo) {
        if (idTareaEtiquetada == null) {
            return null;
        }
        Tarea tarea = tareaRepository.findById(idTareaEtiquetada)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tarea etiquetada no encontrada con ID: " + idTareaEtiquetada));

        List<TableroGrupo> relaciones = tableroGrupoRepository.findByGrupoTareaId(tarea.getGrupoTarea().getId());
        boolean perteneceAlEquipo = relaciones.stream()
            .anyMatch(tg -> tg.getTablero().getEquipo().getId().equals(idEquipo));

        if (!perteneceAlEquipo) {
            throw new ReglaNegocioException("La tarea etiquetada debe pertenecer a un tablero de este mismo equipo.");
        }
        return tarea;
    }

    private Set<Long> notificarMencionesEnEquipo(Equipo equipo, Usuario autor, String texto) {
        Set<Long> notificados = new HashSet<>();
        Matcher matcher = PATRON_MENCION.matcher(texto);
        if (!matcher.find()) {
            return notificados;
        }

        matcher.reset();
        List<UsuarioEquipo> miembros = usuarioEquipoRepository.findByEquipoIdWithUsuario(equipo.getId());
        while (matcher.find()) {
            String token = matcher.group(1).toLowerCase();
            for (UsuarioEquipo ue : miembros) {
                Usuario miembro = ue.getUsuario();
                if (!Boolean.TRUE.equals(miembro.getActivo()) || miembro.getId().equals(autor.getId())) {
                    continue;
                }
                boolean coincideEmail = miembro.getEmail().equalsIgnoreCase(token);
                boolean coincideNombre = miembro.getNombre().equalsIgnoreCase(token);
                if ((coincideEmail || coincideNombre) && notificados.add(miembro.getId())) {
                    notificar(miembro, TipoNotificacion.MENCION,
                        autor.getNombre() + " te ha mencionado en el chat del equipo '" + equipo.getNombre() + "'.");
                }
            }
        }
        return notificados;
    }

    private void validarPermisoEdicion(Mensaje mensaje, Long idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null || mensaje.getUsuarioAutor().getId().equals(idUsuarioSolicitante)) {
            return;
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario solicitante no encontrado con ID: " + idUsuarioSolicitante));
        if (solicitante.getRolSistema() != RolSistema.ADMIN && solicitante.getRolSistema() != RolSistema.MODERADOR) {
            throw new OperacionNoPermitidaException("Solo el autor o un moderador/administrador puede editar este mensaje.");
        }
    }

    private void validarPermisoEliminacion(Mensaje mensaje, Long idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null || mensaje.getUsuarioAutor().getId().equals(idUsuarioSolicitante)) {
            return;
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario solicitante no encontrado con ID: " + idUsuarioSolicitante));
        if (solicitante.getRolSistema() == RolSistema.ADMIN || solicitante.getRolSistema() == RolSistema.MODERADOR) {
            return;
        }
        boolean esGestor = usuarioEquipoRepository.findByUsuarioIdAndEquipoId(idUsuarioSolicitante, mensaje.getEquipo().getId())
            .map(ue -> ue.getRol() == RolEquipo.GESTOR)
            .orElse(false);
        if (!esGestor) {
            throw new OperacionNoPermitidaException("No tienes permisos para eliminar este mensaje.");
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