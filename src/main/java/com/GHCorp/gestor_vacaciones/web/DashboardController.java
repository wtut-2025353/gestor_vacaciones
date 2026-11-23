package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.Dashboard;
import com.GHCorp.gestor_vacaciones.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Objects;

/** Dashboard principal con métricas reales de MySQL. */
@Controller
public class DashboardController {

    private final DashboardService dashboardService;
    private final Formato fmt;

    public DashboardController(DashboardService dashboardService, Formato fmt) {
        this.dashboardService = dashboardService;
        this.fmt = fmt;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Dashboard dashboard = dashboardService.obtenerDashboard();
        List<Object[]> actividad = dashboard.solicitudes().stream()
                .map(solicitud -> new Object[]{
                        Objects.toString(solicitud.empleado(), "") + " · "
                                + fmt.dias(solicitud.dias()) + " días registrados",
                        solicitud.rango()})
                .toList();
        model.addAttribute("seccion", "dashboard");
        model.addAttribute("d", dashboard);
        model.addAttribute("actividad", actividad);
        return "dashboard";
    }
}
