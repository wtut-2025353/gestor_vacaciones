package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.Dashboard;
import com.GHCorp.gestor_vacaciones.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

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
}
