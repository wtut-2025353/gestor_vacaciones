package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/cuenta")
    public String cuenta(Model model, Authentication auth) {
        model.addAttribute("seccion", "cuenta");
        model.addAttribute("correoSesion", auth != null ? auth.getName() : "");
        return "usuarios/cuenta";
    }

    @PostMapping("/cuenta/password")
    public String cambiarMiPassword(@RequestParam String passwordActual,
                                    @RequestParam String nuevaPassword,
                                    @RequestParam String confirmacion,
                                    Authentication auth,
                                    RedirectAttributes ra) {
        try {
            usuarioService.cambiarMiPassword(
                    auth != null ? auth.getName() : null,
                    passwordActual,
                    nuevaPassword,
                    confirmacion);
            ra.addFlashAttribute("mensajeExito", "Tu contraseña se actualizó correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/cuenta";
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model, Authentication auth) {
        model.addAttribute("seccion", "usuarios");
        model.addAttribute("usuarios", usuarioService.listarTodos());
        model.addAttribute("empresas", usuarioService.listarEmpresas());
        model.addAttribute("correoSesion", auth != null ? auth.getName() : "");
        return "usuarios/lista";
    }

    @PostMapping("/usuarios/empresas")
    public String crearEmpresa(@RequestParam String nombre, RedirectAttributes ra) {
        try {
            usuarioService.crearEmpresa(nombre);
            ra.addFlashAttribute("mensajeExito", "Empresa registrada correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/empresas/{id}/nombre")
    public String renombrarEmpresa(@PathVariable Long id,
                                   @RequestParam String nombre,
                                   RedirectAttributes ra) {
        try {
            usuarioService.renombrarEmpresa(id, nombre);
            ra.addFlashAttribute("mensajeExito", "Nombre de empresa actualizado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/empresas/{id}/estado")
    public String cambiarEstadoEmpresa(@PathVariable Long id,
                                       @RequestParam boolean activa,
                                       RedirectAttributes ra) {
        try {
            usuarioService.cambiarEstadoEmpresa(id, activa);
            ra.addFlashAttribute("mensajeExito",
                    activa ? "Empresa activada." : "Empresa desactivada.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios")
    public String crearUsuario(@RequestParam String nombreCompleto,
                               @RequestParam String correo,
                               @RequestParam String password,
                               @RequestParam(defaultValue = "RRHH") String rol,
                               RedirectAttributes ra) {
        try {
            usuarioService.crear(nombreCompleto, correo, password, rol);
            ra.addFlashAttribute("mensajeExito", "Usuario creado correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam boolean activo,
                                Authentication auth,
                                RedirectAttributes ra) {
        try {
            usuarioService.cambiarEstado(id, activo, auth != null ? auth.getName() : null);
            ra.addFlashAttribute("mensajeExito",
                    activo ? "Usuario activado." : "Usuario desactivado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/rol")
    public String cambiarRol(@PathVariable Long id,
                             @RequestParam String rol,
                             Authentication auth,
                             RedirectAttributes ra) {
        try {
            usuarioService.cambiarRol(id, rol, auth != null ? auth.getName() : null);
            ra.addFlashAttribute("mensajeExito", "Rol actualizado a " + ("ADMIN".equalsIgnoreCase(rol) ? "ADMIN" : "RRHH") + ".");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/password")
    public String restablecerPassword(@PathVariable Long id,
                                      @RequestParam String nuevaPassword,
                                      RedirectAttributes ra) {
        try {
            usuarioService.restablecerPassword(id, nuevaPassword);
            ra.addFlashAttribute("mensajeExito", "Contraseña restablecida correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/usuarios";
    }
}
