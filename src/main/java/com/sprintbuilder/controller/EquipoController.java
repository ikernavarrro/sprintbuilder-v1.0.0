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

import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.dto.UsuarioEquipoRequestDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.UsuarioEquipoService;
import com.sprintbuilder.service.UsuarioService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/equipos")
public class EquipoController {

    private final EquipoService equipoService;
    private final UsuarioEquipoService usuarioEquipoService;
    private final UsuarioService usuarioService;
    private final TableroService tableroService;
    private final NotificacionService notificacionService;
    private final AutorizacionService autorizacionService;

    public EquipoController(
            EquipoService equipoService,
            UsuarioEquipoService usuarioEquipoService,
            UsuarioService usuarioService,
            TableroService tableroService,
            NotificacionService notificacionService,
            AutorizacionService autorizacionService) {
        this.equipoService = equipoService;
        this.usuarioEquipoService = usuarioEquipoService;
        this.usuarioService = usuarioService;
        this.tableroService = tableroService;
        this.notificacionService = notificacionService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping
    public String listarMisEquipos(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @RequestParam(required = false) String q,
            Model model) {
        Long idUsuario = userDetails.getId();
        boolean esAdmin = userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        var baseEquipos = esAdmin
            ? equipoService.listarTodos()
            : equipoService.listarPorMiembro(idUsuario);

        var equiposFiltrados = (q != null && !q.isBlank())
            ? baseEquipos.stream()
                .filter(e -> e.nombre().toLowerCase().contains(q.trim().toLowerCase()))
                .toList()
            : baseEquipos;

        model.addAttribute("equipos", equiposFiltrados);
        model.addAttribute("busqueda", q);
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
        if (!model.containsAttribute("nuevoEquipoForm")) {
            model.addAttribute("nuevoEquipoForm", new EquipoRequestDTO("", null, EstadoEquipo.ACTIVO, idUsuario));
        }
        return "equipos/lista";
    }

    @PostMapping
    public String crearEquipo(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @Valid @ModelAttribute("nuevoEquipoForm") EquipoRequestDTO dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        Long idUsuario = userDetails.getId();
        if (bindingResult.hasErrors()) {
            model.addAttribute("equipos", equipoService.listarPorMiembro(idUsuario));
            model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
            return "equipos/lista";
        }

        EquipoRequestDTO dtoConCreador = new EquipoRequestDTO(
            dto.nombre(),
            dto.logoUrl(),
            EstadoEquipo.ACTIVO,
            idUsuario
        );
        EquipoResponseDTO creado = equipoService.crear(dtoConCreador);
        redirectAttributes.addFlashAttribute("mensajeExito", "Equipo '" + creado.nombre() + "' creado correctamente.");
        return "redirect:/equipos/" + creado.id();
    }

    @GetMapping("/{id}")
    public String verDetalleEquipo(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        Long idUsuario = userDetails.getId();
        EquipoResponseDTO equipo = equipoService.obtenerPorId(id);
        autorizacionService.validarAccesoEquipo(id, idUsuario);
        model.addAttribute("equipo", equipo);
        model.addAttribute("miembros", usuarioEquipoService.listarMiembrosPorEquipo(id));
        model.addAttribute("tableros", tableroService.listarPorEquipo(id));
        model.addAttribute("usuariosDisponibles", usuarioService.listarActivos());
        model.addAttribute("rolesEquipo", RolEquipo.values());
        model.addAttribute("estadosEquipo", EstadoEquipo.values());
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));

        return "equipos/detalle";
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarEquipo(
            @PathVariable Long id,
            @Valid @ModelAttribute EquipoRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Revisa los datos del formulario del equipo.");
            return "redirect:/equipos/" + id;
        }
        equipoService.actualizar(id, dto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Equipo actualizado correctamente.");
        return "redirect:/equipos/" + id;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstadoEquipo(
            @PathVariable Long id,
            @RequestParam EstadoEquipo estado,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        equipoService.cambiarEstado(id, estado, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Estado del equipo actualizado a " + estado + ".");
        return "redirect:/equipos/" + id;
    }

    @PostMapping("/{id}/miembros")
    public String agregarMiembro(
            @PathVariable Long id,
            @RequestParam Long idUsuarioMiembro,
            @RequestParam RolEquipo rol,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        UsuarioEquipoRequestDTO dto = new UsuarioEquipoRequestDTO(idUsuarioMiembro, id, rol);
        usuarioEquipoService.agregarMiembro(dto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Miembro añadido al equipo.");
        return "redirect:/equipos/" + id;
    }

    @PostMapping("/{id}/miembros/{idUsuarioEquipo}/rol")
    public String cambiarRolMiembro(
            @PathVariable Long id,
            @PathVariable Long idUsuarioEquipo,
            @RequestParam RolEquipo rol,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        usuarioEquipoService.cambiarRol(idUsuarioEquipo, rol, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Rol del miembro actualizado.");
        return "redirect:/equipos/" + id;
    }

    @PostMapping("/{id}/miembros/{idUsuarioMiembro}/eliminar")
    public String eliminarMiembro(
            @PathVariable Long id,
            @PathVariable Long idUsuarioMiembro,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        usuarioEquipoService.eliminarMiembro(idUsuarioMiembro, id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Miembro eliminado del equipo.");
        return idUsuarioMiembro.equals(userDetails.getId()) ? "redirect:/equipos" : "redirect:/equipos/" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarEquipo(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        equipoService.eliminar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Equipo eliminado.");
        return "redirect:/equipos";
    }
}