package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.dto.MensajeRequestDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.MensajeService;
import com.sprintbuilder.service.NotificacionService;

@Controller
@RequestMapping("/equipos/{idEquipo}/chat")
public class MensajeController {

    private final MensajeService mensajeService;
    private final EquipoService equipoService;
    private final NotificacionService notificacionService;
    private final AutorizacionService autorizacionService;
    
    public MensajeController(
            MensajeService mensajeService,
            EquipoService equipoService,
            NotificacionService notificacionService,
            AutorizacionService autorizacionService) {
        this.mensajeService = mensajeService;
        this.equipoService = equipoService;
        this.notificacionService = notificacionService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping
    public String verChatEquipo(
            @PathVariable Long idEquipo,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        Long idUsuario = userDetails.getId();
        autorizacionService.validarAccesoEquipo(idEquipo, idUsuario);
        model.addAttribute("equipo", equipoService.obtenerPorId(idEquipo));
        model.addAttribute("mensajes", mensajeService.listarPorEquipoAsc(idEquipo));
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
        return "equipos/chat";
    }

    @PostMapping
    public String enviarMensaje(
            @PathVariable Long idEquipo,
            @RequestParam String texto,
            @RequestParam(required = false) Long idTareaEtiquetada,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        MensajeRequestDTO dto = new MensajeRequestDTO(
            texto,
            userDetails.getId(),
            idEquipo,
            idTareaEtiquetada
        );
        mensajeService.publicar(dto);
        redirectAttributes.addFlashAttribute("mensajeExito", "Mensaje enviado.");
        return "redirect:/equipos/" + idEquipo + "/chat";
    }

    @PostMapping("/{idMensaje}/editar")
    public String editarMensaje(
            @PathVariable Long idEquipo,
            @PathVariable Long idMensaje,
            @RequestParam String texto,
            @RequestParam(required = false) Long idTareaEtiquetada,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        mensajeService.editar(idMensaje, texto, idTareaEtiquetada, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Mensaje editado.");
        return "redirect:/equipos/" + idEquipo + "/chat";
    }

    @PostMapping("/{idMensaje}/eliminar")
    public String eliminarMensaje(
            @PathVariable Long idEquipo,
            @PathVariable Long idMensaje,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        mensajeService.eliminar(idMensaje, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Mensaje eliminado.");
        return "redirect:/equipos/" + idEquipo + "/chat";
    }
}