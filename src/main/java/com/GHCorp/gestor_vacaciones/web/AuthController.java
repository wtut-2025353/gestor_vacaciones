package com.GHCorp.gestor_vacaciones.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Acceso: login y raíz de la aplicación. */
@Controller
public class AuthController {

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error,
                        @RequestParam(required = false) String logout,
                        HttpServletRequest request,
                        Model model) {
        // La página supera el búfer de respuesta: creamos la sesión antes de escribir
        // para que el token CSRF del formulario no intente crearla con la respuesta ya enviada.
        request.getSession(true);
        model.addAttribute("errorCredenciales", error != null);
        model.addAttribute("sesionCerrada", logout != null);
        return "login";
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/dashboard";
    }
}
