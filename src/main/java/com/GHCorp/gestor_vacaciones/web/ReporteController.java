package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.ReporteVacaciones;
import com.GHCorp.gestor_vacaciones.service.EmpleadoService;
import com.GHCorp.gestor_vacaciones.service.ReporteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

/** Reportes agregados de vacaciones gozadas. */
@Controller
public class ReporteController {

    private final ReporteService reporteService;
    private final EmpleadoService empleadoService;
    private final Formato fmt;

    public ReporteController(ReporteService reporteService, EmpleadoService empleadoService, Formato fmt) {
        this.reporteService = reporteService;
        this.empleadoService = empleadoService;
        this.fmt = fmt;
    }

    @GetMapping("/reportes")
    public String reportes(@RequestParam(defaultValue = "GENERAL") String tipo,
                           @RequestParam(defaultValue = "MES") String periodo,
                           @RequestParam(required = false) String persona,
                           @RequestParam(required = false) String empresa,
                           @RequestParam(defaultValue = "2026") int anio,
                           @RequestParam(defaultValue = "10") int mes,
                           Model model) {
        Month month = Month.of(Math.max(1, Math.min(12, mes)));
        ReporteVacaciones reporte = reporteService.generarReporte(
                tipo, periodo, persona, empresa, anio, month);
        LocalDate desde = "ANIO".equals(periodo) ? LocalDate.of(anio, 1, 1) : LocalDate.of(anio, month, 1);
        LocalDate hasta = "ANIO".equals(periodo) ? LocalDate.of(anio, 12, 31)
                : desde.withDayOfMonth(desde.lengthOfMonth());
        double maxDias = reporte.porEmpresa().stream()
                .mapToDouble(ReporteVacaciones.FilaReporte::dias).max().orElse(0);
        int techo = Math.max(5, (int) (Math.ceil(maxDias / 5.0) * 5));
        List<Integer> ticks = new ArrayList<>();
        for (int t = 0; t <= techo; t += 5) {
            ticks.add(t);
        }
        model.addAttribute("seccion", "reportes");
        model.addAttribute("reporte", reporte);
        model.addAttribute("tipo", tipo);
        model.addAttribute("periodo", periodo);
        model.addAttribute("persona", persona == null ? "" : persona);
        model.addAttribute("empresaFiltro", empresa == null ? "" : empresa);
        model.addAttribute("anio", anio);
        model.addAttribute("mes", mes);
        model.addAttribute("meses", Month.values());
        model.addAttribute("nombresMeses", List.of("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"));
        model.addAttribute("anios", List.of(2023, 2024, 2025, 2026, 2027));
        model.addAttribute("empresas", empleadoService.listarEmpresas());
        model.addAttribute("empleados", empleadoService.listarColaboradores());
        model.addAttribute("colaboradores", empleadoService.listarColaboradores());
        model.addAttribute("rangoTexto", fmt.fecha(desde) + " – " + fmt.fecha(hasta));
        model.addAttribute("maxDias", Math.max(1, maxDias));
        model.addAttribute("ticks", ticks);
        model.addAttribute("techo", techo);
        return "reportes";
    }
}
