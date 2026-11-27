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

import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.security.SprintBuilderUserDetails;
import com.sprintbuilder.service.NotificacionService;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionController {

	private final NotificacionService notificacionService;

	public NotificacionController(NotificacionService notificacionService) {
		this.notificacionService = notificacionService;
	}

	@GetMapping
	public String listarNotificaciones(@AuthenticationPrincipal SprintBuilderUserDetails userDetails,
			@RequestParam(required = false) Boolean soloNoLeidas, @RequestParam(required = false) TipoNotificacion tipo,
			Model model) {
		Long idUsuario = userDetails.getId();

		if (Boolean.TRUE.equals(soloNoLeidas)) {
			model.addAttribute("notificaciones", notificacionService.listarPorUsuarioYLeido(idUsuario, false));
		} else if (tipo != null) {
			model.addAttribute("notificaciones", notificacionService.listarPorUsuarioYTipo(idUsuario, tipo));
		} else {
			model.addAttribute("notificaciones", notificacionService.listarPorUsuario(idUsuario));
		}

		model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(idUsuario));
		model.addAttribute("tiposNotificacion", TipoNotificacion.values());
		model.addAttribute("filtroSoloNoLeidas", soloNoLeidas);
		model.addAttribute("filtroTipo", tipo);

		return "notificaciones/lista";
	}

	@PostMapping("/{id}/leer")
	public String marcarComoLeida(@PathVariable Long id, @AuthenticationPrincipal SprintBuilderUserDetails userDetails,
			RedirectAttributes redirectAttributes) {
		notificacionService.marcarComoLeida(id, userDetails.getId());
		redirectAttributes.addFlashAttribute("mensajeExito", "Notificación marcada como leída.");
		return "redirect:/notificaciones";
	}

	@PostMapping("/leer-todas")
	public String marcarTodasComoLeidas(@AuthenticationPrincipal SprintBuilderUserDetails userDetails,
			RedirectAttributes redirectAttributes) {
		int actualizadas = notificacionService.marcarTodasComoLeidas(userDetails.getId());
		redirectAttributes.addFlashAttribute("mensajeExito",
				"Se han marcado " + actualizadas + " notificaciones como leídas.");
		return "redirect:/notificaciones";
	}

	@PostMapping("/{id}/eliminar")
	public String eliminarNotificacion(@PathVariable Long id,
			@AuthenticationPrincipal SprintBuilderUserDetails userDetails, RedirectAttributes redirectAttributes) {
		notificacionService.eliminar(id, userDetails.getId());
		redirectAttributes.addFlashAttribute("mensajeExito", "Notificación eliminada.");
		return "redirect:/notificaciones";
	}
}