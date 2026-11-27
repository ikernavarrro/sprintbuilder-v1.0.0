package com.sprintbuilder.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.service.UsuarioService;

import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String mostrarLogin() {
        return "auth/login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        if (!model.containsAttribute("usuarioForm")) {
            model.addAttribute("usuarioForm", new UsuarioRequestDTO(
                "", null, "", Proveedor.LOCAL, "", "", RolSistema.USUARIO, null
            ));
        }
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("usuarioForm") UsuarioRequestDTO dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/registro";
        }

        UsuarioRequestDTO dtoSeguro = new UsuarioRequestDTO(
            dto.email(),
            null,
            dto.password(),
            Proveedor.LOCAL,
            dto.nombre(),
            dto.apellidos(),
            RolSistema.USUARIO,
            dto.avatarUrl()
        );

        usuarioService.crear(dtoSeguro);
        redirectAttributes.addFlashAttribute("mensajeExito", "Cuenta creada correctamente. Ya puedes iniciar sesión.");
        return "redirect:/login";
    }
}