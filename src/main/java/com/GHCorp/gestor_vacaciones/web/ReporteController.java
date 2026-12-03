package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.ReporteVacaciones;
import com.GHCorp.gestor_vacaciones.service.EmpleadoService;
import com.GHCorp.gestor_vacaciones.service.ReporteService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
        String tipoNormalizado = normalizarTipo(tipo);
        String periodoNormalizado = "ANIO".equalsIgnoreCase(periodo == null ? "" : periodo.trim())
                ? "ANIO"
                : "MES";
        int anioSeguro = anio > 0 ? anio : 2026;
        Month month = Month.of(Math.max(1, Math.min(12, mes)));

        ReporteVacaciones reporte = reporteService.generarReporte(
                tipoNormalizado, periodoNormalizado, persona, empresa, anioSeguro, month);

        LocalDate desde = "ANIO".equals(periodoNormalizado)
                ? LocalDate.of(anioSeguro, 1, 1)
                : LocalDate.of(anioSeguro, month, 1);
        LocalDate hasta = "ANIO".equals(periodoNormalizado)
                ? LocalDate.of(anioSeguro, 12, 31)
                : desde.withDayOfMonth(desde.lengthOfMonth());

        double maxReal = reporte.porEmpresa().stream()
                .mapToDouble(ReporteVacaciones.FilaReporte::dias)
                .max()
                .orElse(0);
        // Escala visual: múltiplo de 5 para que las barras y el eje compartan la misma referencia.
        int techo = Math.max(5, (int) (Math.ceil(maxReal / 5.0) * 5));
        int escala = Math.max(1, techo);
        List<Integer> ticks = new ArrayList<>();
        for (int tick = 0; tick <= techo; tick += 5) {
            ticks.add(tick);
        }

        model.addAttribute("seccion", "reportes");
        model.addAttribute("reporte", reporte);
        model.addAttribute("tipo", tipoNormalizado);
        model.addAttribute("periodo", periodoNormalizado);
        model.addAttribute("persona", persona == null ? "" : persona.trim());
        model.addAttribute("empresaFiltro", empresa == null ? "" : empresa.trim());
        model.addAttribute("anio", anioSeguro);
        model.addAttribute("mes", month.getValue());
        model.addAttribute("meses", Month.values());
        model.addAttribute("nombresMeses", List.of("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"));
        model.addAttribute("anios", List.of(2023, 2024, 2025, 2026, 2027));
        model.addAttribute("empresas", empleadoService.listarEmpresas());
        model.addAttribute("empleados", empleadoService.listarColaboradores());
        model.addAttribute("colaboradores", empleadoService.listarColaboradores());
        model.addAttribute("rangoTexto", fmt.fecha(desde) + " – " + fmt.fecha(hasta));
        model.addAttribute("maxDias", escala);
        model.addAttribute("techo", techo);
        model.addAttribute("ticks", ticks);
        return "reportes";
    }

    @GetMapping("/reportes/exportar")
    public ResponseEntity<byte[]> exportarExcel(@RequestParam(defaultValue = "GENERAL") String tipo,
                                                @RequestParam(defaultValue = "MES") String periodo,
                                                @RequestParam(required = false) String persona,
                                                @RequestParam(required = false) String empresa,
                                                @RequestParam(defaultValue = "2026") int anio,
                                                @RequestParam(defaultValue = "10") int mes) {
        String tipoNormalizado = normalizarTipo(tipo);
        String periodoNormalizado = "ANIO".equalsIgnoreCase(periodo == null ? "" : periodo.trim())
                ? "ANIO" : "MES";
        int anioSeguro = anio > 0 ? anio : 2026;
        Month month = Month.of(Math.max(1, Math.min(12, mes)));

        ReporteVacaciones reporte = reporteService.generarReporte(
                tipoNormalizado, periodoNormalizado, persona, empresa, anioSeguro, month);
        byte[] xlsx = reporteService.exportarExcel(reporte);
        String filename = "Reporte_Vacaciones_" + anioSeguro + (periodoNormalizado.equals("MES") ? "_" + month.getValue() : "") + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(xlsx);
    }

    private static String normalizarTipo(String tipo) {
        String valor = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        return switch (valor) {
            case "PERSONA" -> "PERSONA";
            case "EMPRESA" -> "EMPRESA";
            default -> "GENERAL";
        };
    }
}
