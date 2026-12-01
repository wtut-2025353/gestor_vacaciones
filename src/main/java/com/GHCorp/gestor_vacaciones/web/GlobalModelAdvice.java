package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import com.GHCorp.gestor_vacaciones.service.VacationCalculatorService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Datos comunes a las plantillas de vistas (usuario de sesión, fecha de
 * referencia, formato). No se ejecuta para {@code /api/**} ni para el manejo de
 * errores, evitando consultas innecesarias a la base de datos.
 */
@ControllerAdvice(assignableTypes = {
        AuthController.class,
        DashboardController.class,
        EmpleadoController.class,
        ComprobanteController.class,
        ReporteController.class,
        ImportacionController.class,
        UsuarioController.class
})
public class GlobalModelAdvice {

    private static final String USUARIO_ATTRIBUTE = GlobalModelAdvice.class.getName() + ".usuario";

    private final Formato formato;
    private final UsuarioRrhhRepository usuarioRepository;

    public GlobalModelAdvice(Formato formato, UsuarioRrhhRepository usuarioRepository) {
        this.formato = formato;
        this.usuarioRepository = usuarioRepository;
    }

    /** Expone el formateador como ${fmt} en todas las plantillas. */
    @ModelAttribute("fmt")
    public Formato fmt() {
        return formato;
    }

    @ModelAttribute("fechaHoy")
    public LocalDate fechaHoy() {
        return VacationCalculatorService.HOY;
    }

    @ModelAttribute("usuario")
    public String usuario() {
        return usuarioActual()
                .map(UsuarioRrhh::getNombreCompleto)
                .orElse("Recursos Humanos");
    }

    @ModelAttribute("usuarioIniciales")
    public String usuarioIniciales() {
        return usuarioActual()
                .map(usuario -> iniciales(usuario.getNombreCompleto()))
                .orElse("RH");
    }

    @ModelAttribute("esAdmin")
    public boolean esAdmin() {
        return usuarioActual()
                .map(UsuarioRrhh::isAdmin)
                .orElse(false);
    }

    /** Una sola consulta por request: el resultado se guarda como atributo. */
    @SuppressWarnings("unchecked")
    private Optional<UsuarioRrhh> usuarioActual() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            Object cached = attributes.getAttribute(USUARIO_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
            if (cached instanceof Optional<?> opcional) {
                return (Optional<UsuarioRrhh>) opcional;
            }
        }
        Optional<UsuarioRrhh> usuario = resolverUsuario();
        if (attributes != null) {
            attributes.setAttribute(USUARIO_ATTRIBUTE, usuario, RequestAttributes.SCOPE_REQUEST);
        }
        return usuario;
    }

    private Optional<UsuarioRrhh> resolverUsuario() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        return usuarioRepository.findByCorreoIgnoreCase(authentication.getName());
    }

    private static String iniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "RH";
        }
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        return (partes[0].charAt(0) + "" + partes[partes.length - 1].charAt(0)).toUpperCase();
    }
}
