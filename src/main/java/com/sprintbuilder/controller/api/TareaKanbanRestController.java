package com.sprintbuilder.controller.api;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.service.TareaService;

@RestController
@RequestMapping("/api/tareas")
public class TareaKanbanRestController {

    private final TareaService tareaService;

    public TareaKanbanRestController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    // Endpoint ligero para el Drag & Drop JS del Kanban con validación estricta de límite WIP
    @PatchMapping("/{id}/fase")
    public ResponseEntity<?> moverTareaKanban(
            @PathVariable Long id,
            @RequestParam Long idNuevaFase,
            @RequestParam(required = false) Integer nuevoOrden) {
        try {
            TareaResponseDTO actualizada = tareaService.moverAFase(id, idNuevaFase, nuevoOrden);
            return ResponseEntity.ok(actualizada);
        } catch (ReglaNegocioException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
        } catch (RecursoNoEncontradoException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
        }
    }
}