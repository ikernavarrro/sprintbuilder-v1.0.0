package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.dto.ComentarioRequestDTO;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.ComentarioService;
import com.sprintbuilder.service.TareaService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/tareas")
public class TareaController {

    private final TareaService tareaService;
    private final ComentarioService comentarioService;
    private final AutorizacionService autorizacionService;

    public TareaController(
            TareaService tareaService,
            ComentarioService comentarioService,
            AutorizacionService autorizacionService) {
        this.tareaService = tareaService;
        this.comentarioService = comentarioService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping("/{id}")
    public String verDetalleTarea(
            @PathVariable Long id,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTarea(id, userDetails.getId());
        return construirRedirectWorkspace(idTablero, id);
    }

    @PostMapping
    public String crearTarea(
            @Valid @ModelAttribute TareaRequestDTO dto,
            BindingResult bindingResult,
            @RequestParam Long idTablero,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTablero(idTablero, userDetails.getId());
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Revisa los campos obligatorios de la tarea.");
            return construirRedirectWorkspace(idTablero, dto.idTareaPadre());
        }
        tareaService.crear(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea creada correctamente.");
        return construirRedirectWorkspace(idTablero, dto.idTareaPadre());
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarTarea(
            @PathVariable Long id,
            @Valid @ModelAttribute TareaRequestDTO dto,
            BindingResult bindingResult,
            @RequestParam(required = false) Long idTablero,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTarea(id, userDetails.getId());
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Datos de la tarea no válidos.");
            return construirRedirectWorkspace(idTablero, id);
        }
        tareaService.actualizar(id, dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea actualizada.");
        return construirRedirectWorkspace(idTablero, id);
    }

    @PostMapping("/{id}/mover")
    public String moverTareaAFase(
            @PathVariable Long id,
            @RequestParam Long idNuevaFase,
            @RequestParam(required = false) Integer nuevoOrden,
            @RequestParam Long idTablero,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTarea(id, userDetails.getId());
        tareaService.moverAFase(id, idNuevaFase, nuevoOrden);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea movida de columna.");
        return construirRedirectWorkspace(idTablero, null);
    }

    @PostMapping("/{id}/completar")
    public String completarTarea(
            @PathVariable Long id,
            @RequestParam(required = false) Long idTablero,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTarea(id, userDetails.getId());
        tareaService.completarTarea(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea marcada como completada.");
        return construirRedirectWorkspace(idTablero, id);
    }

    @PostMapping("/{id}/reabrir")
    public String reabrirTarea(
            @PathVariable Long id,
            @RequestParam(required = false) Long idTablero,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTarea(id, userDetails.getId());
        tareaService.reabrirTarea(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea reabierta.");
        return construirRedirectWorkspace(idTablero, id);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarTarea(
            @PathVariable Long id,
            @RequestParam Long idTablero,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        autorizacionService.validarAccesoTarea(id, userDetails.getId());
        tareaService.eliminar(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea eliminada.");
        return construirRedirectWorkspace(idTablero, null);
    }

    @PostMapping("/{id}/comentarios")
    public String agregarComentario(
            @PathVariable Long id,
            @RequestParam String texto,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        ComentarioRequestDTO dto = new ComentarioRequestDTO(texto, userDetails.getId(), id);
        comentarioService.crear(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Comentario publicado.");
        return construirRedirectWorkspace(idTablero, id);
    }

    @PostMapping("/{idTarea}/comentarios/{idComentario}/editar")
    public String editarComentario(
            @PathVariable Long idTarea,
            @PathVariable Long idComentario,
            @RequestParam String texto,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        comentarioService.editar(idComentario, texto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Comentario editado.");
        return construirRedirectWorkspace(idTablero, idTarea);
    }

    @PostMapping("/{idTarea}/comentarios/{idComentario}/eliminar")
    public String eliminarComentario(
            @PathVariable Long idTarea,
            @PathVariable Long idComentario,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        comentarioService.eliminar(idComentario, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Comentario eliminado.");
        return construirRedirectWorkspace(idTablero, idTarea);
    }

    private String construirRedirectWorkspace(Long idTablero, Long idTarea) {
        StringBuilder url = new StringBuilder("redirect:/workspace");
        boolean tieneParam = false;
        if (idTablero != null) {
            url.append("?tableroId=").append(idTablero);
            tieneParam = true;
        }
        if (idTarea != null) {
            url.append(tieneParam ? "&" : "?").append("tareaId=").append(idTarea);
        }
        return url.toString();
    }
}