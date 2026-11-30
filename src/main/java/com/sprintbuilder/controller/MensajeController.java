package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.dto.MensajeRequestDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.MensajeService;

@Controller
@RequestMapping("/equipos/{idEquipo}/chat")
public class MensajeController {

    private static final String MSG_SOLO_LECTURA = "Modo solo lectura: los profesores no pueden escribir en el chat de equipos.";

    private final MensajeService mensajeService;
    private final AutorizacionService autorizacionService;

    public MensajeController(
            MensajeService mensajeService,
            AutorizacionService autorizacionService) {
        this.mensajeService = mensajeService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping
    public String verChatEquipo(
            @PathVariable Long idEquipo,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            return "redirect:/equipos/" + idEquipo;
        }
        autorizacionService.validarAccesoEquipo(idEquipo, userDetails.getId());
        return "redirect:/workspace?equipoId=" + idEquipo + "&chat=1";
    }

    @PostMapping
    public String enviarMensaje(
            @PathVariable Long idEquipo,
            @RequestParam String texto,
            @RequestParam(required = false) Long idTareaEtiquetada,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + idEquipo;
        }
        MensajeRequestDTO dto = new MensajeRequestDTO(
            texto,
            userDetails.getId(),
            idEquipo,
            idTareaEtiquetada
        );
        mensajeService.publicar(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Mensaje enviado.");
        return construirRedirectWorkspaceChat(idEquipo, idTablero);
    }

    @PostMapping("/{idMensaje}/editar")
    public String editarMensaje(
            @PathVariable Long idEquipo,
            @PathVariable Long idMensaje,
            @RequestParam String texto,
            @RequestParam(required = false) Long idTareaEtiquetada,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + idEquipo;
        }
        mensajeService.editar(idMensaje, texto, idTareaEtiquetada, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Mensaje editado.");
        return construirRedirectWorkspaceChat(idEquipo, idTablero);
    }

    @PostMapping("/{idMensaje}/eliminar")
    public String eliminarMensaje(
            @PathVariable Long idEquipo,
            @PathVariable Long idMensaje,
            @RequestParam(required = false) Long idTablero,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + idEquipo;
        }
        mensajeService.eliminar(idMensaje, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Mensaje eliminado.");
        return construirRedirectWorkspaceChat(idEquipo, idTablero);
    }

    private String construirRedirectWorkspaceChat(Long idEquipo, Long idTablero) {
        String base = "redirect:/workspace?equipoId=" + idEquipo + "&chat=1";
        return idTablero != null ? base + "&tableroId=" + idTablero : base;
    }

    private boolean esProfesor(SprintBuilderUserDetails userDetails) {
        return userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_MODERADOR".equals(a.getAuthority()));
    }
}