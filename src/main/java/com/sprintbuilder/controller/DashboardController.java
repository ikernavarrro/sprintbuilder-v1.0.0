package com.sprintbuilder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.TareaService;
import com.sprintbuilder.service.UsuarioService;

@Controller
public class DashboardController {

    private final UsuarioService usuarioService;
    private final EquipoService equipoService;
    private final TareaService tareaService;
    private final NotificacionService notificacionService;

    public DashboardController(
            UsuarioService usuarioService,
            EquipoService equipoService,
            TareaService tareaService,
            NotificacionService notificacionService) {
        this.usuarioService = usuarioService;
        this.equipoService = equipoService;
        this.tareaService = tareaService;
        this.notificacionService = notificacionService;
    }

    @GetMapping({"/", "/dashboard"})
    public String mostrarDashboard(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        Long idUsuario = userDetails.getId();

        model.addAttribute("usuarioActual", usuarioService.obtenerPorId(idUsuario));
        model.addAttribute("misEquipos", equipoService.listarPorMiembro(idUsuario));
        model.addAttribute("misTareas", tareaService.listarPorUsuarioAsignado(idUsuario));
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));

        return "dashboard/index";
    }
}