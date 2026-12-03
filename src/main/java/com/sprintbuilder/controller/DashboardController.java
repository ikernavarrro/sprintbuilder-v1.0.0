package com.sprintbuilder.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.Prioridad;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.dto.FaseResponseDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.dto.UsuarioEquipoResponseDTO;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.security.AutorizacionService;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.ComentarioService;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.FaseService;
import com.sprintbuilder.service.GrupoTareaService;
import com.sprintbuilder.service.MensajeService;
import com.sprintbuilder.service.NotificacionService;
import com.sprintbuilder.service.TableroGrupoService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.TablerosFasesService;
import com.sprintbuilder.service.TareaService;
import com.sprintbuilder.service.UsuarioEquipoService;
import com.sprintbuilder.service.UsuarioService;

@Controller
public class DashboardController {

    private final UsuarioService usuarioService;
    private final EquipoService equipoService;
    private final UsuarioEquipoService usuarioEquipoService;
    private final TableroService tableroService;
    private final TablerosFasesService tablerosFasesService;
    private final TableroGrupoService tableroGrupoService;
    private final GrupoTareaService grupoTareaService;
    private final FaseService faseService;
    private final TareaService tareaService;
    private final ComentarioService comentarioService;
    private final MensajeService mensajeService;
    private final NotificacionService notificacionService;
    private final AutorizacionService autorizacionService;

    public DashboardController(
            UsuarioService usuarioService,
            EquipoService equipoService,
            UsuarioEquipoService usuarioEquipoService,
            TableroService tableroService,
            TablerosFasesService tablerosFasesService,
            TableroGrupoService tableroGrupoService,
            GrupoTareaService grupoTareaService,
            FaseService faseService,
            TareaService tareaService,
            ComentarioService comentarioService,
            MensajeService mensajeService,
            NotificacionService notificacionService,
            AutorizacionService autorizacionService) {
        this.usuarioService = usuarioService;
        this.equipoService = equipoService;
        this.usuarioEquipoService = usuarioEquipoService;
        this.tableroService = tableroService;
        this.tablerosFasesService = tablerosFasesService;
        this.tableroGrupoService = tableroGrupoService;
        this.grupoTareaService = grupoTareaService;
        this.faseService = faseService;
        this.tareaService = tareaService;
        this.comentarioService = comentarioService;
        this.mensajeService = mensajeService;
        this.notificacionService = notificacionService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping({"/", "/dashboard"})
    public String redirigirSegunRol(@AuthenticationPrincipal SprintBuilderUserDetails userDetails) {
        if (esAdmin(userDetails)) {
            return "redirect:/usuarios";
        }
        if (esProfesor(userDetails)) {
            return "redirect:/equipos";
        }
        return "redirect:/workspace?selector=1";
    }

    @GetMapping("/workspace")
    public String mostrarWorkspace(
            @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
            @RequestParam(required = false) Long equipoId,
            @RequestParam(required = false) Long tableroId,
            @RequestParam(required = false) Long tareaId,
            @RequestParam(required = false) Boolean soloNoLeidas,
            @RequestParam(required = false) TipoNotificacion tipoNotif,
            @RequestParam(required = false) Boolean selector,
            Model model) {
        if (esAdmin(userDetails)) {
            return "redirect:/usuarios";
        }
        if (esProfesor(userDetails)) {
            return "redirect:/equipos";
        }

        Long idUsuario = userDetails.getId();
        UsuarioResponseDTO usuarioActual = usuarioService.obtenerPorId(idUsuario);
        List<EquipoResponseDTO> misEquipos = equipoService.listarPorMiembro(idUsuario);

        Map<Long, List<TableroResponseDTO>> tablerosPorEquipo = new LinkedHashMap<>();
        Map<Long, Integer> conteoMiembrosPorEquipo = new LinkedHashMap<>();
        Set<Long> equiposGestionablesIds = new HashSet<>();

        for (EquipoResponseDTO eq : misEquipos) {
            tablerosPorEquipo.put(eq.id(), tableroService.listarPorEquipo(eq.id()));
            List<UsuarioEquipoResponseDTO> miembros = usuarioEquipoService.listarMiembrosPorEquipo(eq.id());
            conteoMiembrosPorEquipo.put(eq.id(), miembros.size());
            boolean esGestor = miembros.stream()
                .anyMatch(m -> m.idUsuario().equals(idUsuario) && m.rol() == RolEquipo.GESTOR);
            if (esGestor) {
                equiposGestionablesIds.add(eq.id());
            }
        }

        TableroResponseDTO tableroActivo = null;
        if (tableroId != null) {
            autorizacionService.validarAccesoTablero(tableroId, idUsuario);
            tableroActivo = tableroService.obtenerPorId(tableroId);
            equipoId = tableroActivo.idEquipo();
        }

        EquipoResponseDTO equipoActivo = resolverEquipoActivo(misEquipos, equipoId, idUsuario);
        List<TableroResponseDTO> tablerosEquipo = equipoActivo != null
            ? tablerosPorEquipo.getOrDefault(equipoActivo.id(), tableroService.listarPorEquipo(equipoActivo.id()))
            : Collections.emptyList();

        List<UsuarioEquipoResponseDTO> miembrosEquipo = equipoActivo != null
            ? usuarioEquipoService.listarMiembrosPorEquipo(equipoActivo.id())
            : Collections.emptyList();

        boolean esGestorEquipoActivo = equipoActivo != null && equiposGestionablesIds.contains(equipoActivo.id());

        // Solo usuarios estándar (ni ADMIN ni MODERADOR) que aún no pertenezcan al equipo
        Set<Long> idsMiembrosActuales = miembrosEquipo.stream()
            .map(UsuarioEquipoResponseDTO::idUsuario)
            .collect(Collectors.toSet());
        List<UsuarioResponseDTO> usuariosDisponibles = esGestorEquipoActivo
            ? usuarioService.listarActivos().stream()
                .filter(u -> u.rolSistema() == RolSistema.USUARIO)
                .filter(u -> !idsMiembrosActuales.contains(u.id()))
                .toList()
            : Collections.emptyList();

        if (tableroActivo == null && !tablerosEquipo.isEmpty()) {
            tableroActivo = tablerosEquipo.stream()
                .filter(t -> t.estado() == EstadoTablero.ACTIVO)
                .findFirst()
                .orElse(tablerosEquipo.get(0));
        }

        if (tableroActivo != null) {
            Long idTablero = tableroActivo.id();
            List<FaseResponseDTO> fases = faseService.listarPorTablero(idTablero);
            Map<Long, String> mapaFases = fases.stream()
                .collect(Collectors.toMap(FaseResponseDTO::id, FaseResponseDTO::nombre, (a, b) -> a));

            List<TareaResponseDTO> tareasTablero = tareaService.listarPorTablero(idTablero);
            Set<Long> idsTareasTablero = tareasTablero.stream()
                .map(TareaResponseDTO::id)
                .collect(Collectors.toSet());

            Map<Long, List<TareaResponseDTO>> subtareasPorPadre = new LinkedHashMap<>();
            for (TareaResponseDTO t : tareasTablero) {
                if (t.idTareaPadre() != null && idsTareasTablero.contains(t.idTareaPadre())) {
                    subtareasPorPadre.computeIfAbsent(t.idTareaPadre(), k -> new ArrayList<>()).add(t);
                }
            }

            model.addAttribute("columnas", tablerosFasesService.listarPorTablero(idTablero));
            model.addAttribute("fases", fases);
            model.addAttribute("mapaFases", mapaFases);
            model.addAttribute("todasLasFases", faseService.listarTodas());
            model.addAttribute("gruposTablero", tableroGrupoService.listarPorTablero(idTablero));
            model.addAttribute("gruposDetalle", grupoTareaService.listarPorTablero(idTablero));
            model.addAttribute("tareas", tareasTablero);
            model.addAttribute("idsTareasTablero", idsTareasTablero);
            model.addAttribute("subtareasPorPadre", subtareasPorPadre);
        } else {
            model.addAttribute("columnas", Collections.emptyList());
            model.addAttribute("fases", Collections.emptyList());
            model.addAttribute("mapaFases", Collections.emptyMap());
            model.addAttribute("todasLasFases", faseService.listarTodas());
            model.addAttribute("gruposTablero", Collections.emptyList());
            model.addAttribute("gruposDetalle", Collections.emptyList());
            model.addAttribute("tareas", Collections.emptyList());
            model.addAttribute("idsTareasTablero", Collections.emptySet());
            model.addAttribute("subtareasPorPadre", Collections.emptyMap());
        }

        TareaResponseDTO tareaSeleccionada = null;
        if (tareaId != null) {
            autorizacionService.validarAccesoTarea(tareaId, idUsuario);
            tareaSeleccionada = tareaService.obtenerPorId(tareaId);
            model.addAttribute("subtareasSeleccionada", tareaService.listarSubtareas(tareaId));
            model.addAttribute("comentariosSeleccionada", comentarioService.listarPorTarea(tareaId));
            model.addAttribute("fasesTareaSeleccionada", tableroActivo != null
                ? faseService.listarPorTablero(tableroActivo.id())
                : faseService.listarTodas());
        }

        model.addAttribute("usuarioActual", usuarioActual);
        model.addAttribute("perfilForm", crearPerfilForm(usuarioActual));
        model.addAttribute("nuevoEquipoForm", new EquipoRequestDTO("", null, EstadoEquipo.ACTIVO, idUsuario));
        model.addAttribute("misEquipos", misEquipos);
        model.addAttribute("tablerosPorEquipo", tablerosPorEquipo);
        model.addAttribute("conteoMiembrosPorEquipo", conteoMiembrosPorEquipo);
        model.addAttribute("equiposGestionablesIds", equiposGestionablesIds);
        model.addAttribute("esGestorAlgunEquipo", !equiposGestionablesIds.isEmpty());
        boolean abrirSelector = Boolean.TRUE.equals(selector) || misEquipos.isEmpty();
        model.addAttribute("mostrarSelectorInicial", abrirSelector);
        model.addAttribute("equipoActivo", equipoActivo);
        model.addAttribute("esGestorEquipoActivo", esGestorEquipoActivo);
        model.addAttribute("miembrosEquipo", miembrosEquipo);
        model.addAttribute("usuariosDisponibles", usuariosDisponibles);
        model.addAttribute("rolesEquipo", RolEquipo.values());
        model.addAttribute("estadosEquipo", EstadoEquipo.values());
        model.addAttribute("tablerosEquipo", tablerosEquipo);
        model.addAttribute("tableroActivo", tableroActivo);
        model.addAttribute("tareaSeleccionada", tareaSeleccionada);
        model.addAttribute("misTareas", tareaService.listarPorUsuarioAsignado(idUsuario));
        model.addAttribute("mensajesChat", equipoActivo != null
            ? mensajeService.listarPorEquipoAsc(equipoActivo.id())
            : Collections.emptyList());
        model.addAttribute("prioridades", Prioridad.values());

        cargarNotificaciones(idUsuario, soloNoLeidas, tipoNotif, model);

        return "workspace/index";
    }

    private EquipoResponseDTO resolverEquipoActivo(List<EquipoResponseDTO> misEquipos, Long equipoId, Long idUsuario) {
        if (equipoId != null) {
            autorizacionService.validarAccesoEquipo(equipoId, idUsuario);
            return misEquipos.stream()
                .filter(e -> e.id().equals(equipoId))
                .findFirst()
                .orElseGet(() -> equipoService.obtenerPorId(equipoId));
        }
        return misEquipos.isEmpty() ? null : misEquipos.get(0);
    }

    private void cargarNotificaciones(Long idUsuario, Boolean soloNoLeidas, TipoNotificacion tipoNotif, Model model) {
        Boolean filtroLeidasEfectivo;
        if (tipoNotif != null) {
            model.addAttribute("notificaciones", notificacionService.listarPorUsuarioYTipo(idUsuario, tipoNotif));
            filtroLeidasEfectivo = null;
        } else if (Boolean.FALSE.equals(soloNoLeidas)) {
            model.addAttribute("notificaciones", notificacionService.listarPorUsuario(idUsuario));
            filtroLeidasEfectivo = false;
        } else {
            model.addAttribute("notificaciones", notificacionService.listarPorUsuarioYLeido(idUsuario, false));
            filtroLeidasEfectivo = true;
        }
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
        model.addAttribute("tiposNotificacion", TipoNotificacion.values());
        model.addAttribute("filtroSoloNoLeidas", filtroLeidasEfectivo);
        model.addAttribute("filtroTipoNotif", tipoNotif);
    }

    private UsuarioRequestDTO crearPerfilForm(UsuarioResponseDTO usuario) {
        return new UsuarioRequestDTO(
            usuario.email(),
            usuario.googleId(),
            null,
            usuario.proveedor(),
            usuario.nombre(),
            usuario.apellidos(),
            usuario.rolSistema(),
            usuario.avatarUrl()
        );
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