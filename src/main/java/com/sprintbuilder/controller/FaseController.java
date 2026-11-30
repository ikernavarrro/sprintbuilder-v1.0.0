package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/fases")
public class FaseController {

    private final FaseService faseService;

    public FaseController(FaseService faseService) {
        this.faseService = faseService;
    }

    @GetMapping
    public String listarFases(@AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        return esProfesor(userDetails) ? "redirect:/equipos" : "redirect:/workspace";
    }

    @PostMapping
    public String crearFase(
            @Valid @ModelAttribute("faseForm") FaseRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", "Modo solo lectura: los profesores no pueden modificar fases.");
            return "redirect:/equipos";
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "El nombre de la fase es obligatorio.");
            return redirigirAWorkspace(request);
        }
        faseService.crear(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Fase '" + dto.nombre().trim() + "' creada.");
        return redirigirAWorkspace(request);
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarFase(
            @PathVariable Long id,
            @Valid @ModelAttribute FaseRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", "Modo solo lectura: los profesores no pueden modificar fases.");
            return "redirect:/equipos";
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "El nombre de la fase no es válido.");
            return redirigirAWorkspace(request);
        }
        faseService.actualizar(id, dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Fase actualizada.");
        return redirigirAWorkspace(request);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarFase(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", "Modo solo lectura: los profesores no pueden modificar fases.");
            return "redirect:/equipos";
        }
        faseService.eliminar(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Fase eliminada.");
        return redirigirAWorkspace(request);
    }

    private String redirigirAWorkspace(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        return (referer != null && referer.contains("/workspace")) ? "redirect:" + referer : "redirect:/workspace";
    }

    private boolean esProfesor(SprintBuilderUserDetails userDetails) {
        return userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_MODERADOR".equals(a.getAuthority()));
    }
}