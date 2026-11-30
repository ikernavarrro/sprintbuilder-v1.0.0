package com.sprintbuilder.controller;

import java.util.List;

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

import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.Prioridad;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TablerosFasesRequestDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.FaseService;
import com.sprintbuilder.service.GrupoTareaService;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.TableroGrupoService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.TablerosFasesService;
import com.sprintbuilder.service.TareaService;
import com.sprintbuilder.service.UsuarioEquipoService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/tableros")
public class TableroController {

    private final TableroService tableroService;
    private final EquipoService equipoService;
    private final TablerosFasesService tablerosFasesService;
    private final TableroGrupoService tableroGrupoService;
    private final GrupoTareaService grupoTareaService;
    private final FaseService faseService;
    private final TareaService tareaService;
    private final UsuarioEquipoService usuarioEquipoService;
    private final NotificacionService notificacionService;
    private final AutorizacionService autorizacionService;
    
    public TableroController(
            TableroService tableroService,
            EquipoService equipoService,
            TablerosFasesService tablerosFasesService,
            TableroGrupoService tableroGrupoService,
            GrupoTareaService grupoTareaService,
            FaseService faseService,
            TareaService tareaService,
            UsuarioEquipoService usuarioEquipoService,
            NotificacionService notificacionService,
            AutorizacionService autorizacionService) {
        this.tableroService = tableroService;
        this.equipoService = equipoService;
        this.tablerosFasesService = tablerosFasesService;
        this.tableroGrupoService = tableroGrupoService;
        this.grupoTareaService = grupoTareaService;
        this.faseService = faseService;
        this.tareaService = tareaService;
        this.usuarioEquipoService = usuarioEquipoService;
        this.notificacionService = notificacionService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping("/{id}")
    public String verTableroKanban(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            Model model) {
        Long idUsuario = userDetails.getId();
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        autorizacionService.validarAccesoTablero(id, idUsuario);
        
        model.addAttribute("tablero", tablero);
        model.addAttribute("equipo", equipoService.obtenerPorId(tablero.idEquipo()));
        model.addAttribute("columnas", tablerosFasesService.listarPorTablero(id));
        model.addAttribute("fases", faseService.listarPorTablero(id));
        model.addAttribute("todasLasFases", faseService.listarTodas());
        model.addAttribute("gruposTablero", tableroGrupoService.listarPorTablero(id));
        model.addAttribute("gruposDetalle", grupoTareaService.listarPorTablero(id));
        model.addAttribute("tareas", tareaService.listarPorTablero(id));
        model.addAttribute("miembrosEquipo", usuarioEquipoService.listarMiembrosPorEquipo(tablero.idEquipo()));
        model.addAttribute("prioridades", Prioridad.values());
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));

        return "tableros/kanban";
    }

    @PostMapping
    public String crearTablero(
            @Valid @ModelAttribute TableroRequestDTO dto,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "plantilla") String modoCreacion,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "El título del tablero es obligatorio.");
            return "redirect:/equipos/" + dto.idEquipo();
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
        return "redirect:/tableros/" + creado.id();
    }

    @PostMapping("/{id}/actualizar")
    public String actualizarTablero(
            @PathVariable Long id,
            @Valid @ModelAttribute TableroRequestDTO dto,
            BindingResult bindingResult,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Datos del tablero no válidos.");
            return "redirect:/tableros/" + id;
        }
        tableroService.actualizar(id, dto, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero actualizado.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/cerrar")
    public String cerrarTablero(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        tableroService.cerrarTablero(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero cerrado (modo solo lectura).");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/reabrir")
    public String reabrirTablero(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        tableroService.reabrirTablero(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero reabierto.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/grupos")
    public String crearYAsociarGrupo(
            @PathVariable Long id,
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
    	autorizacionService.validarGestionTablero(id, userDetails.getId());
        var grupoCreado = grupoTareaService.crear(new GrupoTareaRequestDTO(nombre, descripcion));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(id, grupoCreado.id(), null));
        redirectAttributes.addFlashAttribute("mensajeExito", "Grupo '" + grupoCreado.nombre() + "' añadido al tablero.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/grupos/{idGrupo}/desvincular")
    public String desvincularGrupo(
            @PathVariable Long id,
            @PathVariable Long idGrupo,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
    	autorizacionService.validarGestionTablero(id, userDetails.getId());
        tableroGrupoService.desvincularGrupo(id, idGrupo);
        redirectAttributes.addFlashAttribute("mensajeExito", "Grupo desvinculado del tablero.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/grupos/reordenar")
    public String reordenarGrupos(
            @PathVariable Long id,
            @RequestParam("idsGrupo") List<Long> idsGrupo,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
    	autorizacionService.validarGestionTablero(id, userDetails.getId());
        tableroGrupoService.reordenarGrupos(id, idsGrupo);
        redirectAttributes.addFlashAttribute("mensajeExito", "Orden de grupos actualizado.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/fases")
    public String agregarFaseATablero(
            @PathVariable Long id,
            @RequestParam Long idFase,
            @RequestParam(required = false) Integer limiteWip,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
    	autorizacionService.validarGestionTablero(id, userDetails.getId());
        tablerosFasesService.agregarFaseATablero(new TablerosFasesRequestDTO(id, idFase, limiteWip, null));
        redirectAttributes.addFlashAttribute("mensajeExito", "Columna añadida al tablero.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/fases/{idTableroFase}/wip")
    public String actualizarLimiteWip(
            @PathVariable Long id,
            @PathVariable Long idTableroFase,
            @RequestParam(required = false) Integer limiteWip,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
    	autorizacionService.validarGestionTablero(id, userDetails.getId());
        tablerosFasesService.actualizarLimiteWip(idTableroFase, limiteWip);
        redirectAttributes.addFlashAttribute("mensajeExito", "Límite WIP actualizado.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/fases/{idFase}/quitar")
    public String quitarFaseDeTablero(
            @PathVariable Long id,
            @PathVariable Long idFase,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
    	autorizacionService.validarGestionTablero(id, userDetails.getId());
        tablerosFasesService.quitarFaseDeTablero(id, idFase);
        redirectAttributes.addFlashAttribute("mensajeExito", "Columna eliminada del tablero.");
        return "redirect:/tableros/" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarTablero(
            @PathVariable Long id,
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        TableroResponseDTO tablero = tableroService.obtenerPorId(id);
        Long idEquipo = tablero.idEquipo();
        tableroService.eliminar(id, userDetails.getId());
        redirectAttributes.addFlashAttribute("mensajeExito", "Tablero eliminado.");
        return "redirect:/equipos/" + idEquipo;
    }
}
