package com.sprintbuilder.controller;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;

import jakarta.servlet.http.HttpServletRequest;

@ControllerAdvice(basePackages = "com.sprintbuilder.controller")
public class GlobalExceptionHandler {

    @ExceptionHandler({ReglaNegocioException.class, RecursoDuplicadoException.class})
    public String manejarErrorNegocio(
            RuntimeException ex,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null && !referer.isBlank() ? referer : "/");
    }

    @ExceptionHandler(OperacionNoPermitidaException.class)
    public String manejarAccesoDenegado(
            OperacionNoPermitidaException ex,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null && !referer.isBlank() ? referer : "/");
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public String manejarNoEncontrado(RecursoNoEncontradoException ex, Model model) {
        model.addAttribute("codigoError", 404);
        model.addAttribute("tituloError", "Recurso no encontrado");
        model.addAttribute("mensajeError", ex.getMessage());
        return "error/error";
    }
}