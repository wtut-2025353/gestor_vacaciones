package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.demo.DemoDataService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;

/** Datos comunes a todas las plantillas (usuario de sesión, fecha de referencia, formato). */
@ControllerAdvice
public class GlobalModelAdvice {

    private final Formato formato;

    public GlobalModelAdvice(Formato formato) {
        this.formato = formato;
    }

    /** Expone el formateador como ${fmt} en todas las plantillas. */
    @ModelAttribute("fmt")
    public Formato fmt() {
        return formato;
    }

    @ModelAttribute("fechaHoy")
    public LocalDate fechaHoy() {
        return DemoDataService.HOY;
    }

    @ModelAttribute("usuario")
    public String usuario() {
        return "Lucía Mendoza";
    }

    @ModelAttribute("usuarioIniciales")
    public String usuarioIniciales() {
        return "LM";
    }
}
