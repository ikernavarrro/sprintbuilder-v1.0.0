package com.sprintbuilder.controller;

import org.springframework.security.access.prepost.PreAuthorize;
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

import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.UsuarioService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final NotificacionService notificacionService;

    public UsuarioController(
            UsuarioService usuarioService,
            NotificacionService notificacionService) {
        this.usuarioService = usuarioService;
        this.notificacionService = notificacionService;
    }

    @GetMapping("/perfil")
    public String verMiPerfil(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        Long idUsuario = userDetails.getId();
        UsuarioResponseDTO usuario = usuarioService.obtenerPorId(idUsuario);

        model.addAttribute("usuario", usuario);
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
        if (!model.containsAttribute("perfilForm")) {
            model.addAttribute("perfilForm", new UsuarioRequestDTO(
                usuario.email(),
                usuario.googleId(),
                null,
                usuario.proveedor(),
                usuario.nombre(),
                usuario.apellidos(),
                usuario.rolSistema(),
                usuario.avatarUrl()
            ));
        }
        return "usuarios/perfil";
    }

    @PostMapping("/perfil")
    public String actualizarMiPerfil(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @Valid @ModelAttribute("perfilForm") UsuarioRequestDTO dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        Long idUsuario = userDetails.getId();
        if (bindingResult.hasErrors()) {
            model.addAttribute("usuario", usuarioService.obtenerPorId(idUsuario));
            model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
            return "usuarios/perfil";
        }

        usuarioService.actualizar(idUsuario, dto, idUsuario);
        redirectAttributes.addFlashAttribute("mensajeExito", "Perfil actualizado correctamente.");
        return "redirect:/usuarios/perfil";
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String listarUsuarios(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(userDetails.getId()));
        return "usuarios/lista";
    }

    @PostMapping("/{id}/desactivar")
    public String desactivarUsuario(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        usuarioService.desactivar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Usuario desactivado correctamente.");
        return id.equals(userDetails.getId()) ? "redirect:/logout" : "redirect:/usuarios";
    }

    @PostMapping("/{id}/reactivar")
    @PreAuthorize("hasRole('ADMIN')")
    public String reactivarUsuario(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        usuarioService.reactivar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Usuario reactivado correctamente.");
        return "redirect:/usuarios";
    }
}