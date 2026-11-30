package com.sprintbuilder.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TablerosFasesRequestDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.GrupoTareaService;
import com.sprintbuilder.service.TableroGrupoService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.TablerosFasesService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/tableros")
public class TableroController {

    private static final String MSG_SOLO_LECTURA = "Modo solo lectura: los profesores no pueden modificar tableros.";

    private final TableroService tableroService;
    private final TablerosFasesService tablerosFasesService;
    private final TableroGrupoService tableroGrupoService;
    private final GrupoTareaService grupoTareaService;
    private final AutorizacionService autorizacionService;

    public TableroController(
            TableroService tableroService,
            TablerosFasesService tablerosFasesService,
            TableroGrupoService tableroGrupoService,
            GrupoTareaService grupoTareaService,
            AutorizacionService autorizacionService) {
        this.tableroService = tableroService;
        this.tablerosFasesService = tablerosFasesService;
        this.tableroGrupoService = tableroGrupoService;
        this.grupoTareaService = grupoTareaService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping("/{id}")
    public String verTableroKanban(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esAdmin(userDetails)) {
            return "redirect:/usuarios";
        }
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        if (esProfesor(userDetails)) {
            return "redirect:/equipos/" + tablero.idEquipo() + "?tableroId=" + id;
        }
        autorizacionService.validarAccesoTablero(id, userDetails.getId());
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping
    public String crearTablero(
            @Valid @ModelAttribute TableroRequestDTO dto,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "plantilla") String modoCreacion,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "El título del tablero es obligatorio.");
            return "redirect:/workspace?equipoId=" + dto.idEquipo();
        }

        TableroRequestDTO dtoActivo = new TableroRequestDTO(
            dto.titulo(),
            dto.descripcion(),
            dto.fechaInicio(),
            dto.fechaFin(),
            EstadoTablero.ACTIVO,
            dto.idEquipo()
        );

        TableroResponseDTO creado = "cero".equalsIgnoreCase(modoCreacion)
            ? tableroService.crearDesdeCero(dtoActivo, userDetails.getId())
            : tableroService.crearConPlantilla(dtoActivo, userDetails.getId());

        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero '" + creado.titulo() + "' creado correctamente.");
        return "redirect:/workspace?equipoId=" + creado.idEquipo() + "&tableroId=" + creado.id();
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarTablero(
            @PathVariable Long id,
            @Valid @ModelAttribute TableroRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        TableroResponseDTO actual = tableroService.obtenerPorId(id);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Datos del tablero no válidos.");
            return "redirect:/workspace?equipoId=" + actual.idEquipo() + "&tableroId=" + id;
        }
        tableroService.actualizar(id, dto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero actualizado.");
        return "redirect:/workspace?equipoId=" + actual.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/cerrar")
    public String cerrarTablero(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        TableroResponseDTO tablero = tableroService.cerrarTablero(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero cerrado (modo solo lectura).");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/reabrir")
    public String reabrirTablero(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        TableroResponseDTO tablero = tableroService.reabrirTablero(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero reabierto.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/grupos")
    public String crearYAsociarGrupo(
            @PathVariable Long id,
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        autorizacionService.validarGestionTablero(id, userDetails.getId());
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        var grupoCreado = grupoTareaService.crear(new GrupoTareaRequestDTO(nombre, descripcion));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(id, grupoCreado.id(), null));
        redirectAttributes.addFlashAttribute("mensajeExito", "Grupo '" + grupoCreado.nombre() + "' añadido al tablero.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/grupos/{idGrupo}/desvincular")
    public String desvincularGrupo(
            @PathVariable Long id,
            @PathVariable Long idGrupo,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        autorizacionService.validarGestionTablero(id, userDetails.getId());
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        tableroGrupoService.desvincularGrupo(id, idGrupo);
        redirectAttributes.addFlashAttribute("mensajeExito", "Grupo desvinculado del tablero.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/grupos/reordenar")
    public String reordenarGrupos(
            @PathVariable Long id,
            @RequestParam("idsGrupo") List<Long> idsGrupo,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        autorizacionService.validarGestionTablero(id, userDetails.getId());
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        tableroGrupoService.reordenarGrupos(id, idsGrupo);
        redirectAttributes.addFlashAttribute("mensajeExito", "Orden de grupos actualizado.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/fases")
    public String agregarFaseATablero(
            @PathVariable Long id,
            @RequestParam Long idFase,
            @RequestParam(required = false) Integer limiteWip,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        autorizacionService.validarGestionTablero(id, userDetails.getId());
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        tablerosFasesService.agregarFaseATablero(new TablerosFasesRequestDTO(id, idFase, limiteWip, null));
        redirectAttributes.addFlashAttribute("mensajeExito", "Columna añadida al tablero.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/fases/{idTableroFase}/wip")
    public String actualizarLimiteWip(
            @PathVariable Long id,
            @PathVariable Long idTableroFase,
            @RequestParam(required = false) Integer limiteWip,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        autorizacionService.validarGestionTablero(id, userDetails.getId());
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        tablerosFasesService.actualizarLimiteWip(idTableroFase, limiteWip);
        redirectAttributes.addFlashAttribute("mensajeExito", "Límite WIP actualizado.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/fases/{idFase}/quitar")
    public String quitarFaseDeTablero(
            @PathVariable Long id,
            @PathVariable Long idFase,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        autorizacionService.validarGestionTablero(id, userDetails.getId());
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        tablerosFasesService.quitarFaseDeTablero(id, idFase);
        redirectAttributes.addFlashAttribute("mensajeExito", "Columna eliminada del tablero.");
        return "redirect:/workspace?equipoId=" + tablero.idEquipo() + "&tableroId=" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarTablero(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (esProfesor(userDetails)) {
            redirectAttributes.addFlashAttribute("mensajeError", MSG_SOLO_LECTURA);
            return "redirect:/equipos";
        }
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        Long idEquipo = tablero.idEquipo();
        tableroService.eliminar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero eliminado.");
        return "redirect:/workspace?equipoId=" + idEquipo;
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