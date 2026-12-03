package com.GHCorp.gestor_vacaciones.config;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Controlador mínimo para probar las reglas de autorización sin cargar la aplicación completa. */
@RestController
public class SecurityTestEndpoints {

    @GetMapping("/cuenta")
    public String cuenta() {
        return "cuenta";
    }

    @GetMapping("/usuarios")
    public String usuarios() {
        return "usuarios";
    }

    @GetMapping("/api/ping")
    public String ping() {
        return "pong";
    }
}
