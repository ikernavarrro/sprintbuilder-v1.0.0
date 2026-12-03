package com.sprintbuilder.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.dto.FaseRequestDTO;
import com.sprintbuilder.dto.FaseResponseDTO;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.FaseMapper;
import com.sprintbuilder.repository.FaseRepository;
import com.sprintbuilder.repository.TablerosFasesRepository;
import com.sprintbuilder.repository.TareaRepository;

@Service
public class FaseService {

    private final FaseRepository faseRepository;
    private final TablerosFasesRepository tablerosFasesRepository;
    private final TareaRepository tareaRepository;
    private final FaseMapper faseMapper;

    public FaseService(
            FaseRepository faseRepository,
            TablerosFasesRepository tablerosFasesRepository,
            TareaRepository tareaRepository,
            FaseMapper faseMapper) {
        this.faseRepository = faseRepository;
        this.tablerosFasesRepository = tablerosFasesRepository;
        this.tareaRepository = tareaRepository;
        this.faseMapper = faseMapper;
    }

    // Lista todas las fases registradas en el catálogo
    @Transactional(readOnly = true)
    public List<FaseResponseDTO> listarTodas() {
        return faseMapper.toResponseDTOList(faseRepository.findAll());
    }

    // Lista las fases configuradas en un tablero en su orden de columna
    @Transactional(readOnly = true)
    public List<FaseResponseDTO> listarPorTablero(Long idTablero) {
        return faseMapper.toResponseDTOList(faseRepository.findByTableroIdOrderByOrdenAsc(idTablero));
    }

    // Obtiene una fase por ID
    @Transactional(readOnly = true)
    public FaseResponseDTO obtenerPorId(Long id) {
        return faseMapper.toResponseDTO(buscarEntidadPorId(id));
    }

    // Crea una fase validando que su nombre no esté duplicado (sin distinguir mayúsculas)
    @Transactional
    public FaseResponseDTO crear(FaseRequestDTO dto) {
        String nombreLimpio = dto.nombre().trim();
        if (faseRepository.existsByNombreIgnoreCase(nombreLimpio)) {
            throw new RecursoDuplicadoException("Ya existe una fase con el nombre: " + nombreLimpio);
        }

        Fase fase = faseMapper.toEntity(dto);
        fase.setNombre(nombreLimpio);
        return faseMapper.toResponseDTO(faseRepository.save(fase));
    }

    // Renombra una fase validando unicidad frente al resto de registros
    @Transactional
    public FaseResponseDTO actualizar(Long id, FaseRequestDTO dto) {
        Fase fase = buscarEntidadPorId(id);
        String nombreLimpio = dto.nombre().trim();

        if (faseRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, id)) {
            throw new RecursoDuplicadoException("Ya existe otra fase con el nombre: " + nombreLimpio);
        }

        fase.setNombre(nombreLimpio);
        return faseMapper.toResponseDTO(faseRepository.save(fase));
    }

    // Elimina una fase solo si no está asignada a ningún tablero ni tiene tareas (ON DELETE RESTRICT)
    @Transactional
    public void eliminar(Long id) {
        Fase fase = buscarEntidadPorId(id);

        if (tablerosFasesRepository.existsByFaseId(id)) {
            throw new ReglaNegocioException("No se puede eliminar la fase porque está siendo usada en uno o más tableros.");
        }
        if (tareaRepository.existsByFaseId(id)) {
            throw new ReglaNegocioException("No se puede eliminar la fase porque tiene tareas asociadas.");
        }

        faseRepository.delete(fase);
    }

    private Fase buscarEntidadPorId(Long id) {
        return faseRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Fase no encontrada con ID: " + id));
    }
}