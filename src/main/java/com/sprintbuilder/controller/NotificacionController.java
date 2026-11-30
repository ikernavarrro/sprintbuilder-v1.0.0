package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.NotificacionService;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @GetMapping
    public String listarNotificaciones(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @RequestParam(required = false) Boolean soloNoLeidas,
            @RequestParam(required = false) TipoNotificacion tipo) {
        String base = resolverBase(userDetails);
        StringBuilder url = new StringBuilder("redirect:").append(base).append("?notificaciones=1");
        if (soloNoLeidas != null) {
            url.append("&soloNoLeidas=").append(soloNoLeidas);
        }
        if (tipo != null) {
            url.append("&tipoNotif=").append(tipo.name());
        }
        return url.toString();
    }

    @PostMapping("/{id}/leer")
    public String marcarComoLeida(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        notificacionService.marcarComoLeida(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Notificación marcada como leída.");
        return "redirect:" + resolverBase(userDetails) + "?notificaciones=1";
    }

    @PostMapping("/leer-todas")
    public String marcarTodasComoLeidas(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        int actualizadas = notificacionService.marcarTodasComoLeidas(userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito",
            "Se han marcado " + actualizadas + " notificaciones como leídas.");
        return "redirect:" + resolverBase(userDetails) + "?notificaciones=1";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarNotificacion(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        notificacionService.eliminar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Notificación eliminada.");
        return "redirect:" + resolverBase(userDetails) + "?notificaciones=1";
    }

    private String resolverBase(SprintBuilderUserDetails userDetails) {
        boolean esAdmin = userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (esAdmin) {
            return "/usuarios";
        }
        boolean esProfesor = userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_MODERADOR".equals(a.getAuthority()));
        return esProfesor ? "/equipos" : "/workspace";
    }
}