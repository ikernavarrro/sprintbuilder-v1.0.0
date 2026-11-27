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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.dto.FaseRequestDTO;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.FaseService;
import com.sprintbuilder.service.NotificacionService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/fases")
public class FaseController {

    private final FaseService faseService;
    private final NotificacionService notificacionService;

    public FaseController(
            FaseService faseService,
            NotificacionService notificacionService) {
        this.faseService = faseService;
        this.notificacionService = notificacionService;
    }

    @GetMapping
    public String listarFases(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        model.addAttribute("fases", faseService.listarTodas());
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(userDetails.getId()));
        if (!model.containsAttribute("faseForm")) {
            model.addAttribute("faseForm", new FaseRequestDTO(""));
        }
        return "fases/lista";
    }

    @PostMapping
    public String crearFase(
            @Valid @ModelAttribute("faseForm") FaseRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("fases", faseService.listarTodas());
            model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(userDetails.getId()));
            return "fases/lista";
        }
        faseService.crear(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Fase '" + dto.nombre().trim() + "' creada.");
        return "redirect:/fases";
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarFase(
            @PathVariable Long id,
            @Valid @ModelAttribute FaseRequestDTO dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "El nombre de la fase no es válido.");
            return "redirect:/fases";
        }
        faseService.actualizar(id, dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Fase actualizada.");
        return "redirect:/fases";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarFase(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        faseService.eliminar(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Fase eliminada.");
        return "redirect:/fases";
    }
}
