package com.sprintbuilder.controller;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.dto.FaseResponseDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.dto.UsuarioEquipoRequestDTO;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.FaseService;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.TablerosFasesService;
import com.sprintbuilder.service.TareaService;
import com.sprintbuilder.service.UsuarioEquipoService;
import com.sprintbuilder.service.UsuarioService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/equipos")
public class EquipoController {

    private static final String MSG_SOLO_LECTURA = "Modo solo lectura: los profesores solo pueden visualizar equipos.";

    private final EquipoService equipoService;
    private final UsuarioEquipoService usuarioEquipoService;
    private final UsuarioService usuarioService;
    private final TableroService tableroService;
    private final TablerosFasesService tablerosFasesService;
    private final FaseService faseService;
    private final TareaService tareaService;
    private final NotificacionService notificacionService;

    public EquipoController(
            EquipoService equipoService,
            UsuarioEquipoService usuarioEquipoService,
            UsuarioService usuarioService,
            TableroService tableroService,
            TablerosFasesService tablerosFasesService,
            FaseService faseService,
            TareaService tareaService,
            NotificacionService notificacionService) {
        this.equipoService = equipoService;
        this.usuarioEquipoService = usuarioEquipoService;
        this.usuarioService = usuarioService;
        this.tableroService = tableroService;
        this.tablerosFasesService = tablerosFasesService;
        this.faseService = faseService;
        this.tareaService = tareaService;
        this.notificacionService = notificacionService;
    }

    @GetMapping
    public String verPanelProfesor(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long equipoId,
            @RequestParam(required = false) Long tableroId,
            Model model) {
        return cargarVistaSoloLecturaProfesor(userDetails, equipoId, tableroId, q, model);
    }

    @GetMapping("/{id}")
    public String verDetalleEquipo(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long tableroId,
            Model model) {
        return cargarVistaSoloLecturaProfesor(userDetails, id, tableroId, q, model);
    }

    @PostMapping
    public String crearEquipo(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @Valid @ModelAttribute("nuevoEquipoForm") EquipoRequestDTO dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "El nombre del equipo es obligatorio.");
            return "redirect:/workspace";
        }

        Long idUsuario = userDetails.getId();
        EquipoRequestDTO dtoConCreador = new EquipoRequestDTO(
            dto.nombre(),
            dto.logoUrl(),
            EstadoEquipo.ACTIVO,
            idUsuario
        );
        EquipoResponseDTO creado = equipoService.crear(dtoConCreador);
        redirectAttributes.addFlashAttribute("mensajeExito", "Equipo '" + creado.nombre() + "' creado correctamente.");
        return "redirect:/workspace?equipoId=" + creado.id();
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarEquipo(
            @PathVariable Long id,
            @Valid @ModelAttribute EquipoRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + id;
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Revisa los datos del formulario del equipo.");
            return "redirect:/workspace?equipoId=" + id;
        }
        equipoService.actualizar(id, dto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Equipo actualizado correctamente.");
        return "redirect:/workspace?equipoId=" + id;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstadoEquipo(
            @PathVariable Long id,
            @RequestParam EstadoEquipo estado,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + id;
        }
        equipoService.cambiarEstado(id, estado, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Estado del equipo actualizado a " + estado + ".");
        return "redirect:/workspace?equipoId=" + id;
    }

    @PostMapping("/{id}/miembros")
    public String agregarMiembro(
            @PathVariable Long id,
            @RequestParam Long idUsuarioMiembro,
            @RequestParam RolEquipo rol,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + id;
        }
        UsuarioEquipoRequestDTO dto = new UsuarioEquipoRequestDTO(idUsuarioMiembro, id, rol);
        usuarioEquipoService.agregarMiembro(dto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Miembro añadido al equipo.");
        return "redirect:/workspace?equipoId=" + id;
    }

    @PostMapping("/{id}/miembros/{idUsuarioEquipo}/rol")
    public String cambiarRolMiembro(
            @PathVariable Long id,
            @PathVariable Long idUsuarioEquipo,
            @RequestParam RolEquipo rol,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + id;
        }
        usuarioEquipoService.cambiarRol(idUsuarioEquipo, rol, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Rol del miembro actualizado.");
        return "redirect:/workspace?equipoId=" + id;
    }

    @PostMapping("/{id}/miembros/{idUsuarioMiembro}/eliminar")
    public String eliminarMiembro(
            @PathVariable Long id,
            @PathVariable Long idUsuarioMiembro,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos/" + id;
        }
        usuarioEquipoService.eliminarMiembro(idUsuarioMiembro, id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Miembro eliminado del equipo.");
        return idUsuarioMiembro.equals(userDetails.getId()) ? "redirect:/workspace" : "redirect:/workspace?equipoId=" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarEquipo(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        equipoService.eliminar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Equipo eliminado.");
        return "redirect:/workspace";
    }

    private String cargarVistaSoloLecturaProfesor(
            SprintBuilderUserDetails userDetails,
            Long equipoId,
            Long tableroId,
            String q,
            Model model) {
        if (esAdmin(userDetails)) {
            return "redirect:/usuarios";
        }
        if (!esProfesor(userDetails)) {
            return equipoId != null ? "redirect:/workspace?equipoId=" + equipoId : "redirect:/workspace";
        }

        Long idUsuario = userDetails.getId();
        UsuarioResponseDTO usuarioActual = usuarioService.obtenerPorId(idUsuario);
        List<EquipoResponseDTO> todosEquipos = equipoService.listarTodos();

        List<EquipoResponseDTO> equiposFiltrados = (q != null && !q.isBlank())
            ? todosEquipos.stream()
                .filter(e -> e.nombre().toLowerCase().contains(q.trim().toLowerCase()))
                .toList()
            : todosEquipos;

        EquipoResponseDTO equipoSeleccionado = null;
        if (equipoId != null) {
            equipoSeleccionado = equipoService.obtenerPorId(equipoId);
        } else if (!equiposFiltrados.isEmpty()) {
            equipoSeleccionado = equiposFiltrados.get(0);
        } else if (!todosEquipos.isEmpty()) {
            equipoSeleccionado = todosEquipos.get(0);
        }

        List<TableroResponseDTO> tableros = equipoSeleccionado != null
            ? tableroService.listarPorEquipo(equipoSeleccionado.id())
            : Collections.emptyList();

        TableroResponseDTO tableroSeleccionado = null;
        if (tableroId != null) {
            tableroSeleccionado = tableros.stream()
                .filter(t -> t.id().equals(tableroId))
                .findFirst()
                .orElse(null);
        }
        if (tableroSeleccionado == null && !tableros.isEmpty()) {
            tableroSeleccionado = tableros.stream()
                .filter(t -> t.estado() == EstadoTablero.ACTIVO)
                .findFirst()
                .orElse(tableros.get(0));
        }

        List<TareaResponseDTO> tareasTablero = tableroSeleccionado != null
            ? tareaService.listarPorTablero(tableroSeleccionado.id())
            : Collections.emptyList();

        long completadas = tareasTablero.stream().filter(t -> t.fechaCompletada() != null).count();
        int porcentajeAvance = tareasTablero.isEmpty() ? 0 : (int) Math.round((completadas * 100.0) / tareasTablero.size());

        if (tableroSeleccionado != null) {
            List<FaseResponseDTO> fases = faseService.listarPorTablero(tableroSeleccionado.id());
            Map<Long, String> mapaFases = fases.stream()
                .collect(Collectors.toMap(FaseResponseDTO::id, FaseResponseDTO::nombre, (a, b) -> a));
            model.addAttribute("columnas", tablerosFasesService.listarPorTablero(tableroSeleccionado.id()));
            model.addAttribute("mapaFases", mapaFases);
        } else {
            model.addAttribute("columnas", Collections.emptyList());
            model.addAttribute("mapaFases", Collections.emptyMap());
        }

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
        model.addAttribute("equipos", equiposFiltrados);
        model.addAttribute("totalEquipos", todosEquipos.size());
        model.addAttribute("busqueda", q);
        model.addAttribute("equipo", equipoSeleccionado);
        model.addAttribute("miembros", equipoSeleccionado != null
            ? usuarioEquipoService.listarMiembrosPorEquipo(equipoSeleccionado.id())
            : Collections.emptyList());
        model.addAttribute("tableros", tableros);
        model.addAttribute("tableroSeleccionado", tableroSeleccionado);
        model.addAttribute("tareas", tareasTablero);
        model.addAttribute("porcentajeAvance", porcentajeAvance);
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));

        return "gestor/equipos";
    }

    private boolean esAdmin(SprintBuilderUserDetails userDetails) {
        return userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private boolean esProfesor(SprintBuilderUserDetails userDetails) {
        return userDetails.getAuthorities().stream()
            .anyMatch(a -> "ROLE_MODERADOR".equals(a.getAuthority()));
    }
}