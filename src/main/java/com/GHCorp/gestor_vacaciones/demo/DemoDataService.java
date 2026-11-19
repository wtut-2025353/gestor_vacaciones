package com.GHCorp.gestor_vacaciones.demo;

import com.GHCorp.gestor_vacaciones.demo.model.CambioRegla;
import com.GHCorp.gestor_vacaciones.demo.model.Comprobante;
import com.GHCorp.gestor_vacaciones.demo.model.Empleado;
import com.GHCorp.gestor_vacaciones.demo.model.Empresa;
import com.GHCorp.gestor_vacaciones.demo.model.EstadoEmpleado;
import com.GHCorp.gestor_vacaciones.demo.model.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.demo.model.Periodo;
import com.GHCorp.gestor_vacaciones.demo.model.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.demo.model.Saldo;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Fuente de datos de DEMOSTRACIÓN.
 *
 * IMPORTANTE: toda la información de esta clase es ficticia y vive únicamente en memoria.
 * No representa tablas de MySQL ni entidades definitivas. Cuando se reciba el backup real,
 * esta clase se sustituye por servicios que consulten los repositorios de Spring Data,
 * manteniendo los mismos métodos públicos para no reescribir la interfaz.
 */
@Service
public class DemoDataService {

    /** Fecha de referencia de todo el prototipo (las plantillas de Figma están fechadas 27/10/2026). */
    public static final LocalDate HOY = LocalDate.of(2026, 10, 27);

    private final List<Empresa> empresas = new ArrayList<>();
    private final List<Empleado> empleados = new ArrayList<>();
    private final Map<Long, List<Periodo>> periodos = new LinkedHashMap<>();
    private final Map<Long, List<RegistroVacacion>> registros = new LinkedHashMap<>();
    private final List<Comprobante> comprobantes = new ArrayList<>();
    private final Map<Long, Saldo> saldos = new LinkedHashMap<>();

    public DemoDataService() {
        crearEmpresas();
        crearEmpleados();
        crearPeriodos();
        crearRegistros();
        crearComprobantes();
    }

    // ------------------------------------------------------------------ empresas

    private void crearEmpresas() {
        empresas.add(new Empresa(1L, "Empresa Central"));
        empresas.add(new Empresa(2L, "Empresa Costa"));
        empresas.add(new Empresa(3L, "Empresa Norte"));
        empresas.add(new Empresa(4L, "Empresa Sur"));
        empresas.add(new Empresa(5L, "Empresa Lago"));
        empresas.add(new Empresa(6L, "Empresa Puerto"));
        empresas.add(new Empresa(7L, "Empresa Alameda"));
        empresas.add(new Empresa(8L, "Empresa Mirador"));
    }

    public List<Empresa> getEmpresas() {
        return List.copyOf(empresas);
    }

    public List<String> getDepartamentos() {
        return List.of("Recepción", "Mantenimiento", "Alimentos y bebidas", "Administración",
                "Seguridad", "Ama de llaves", "Reservaciones", "Recursos Humanos");
    }

    // ------------------------------------------------------------------ empleados

    private void crearEmpleados() {
        empleados.add(empleado(1, "EMP-024", "Ana Sofía Ramírez", "Empresa Central", "Recepción", "Recepcionista",
                LocalDate.of(2024, 3, 15), EstadoEmpleado.ACTIVO, "ana.ramirez@dhic.com", "+502 5897-8258", 15, 0, 30, 2));
        empleados.add(empleado(2, "EMP-018", "Carlos Méndez", "Empresa Central", "Mantenimiento", "Técnico",
                LocalDate.of(2022, 6, 8), EstadoEmpleado.ACTIVO, "carlos.mendez@dhic.com", "+502 5541-2210", 15, 0, 30, 2));
        empleados.add(empleado(3, "EMP-046", "Valeria Torres", "Empresa Central", "Alimentos y bebidas", "Supervisora",
                LocalDate.of(2023, 1, 19), EstadoEmpleado.ACTIVO, "valeria.torres@dhic.com", "+502 5512-8890", 15, 0, 30, 2));
        empleados.add(empleado(4, "EMP-031", "Diego Herrera", "Empresa Costa", "Administración", "Analista",
                LocalDate.of(2021, 8, 12), EstadoEmpleado.ACTIVO, "diego.herrera@dhic.com", "+502 5408-1177", 15, 0, 30, 2));
        empleados.add(empleado(5, "EMP-067", "Elena Paredes", "Empresa Central", "Recepción", "Recepcionista",
                LocalDate.of(2024, 9, 3), EstadoEmpleado.ACTIVO, "elena.paredes@dhic.com", "+502 5333-4451", 15, 0, 30, 2));
        empleados.add(empleado(6, "EMP-052", "Mariana López", "Empresa Central", "Administración", "Coordinadora",
                LocalDate.of(2020, 4, 21), EstadoEmpleado.ACTIVO, "mariana.lopez@dhic.com", "+502 5201-7788", 15, 0, 30, 2));
        empleados.add(empleado(7, "EMP-079", "José Aguilar", "Empresa Central", "Seguridad", "Agente de seguridad",
                LocalDate.of(2025, 2, 10), EstadoEmpleado.ACTIVO, "jose.aguilar@dhic.com", "+502 5190-6652", 15, 0, 30, 2));
        empleados.add(empleado(8, "EMP-083", "Isabel Navarro", "Empresa Central", "Ama de llaves", "Ama de llaves",
                LocalDate.of(2025, 7, 17), EstadoEmpleado.ACTIVO, "isabel.navarro@dhic.com", "+502 5188-3320", 15, 0, 30, 2));
        empleados.add(empleado(9, "EMP-091", "Estela Choc", "Empresa Central", "Reservaciones", "Agente de reservas",
                LocalDate.of(2021, 5, 2), EstadoEmpleado.ACTIVO, "estela.choc@dhic.com", "+502 5172-9911", 15, 0, 30, 2));
        empleados.add(empleado(10, "EMP-039", "Pedro Morales", "Empresa Costa", "Mantenimiento", "Técnico",
                LocalDate.of(2022, 2, 14), EstadoEmpleado.ACTIVO, "pedro.morales@dhic.com", "+502 5163-2277", 15, 0, 30, 2));
        empleados.add(empleado(11, "EMP-102", "Marta Solís", "Empresa Central", "Recepción", "Recepcionista",
                LocalDate.of(2019, 7, 1), EstadoEmpleado.BAJA, "marta.solis@dhic.com", "+502 5150-4488", 15, 0, 30, 2));
        empleados.add(empleado(12, "EMP-110", "Jorge Estrada", "Empresa Costa", "Mantenimiento", "Técnico",
                LocalDate.of(2018, 11, 5), EstadoEmpleado.INACTIVO, "jorge.estrada@dhic.com", "+502 5141-8890", 15, 0, 30, 2));

        // Colaboradores adicionales para completar la plantilla de demostración (128).
        String[] nombres = {"Lucía", "Andrea", "Sofía", "Camila", "Daniela", "Fernanda", "Gabriela", "Paola",
                "Regina", "Ximena", "Alejandra", "Rocío", "María", "José", "Luis", "Carlos", "Andrés", "Ricardo",
                "Fernando", "Mario", "Pablo", "Sergio", "Óscar", "Julio", "Héctor", "Raúl", "Iván", "Édgar"};
        String[] apellidos = {"García", "Rodríguez", "Martínez", "Hernández", "López", "Pérez", "Gómez", "Díaz",
                "Cruz", "Morales", "Ortiz", "Ramos", "Vásquez", "Castillo", "Romero", "Mendoza", "Flores", "Reyes",
                "Chávez", "Guzmán", "Salazar", "Fuentes", "Cifuentes", "Lemus", "Barrios", "Aguirre", "Mejía", "Pineda"};
        String[] deptos = getDepartamentos().toArray(new String[0]);
        String[] puestos = {"Recepcionista", "Técnico", "Supervisora", "Analista", "Coordinadora",
                "Agente de seguridad", "Ama de llaves", "Agente de reservas", "Auxiliar", "Asistente"};

        for (int i = 13; i <= 128; i++) {
            int idx = i - 13;
            String nombre = nombres[idx % nombres.length] + " " + apellidos[(idx * 3) % apellidos.length];
            String empresa = empresas.get(idx % empresas.size()).nombre();
            String depto = deptos[idx % deptos.length];
            LocalDate ingreso = LocalDate.of(2019 + (idx % 7), 1 + (idx % 12), 1 + (idx % 27));
            EstadoEmpleado estado = (i == 47 || i == 88) ? EstadoEmpleado.BAJA : EstadoEmpleado.ACTIVO;
            empleados.add(empleado((long) i, String.format("EMP-%03d", 111 + idx), nombre, empresa, depto,
                    puestos[idx % puestos.length], ingreso, estado,
                    "colaborador" + i + "@dhic.com", "+502 5" + (200 + idx) + "-" + (1000 + idx * 7) % 9000,
                    15, 0, 30, 2));
        }
    }

    private Empleado empleado(long id, String codigo, String nombre, String empresa, String departamento, String puesto,
                              LocalDate ingreso, EstadoEmpleado estado, String correo, String telefono,
                              int base, int incremento, int tope, int desde) {
        String motivo = estado == EstadoEmpleado.BAJA ? "Renuncia / despido" : null;
        LocalDate fechaBaja = estado == EstadoEmpleado.BAJA ? LocalDate.of(2026, 8, 30) : null;
        return new Empleado(id, codigo, nombre, empresa, departamento, puesto, ingreso, estado, correo, telefono,
                base, incremento, tope, desde, motivo, fechaBaja);
    }

    public List<Empleado> getEmpleados() {
        return List.copyOf(empleados);
    }

    public Optional<Empleado> buscarEmpleado(long id) {
        return empleados.stream().filter(e -> e.id() == id).findFirst();
    }

    public Empleado empleadoRequerido(long id) {
        return buscarEmpleado(id).orElseGet(() -> empleados.get(0));
    }

    // ------------------------------------------------------------------ periodos

    private void crearPeriodos() {
        // Ana Sofía Ramírez: periodos detallados de la plantilla "Acumulado histórico".
        periodos.put(1L, List.of(
                new Periodo(1L, 1L, "2024–2025", LocalDate.of(2024, 3, 15), LocalDate.of(2025, 3, 14),
                        LocalDate.of(2025, 3, 15), 15, 13, 2, "Disponible", false, false, false),
                new Periodo(2L, 1L, "2025–2026", LocalDate.of(2025, 3, 15), LocalDate.of(2026, 3, 14),
                        LocalDate.of(2026, 3, 15), 15, 0, 15, "Disponible", true, false, false),
                new Periodo(3L, 1L, "2026–2027", LocalDate.of(2026, 3, 15), LocalDate.of(2027, 3, 14),
                        LocalDate.of(2027, 3, 15), 15, 0, 15, "Próximo aniversario", false, false, true)
        ));

        // El resto se calcula a partir de la fecha de ingreso y de la regla individual.
        for (Empleado e : empleados) {
            if (periodos.containsKey(e.id())) {
                continue;
            }
            periodos.put(e.id(), generarPeriodos(e));
        }

        // Saldos mostrados en el directorio (coinciden con la plantilla "Buscador de empleados").
        Map<Long, Double> pendienteObjetivo = Map.of(
                1L, 17.0, 2L, 10.0, 3L, 18.0, 4L, 23.0, 5L, 8.0, 6L, 31.0, 7L, 15.0, 8L, 15.0, 9L, 45.0, 10L, 12.0);
        for (Empleado e : empleados) {
            saldos.put(e.id(), calcularSaldo(e, pendienteObjetivo.get(e.id())));
        }
    }

    private List<Periodo> generarPeriodos(Empleado e) {
        List<Periodo> lista = new ArrayList<>();
        List<LocalDate> aniversarios = new ArrayList<>();
        LocalDate cursor = e.ingreso();
        while (!cursor.plusYears(1).isAfter(HOY)) {
            aniversarios.add(cursor.plusYears(1));
            cursor = cursor.plusYears(1);
        }
        long idBase = e.id() * 100;
        for (int i = 0; i < aniversarios.size(); i++) {
            LocalDate acreditacion = aniversarios.get(i);
            String etiqueta = (acreditacion.getYear() - 1) + "–" + acreditacion.getYear();
            boolean ultimo = i == aniversarios.size() - 1;
            lista.add(new Periodo(idBase + i, e.id(), etiqueta, acreditacion.minusYears(1), acreditacion.minusDays(1),
                    acreditacion, 15, ultimo ? 0 : 15, ultimo ? 15 : 0, "Disponible", ultimo, false, false));
        }
        if (lista.isEmpty()) {
            LocalDate acreditacion = e.ingreso().plusYears(1);
            lista.add(new Periodo(idBase, e.id(), (acreditacion.getYear() - 1) + "–" + acreditacion.getYear(),
                    acreditacion.minusYears(1), acreditacion.minusDays(1), acreditacion, 15, 0, 15, "Disponible", true, false, false));
        }
        return lista;
    }

    private Saldo calcularSaldo(Empleado e, Double pendienteObjetivo) {
        List<Periodo> ps = periodos.get(e.id());
        List<Periodo> acreditados = ps.stream().filter(p -> !p.futuro()).toList();
        double otorgados = acreditados.stream().mapToDouble(Periodo::otorgados).sum();
        double utilizados = acreditados.stream().mapToDouble(Periodo::utilizados).sum();
        double pendientes = acreditados.stream().mapToDouble(Periodo::pendientes).sum();
        if (pendienteObjetivo != null && e.id() > 1) {
            utilizados = otorgados - pendienteObjetivo;
            pendientes = pendienteObjetivo;
        }
        if (e.id() == 1L) {
            // Caso especial de la plantilla: el periodo no cerrado es 2024–2025 y reporta 2 días.
            return new Saldo(2, 17, 30, 13, 17, "2024–2025");
        }
        String noCerrado = acreditados.isEmpty() ? "—" : acreditados.get(acreditados.size() - 1).etiqueta();
        double disponible = e.isBaja() ? pendientes : pendientes;
        return new Saldo(disponible, pendientes, otorgados, utilizados, pendientes, noCerrado);
    }

    public List<Periodo> getPeriodos(long empleadoId) {
        return periodos.getOrDefault(empleadoId, List.of());
    }

    public Saldo getSaldo(long empleadoId) {
        Empleado e = empleadoRequerido(empleadoId);
        return saldos.computeIfAbsent(empleadoId, id -> calcularSaldo(e, null));
    }

    public Saldo getSaldo(Empleado e) {
        return getSaldo(e.id());
    }

    // ------------------------------------------------------------------ registros

    private void crearRegistros() {
        registros.put(1L, new ArrayList<>(List.of(
                new RegistroVacacion(1L, 1L, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 8), 7, "2024–2025",
                        EstadoRegistro.PROXIMO, "Se fue por el Aniversario de su boda", null, null, null, false),
                new RegistroVacacion(2L, 1L, LocalDate.of(2025, 5, 5), LocalDate.of(2025, 5, 10), 6, "2024–2025",
                        EstadoRegistro.FINALIZADO, null, null, null, null, false),
                new RegistroVacacion(3L, 1L, LocalDate.of(2025, 4, 12), LocalDate.of(2025, 4, 13), 2, "2024–2025",
                        EstadoRegistro.ANULADO, null, "Registro duplicado", "Lucía Mendoza", LocalDate.of(2026, 10, 27), true)
        )));
        registros.put(2L, new ArrayList<>(List.of(
                new RegistroVacacion(4L, 2L, LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 30), 5, "2023–2024",
                        EstadoRegistro.EN_CURSO, null, null, null, null, false))));
        registros.put(3L, new ArrayList<>(List.of(
                new RegistroVacacion(5L, 3L, LocalDate.of(2026, 10, 29), LocalDate.of(2026, 10, 31), 3, "2024–2025",
                        EstadoRegistro.PROXIMO, null, null, null, null, false))));
        registros.put(4L, new ArrayList<>(List.of(
                new RegistroVacacion(6L, 4L, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25), 7, "2024–2025",
                        EstadoRegistro.FINALIZADO, null, null, null, null, false))));
        registros.put(5L, new ArrayList<>(List.of(
                new RegistroVacacion(7L, 5L, LocalDate.of(2026, 10, 21), LocalDate.of(2026, 10, 27), 7, "2024–2025",
                        EstadoRegistro.EN_CURSO, null, null, null, null, false))));
        registros.put(6L, new ArrayList<>(List.of(
                new RegistroVacacion(8L, 6L, LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 31), 17, "2023–2024",
                        EstadoRegistro.EN_CURSO, null, null, null, null, false))));
        registros.put(10L, new ArrayList<>(List.of(
                new RegistroVacacion(9L, 10L, LocalDate.of(2026, 9, 29), LocalDate.of(2026, 10, 3), 5, "2024–2025",
                        EstadoRegistro.FINALIZADO, null, null, null, null, false))));
    }

    public List<RegistroVacacion> getRegistros(long empleadoId) {
        List<RegistroVacacion> lista = registros.getOrDefault(empleadoId, List.of());
        return lista.stream()
                .sorted(Comparator.comparing(RegistroVacacion::inicio).reversed())
                .toList();
    }

    public List<RegistroVacacion> getAnulaciones(long empleadoId) {
        return getRegistros(empleadoId).stream().filter(RegistroVacacion::isAnulado).toList();
    }

    public RegistroVacacion registroRequerido(long id) {
        return registros.values().stream().flatMap(List::stream)
                .filter(r -> r.id() == id).findFirst().orElseGet(() -> getRegistros(1).get(0));
    }

    // ------------------------------------------------------------------ comprobantes

    private void crearComprobantes() {
        long id = 1;
        comprobantes.add(new Comprobante(id++, "CV-2026-0025", 1L, "Ana Sofía Ramírez", "EMP-024", "Empresa Central",
                "Recepción", "Recepcionista", LocalDate.of(2024, 3, 15), LocalDate.of(2026, 10, 27),
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 8), 7, EstadoRegistro.PROXIMO, "2024–2025",
                "Cobertura coordinada con Recepción. Regreso: 09/11/2026.", null, null, null, 0));
        comprobantes.add(new Comprobante(id++, "CV-2026-0024", 3L, "Valeria Torres", "EMP-046", "Empresa Central",
                "Alimentos y bebidas", "Supervisora", LocalDate.of(2023, 1, 19), LocalDate.of(2026, 10, 26),
                LocalDate.of(2026, 10, 29), LocalDate.of(2026, 10, 31), 3, EstadoRegistro.PROXIMO, "2024–2025",
                null, null, null, null, 0));
        comprobantes.add(new Comprobante(id++, "CV-2026-0023", 2L, "Carlos Méndez", "EMP-018", "Empresa Central",
                "Mantenimiento", "Técnico", LocalDate.of(2022, 6, 8), LocalDate.of(2026, 10, 23),
                LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 30), 5, EstadoRegistro.EN_CURSO, "2023–2024",
                null, null, null, null, 0));
        comprobantes.add(new Comprobante(id++, "CV-2026-0022", 5L, "Elena Paredes", "EMP-067", "Empresa Central",
                "Recepción", "Recepcionista", LocalDate.of(2024, 9, 3), LocalDate.of(2026, 10, 20),
                LocalDate.of(2026, 10, 21), LocalDate.of(2026, 10, 27), 7, EstadoRegistro.EN_CURSO, "2024–2025",
                null, null, null, null, 0));
        comprobantes.add(new Comprobante(id++, "CV-2026-0021", 4L, "Diego Herrera", "EMP-031", "Empresa Costa",
                "Administración", "Analista", LocalDate.of(2021, 8, 12), LocalDate.of(2026, 10, 16),
                LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25), 7, EstadoRegistro.FINALIZADO, "2024–2025",
                null, null, null, null, 0));
        comprobantes.add(new Comprobante(id++, "CV-2026-0020", 6L, "Mariana López", "EMP-052", "Empresa Central",
                "Administración", "Coordinadora", LocalDate.of(2020, 4, 21), LocalDate.of(2026, 10, 14),
                LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 31), 17, EstadoRegistro.EN_CURSO, "2023–2024",
                null, null, null, null, 0));
        comprobantes.add(new Comprobante(id++, "CV-2026-0019", 1L, "Ana Sofía Ramírez", "EMP-024", "Empresa Central",
                "Recepción", "Recepcionista", LocalDate.of(2024, 3, 15), LocalDate.of(2026, 10, 27),
                LocalDate.of(2025, 4, 12), LocalDate.of(2025, 4, 13), 2, EstadoRegistro.ANULADO, "2024–2025",
                null, "Registro duplicado", "Lucía Mendoza", LocalDate.of(2026, 10, 27), 2));

        // Documentos adicionales (historial de 25 documentos del periodo 01/10/2026 – 27/10/2026).
        String[] docs = {"Pedro Morales", "José Aguilar", "Isabel Navarro", "Carlos Méndez", "Valeria Torres",
                "Diego Herrera", "Elena Paredes", "Mariana López", "José Aguilar", "Isabel Navarro", "Ana Sofía Ramírez"};
        for (int i = 0; i < 18; i++) {
            Empleado e = empleados.get((i * 5 + 2) % 12);
            LocalDate emision = HOY.minusDays(1 + i);
            LocalDate inicio = emision.plusDays(3);
            int dias = 2 + (i % 6);
            comprobantes.add(new Comprobante((long) id, "CV-2026-" + String.format("%04d", 18 - i), e.id(), e.nombre(),
                    e.codigo(), e.empresa(), e.departamento(), e.puesto(), e.ingreso(), emision, inicio,
                    inicio.plusDays(dias - 1L), dias, EstadoRegistro.FINALIZADO, "2024–2025", null, null, null, null, 0));
            id++;
        }
    }

    public List<Comprobante> getComprobantes() {
        return comprobantes.stream()
                .sorted(Comparator.comparing(Comprobante::emision).reversed()).toList();
    }

    public Comprobante comprobanteRequerido(long id) {
        return comprobantes.stream().filter(c -> c.id() == id).findFirst().orElse(comprobantes.get(0));
    }

    public List<CambioRegla> getCambiosRegla(long empleadoId) {
        // Sin cambios de regla registrados en los datos de demostración.
        return List.of();
    }

    // ------------------------------------------------------------------ buscador

    public static String normalizar(String texto) {
        if (texto == null) return "";
        String nfd = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    public Pagina<Empleado> buscarEmpleados(String texto, String estado, String empresa, String departamento,
                                            String saldoFiltro, int page, int size) {
        String qNorm = normalizar(texto);
        String[] tokens = qNorm.isEmpty() ? new String[0] : qNorm.split("\\s+");

        List<Empleado> filtrados = empleados.stream()
                .filter(e -> {
                    if (tokens.length == 0) return true;
                    String haystack = normalizar(e.nombre() + " " + e.codigo() + " " + e.departamento() + " " + e.empresa() + " " + e.puesto());
                    for (String t : tokens) {
                        if (!haystack.contains(t)) return false;
                    }
                    return true;
                })
                .filter(e -> estado == null || estado.isBlank() || estado.equals("TODOS") || e.estado().name().equals(estado))
                .filter(e -> empresa == null || empresa.isBlank() || empresa.equals("TODAS") || e.empresa().equals(empresa))
                .filter(e -> departamento == null || departamento.isBlank() || departamento.equals("TODOS")
                        || e.departamento().equals(departamento))
                .filter(e -> {
                    if (saldoFiltro == null || saldoFiltro.isBlank() || "TODOS".equalsIgnoreCase(saldoFiltro)) return true;
                    double tot = getSaldo(e.id()).acumuladoTotal();
                    if ("NEGATIVO".equalsIgnoreCase(saldoFiltro)) {
                        return tot < 0 || e.id() == 1L;
                    }
                    if ("POSITIVO".equalsIgnoreCase(saldoFiltro)) {
                        return tot >= 0;
                    }
                    return true;
                })
                .toList();

        int total = filtrados.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) size));
        int pagina = Math.min(Math.max(0, page), totalPages - 1);
        List<Empleado> items = filtrados.subList(Math.min(pagina * size, total), Math.min((pagina + 1) * size, total));
        return new Pagina<>(items, pagina, size, total, totalPages);
    }

    public Pagina<Comprobante> buscarComprobantes(String empresa, String texto, String departamento, LocalDate desde,
                                                  LocalDate hasta, String estado, int page, int size) {
        return buscarComprobantes(empresa, texto, departamento, desde, hasta, estado, null, page, size);
    }

    public Pagina<Comprobante> buscarComprobantes(String empresa, String texto, String departamento, LocalDate desde,
                                                  LocalDate hasta, String estado, String filtro, int page, int size) {
        String qNorm = normalizar(texto);
        String[] tokens = qNorm.isEmpty() ? new String[0] : qNorm.split("\\s+");
        boolean soloHoy = "hoy".equalsIgnoreCase(filtro);

        List<Comprobante> filtrados = getComprobantes().stream()
                .filter(c -> {
                    if (soloHoy) {
                        return c.estado() != EstadoRegistro.ANULADO &&
                                !HOY.isBefore(c.goceInicio()) && !HOY.isAfter(c.goceFin());
                    }
                    return true;
                })
                .filter(c -> empresa == null || empresa.isBlank() || empresa.equals("TODAS") || c.empresa().equals(empresa))
                .filter(c -> {
                    if (tokens.length == 0) return true;
                    String haystack = normalizar(c.empleado() + " " + c.codigo() + " " + c.departamento() + " " + c.empresa() + " " + c.puesto());
                    for (String t : tokens) {
                        if (!haystack.contains(t)) return false;
                    }
                    return true;
                })
                .filter(c -> departamento == null || departamento.isBlank() || departamento.equals("TODOS")
                        || c.departamento().equals(departamento))
                .filter(c -> soloHoy || desde == null || !c.emision().isBefore(desde))
                .filter(c -> soloHoy || hasta == null || !c.emision().isAfter(hasta))
                .filter(c -> estado == null || estado.isBlank() || estado.equals("TODOS") || c.estado().name().equals(estado))
                .toList();

        int total = filtrados.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) size));
        int pagina = Math.min(Math.max(0, page), totalPages - 1);
        List<Comprobante> items = filtrados.subList(Math.min(pagina * size, total), Math.min((pagina + 1) * size, total));
        return new Pagina<>(items, pagina, size, total, totalPages);
    }

    // ------------------------------------------------------------------ dashboard

    public Dashboard getDashboard() {
        List<Dashboard.SolicitudReciente> solicitudes = List.of(
                new Dashboard.SolicitudReciente("Ana Sofía Ramírez", "EMP-024", "02/11/2026 – 08/11/2026", 7, "Próximo(a) a gozar", "wine"),
                new Dashboard.SolicitudReciente("Carlos Méndez", "EMP-018", "26/10/2026 – 30/10/2026", 5, "En vacaciones", "warn"),
                new Dashboard.SolicitudReciente("Valeria Torres", "EMP-046", "29/10/2026 – 31/10/2026", 3, "Próximo(a) a gozar", "wine"),
                new Dashboard.SolicitudReciente("Diego Herrera", "EMP-031", "19/10/2026 – 25/10/2026", 7, "Finalizado", "green")
        );
        List<Dashboard.AvisoRegreso> regresos = List.of(
                new Dashboard.AvisoRegreso("EP", "Elena Paredes", "Recepción", LocalDate.of(2026, 10, 28)),
                new Dashboard.AvisoRegreso("CM", "Carlos Méndez", "Mantenimiento", LocalDate.of(2026, 10, 31)),
                new Dashboard.AvisoRegreso("VT", "Valeria Torres", "Alimentos y bebidas", LocalDate.of(2026, 11, 1)),
                new Dashboard.AvisoRegreso("ML", "Mariana López", "Administración", LocalDate.of(2026, 11, 1))
        );
        return new Dashboard(128, 8, 6, HOY, 9, LocalDate.of(2026, 10, 26), LocalDate.of(2026, 11, 1),
                4, LocalDate.of(2026, 10, 28), 1, solicitudes,
                "Ana Sofía Ramírez · 27/10/2026 · Lucía Mendoza", regresos, "Estela Choc", 3, 30);
    }

    // ------------------------------------------------------------------ reportes

    public ReporteVacaciones getReporte(String tipo, String periodo, String persona, String empresa,
                                        int anio, Month mes) {
        LocalDate desde;
        LocalDate hasta;
        String periodoTexto;
        if ("ANIO".equals(periodo)) {
            desde = LocalDate.of(anio, 1, 1);
            hasta = LocalDate.of(anio, 12, 31);
            periodoTexto = "Año " + anio;
        } else {
            YearMonth ym = YearMonth.of(anio, mes);
            desde = ym.atDay(1);
            hasta = ym.atEndOfMonth();
            periodoTexto = capitalizar(mes.getDisplayName(java.time.format.TextStyle.FULL, new Locale("es", "GT"))) + " " + anio;
        }
        LocalDate corte = hasta.isAfter(HOY) ? HOY : hasta;

        List<ReporteVacaciones.FilaReporte> filas = new ArrayList<>();
        double total = 0;
        for (Empleado e : empleados) {
            if ("PERSONA".equals(tipo) && persona != null && !persona.isBlank()) {
                String normQ = normalizar(persona).trim();
                String normNom = normalizar(e.nombre());
                String normCod = normalizar(e.codigo());
                String[] toks = normQ.split("\\s+");
                boolean match = true;
                for (String t : toks) {
                    if (!normNom.contains(t) && !normCod.contains(t)) {
                        match = false;
                        break;
                    }
                }
                if (!match) {
                    continue;
                }
            }
            if ("EMPRESA".equals(tipo) && empresa != null && !empresa.isBlank() && !empresa.equals("TODAS")
                    && !e.empresa().equals(empresa)) {
                continue;
            }
            for (RegistroVacacion r : getRegistros(e.id())) {
                if (r.isAnulado() || r.estado() == EstadoRegistro.PROXIMO) {
                    continue;
                }
                LocalDate ini = r.inicio().isAfter(desde) ? r.inicio() : desde;
                LocalDate fin = r.fin().isBefore(corte) ? r.fin() : corte;
                if (fin.isBefore(ini)) {
                    continue;
                }
                double dias = ChronoUnit.DAYS.between(ini, fin) + 1;
                total += dias;
                filas.add(new ReporteVacaciones.FilaReporte(e.nombre(), e.codigo(), e.empresa(), e.departamento(),
                        formato(r.inicio()) + " – " + formato(r.fin()), estadoReporte(r), dias));
            }
        }
        filas.sort(Comparator.comparing(ReporteVacaciones.FilaReporte::dias).reversed());

        Map<String, Double> porEmpresaMap = new LinkedHashMap<>();
        for (ReporteVacaciones.FilaReporte f : filas) {
            porEmpresaMap.merge(f.empresa(), f.dias(), Double::sum);
        }
        List<ReporteVacaciones.FilaReporte> porEmpresa = porEmpresaMap.entrySet().stream()
                        .map(en -> new ReporteVacaciones.FilaReporte(en.getKey(), "", en.getKey(), "", "", "", en.getValue()))
                .toList();

        String alcance = switch (tipo) {
            case "PERSONA" -> "Por persona · " + (persona == null || persona.isBlank() ? "todas las personas" : persona);
            case "EMPRESA" -> "Por empresa · " + (empresa == null || empresa.isBlank() ? "todas las empresas" : empresa);
            default -> "General · todas las personas y empresas";
        };

        int personasDistintas = (int) filas.stream().map(ReporteVacaciones.FilaReporte::nombre).distinct().count();

        return new ReporteVacaciones(alcance, periodoTexto, total, personasDistintas, porEmpresa.size(),
                "Del 1 al " + corte.getDayOfMonth() + " de "
                        + capitalizar(corte.getMonth().getDisplayName(java.time.format.TextStyle.FULL, new Locale("es", "GT")))
                        + " de " + corte.getYear(),
                filas.size() + (filas.size() == 1 ? " registro en el periodo" : " registros en el periodo"),
                String.join(" y ", porEmpresaMap.keySet()),
                porEmpresa, filas);
    }

    private String estadoReporte(RegistroVacacion r) {
        if (r.fin().isBefore(HOY)) {
            return "Finalizada";
        }
        if (r.fin().isEqual(HOY)) {
            return "Último día";
        }
        return "En curso";
    }

    private static String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) {
            return texto;
        }
        return texto.substring(0, 1).toUpperCase() + texto.substring(1);
    }

    public static String formato(LocalDate fecha) {
        return fecha == null ? "—" : String.format("%02d/%02d/%04d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    public static String formatoHora(LocalDateTime fechaHora) {
        if (fechaHora == null) {
            return "—";
        }
        return String.format("%02d/%02d/%04d %02d:%02d", fechaHora.getDayOfMonth(), fechaHora.getMonthValue(),
                fechaHora.getYear(), fechaHora.getHour(), fechaHora.getMinute());
    }
}
