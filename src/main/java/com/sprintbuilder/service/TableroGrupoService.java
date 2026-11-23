package com.sprintbuilder.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.GrupoTarea;
import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroGrupoResponseDTO;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.TableroGrupoMapper;
import com.sprintbuilder.repository.GrupoTareaRepository;
import com.sprintbuilder.repository.TableroGrupoRepository;
import com.sprintbuilder.repository.TableroRepository;

@Service
public class TableroGrupoService {

    private final TableroGrupoRepository tableroGrupoRepository;
    private final TableroRepository tableroRepository;
    private final GrupoTareaRepository grupoTareaRepository;
    private final TableroGrupoMapper tableroGrupoMapper;

    public TableroGrupoService(
            TableroGrupoRepository tableroGrupoRepository,
            TableroRepository tableroRepository,
            GrupoTareaRepository grupoTareaRepository,
            TableroGrupoMapper tableroGrupoMapper) {
        this.tableroGrupoRepository = tableroGrupoRepository;
        this.tableroRepository = tableroRepository;
        this.grupoTareaRepository = grupoTareaRepository;
        this.tableroGrupoMapper = tableroGrupoMapper;
    }

    // Lista los grupos asignados a un tablero en orden ascendente
    @Transactional(readOnly = true)
    public List<TableroGrupoResponseDTO> listarPorTablero(Long idTablero) {
        return tableroGrupoMapper.toResponseDTOList(
            tableroGrupoRepository.findByTableroIdWithGrupoTareaOrderByOrdenAsc(idTablero)
        );
    }

    // Vincula un grupo de tareas a un tablero calculando orden automático (max + 1) si no se fuerza posición
    @Transactional
    public TableroGrupoResponseDTO asociarGrupoATablero(TableroGrupoRequestDTO dto) {
        Tablero tablero = tableroRepository.findById(dto.idTablero())
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + dto.idTablero()));
        validarTableroAbierto(tablero);

        GrupoTarea grupo = grupoTareaRepository.findById(dto.idGrupoTarea())
            .orElseThrow(() -> new RecursoNoEncontradoException("Grupo de tareas no encontrado con ID: " + dto.idGrupoTarea()));

        if (tableroGrupoRepository.existsByTableroIdAndGrupoTareaId(dto.idTablero(), dto.idGrupoTarea())) {
            throw new RecursoDuplicadoException("El grupo de tareas ya está vinculado a este tablero.");
        }

        int ordenFinal;
        if (dto.orden() == null) {
            ordenFinal = tableroGrupoRepository.findMaxOrdenByTableroId(dto.idTablero()) + 1;
        } else {
            if (tableroGrupoRepository.existsByTableroIdAndOrden(dto.idTablero(), dto.orden())) {
                throw new RecursoDuplicadoException("Ya existe un grupo ocupando la posición " + dto.orden() + " en este tablero.");
            }
            ordenFinal = dto.orden();
        }

        TableroGrupo tg = new TableroGrupo();
        tg.setTablero(tablero);
        tg.setGrupoTarea(grupo);
        tg.setOrden(ordenFinal);

        return tableroGrupoMapper.toResponseDTO(tableroGrupoRepository.save(tg));
    }

    // Reordena los grupos de un tablero de forma limpia (sin violar UNIQUE(id_tablero, orden))
    @Transactional
    public List<TableroGrupoResponseDTO> reordenarGrupos(Long idTablero, List<Long> idsGrupoEnOrden) {
        Tablero tablero = tableroRepository.findById(idTablero)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + idTablero));
        validarTableroAbierto(tablero);

        List<TableroGrupo> actuales = tableroGrupoRepository.findByTableroIdOrderByOrdenAsc(idTablero);
        if (idsGrupoEnOrden == null || idsGrupoEnOrden.size() != actuales.size()) {
            throw new ReglaNegocioException("Debes indicar todos los grupos del tablero para reordenarlos.");
        }

        // Paso 1: desplazamiento temporal fuera de rango para evitar colisiones de clave única
        int desplazamiento = tableroGrupoRepository.findMaxOrdenByTableroId(idTablero) + 1000;
        for (int i = 0; i < actuales.size(); i++) {
            actuales.get(i).setOrden(desplazamiento + i + 1);
        }
        tableroGrupoRepository.saveAllAndFlush(actuales);

        // Paso 2: asignación de posiciones definitivas 1..N
        for (int i = 0; i < idsGrupoEnOrden.size(); i++) {
            Long idGrupo = idsGrupoEnOrden.get(i);
            TableroGrupo tg = actuales.stream()
                .filter(item -> item.getGrupoTarea().getId().equals(idGrupo))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("El grupo con ID " + idGrupo + " no pertenece al tablero."));
            tg.setOrden(i + 1);
        }
        tableroGrupoRepository.saveAllAndFlush(actuales);

        return tableroGrupoMapper.toResponseDTOList(tableroGrupoRepository.findByTableroIdOrderByOrdenAsc(idTablero));
    }

    // Desvincula un grupo del tablero y compacta automáticamente el orden de los grupos restantes (1..N)
    @Transactional
    public void desvincularGrupo(Long idTablero, Long idGrupoTarea) {
        Tablero tablero = tableroRepository.findById(idTablero)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + idTablero));
        validarTableroAbierto(tablero);

        TableroGrupo tg = tableroGrupoRepository.findByTableroIdAndGrupoTareaId(idTablero, idGrupoTarea)
            .orElseThrow(() -> new RecursoNoEncontradoException("No existe vinculación entre el tablero y el grupo indicados."));

        tableroGrupoRepository.delete(tg);
        tableroGrupoRepository.flush();

        // Compactación limpia sin huecos
        List<TableroGrupo> restantes = tableroGrupoRepository.findByTableroIdOrderByOrdenAsc(idTablero);
        for (int i = 0; i < restantes.size(); i++) {
            int nuevoOrden = i + 1;
            if (!restantes.get(i).getOrden().equals(nuevoOrden)) {
                restantes.get(i).setOrden(nuevoOrden);
                tableroGrupoRepository.saveAndFlush(restantes.get(i));
            }
        }
    }

    private void validarTableroAbierto(Tablero tablero) {
        if (tablero.getEstado() == EstadoTablero.CERRADO) {
            throw new ReglaNegocioException("El tablero está CERRADO (modo solo lectura) y no admite cambios en sus grupos.");
        }
    }
}