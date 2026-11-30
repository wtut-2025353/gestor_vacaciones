package com.GHCorp.gestor_vacaciones.web.exception;

import com.GHCorp.gestor_vacaciones.web.AuthController;
import com.GHCorp.gestor_vacaciones.web.ComprobanteController;
import com.GHCorp.gestor_vacaciones.web.DashboardController;
import com.GHCorp.gestor_vacaciones.web.EmpleadoController;
import com.GHCorp.gestor_vacaciones.web.ImportacionController;
import com.GHCorp.gestor_vacaciones.web.ReporteController;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;
import java.util.stream.Collectors;

/**
 * Manejo centralizado de errores para las vistas Thymeleaf.
 *
 * <p>En peticiones POST que terminan en un formulario, el error se expone como
 * atributo flash {@code error} y se redirige a la vista correspondiente,
 * replicando el comportamiento de los antiguos {@code try/catch} con
 * {@link RedirectAttributes}. En peticiones GET se relanza la excepción para
 * conservar la página de error estándar.</p>
 */
@ControllerAdvice(assignableTypes = {
        AuthController.class, DashboardController.class, EmpleadoController.class,
        ComprobanteController.class, ReporteController.class, ImportacionController.class})
@Slf4j
public class ViewExceptionHandler {

    @ExceptionHandler({IllegalArgumentException.class, BindException.class,
            MethodArgumentTypeMismatchException.class})
    public Object handleClientErrors(Exception ex, HttpServletRequest request,
                                     RedirectAttributes redirectAttributes) throws Exception {
        if (esLectura(request)) {
            throw ex;
        }
        String mensaje = mensaje(ex);
        log.warn("Petición {} {} rechazada: {}", request.getMethod(), request.getRequestURI(), mensaje);
        redirectAttributes.addFlashAttribute("error", mensaje);
        return "redirect:" + destinoRedirect(request);
    }

    @ExceptionHandler(RuntimeException.class)
    public Object handleRuntime(RuntimeException ex, HttpServletRequest request,
                                RedirectAttributes redirectAttributes) throws Exception {
        if (esLectura(request)) {
            throw ex;
        }
        log.error("Error procesando {} {}", request.getMethod(), request.getRequestURI(), ex);
        redirectAttributes.addFlashAttribute("error",
                "No se pudo completar la operación. Inténtalo de nuevo o contacta al administrador.");
        return "redirect:" + destinoRedirect(request);
    }

    // ------------------------------------------------------------------ utilidades

    private static boolean esLectura(HttpServletRequest request) {
        String metodo = request.getMethod();
        return "GET".equalsIgnoreCase(metodo) || "HEAD".equalsIgnoreCase(metodo);
    }

    private static String mensaje(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException validacion) {
            return erroresCampos(validacion.getBindingResult().getFieldErrors());
        }
        if (ex instanceof BindException bindException) {
            String errores = erroresCampos(bindException.getBindingResult().getFieldErrors());
            return errores.isBlank() ? "Los datos enviados no son válidos." : errores;
        }
        if (ex instanceof MethodArgumentTypeMismatchException) {
            return "Uno de los valores enviados tiene un formato inválido.";
        }
        return ex.getMessage() == null ? "Solicitud inválida." : ex.getMessage();
    }

    private static String erroresCampos(java.util.List<FieldError> fieldErrors) {
        return fieldErrors.stream()
                .map(error -> error.getDefaultMessage() == null || error.getDefaultMessage().isBlank()
                        ? "Campo inválido." : error.getDefaultMessage())
                .collect(Collectors.joining(" "));
    }

    /**
     * Destino del redirect tras un error: la ficha del empleado para rutas
     * {@code /empleados/{id}/...}, o la sección correspondiente en el resto.
     */
    private static String destinoRedirect(HttpServletRequest request) {
        String path = request.getServletPath();
        if (path != null) {
            if (path.matches("/empleados/\\d+(/.*)?")) {
                return "/empleados/" + path.split("/")[2];
            }
            if (path.startsWith("/empleados")) {
                return "/empleados";
            }
            if (path.startsWith("/comprobantes")) {
                return "/comprobantes";
            }
            if (path.startsWith("/reportes")) {
                return "/reportes";
            }
            if (path.startsWith("/importacion")) {
                return "/importacion";
            }
        }
        return destinoLocal(request.getHeader("Referer"));
    }

    /**
     * Solo acepta la ruta de un Referer, nunca el host, para evitar redirecciones
     * abiertas hacia dominios externos.
     */
    private static String destinoLocal(String referer) {
        if (referer == null || referer.isBlank()) {
            return "/dashboard";
        }
        try {
            URI uri = URI.create(referer);
            String path = uri.getPath();
            if (path == null || path.isBlank() || !path.startsWith("/") || path.startsWith("//")) {
                return "/dashboard";
            }
            String query = uri.getRawQuery();
            return query == null || query.isBlank() ? path : path + "?" + query;
        } catch (IllegalArgumentException ex) {
            return "/dashboard";
        }
    }
}
