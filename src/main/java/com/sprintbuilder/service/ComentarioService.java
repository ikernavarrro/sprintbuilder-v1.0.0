package com.sprintbuilder.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Comentario;
import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.domain.Tarea;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.ComentarioRequestDTO;
import com.sprintbuilder.dto.ComentarioResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.ComentarioMapper;
import com.sprintbuilder.repository.ComentarioRepository;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.TableroGrupoRepository;
import com.sprintbuilder.repository.TareaRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class ComentarioService {

    private static final Pattern PATRON_MENCION = Pattern.compile("@([\\w.+-]+(?:@[\\w.-]+)?)");

    private final ComentarioRepository comentarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final TareaRepository tareaRepository;
    private final TableroGrupoRepository tableroGrupoRepository;
    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final NotificacionRepository notificacionRepository;
    private final ComentarioMapper comentarioMapper;

    public ComentarioService(
            ComentarioRepository comentarioRepository,
            UsuarioRepository usuarioRepository,
            TareaRepository tareaRepository,
            TableroGrupoRepository tableroGrupoRepository,
            UsuarioEquipoRepository usuarioEquipoRepository,
            NotificacionRepository notificacionRepository,
            ComentarioMapper comentarioMapper) {
        this.comentarioRepository = comentarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.tareaRepository = tareaRepository;
        this.tableroGrupoRepository = tableroGrupoRepository;
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.notificacionRepository = notificacionRepository;
        this.comentarioMapper = comentarioMapper;
    }

    // Lista los comentarios de una tarea en orden cronológico (con autor precargado)
    @Transactional(readOnly = true)
    public List<ComentarioResponseDTO> listarPorTarea(Long idTarea) {
        return comentarioMapper.toResponseDTOList(
            comentarioRepository.findByTareaIdWithUsuarioAutorOrderByFechaPublicacionAsc(idTarea)
        );
    }

    // Lista todos los comentarios publicados por un usuario
    @Transactional(readOnly = true)
    public List<ComentarioResponseDTO> listarPorAutor(Long idUsuarioAutor) {
        return comentarioMapper.toResponseDTOList(
            comentarioRepository.findByUsuarioAutorIdOrderByFechaPublicacionDesc(idUsuarioAutor)
        );
    }

    // Cuenta cuántos comentarios tiene una tarea
    @Transactional(readOnly = true)
    public long contarPorTarea(Long idTarea) {
        return comentarioRepository.countByTareaId(idTarea);
    }

    // Publica un comentario en una tarea, genera notificación COMENTARIO al asignado y MENCION si cita con @
    @Transactional
    public ComentarioResponseDTO crear(ComentarioRequestDTO dto) {
        Usuario autor = usuarioRepository.findById(dto.idUsuarioAutor())
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario autor no encontrado con ID: " + dto.idUsuarioAutor()));
        if (!Boolean.TRUE.equals(autor.getActivo())) {
            throw new ReglaNegocioException("Un usuario inactivo no puede publicar comentarios.");
        }

        Tarea tarea = tareaRepository.findById(dto.idTarea())
            .orElseThrow(() -> new RecursoNoEncontradoException("Tarea no encontrada con ID: " + dto.idTarea()));

        List<Tablero> tableros = obtenerTablerosYValidarAbiertos(tarea);
        validarAutorPerteneceAEquipo(autor, tableros);

        Comentario comentario = comentarioMapper.toEntity(dto);
        comentario.setTexto(dto.texto().trim());
        comentario.setUsuarioAutor(autor);
        comentario.setTarea(tarea);

        Comentario guardado = comentarioRepository.save(comentario);

        Set<Long> mencionados = notificarMencionesEnComentario(tableros, tarea, autor, guardado.getTexto());
        if (tarea.getUsuarioAsignado() != null) {
            Usuario asignado = tarea.getUsuarioAsignado();
            if (Boolean.TRUE.equals(asignado.getActivo())
                    && !asignado.getId().equals(autor.getId())
                    && !mencionados.contains(asignado.getId())) {
                notificar(asignado, TipoNotificacion.COMENTARIO,
                    autor.getNombre() + " ha comentado en tu tarea '" + tarea.getNombre() + "'.");
            }
        }

        return comentarioMapper.toResponseDTO(guardado);
    }

    // Edita el texto de un comentario actualizando automáticamente fechaEdicion
    @Transactional
    public ComentarioResponseDTO editar(Long idComentario, String nuevoTexto, Long idUsuarioSolicitante) {
        if (nuevoTexto == null || nuevoTexto.isBlank()) {
            throw new ReglaNegocioException("El texto del comentario no puede estar vacío.");
        }

        Comentario comentario = comentarioRepository.findById(idComentario)
            .orElseThrow(() -> new RecursoNoEncontradoException("Comentario no encontrado con ID: " + idComentario));

        obtenerTablerosYValidarAbiertos(comentario.getTarea());
        validarPermisoEdicion(comentario, idUsuarioSolicitante);

        comentario.setTexto(nuevoTexto.trim());
        comentario.setFechaEdicion(LocalDateTime.now());

        return comentarioMapper.toResponseDTO(comentarioRepository.save(comentario));
    }

    // Elimina un comentario (autor, GESTOR del equipo o ADMIN/MODERADOR)
    @Transactional
    public void eliminar(Long idComentario, Long idUsuarioSolicitante) {
        Comentario comentario = comentarioRepository.findById(idComentario)
            .orElseThrow(() -> new RecursoNoEncontradoException("Comentario no encontrado con ID: " + idComentario));

        List<Tablero> tableros = obtenerTablerosYValidarAbiertos(comentario.getTarea());
        validarPermisoEliminacion(comentario, tableros, idUsuarioSolicitante);

        comentarioRepository.delete(comentario);
    }

    private List<Tablero> obtenerTablerosYValidarAbiertos(Tarea tarea) {
        List<TableroGrupo> relaciones = tableroGrupoRepository.findByGrupoTareaId(tarea.getGrupoTarea().getId());
        List<Tablero> tableros = relaciones.stream().map(TableroGrupo::getTablero).toList();
        for (Tablero tablero : tableros) {
            if (tablero.getEstado() == EstadoTablero.CERRADO) {
                throw new ReglaNegocioException("El tablero '" + tablero.getTitulo() + "' está CERRADO (modo solo lectura).");
            }
        }
        return tableros;
    }

    private void validarAutorPerteneceAEquipo(Usuario autor, List<Tablero> tableros) {
        if (tableros.isEmpty() || autor.getRolSistema() == RolSistema.ADMIN) {
            return;
        }
        boolean pertenece = tableros.stream()
            .anyMatch(t -> usuarioEquipoRepository.existsByUsuarioIdAndEquipoId(autor.getId(), t.getEquipo().getId()));
        if (!pertenece) {
            throw new OperacionNoPermitidaException("Solo los miembros del equipo del tablero pueden comentar en esta tarea.");
        }
    }

    private Set<Long> notificarMencionesEnComentario(List<Tablero> tableros, Tarea tarea, Usuario autor, String texto) {
        Set<Long> notificados = new HashSet<>();
        Matcher matcher = PATRON_MENCION.matcher(texto);
        if (!matcher.find()) {
            return notificados;
        }

        for (Tablero tablero : tableros) {
            matcher.reset();
            List<UsuarioEquipo> miembros = usuarioEquipoRepository.findByEquipoIdWithUsuario(tablero.getEquipo().getId());
            while (matcher.find()) {
                String token = matcher.group(1).toLowerCase();
                for (UsuarioEquipo ue : miembros) {
                    Usuario miembro = ue.getUsuario();
                    if (!Boolean.TRUE.equals(miembro.getActivo()) || miembro.getId().equals(autor.getId())) {
                        continue;
                    }
                    if ((miembro.getEmail().equalsIgnoreCase(token) || miembro.getNombre().equalsIgnoreCase(token))
                            && notificados.add(miembro.getId())) {
                        notificar(miembro, TipoNotificacion.MENCION,
                            autor.getNombre() + " te ha mencionado en un comentario de la tarea '" + tarea.getNombre() + "'.");
                    }
                }
            }
        }
        return notificados;
    }

    private void validarPermisoEdicion(Comentario comentario, Long idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null || comentario.getUsuarioAutor().getId().equals(idUsuarioSolicitante)) {
            return;
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario solicitante no encontrado con ID: " + idUsuarioSolicitante));
        if (solicitante.getRolSistema() != RolSistema.ADMIN && solicitante.getRolSistema() != RolSistema.MODERADOR) {
            throw new OperacionNoPermitidaException("Solo el autor o un moderador/administrador puede editar este comentario.");
        }
    }

    private void validarPermisoEliminacion(Comentario comentario, List<Tablero> tableros, Long idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null || comentario.getUsuarioAutor().getId().equals(idUsuarioSolicitante)) {
            return;
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario solicitante no encontrado con ID: " + idUsuarioSolicitante));
        if (solicitante.getRolSistema() == RolSistema.ADMIN || solicitante.getRolSistema() == RolSistema.MODERADOR) {
            return;
        }
        boolean esGestor = tableros.stream()
            .anyMatch(t -> usuarioEquipoRepository.findByUsuarioIdAndEquipoId(idUsuarioSolicitante, t.getEquipo().getId())
                .map(ue -> ue.getRol() == RolEquipo.GESTOR)
                .orElse(false));
        if (!esGestor) {
            throw new OperacionNoPermitidaException("No tienes permisos para eliminar este comentario.");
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