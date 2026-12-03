package com.sprintbuilder.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.TablerosFases;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.dto.TablerosFasesRequestDTO;
import com.sprintbuilder.dto.TablerosFasesResponseDTO;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.TablerosFasesMapper;
import com.sprintbuilder.repository.FaseRepository;
import com.sprintbuilder.repository.TableroRepository;
import com.sprintbuilder.repository.TablerosFasesRepository;
import com.sprintbuilder.repository.TareaRepository;

@Service
public class TablerosFasesService {

    private final TablerosFasesRepository tablerosFasesRepository;
    private final TableroRepository tableroRepository;
    private final FaseRepository faseRepository;
    private final TareaRepository tareaRepository;
    private final TablerosFasesMapper tablerosFasesMapper;

    public TablerosFasesService(
            TablerosFasesRepository tablerosFasesRepository,
            TableroRepository tableroRepository,
            FaseRepository faseRepository,
            TareaRepository tareaRepository,
            TablerosFasesMapper tablerosFasesMapper) {
        this.tablerosFasesRepository = tablerosFasesRepository;
        this.tableroRepository = tableroRepository;
        this.faseRepository = faseRepository;
        this.tareaRepository = tareaRepository;
        this.tablerosFasesMapper = tablerosFasesMapper;
    }

    // Lista las columnas (fases + límite WIP + orden) de un tablero ordenadas ascendentemente
    @Transactional(readOnly = true)
    public List<TablerosFasesResponseDTO> listarPorTablero(Long idTablero) {
        return tablerosFasesMapper.toResponseDTOList(
            tablerosFasesRepository.findByTableroIdWithFaseOrderByOrdenAsc(idTablero)
        );
    }

    // Añade una fase como columna de un tablero validando estado abierto, unicidad y orden
    @Transactional
    public TablerosFasesResponseDTO agregarFaseATablero(TablerosFasesRequestDTO dto) {
        Tablero tablero = tableroRepository.findById(dto.idTablero())
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + dto.idTablero()));
        validarTableroAbierto(tablero);

        Fase fase = faseRepository.findById(dto.idFase())
            .orElseThrow(() -> new RecursoNoEncontradoException("Fase no encontrada con ID: " + dto.idFase()));

        if (tablerosFasesRepository.existsByTableroIdAndFaseId(dto.idTablero(), dto.idFase())) {
            throw new RecursoDuplicadoException("La fase ya está configurada en este tablero.");
        }

        if (dto.limiteWip() != null && dto.limiteWip() <= 0) {
            throw new ReglaNegocioException("El límite WIP debe ser mayor que cero.");
        }

        int ordenFinal;
        if (dto.orden() == null) {
            ordenFinal = tablerosFasesRepository.findMaxOrdenByTableroId(dto.idTablero()) + 1;
        } else {
            if (tablerosFasesRepository.existsByTableroIdAndOrden(dto.idTablero(), dto.orden())) {
                throw new RecursoDuplicadoException("Ya existe una columna ocupando el orden " + dto.orden() + " en este tablero.");
            }
            ordenFinal = dto.orden();
        }

        TablerosFases tf = new TablerosFases();
        tf.setTablero(tablero);
        tf.setFase(fase);
        tf.setLimiteWip(dto.limiteWip());
        tf.setOrden(ordenFinal);

        return tablerosFasesMapper.toResponseDTO(tablerosFasesRepository.save(tf));
    }

    // Actualiza el límite WIP de una columna comprobando que no sea menor al número actual de tareas
    @Transactional
    public TablerosFasesResponseDTO actualizarLimiteWip(Long idTableroFase, Integer nuevoLimiteWip) {
        TablerosFases tf = tablerosFasesRepository.findById(idTableroFase)
            .orElseThrow(() -> new RecursoNoEncontradoException("Configuración tablero-fase no encontrada con ID: " + idTableroFase));
        validarTableroAbierto(tf.getTablero());

        if (nuevoLimiteWip != null) {
            if (nuevoLimiteWip <= 0) {
                throw new ReglaNegocioException("El límite WIP debe ser mayor que cero.");
            }
            long tareasActuales = tareaRepository.countByTableroIdAndFaseId(tf.getTablero().getId(), tf.getFase().getId());
            if (tareasActuales > nuevoLimiteWip) {
                throw new ReglaNegocioException("No se puede establecer un límite WIP de " + nuevoLimiteWip
                    + " porque actualmente hay " + tareasActuales + " tareas en esta fase.");
            }
        }

        tf.setLimiteWip(nuevoLimiteWip);
        return tablerosFasesMapper.toResponseDTO(tablerosFasesRepository.save(tf));
    }

    // Reordena las columnas de un tablero sin provocar colisiones en UNIQUE(id_tablero, orden)
    @Transactional
    public List<TablerosFasesResponseDTO> reordenarFases(Long idTablero, List<Long> idsFaseEnOrden) {
        Tablero tablero = tableroRepository.findById(idTablero)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + idTablero));
        validarTableroAbierto(tablero);

        List<TablerosFases> actuales = tablerosFasesRepository.findByTableroIdOrderByOrdenAsc(idTablero);
        if (idsFaseEnOrden == null || idsFaseEnOrden.size() != actuales.size()) {
            throw new ReglaNegocioException("Debes enviar todas las fases del tablero para reordenarlas.");
        }

        int desplazamiento = tablerosFasesRepository.findMaxOrdenByTableroId(idTablero) + 1000;
        for (int i = 0; i < actuales.size(); i++) {
            actuales.get(i).setOrden(desplazamiento + i + 1);
        }
        tablerosFasesRepository.saveAllAndFlush(actuales);

        for (int i = 0; i < idsFaseEnOrden.size(); i++) {
            Long idFase = idsFaseEnOrden.get(i);
            TablerosFases tf = actuales.stream()
                .filter(item -> item.getFase().getId().equals(idFase))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("La fase con ID " + idFase + " no pertenece al tablero."));
            tf.setOrden(i + 1);
        }
        tablerosFasesRepository.saveAllAndFlush(actuales);

        return tablerosFasesMapper.toResponseDTOList(tablerosFasesRepository.findByTableroIdOrderByOrdenAsc(idTablero));
    }

    // Quita una fase del tablero solo si no tiene tareas activas en ella y compacta el orden (1..N)
    @Transactional
    public void quitarFaseDeTablero(Long idTablero, Long idFase) {
        Tablero tablero = tableroRepository.findById(idTablero)
            .orElseThrow(() -> new RecursoNoEncontradoException("Tablero no encontrado con ID: " + idTablero));
        validarTableroAbierto(tablero);

        TablerosFases tf = tablerosFasesRepository.findByTableroIdAndFaseId(idTablero, idFase)
            .orElseThrow(() -> new RecursoNoEncontradoException("La fase no está asociada a este tablero."));

        long tareasEnFase = tareaRepository.countByTableroIdAndFaseId(idTablero, idFase);
        if (tareasEnFase > 0) {
            throw new ReglaNegocioException("No se puede quitar la fase del tablero mientras contenga " + tareasEnFase + " tareas.");
        }

        tablerosFasesRepository.delete(tf);
        tablerosFasesRepository.flush();

        List<TablerosFases> restantes = tablerosFasesRepository.findByTableroIdOrderByOrdenAsc(idTablero);
        for (int i = 0; i < restantes.size(); i++) {
            int nuevoOrden = i + 1;
            if (!restantes.get(i).getOrden().equals(nuevoOrden)) {
                restantes.get(i).setOrden(nuevoOrden);
                tablerosFasesRepository.saveAndFlush(restantes.get(i));
            }
        }
    }

    private void validarTableroAbierto(Tablero tablero) {
        if (tablero.getEstado() == EstadoTablero.CERRADO) {
            throw new ReglaNegocioException("El tablero está CERRADO (modo solo lectura) y no admite cambios en sus fases.");
        }
    }
}