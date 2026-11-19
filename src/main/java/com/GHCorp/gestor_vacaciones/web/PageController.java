package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.demo.Dashboard;
import com.GHCorp.gestor_vacaciones.demo.DemoDataService;
import com.GHCorp.gestor_vacaciones.demo.FilaDirectorio;
import com.GHCorp.gestor_vacaciones.demo.Pagina;
import com.GHCorp.gestor_vacaciones.demo.ReporteVacaciones;
import com.GHCorp.gestor_vacaciones.demo.model.Comprobante;
import com.GHCorp.gestor_vacaciones.demo.model.Empleado;
import com.GHCorp.gestor_vacaciones.demo.model.EstadoEmpleado;
import com.GHCorp.gestor_vacaciones.demo.model.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.demo.model.Periodo;
import com.GHCorp.gestor_vacaciones.demo.model.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.demo.model.Saldo;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rutas de la interfaz. Cada plantilla de Figma tiene su ruta (ver README de entrega).
 * Los datos provienen de {@link DemoDataService}; al integrar el backend solo cambia el servicio.
 */
@Controller
public class PageController {

    private final DemoDataService data;
    private final Formato fmt;

    public PageController(DemoDataService data, Formato fmt) {
        this.data = data;
        this.fmt = fmt;
    }

    // ------------------------------------------------------------------ acceso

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

    // ------------------------------------------------------------------ dashboard

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Dashboard dashboard = data.getDashboard();
        model.addAttribute("seccion", "dashboard");
        model.addAttribute("d", dashboard);
        model.addAttribute("actividad", List.of(
                new Object[]{"Ana Sofía Ramírez · 7 días registrados", "Hoy 09:12"},
                new Object[]{"Carlos Méndez · comprobante reimpreso", "Hoy 08:40"},
                new Object[]{"Valeria Torres · 3 días registrados", "Ayer 17:05"}));
        return "dashboard";
    }

    // ------------------------------------------------------------------ empleados

    @GetMapping("/empleados")
    public String empleados(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String estado,
                            @RequestParam(required = false) String empresa,
                            @RequestParam(required = false) String departamento,
                            @RequestParam(required = false) String saldo,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(required = false) String ejemplo,
                            Model model) {
        String saldoFiltro = (saldo != null && !saldo.isBlank()) ? saldo.toUpperCase() : ("negativo".equalsIgnoreCase(ejemplo) ? "NEGATIVO" : "TODOS");
        Pagina<Empleado> pagina = data.buscarEmpleados(q, estado, empresa, departamento, saldoFiltro, page, 8);
        List<FilaDirectorio> filas = pagina.items().stream()
                .map(e -> new FilaDirectorio(e, data.getSaldo(e)))
                .toList();

        model.addAttribute("seccion", "empleados");
        model.addAttribute("pagina", pagina);
        model.addAttribute("filas", filas);
        model.addAttribute("empresas", data.getEmpresas());
        model.addAttribute("departamentos", data.getDepartamentos());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("estadoFiltro", estado == null ? "TODOS" : estado);
        model.addAttribute("empresaFiltro", empresa == null ? "TODAS" : empresa);
        model.addAttribute("departamentoFiltro", departamento == null ? "TODOS" : departamento);
        model.addAttribute("saldoFiltro", saldoFiltro);
        model.addAttribute("ejemploNegativo", "NEGATIVO".equals(saldoFiltro) || "negativo".equals(ejemplo));
        model.addAttribute("totalActivos", data.getEmpleados().stream().filter(Empleado::isActivo).count());
        model.addAttribute("colaboradores", data.getEmpleados());
        return "empleados/lista";
    }

    @GetMapping("/empleados/{id}")
    public String ficha(@PathVariable long id, Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        return fichaComun(empleado, false, model);
    }

    @GetMapping("/empleados/{id}/baja")
    public String fichaBaja(@PathVariable long id, Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        return fichaComun(empleado, true, model);
    }

    private String fichaComun(Empleado empleado, boolean vistaBaja, Model model) {
        boolean esBaja = vistaBaja || empleado.isBaja() || empleado.isInactivo();
        Saldo saldo = data.getSaldo(empleado);
        List<Periodo> listaPeriodos = data.getPeriodos(empleado.id());
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("saldo", saldo);
        model.addAttribute("periodos", listaPeriodos);
        model.addAttribute("periodoFuturo", listaPeriodos.stream().filter(Periodo::futuro).findFirst().orElse(null));
        model.addAttribute("periodoNoCerrado", saldo.periodoNoCerrado());
        model.addAttribute("periodosAcreditados", listaPeriodos.stream().filter(p -> !p.futuro()).count());
        model.addAttribute("registros", data.getRegistros(empleado.id()));
        model.addAttribute("anulaciones", data.getAnulaciones(empleado.id()));
        model.addAttribute("cambios", data.getCambiosRegla(empleado.id()));
        model.addAttribute("esBaja", esBaja);
        model.addAttribute("vistaBaja", vistaBaja);
        model.addAttribute("avisoTresAnios", empleado.id() == 9L);
        model.addAttribute("umbral", 30);
        model.addAttribute("deptoActivos", 5);
        model.addAttribute("deptoCoinciden", 2);
        model.addAttribute("inicioSugerido", "2026-11-02");
        model.addAttribute("finSugerido", "2026-11-08");
        model.addAttribute("diasSugeridos", 7);
        model.addAttribute("regresoSugerido", "2026-11-09");
        return "empleados/ficha";
    }

    @GetMapping("/empleados/{id}/acumulado")
    public String acumulado(@PathVariable long id, Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        Saldo saldo = data.getSaldo(empleado);
        List<Periodo> periodos = data.getPeriodos(id);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("saldo", saldo);
        model.addAttribute("periodos", periodos);
        model.addAttribute("periodoNoCerrado", saldo.periodoNoCerrado());
        model.addAttribute("periodosAcreditados", periodos.stream().filter(p -> !p.futuro()).toList());
        model.addAttribute("periodoFuturo", periodos.stream().filter(Periodo::futuro).findFirst().orElse(null));
        model.addAttribute("registros", data.getRegistros(id));
        model.addAttribute("anulaciones", data.getAnulaciones(id));
        model.addAttribute("desdeAnio", 2024);
        model.addAttribute("hastaAnio", 2026);
        java.util.Map<String, java.util.List<RegistroVacacion>> porPeriodo = new java.util.LinkedHashMap<>();
        java.util.Map<String, Double> totalesPorPeriodo = new java.util.LinkedHashMap<>();
        for (Periodo p : periodos) {
            java.util.List<RegistroVacacion> lista = data.getRegistros(id).stream()
                    .filter(r -> p.etiqueta().equals(r.periodoOrigen())).toList();
            porPeriodo.put(p.etiqueta(), lista);
            totalesPorPeriodo.put(p.etiqueta(), lista.stream().mapToDouble(RegistroVacacion::dias).sum());
        }
        model.addAttribute("registrosPorPeriodo", porPeriodo);
        model.addAttribute("totalesPorPeriodo", totalesPorPeriodo);
        return "empleados/acumulado";
    }

    @GetMapping("/empleados/{id}/saldo-negativo")
    public String saldoNegativo(@PathVariable long id, Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        Saldo saldo = data.getSaldo(empleado);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("saldo", saldo);
        model.addAttribute("periodos", data.getPeriodos(id));
        model.addAttribute("registros", data.getRegistros(id));
        model.addAttribute("inicio", "2026-12-01");
        model.addAttribute("fin", "2026-12-24");
        model.addAttribute("dias", 24);
        model.addAttribute("regreso", "2026-12-25");
        model.addAttribute("disponible", saldo.acumuladoTotal());
        model.addAttribute("proyectado", saldo.acumuladoTotal() - 24);
        model.addAttribute("excedente", 24 - saldo.acumuladoTotal());
        return "empleados/saldo-negativo";
    }

    // ------------------------------------------------------------------ modales / acciones

    @GetMapping("/empleados/{id}/anular")
    public String anular(@PathVariable long id,
                         @RequestParam(required = false) String motivo,
                         Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        RegistroVacacion registro = data.getAnulaciones(id).stream().findFirst()
                .orElseGet(() -> data.registroRequerido(3));
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("registro", registro);
        model.addAttribute("motivoError", motivo != null);
        model.addAttribute("motivo", motivo == null || motivo.isBlank() ? "" : motivo);
        return "modales/anular";
    }

    @GetMapping("/empleados/{id}/eliminar")
    public String eliminarPaso1(@PathVariable long id, Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        return "modales/eliminar-paso1";
    }

    @GetMapping("/empleados/{id}/eliminar/confirmar")
    public String eliminarPaso2(@PathVariable long id,
                                @RequestParam(required = false) String nombre,
                                Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        boolean coincide = nombre != null && nombre.trim().equals(empleado.nombre());
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("nombre", nombre == null ? "" : nombre);
        model.addAttribute("coincide", coincide);
        return "modales/eliminar-paso2";
    }

    @GetMapping("/empleados/{id}/registrar")
    public String registrarModal(@PathVariable long id, Model model) {
        Empleado empleado = data.empleadoRequerido(id);
        Saldo saldo = data.getSaldo(empleado);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("inicio", LocalDate.of(2026, 12, 1));
        model.addAttribute("fin", LocalDate.of(2026, 12, 24));
        model.addAttribute("dias", 24);
        model.addAttribute("proyectado", saldo.acumuladoTotal() - 24);
        return "modales/registrar-saldo";
    }

    // ------------------------------------------------------------------ comprobantes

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
        Pagina<Comprobante> pagina = data.buscarComprobantes(empresa, q, departamento,
                desde == null ? LocalDate.of(2026, 10, 1) : desde,
                hasta == null ? DemoDataService.HOY : hasta,
                estado, filtro, page, 7);

        model.addAttribute("seccion", "comprobantes");
        model.addAttribute("pagina", pagina);
        model.addAttribute("empresas", data.getEmpresas());
        model.addAttribute("departamentos", data.getDepartamentos());
        model.addAttribute("empresaFiltro", empresa == null ? "TODAS" : empresa);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("departamentoFiltro", departamento == null ? "TODOS" : departamento);
        model.addAttribute("desde", desde == null ? LocalDate.of(2026, 10, 1) : desde);
        model.addAttribute("hasta", hasta == null ? DemoDataService.HOY : hasta);
        model.addAttribute("estadoFiltro", estado == null ? "TODOS" : estado);
        model.addAttribute("estados", EstadoRegistro.values());
        model.addAttribute("totalDocumentos", data.getComprobantes().size());
        model.addAttribute("colaboradores", data.getEmpleados());
        model.addAttribute("filtro", filtro == null ? "" : filtro);
        return "comprobantes/lista";
    }

    @GetMapping("/comprobantes/{id}/historica")
    public String constanciaHistorica(@PathVariable long id, Model model) {
        Comprobante c = data.comprobanteRequerido(id);
        List<Periodo> periodos = data.getPeriodos(c.empleadoId());
        Map<String, List<RegistroVacacion>> registrosPorPeriodo = new LinkedHashMap<>();
        Map<String, Double> totalesPorPeriodo = new LinkedHashMap<>();
        for (Periodo p : periodos) {
            List<RegistroVacacion> lista = data.getRegistros(c.empleadoId()).stream()
                    .filter(r -> p.etiqueta().equals(r.periodoOrigen()) && !r.isAnulado()).toList();
            registrosPorPeriodo.put(p.etiqueta(), lista);
            totalesPorPeriodo.put(p.etiqueta(), lista.stream().mapToDouble(RegistroVacacion::dias).sum());
        }
        model.addAttribute("c", c);
        model.addAttribute("periodos", periodos);
        model.addAttribute("registros", data.getRegistros(c.empleadoId()));
        model.addAttribute("registrosPorPeriodo", registrosPorPeriodo);
        model.addAttribute("totalesPorPeriodo", totalesPorPeriodo);
        model.addAttribute("anulaciones", data.getAnulaciones(c.empleadoId()));
        model.addAttribute("saldo", data.getSaldo(c.empleadoId()));
        model.addAttribute("copiar", true);
        return "comprobantes/constancia-historica";
    }

    @GetMapping("/comprobantes/{id}/anulada")
    public String constanciaAnulada(@PathVariable long id, Model model) {
        Comprobante c = data.comprobanteRequerido(id);
        model.addAttribute("c", c);
        return "comprobantes/constancia-anulada";
    }

    @GetMapping("/comprobantes/{id}")
    public String constanciaGoce(@PathVariable long id, Model model) {
        Comprobante c = data.comprobanteRequerido(id);
        List<Periodo> periodos = data.getPeriodos(c.empleadoId());
        Periodo periodo = periodos.stream().filter(p -> p.etiqueta().equals(c.periodoOrigen()))
                .findFirst()
                .orElseGet(() -> periodos.stream().filter(p -> !p.futuro()).findFirst().orElse(null));
        model.addAttribute("c", c);
        model.addAttribute("periodos", periodos);
        model.addAttribute("periodo", periodo);
        return "comprobantes/constancia-goce";
    }

    // ------------------------------------------------------------------ reportes

    @GetMapping("/reportes")
    public String reportes(@RequestParam(defaultValue = "GENERAL") String tipo,
                           @RequestParam(defaultValue = "MES") String periodo,
                           @RequestParam(required = false) String persona,
                           @RequestParam(required = false) String empresa,
                           @RequestParam(defaultValue = "2026") int anio,
                           @RequestParam(defaultValue = "10") int mes,
                           Model model) {
        Month month = Month.of(Math.max(1, Math.min(12, mes)));
        ReporteVacaciones reporte = data.getReporte(tipo, periodo, persona, empresa, anio, month);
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
        model.addAttribute("empresas", data.getEmpresas());
        model.addAttribute("empleados", data.getEmpleados());
        model.addAttribute("colaboradores", data.getEmpleados());
        model.addAttribute("rangoTexto", fmt.fecha(desde) + " – " + fmt.fecha(hasta));
        model.addAttribute("maxDias", Math.max(1, maxDias));
        model.addAttribute("ticks", ticks);
        model.addAttribute("techo", techo);
        return "reportes";
    }

    // ------------------------------------------------------------------ importación

    @GetMapping("/importacion")
    public String importacion(Model model) {
        model.addAttribute("seccion", "importacion");
        model.addAttribute("pasos", List.of("Tipo y origen", "Explorar Excel", "Asignar información",
                "Configurar periodos", "Vista previa", "Confirmación"));
        model.addAttribute("colaboradores", data.getEmpleados());
        model.addAttribute("empresas", data.getEmpresas());
        model.addAttribute("departamentos", data.getDepartamentos());
        return "importacion";
    }
}
