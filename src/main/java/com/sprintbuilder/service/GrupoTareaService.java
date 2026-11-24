package com.sprintbuilder.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.GrupoTarea;
import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.GrupoTareaResponseDTO;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.GrupoTareaMapper;
import com.sprintbuilder.repository.GrupoTareaRepository;
import com.sprintbuilder.repository.TableroGrupoRepository;

@Service
public class GrupoTareaService {

    private final GrupoTareaRepository grupoTareaRepository;
    private final TableroGrupoRepository tableroGrupoRepository;
    private final GrupoTareaMapper grupoTareaMapper;

    public GrupoTareaService(
            GrupoTareaRepository grupoTareaRepository,
            TableroGrupoRepository tableroGrupoRepository,
            GrupoTareaMapper grupoTareaMapper) {
        this.grupoTareaRepository = grupoTareaRepository;
        this.tableroGrupoRepository = tableroGrupoRepository;
        this.grupoTareaMapper = grupoTareaMapper;
    }

    // Lista todos los grupos de tareas ordenados por última actualización descendente
    @Transactional(readOnly = true)
    public List<GrupoTareaResponseDTO> listarTodos() {
        return grupoTareaMapper.toResponseDTOList(grupoTareaRepository.findAllByOrderByFechaActualizacionDesc());
    }

    // Lista los grupos de tareas vinculados a un tablero ordenados por su posición
    @Transactional(readOnly = true)
    public List<GrupoTareaResponseDTO> listarPorTablero(Long idTablero) {
        return grupoTareaMapper.toResponseDTOList(grupoTareaRepository.findByTableroIdOrderByOrdenAsc(idTablero));
    }

    // Obtiene un grupo de tareas por ID
    @Transactional(readOnly = true)
    public GrupoTareaResponseDTO obtenerPorId(Long id) {
        return grupoTareaMapper.toResponseDTO(buscarEntidadPorId(id));
    }

    // Busca grupos de tareas por coincidencia parcial en el nombre
    @Transactional(readOnly = true)
    public List<GrupoTareaResponseDTO> buscarPorNombre(String nombre) {
        return grupoTareaMapper.toResponseDTOList(grupoTareaRepository.findByNombreContainingIgnoreCase(nombre));
    }

    // Crea un nuevo grupo de tareas
    @Transactional
    public GrupoTareaResponseDTO crear(GrupoTareaRequestDTO dto) {
        GrupoTarea grupo = grupoTareaMapper.toEntity(dto);
        grupo.setNombre(dto.nombre().trim());
        return grupoTareaMapper.toResponseDTO(grupoTareaRepository.save(grupo));
    }

    // Actualiza un grupo de tareas comprobando que no pertenezca a ningún tablero CERRADO
    @Transactional
    public GrupoTareaResponseDTO actualizar(Long id, GrupoTareaRequestDTO dto) {
        GrupoTarea grupo = buscarEntidadPorId(id);
        validarTablerosAbiertos(id);

        grupo.setNombre(dto.nombre().trim());
        grupo.setDescripcion(dto.descripcion());
        return grupoTareaMapper.toResponseDTO(grupoTareaRepository.save(grupo));
    }

    // Elimina un grupo de tareas comprobando que no pertenezca a ningún tablero CERRADO
    @Transactional
    public void eliminar(Long id) {
        GrupoTarea grupo = buscarEntidadPorId(id);
        validarTablerosAbiertos(id);
        grupoTareaRepository.delete(grupo);
    }

    private GrupoTarea buscarEntidadPorId(Long id) {
        return grupoTareaRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Grupo de tareas no encontrado con ID: " + id));
    }

    private void validarTablerosAbiertos(Long idGrupoTarea) {
        List<TableroGrupo> relaciones = tableroGrupoRepository.findByGrupoTareaId(idGrupoTarea);
        for (TableroGrupo tg : relaciones) {
            if (tg.getTablero().getEstado() == EstadoTablero.CERRADO) {
                throw new ReglaNegocioException("No se puede modificar el grupo porque pertenece al tablero cerrado '"
                    + tg.getTablero().getTitulo() + "'.");
            }
        }
    }
}