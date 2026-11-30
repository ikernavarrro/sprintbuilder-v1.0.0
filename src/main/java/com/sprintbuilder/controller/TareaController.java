package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.domain.enums.Prioridad;
import com.sprintbuilder.dto.ComentarioRequestDTO;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.ComentarioService;
import com.sprintbuilder.service.FaseService;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.TareaService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/tareas")
public class TareaController {

    private final TareaService tareaService;
    private final ComentarioService comentarioService;
    private final FaseService faseService;
    private final NotificacionService notificacionService;
    private final AutorizacionService autorizacionService;

    public TareaController(
            TareaService tareaService,
            ComentarioService comentarioService,
            FaseService faseService,
            NotificacionService notificacionService,
            AutorizacionService autorizacionService) {
        this.tareaService = tareaService;
        this.comentarioService = comentarioService;
        this.faseService = faseService;
        this.notificacionService = notificacionService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping("/{id}")
    public String verDetalleTarea(
            @PathVariable Long id,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        Long idUsuario = userDetails.getId();
        TareaResponseDTO tarea = tareaService.obtenerPorId(id);
        autorizacionService.validarAccesoTarea(id, idUsuario);
        
        model.addAttribute("tarea", tarea);
        model.addAttribute("idTablero", idTablero);
        model.addAttribute("subtareas", tareaService.listarSubtareas(id));
        model.addAttribute("comentarios", comentarioService.listarPorTarea(id));
        model.addAttribute("fases", idTablero != null ? faseService.listarPorTablero(idTablero) : faseService.listarTodas());
        model.addAttribute("prioridades", Prioridad.values());
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));

        return "tareas/detalle";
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
            return "redirect:/tableros/" + idTablero;
        }
        tareaService.crear(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea creada correctamente.");
        return "redirect:/tableros/" + idTablero;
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
            return "redirect:/tareas/" + id + (idTablero != null ? "?idTablero=" + idTablero : "");
        }
        tareaService.actualizar(id, dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Tarea actualizada.");
        return "redirect:/tareas/" + id + (idTablero != null ? "?idTablero=" + idTablero : "");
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
        return "redirect:/tableros/" + idTablero;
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
        return idTablero != null ? "redirect:/tableros/" + idTablero : "redirect:/tareas/" + id;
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
        return idTablero != null ? "redirect:/tableros/" + idTablero : "redirect:/tareas/" + id;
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
        return "redirect:/tableros/" + idTablero;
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
        return "redirect:/tareas/" + id + (idTablero != null ? "?idTablero=" + idTablero : "");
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
        return "redirect:/tareas/" + idTarea + (idTablero != null ? "?idTablero=" + idTablero : "");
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
        return "redirect:/tareas/" + idTarea + (idTablero != null ? "?idTablero=" + idTablero : "");
    }
}