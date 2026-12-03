package com.sprintbuilder.controller;

import java.util.List;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;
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
    public String verMiPerfil(@AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        boolean esAdmin = userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return esAdmin ? "redirect:/usuarios?perfil=1" : "redirect:/?perfil=1";
    }

    @PostMapping("/perfil")
    public String actualizarMiPerfil(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @Valid @ModelAttribute("perfilForm") UsuarioRequestDTO dto,
            BindingResult bindingResult,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Long idUsuario = userDetails.getId();
        String destino = resolverDestinoSeguro(request, userDetails);

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Revisa los datos del perfil. Si cambias la contraseña debe tener al menos 8 caracteres.");
            return destino;
        }

        usuarioService.actualizar(idUsuario, dto, idUsuario);
        redirectAttributes.addFlashAttribute("mensajeExito", "Perfil actualizado correctamente.");
        return destino;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String listarUsuarios(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) RolSistema rol,
            Model model) {
        Long idUsuario = userDetails.getId();
        UsuarioResponseDTO usuarioActual = usuarioService.obtenerPorId(idUsuario);
        List<UsuarioResponseDTO> todos = usuarioService.listarTodos();

        List<UsuarioResponseDTO> filtrados = todos.stream()
            .filter(u -> {
                if (q != null && !q.isBlank()) {
                    String query = q.trim().toLowerCase();
                    String nombreCompleto = (u.nombre() + " " + (u.apellidos() != null ? u.apellidos() : "")).toLowerCase();
                    if (!nombreCompleto.contains(query) && !u.email().toLowerCase().contains(query)) {
                        return false;
                    }
                }
                if ("activos".equalsIgnoreCase(estado) && !Boolean.TRUE.equals(u.activo())) {
                    return false;
                }
                if ("inactivos".equalsIgnoreCase(estado) && Boolean.TRUE.equals(u.activo())) {
                    return false;
                }
                if (rol != null && u.rolSistema() != rol) {
                    return false;
                }
                return true;
            })
            .toList();

        long activos = todos.stream().filter(u -> Boolean.TRUE.equals(u.activo())).count();
        long google = todos.stream().filter(u -> u.proveedor() != Proveedor.LOCAL).count();

        model.addAttribute("usuarioActual", usuarioActual);
        model.addAttribute("perfilForm", new UsuarioRequestDTO(
            usuarioActual.email(),
            usuarioActual.googleId(),
            null,
            usuarioActual.proveedor(),
            usuarioActual.nombre(),
            usuarioActual.apellidos(),
            usuarioActual.rolSistema(),
            usuarioActual.avatarUrl()
        ));
        model.addAttribute("usuarios", filtrados);
        model.addAttribute("totalUsuarios", todos.size());
        model.addAttribute("usuariosActivos", activos);
        model.addAttribute("usuariosInactivos", todos.size() - activos);
        model.addAttribute("usuariosGoogle", google);
        model.addAttribute("rolesSistema", RolSistema.values());
        model.addAttribute("busqueda", q);
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroRol", rol);
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));

        if (!model.containsAttribute("nuevoUsuarioForm")) {
            model.addAttribute("nuevoUsuarioForm", new UsuarioRequestDTO(
                "", null, "", Proveedor.LOCAL, "", "", RolSistema.USUARIO, null
            ));
        }

        return "admin/usuarios";
    }

    @PostMapping("/crear")
    @PreAuthorize("hasRole('ADMIN')")
    public String crearUsuarioDesdeAdmin(
            @Valid @ModelAttribute("nuevoUsuarioForm") UsuarioRequestDTO dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Revisa los campos obligatorios del usuario (contraseña mínima de 8 caracteres).");
            return "redirect:/usuarios";
        }

        UsuarioRequestDTO dtoLocal = new UsuarioRequestDTO(
            dto.email(),
            null,
            dto.password(),
            Proveedor.LOCAL,
            dto.nombre(),
            dto.apellidos(),
            dto.rolSistema() != null ? dto.rolSistema() : RolSistema.USUARIO,
            dto.avatarUrl()
        );
        usuarioService.crear(dtoLocal);
        redirectAttributes.addFlashAttribute("mensajeExito", "Usuario creado correctamente.");
        return "redirect:/usuarios";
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

    private String resolverDestinoSeguro(HttpServletRequest request, SprintBuilderUserDetails userDetails) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            if (referer.contains("/usuarios")) {
                return "redirect:/usuarios";
            }
            if (referer.contains("/equipos")) {
                return "redirect:/equipos";
            }
            if (referer.contains("/workspace")) {
                return "redirect:/workspace";
            }
        }
        boolean esAdmin = userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return esAdmin ? "redirect:/usuarios" : "redirect:/";
    }
}