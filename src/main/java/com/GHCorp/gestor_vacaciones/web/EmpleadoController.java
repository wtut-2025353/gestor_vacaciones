package com.GHCorp.gestor_vacaciones.web;

import com.GHCorp.gestor_vacaciones.dto.CoincidenciaDepartamental;
import com.GHCorp.gestor_vacaciones.dto.FilaDirectorio;
import com.GHCorp.gestor_vacaciones.dto.Pagina;
import com.GHCorp.gestor_vacaciones.dto.Empleado;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.dto.Saldo;
import com.GHCorp.gestor_vacaciones.dto.ActualizarReglaRequest;
import com.GHCorp.gestor_vacaciones.dto.AnularRegistroRequest;
import com.GHCorp.gestor_vacaciones.dto.BajaEmpleadoRequest;
import com.GHCorp.gestor_vacaciones.dto.EliminarEmpleadoRequest;
import com.GHCorp.gestor_vacaciones.dto.ReactivarEmpleadoRequest;
import com.GHCorp.gestor_vacaciones.dto.RegistrarVacacionRequest;
import com.GHCorp.gestor_vacaciones.entity.Configuracion;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.ConfiguracionRepository;
import com.GHCorp.gestor_vacaciones.service.EmpleadoService;
import com.GHCorp.gestor_vacaciones.service.VacacionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class EmpleadoController {

    private static final String CLAVE_UMBRAL_ALERTA = "vacaciones.umbral_alerta";
    private static final int UMBRAL_ALERTA_DEFECTO = 30;

    private final EmpleadoService empleadoService;
    private final VacacionService vacacionService;
    private final ConfiguracionRepository configuracionRepository;

    public EmpleadoController(EmpleadoService empleadoService, VacacionService vacacionService,
                              ConfiguracionRepository configuracionRepository) {
        this.empleadoService = empleadoService;
        this.vacacionService = vacacionService;
        this.configuracionRepository = configuracionRepository;
    }


    @GetMapping("/empleados")
    public String empleados(@RequestParam(required = false) String q,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String empresa,
            @RequestParam(required = false) String departamento,
            @RequestParam(required = false) String saldo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String ejemplo,
            Model model) {
        String estadoFinal = (estado != null && !estado.isBlank()) ? estado.toUpperCase() : "ACTIVO";
        String saldoFiltro = (saldo != null && !saldo.isBlank())
                ? saldo.toUpperCase()
                : ("negativo".equalsIgnoreCase(ejemplo) ? "NEGATIVO" : "TODOS");
        Pagina<Empleado> pagina = empleadoService.buscarEmpleados(
                q, estadoFinal, empresa, departamento, saldoFiltro, page, 8);
        Map<Long, Saldo> saldos = empleadoService.obtenerSaldos(pagina.items());
        List<FilaDirectorio> filas = pagina.items().stream()
                .map(empleado -> new FilaDirectorio(empleado,
                        saldos.getOrDefault(empleado.id(), new Saldo(0, 0, 0, 0, 0, "—"))))
                .toList();

        model.addAttribute("seccion", "empleados");
        model.addAttribute("pagina", pagina);
        model.addAttribute("filas", filas);
        model.addAttribute("empresas", empleadoService.listarEmpresas());
        model.addAttribute("departamentos", empleadoService.listarDepartamentos());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("estadoFiltro", estadoFinal);
        model.addAttribute("empresaFiltro", empresa == null ? "TODAS" : empresa);
        model.addAttribute("departamentoFiltro", departamento == null ? "TODOS" : departamento);
        model.addAttribute("saldoFiltro", saldoFiltro);
        model.addAttribute("ejemploNegativo", "NEGATIVO".equals(saldoFiltro) || "negativo".equals(ejemplo));
        model.addAttribute("totalActivos", empleadoService.totalActivos());
        model.addAttribute("colaboradores", empleadoService.listarColaboradores());
        return "empleados/lista";
    }

    @GetMapping("/empleados/exportar")
    public ResponseEntity<byte[]> exportarSaldos(@RequestParam(required = false) String q,
                                                 @RequestParam(required = false) String estado,
                                                 @RequestParam(required = false) String empresa,
                                                 @RequestParam(required = false) String departamento,
                                                 @RequestParam(required = false) String saldo,
                                                 @RequestParam(required = false) String ejemplo) {
        String estadoFinal = (estado != null && !estado.isBlank()) ? estado.toUpperCase() : "ACTIVO";
        String saldoFiltro = (saldo != null && !saldo.isBlank())
                ? saldo.toUpperCase()
                : ("negativo".equalsIgnoreCase(ejemplo) ? "NEGATIVO" : "TODOS");
        byte[] xlsx = empleadoService.exportarSaldosExcel(q, estadoFinal, empresa, departamento, saldoFiltro);
        String filename = "Saldos_Vacaciones_" + LocalDate.now() + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(xlsx);
    }


    @GetMapping("/empleados/{id}")
    public String ficha(@PathVariable long id, Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        return fichaComun(empleado, false, model);
    }

    @GetMapping("/empleados/{id}/baja")
    public String fichaBaja(@PathVariable long id, Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        return fichaComun(empleado, true, model);
    }

    private String fichaComun(Empleado empleado, boolean vistaBaja, Model model) {
        boolean esBaja = vistaBaja || empleado.isBaja() || empleado.isInactivo();
        Saldo saldo = empleadoService.obtenerSaldo(empleado);
        List<Periodo> listaPeriodos = empleadoService.obtenerPeriodos(empleado.id());
        List<RegistroVacacion> registros = empleadoService.obtenerRegistros(empleado.id());
        List<RegistroVacacion> anulaciones = registros.stream()
                .filter(RegistroVacacion::isAnulado)
                .toList();

        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("saldo", saldo);
        model.addAttribute("periodos", listaPeriodos);
        model.addAttribute("periodoFuturo", listaPeriodos.stream()
                .filter(Periodo::futuro).findFirst().orElse(null));
        model.addAttribute("periodoNoCerrado", saldo.periodoNoCerrado());
        model.addAttribute("periodosAcreditados", listaPeriodos.stream().filter(p -> !p.futuro()).count());

        // Desglose dinámico real de los periodos que tienen saldo pendiente
        List<String> partes = listaPeriodos.stream()
                .filter(p -> !p.futuro() && Math.abs(p.pendientes()) > 0.001)
                .map(p -> formatearDias(p.pendientes()) + " de " + p.etiqueta())
                .toList();
        String desglose = partes.isEmpty() ? "Sin días pendientes" : String.join(" + ", partes);
        model.addAttribute("desgloseAcumulado", desglose);

        List<RegistroVacacion> ultimosPorCreacion = registros.stream()
                .sorted(java.util.Comparator.comparing(RegistroVacacion::id,
                        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .toList();
        model.addAttribute("registros", ultimosPorCreacion);
        model.addAttribute("anulaciones", anulaciones);
        model.addAttribute("cambios", empleadoService.obtenerCambiosRegla(empleado.id()));
        model.addAttribute("esBaja", esBaja);
        model.addAttribute("vistaBaja", vistaBaja);
        model.addAttribute("avisoTresAnios", empleadoService.tieneAvisoTresAnios(empleado.id()));
        model.addAttribute("umbral", umbralAlerta());
        model.addAttribute("inicioSugerido", null);
        model.addAttribute("finSugerido", null);
        model.addAttribute("diasSugeridos", null);
        model.addAttribute("regresoSugerido", null);
        return "empleados/ficha";
    }

    @GetMapping("/api/v1/empleados/{id}/coincidencia")
    @ResponseBody
    public CoincidenciaDepartamental coincidenciaDepartamental(
            @PathVariable long id,
            @RequestParam("inicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam("fin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return empleadoService.obtenerCoincidenciaDepartamental(id, inicio, fin, umbralAlerta());
    }

    private int umbralAlerta() {
        return configuracionRepository.findById(CLAVE_UMBRAL_ALERTA)
                .map(Configuracion::getValor)
                .map(valor -> {
                    if (valor == null) {
                        return UMBRAL_ALERTA_DEFECTO;
                    }
                    try {
                        int umbral = Integer.parseInt(valor.trim());
                        return umbral >= 1 && umbral <= 100 ? umbral : UMBRAL_ALERTA_DEFECTO;
                    } catch (NumberFormatException ex) {
                        return UMBRAL_ALERTA_DEFECTO;
                    }
                })
                .orElse(UMBRAL_ALERTA_DEFECTO);
    }

    @GetMapping("/empleados/{id}/acumulado")
    public String acumulado(@PathVariable long id, Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        Saldo saldo = empleadoService.obtenerSaldo(empleado);
        List<Periodo> periodos = empleadoService.obtenerPeriodos(id);
        List<RegistroVacacion> registros = empleadoService.obtenerRegistros(id);
        List<RegistroVacacion> anulaciones = registros.stream()
                .filter(RegistroVacacion::isAnulado)
                .toList();

        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("saldo", saldo);
        model.addAttribute("periodos", periodos);
        model.addAttribute("periodoNoCerrado", saldo.periodoNoCerrado());
        model.addAttribute("periodosAcreditados", periodos.stream().filter(p -> !p.futuro()).toList());
        model.addAttribute("periodoFuturo", periodos.stream().filter(Periodo::futuro).findFirst().orElse(null));
        List<RegistroVacacion> ultimosPorCreacion = registros.stream()
                .sorted(java.util.Comparator.comparing(RegistroVacacion::id,
                        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .toList();
        model.addAttribute("registros", ultimosPorCreacion);
        model.addAttribute("anulaciones", anulaciones);


        Map<String, List<RegistroVacacion>> porPeriodo =
                empleadoService.obtenerRegistrosPorPeriodo(id, periodos, registros);
        Map<String, Double> totalesPorPeriodo = new LinkedHashMap<>();
        Map<String, Periodo> periodosMap = new LinkedHashMap<>();
        for (Periodo periodo : periodos) {
            periodosMap.put(periodo.etiqueta(), periodo);
            List<RegistroVacacion> lista = porPeriodo.getOrDefault(periodo.etiqueta(), List.of());
            totalesPorPeriodo.put(periodo.etiqueta(),
                    lista.stream().mapToDouble(RegistroVacacion::dias).sum());
        }
        model.addAttribute("registrosPorPeriodo", porPeriodo);
        model.addAttribute("totalesPorPeriodo", totalesPorPeriodo);
        model.addAttribute("periodosMap", periodosMap);
        return "empleados/acumulado";
    }

    @GetMapping("/empleados/{id}/acumulado/exportar")
    public ResponseEntity<byte[]> exportarAcumulado(@PathVariable long id,
                                                    @RequestParam(required = false) String desde,
                                                    @RequestParam(required = false) String hasta) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        byte[] xlsx = empleadoService.exportarAcumuladoExcel(id, desde, hasta);
        String limpio = (empleado.nombre() != null ? empleado.nombre() : "Colaborador")
                .replaceAll("[^a-zA-Z0-9_-]", "_");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"Acumulado_Vacaciones_" + limpio + ".xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(xlsx);
    }

    @GetMapping("/empleados/{id}/saldo-negativo")
    public String saldoNegativo(@PathVariable long id, Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        Saldo saldo = empleadoService.obtenerSaldo(empleado);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("saldo", saldo);
        model.addAttribute("periodos", empleadoService.obtenerPeriodos(id));
        model.addAttribute("registros", empleadoService.obtenerRegistros(id));
        model.addAttribute("inicio", "2026-12-01");
        model.addAttribute("fin", "2026-12-24");
        model.addAttribute("dias", 24);
        model.addAttribute("disponible", saldo.acumuladoTotal());
        model.addAttribute("proyectado", saldo.acumuladoTotal() - 24);
        model.addAttribute("excedente", 24 - saldo.acumuladoTotal());
        return "empleados/saldo-negativo";
    }

    @GetMapping("/empleados/{id}/anular")
    public String anular(@PathVariable long id,
            @RequestParam(required = false) String motivo,
            Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        List<RegistroVacacion> registros = empleadoService.obtenerRegistros(id);
        RegistroVacacion registro = registros.stream()
                .filter(RegistroVacacion::isAnulado)
                .findFirst()
                .orElseGet(() -> registros.stream()
                        .filter(registroActual -> !registroActual.isAnulado())
                        .findFirst()
                        .orElse(null));
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("registro", registro);
        model.addAttribute("motivoError", motivo != null);
        model.addAttribute("motivo", motivo == null || motivo.isBlank() ? "" : motivo);
        return "modales/anular";
    }

    @GetMapping("/empleados/{id}/registrar")
    public String registrarModal(@PathVariable long id, Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        Saldo saldo = empleadoService.obtenerSaldo(empleado);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("inicio", LocalDate.of(2026, 12, 1));
        model.addAttribute("fin", LocalDate.of(2026, 12, 24));
        model.addAttribute("dias", 24);
        model.addAttribute("proyectado", saldo.acumuladoTotal() - 24);
        return "modales/registrar-saldo";
    }
    // Los errores de negocio (IllegalArgumentException / validación) se
    // resuelven de forma centralizada en ViewExceptionHandler.

    @PostMapping("/empleados/{id}/registrar")
    public String registrar(@PathVariable long id,
            @Valid @ModelAttribute RegistrarVacacionRequest solicitud,
            RedirectAttributes redirectAttributes) {
        vacacionService.registrar(empleadoService.obtenerEntidad(id),
                solicitud.inicio(), solicitud.fin(), solicitud.fechaRegreso(),
                solicitud.dias(), solicitud.notas(), solicitud.confirmarNegativo(),
                VacacionRegistro.ORIGEN_MANUAL);
        redirectAttributes.addFlashAttribute("exito", "Vacaciones registradas y comprobante generado.");
        return "redirect:/empleados/" + id;
    }

    @PostMapping("/empleados/{id}/anular")
    public String anularRegistro(@PathVariable long id,
            @Valid @ModelAttribute AnularRegistroRequest solicitud,
            RedirectAttributes redirectAttributes) {
        vacacionService.anular(solicitud.registroId(), solicitud.motivo());
        redirectAttributes.addFlashAttribute("exito", "Registro anulado; los días volvieron al banco.");
        return "redirect:/empleados/" + id;
    }

    @PostMapping("/empleados/{id}/baja")
    public String darDeBaja(@PathVariable long id,
            @Valid @ModelAttribute BajaEmpleadoRequest solicitud,
            RedirectAttributes redirectAttributes) {
        empleadoService.darDeBaja(id, solicitud.motivo(), solicitud.fecha(), solicitud.notas());
        redirectAttributes.addFlashAttribute("exito", "Colaborador dado de baja.");
        return "redirect:/empleados/" + id;
    }

    @PostMapping("/empleados/{id}/regla")
    public String actualizarRegla(@PathVariable long id,
            @Valid @ModelAttribute ActualizarReglaRequest solicitud,
            RedirectAttributes redirectAttributes) {
        empleadoService.actualizarRegla(id, solicitud.diasBase(), solicitud.incrementoAnual(),
                solicitud.topeMaximo(), solicitud.desdeAniversario());
        redirectAttributes.addFlashAttribute("exito", "Regla individual actualizada.");
        return "redirect:/empleados/" + id;
    }

    @PostMapping("/empleados/{id}/reactivar")
    public String reactivar(@PathVariable long id,
            @Valid @ModelAttribute ReactivarEmpleadoRequest solicitud,
            RedirectAttributes redirectAttributes) {
        empleadoService.reactivar(id, solicitud.nuevoIngreso());
        redirectAttributes.addFlashAttribute("exito", "Colaborador reactivado.");
        return "redirect:/empleados/" + id;
    }

    // eliminación

    @GetMapping("/empleados/{id}/eliminar")
    public String eliminarPaso1(@PathVariable long id, Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        return "modales/eliminar-paso1";
    }

    @GetMapping("/empleados/{id}/eliminar/confirmar")
    public String eliminarPaso2(@PathVariable long id,
            @RequestParam(required = false) String nombre,
            Model model) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        boolean coincide = nombre != null && nombre.trim().equals(empleado.nombre());
        model.addAttribute("seccion", "empleados");
        model.addAttribute("emp", empleado);
        model.addAttribute("nombre", nombre == null ? "" : nombre);
        model.addAttribute("coincide", coincide);
        return "modales/eliminar-paso2";
    }

    @PostMapping("/empleados/{id}/eliminar/confirmar")
    public String eliminarConfirmar(@PathVariable long id,
            @ModelAttribute EliminarEmpleadoRequest solicitud,
            RedirectAttributes redirectAttributes) {
        Empleado empleado = empleadoService.obtenerPorId(id);
        String nombre = solicitud.nombre();
        if (nombre == null || !nombre.trim().equals(empleado.nombre())) {
            redirectAttributes.addFlashAttribute("error",
                    "El nombre no coincide exactamente con el registrado.");
            return "redirect:" + UriComponentsBuilder
                    .fromPath("/empleados/{id}/eliminar/confirmar")
                    .queryParam("nombre", nombre)
                    .buildAndExpand(id)
                    .encode()
                    .toUriString();
        }
        empleadoService.eliminar(id);
        redirectAttributes.addFlashAttribute("exito",
                "Colaborador y todo su historial eliminados permanentemente.");
        return "redirect:/empleados";
    }

    private static String formatearDias(double dias) {
        if (dias == Math.rint(dias)) {
            return String.valueOf((long) dias);
        }
        return String.valueOf(Math.round(dias * 100.0) / 100.0);
    }
}
