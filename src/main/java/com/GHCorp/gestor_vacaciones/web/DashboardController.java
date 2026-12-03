package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.Dashboard;
import com.GHCorp.gestor_vacaciones.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Dashboard principal con métricas reales de MySQL. */
@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Dashboard dashboard = dashboardService.obtenerDashboard();
        model.addAttribute("seccion", "dashboard");
        model.addAttribute("d", dashboard);
        return "dashboard";
    }

    @PostMapping("/dashboard/umbral")
    public ResponseEntity<Void> guardarUmbral(@RequestParam int umbral) {
        if (umbral < 1 || umbral > 100) {
            return ResponseEntity.badRequest().build();
        }
        dashboardService.guardarUmbralAlerta(umbral);
        return ResponseEntity.noContent().build();
    }
}
