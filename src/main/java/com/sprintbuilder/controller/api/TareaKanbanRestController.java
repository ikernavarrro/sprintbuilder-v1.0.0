package com.sprintbuilder.controller.api;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.TareaService;

@RestController
@RequestMapping("/api/tareas")
public class TareaKanbanRestController {

    private final TareaService tareaService;
    private final AutorizacionService autorizacionService;

    public TareaKanbanRestController(
            TareaService tareaService,
            AutorizacionService autorizacionService) {
        this.tareaService = tareaService;
        this.autorizacionService = autorizacionService;
    }

    @PatchMapping("/{id}/fase")
    public ResponseEntity<?> moverTareaKanban(
            @PathVariable Long id,
            @RequestParam Long idNuevaFase,
            @RequestParam(required = false) Integer nuevoOrden,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        try {
            autorizacionService.validarAccesoTarea(id, userDetails.getId());
            TareaResponseDTO actualizada = tareaService.moverAFase(id, idNuevaFase, nuevoOrden);
            return ResponseEntity.ok(actualizada);
        } catch (OperacionNoPermitidaException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", ex.getMessage()));
        } catch (ReglaNegocioException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
        } catch (RecursoNoEncontradoException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
        }
    }
}