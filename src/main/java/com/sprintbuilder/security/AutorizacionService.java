package com.sprintbuilder.security;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.domain.Tarea;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.repository.TableroGrupoRepository;
import com.sprintbuilder.repository.TableroRepository;
import com.sprintbuilder.repository.TareaRepository;
import com.sprintbuilder.repository.UsuarioEquipoRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class AutorizacionService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioEquipoRepository usuarioEquipoRepository;
    private final TableroRepository tableroRepository;
    private final TareaRepository tareaRepository;
    private final TableroGrupoRepository tableroGrupoRepository;

    public AutorizacionService(
            UsuarioRepository usuarioRepository,
            UsuarioEquipoRepository usuarioEquipoRepository,
            TableroRepository tableroRepository,
            TareaRepository tareaRepository,
            TableroGrupoRepository tableroGrupoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioEquipoRepository = usuarioEquipoRepository;
        this.tableroRepository = tableroRepository;
        this.tareaRepository = tareaRepository;
        this.tableroGrupoRepository = tableroGrupoRepository;
    }

    @Transactional(readOnly = true)
    public void validarAccesoEquipo(Long idEquipo, Long idUsuario) {
        if (esAdmin(idUsuario)) {
            return;
        }
        if (!usuarioEquipoRepository.existsByUsuarioIdAndEquipoId(idUsuario, idEquipo)) {
            throw new OperacionNoPermitidaException("No tienes permiso para acceder a este equipo.");
        }
    }

    @Transactional(readOnly = true)
    public void validarGestionEquipo(Long idEquipo, Long idUsuario) {
        if (esAdmin(idUsuario)) {
            return;
        }
        boolean esGestor = usuarioEquipoRepository.findByUsuarioIdAndEquipoId(idUsuario, idEquipo)
            .map(ue -> ue.getRol() == RolEquipo.GESTOR)
            .orElse(false);
        if (!esGestor) {
            throw new OperacionNoPermitidaException("Solo un GESTOR del equipo o un ADMIN puede realizar esta acción.");
        }
    }

    @Transactional(readOnly = true)
    public void validarAccesoTablero(Long idTablero, Long idUsuario) {
        Tablero tablero = tableroRepository.findById(idTablero)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + idTablero));
        validarAccesoEquipo(tablero.getEquipo().getId(), idUsuario);
    }

    @Transactional(readOnly = true)
    public void validarGestionTablero(Long idTablero, Long idUsuario) {
        Tablero tablero = tableroRepository.findById(idTablero)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + idTablero));
        validarGestionEquipo(tablero.getEquipo().getId(), idUsuario);
    }

    @Transactional(readOnly = true)
    public void validarAccesoTarea(Long idTarea, Long idUsuario) {
        if (esAdmin(idUsuario)) {
            return;
        }
        Tarea tarea = tareaRepository.findById(idTarea)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tarea no encontrada con ID: " + idTarea));

        List<TableroGrupo> relaciones = tableroGrupoRepository.findByGrupoTareaId(tarea.getGrupoTarea().getId());
        if (relaciones.isEmpty()) {
            return;
        }

        boolean pertenece = relaciones.stream()
            .anyMatch(tg -> usuarioEquipoRepository.existsByUsuarioIdAndEquipoId(
                idUsuario, tg.getTablero().getEquipo().getId()));
        if (!pertenece) {
            throw new OperacionNoPermitidaException("No tienes permiso para ver o modificar tareas de este equipo.");
        }
    }

    private boolean esAdmin(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con ID: " + idUsuario));
        return usuario.getRolSistema() == RolSistema.ADMIN;
    }
}