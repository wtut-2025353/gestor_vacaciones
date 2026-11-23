package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.service.EmpleadoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/** Pantalla del importador interactivo de Excel. */
@Controller
public class ImportacionController {

    private final EmpleadoService empleadoService;

    public ImportacionController(EmpleadoService empleadoService) {
        this.empleadoService = empleadoService;
    }

    @GetMapping("/importacion")
    public String importacion(Model model) {
        model.addAttribute("seccion", "importacion");
        model.addAttribute("pasos", List.of("Tipo y origen", "Explorar Excel", "Asignar información",
                "Configurar periodos", "Vista previa", "Confirmación"));
        model.addAttribute("colaboradores", empleadoService.listarColaboradores());
        model.addAttribute("empresas", empleadoService.listarEmpresas());
        model.addAttribute("departamentos", empleadoService.listarDepartamentos());
        return "importacion";
    }
}
