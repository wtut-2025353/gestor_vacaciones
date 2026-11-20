package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.Pagina;
import com.GHCorp.gestor_vacaciones.dto.Comprobante;
import com.GHCorp.gestor_vacaciones.dto.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.service.ComprobanteService;
import com.GHCorp.gestor_vacaciones.service.EmpleadoService;
import com.GHCorp.gestor_vacaciones.service.VacationCalculatorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Listado y constancias de comprobantes de vacaciones. */
@Controller
public class ComprobanteController {

    private final ComprobanteService comprobanteService;
    private final EmpleadoService empleadoService;

    public ComprobanteController(ComprobanteService comprobanteService, EmpleadoService empleadoService) {
        this.comprobanteService = comprobanteService;
        this.empleadoService = empleadoService;
    }

    @GetMapping("/comprobantes")
    public String comprobantes(@RequestParam(required = false) String empresa,
                               @RequestParam(required = false) String q,
                               @RequestParam(required = false) String departamento,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                               @RequestParam(required = false) String estado,
                               @RequestParam(required = false) String filtro,
                               @RequestParam(defaultValue = "0") int page,
                               Model model) {
        LocalDate desdeFinal = desde == null ? LocalDate.of(2026, 10, 1) : desde;
        LocalDate hastaFinal = hasta == null ? VacationCalculatorService.HOY : hasta;
        Pagina<Comprobante> pagina = comprobanteService.buscarComprobantes(
                empresa, q, departamento, desdeFinal, hastaFinal, estado, filtro, page, 7);

        model.addAttribute("seccion", "comprobantes");
        model.addAttribute("pagina", pagina);
        model.addAttribute("empresas", empleadoService.listarEmpresas());
        model.addAttribute("departamentos", empleadoService.listarDepartamentos());
        model.addAttribute("empresaFiltro", empresa == null ? "TODAS" : empresa);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("departamentoFiltro", departamento == null ? "TODOS" : departamento);
        model.addAttribute("desde", desdeFinal);
        model.addAttribute("hasta", hastaFinal);
        model.addAttribute("estadoFiltro", estado == null ? "TODOS" : estado);
        model.addAttribute("estados", EstadoRegistro.values());
        model.addAttribute("totalDocumentos", comprobanteService.totalDocumentos());
        model.addAttribute("colaboradores", empleadoService.listarColaboradores());
        model.addAttribute("filtro", filtro == null ? "" : filtro);
        return "comprobantes/lista";
    }

    @GetMapping("/comprobantes/{id}/historica")
    public String constanciaHistorica(@PathVariable long id, Model model) {
        Comprobante comprobante = comprobanteService.obtenerPorId(id);
        List<Periodo> periodos = empleadoService.obtenerPeriodos(comprobante.empleadoId());
        List<RegistroVacacion> registros = empleadoService.obtenerRegistros(comprobante.empleadoId());
        Map<String, List<RegistroVacacion>> registrosPorPeriodo = new LinkedHashMap<>();
        Map<String, Double> totalesPorPeriodo = new LinkedHashMap<>();
        for (Periodo periodo : periodos) {
            List<RegistroVacacion> lista = registros.stream()
                    .filter(registro -> periodo.etiqueta().equals(registro.periodoOrigen())
                            && !registro.isAnulado())
                    .toList();
            registrosPorPeriodo.put(periodo.etiqueta(), lista);
            totalesPorPeriodo.put(periodo.etiqueta(),
                    lista.stream().mapToDouble(RegistroVacacion::dias).sum());
        }
        model.addAttribute("c", comprobante);
        model.addAttribute("periodos", periodos);
        model.addAttribute("registros", registros);
        model.addAttribute("registrosPorPeriodo", registrosPorPeriodo);
        model.addAttribute("totalesPorPeriodo", totalesPorPeriodo);
        model.addAttribute("anulaciones", registros.stream()
                .filter(RegistroVacacion::isAnulado).toList());
        model.addAttribute("saldo", empleadoService.obtenerSaldo(comprobante.empleadoId()));
        model.addAttribute("copiar", true);
        return "comprobantes/constancia-historica";
    }

    @GetMapping("/comprobantes/{id}/anulada")
    public String constanciaAnulada(@PathVariable long id, Model model) {
        model.addAttribute("c", comprobanteService.obtenerPorId(id));
        return "comprobantes/constancia-anulada";
    }

    @GetMapping("/comprobantes/{id}")
    public String constanciaGoce(@PathVariable long id, Model model) {
        Comprobante comprobante = comprobanteService.obtenerPorId(id);
        List<Periodo> periodos = empleadoService.obtenerPeriodos(comprobante.empleadoId());
        Periodo periodo = periodos.stream()
                .filter(periodoActual -> periodoActual.etiqueta().equals(comprobante.periodoOrigen()))
                .findFirst()
                .orElseGet(() -> periodos.stream()
                        .filter(periodoActual -> !periodoActual.futuro())
                        .findFirst()
                        .orElse(null));
        model.addAttribute("c", comprobante);
        model.addAttribute("periodos", periodos);
        model.addAttribute("periodo", periodo);
        return "comprobantes/constancia-goce";
    }
}
