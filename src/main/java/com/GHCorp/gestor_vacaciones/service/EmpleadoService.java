package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.util.TextoUtils;
import com.GHCorp.gestor_vacaciones.dto.Pagina;
import com.GHCorp.gestor_vacaciones.dto.CambioRegla;
import com.GHCorp.gestor_vacaciones.dto.Empleado;
import com.GHCorp.gestor_vacaciones.dto.Empresa;
import com.GHCorp.gestor_vacaciones.dto.EstadoEmpleado;
import com.GHCorp.gestor_vacaciones.dto.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.dto.Saldo;
import com.GHCorp.gestor_vacaciones.entity.Anulacion;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.ReglaIndividual;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.AnulacionRepository;
import com.GHCorp.gestor_vacaciones.repository.ComprobanteRepository;
import com.GHCorp.gestor_vacaciones.repository.DepartamentoRepository;
import com.GHCorp.gestor_vacaciones.repository.DistribucionFifoRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpleadoRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpresaRepository;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.ReglaIndividualRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Servicio de consulta y mantenimiento de colaboradores. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class EmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final ReglaIndividualRepository reglaRepository;
    private final EmpresaRepository empresaRepository;
    private final DepartamentoRepository departamentoRepository;
    private final VacacionRegistroRepository registroRepository;
    private final AnulacionRepository anulacionRepository;
    private final ComprobanteRepository comprobanteRepository;
    private final DistribucionFifoRepository distribucionRepository;
    private final PeriodoAcreditadoRepository periodoRepository;
    private final VacationCalculatorService calculator;

    // ------------------------------------------------------------------ búsqueda / directorio

    public Pagina<Empleado> buscarEmpleados(String texto, String estado, String empresa,
                                             String departamento, String saldoFiltro,
                                             int page, int size) {
        int tamano = Math.max(1, size);

        // Una sola consulta con joins (empresa/departamento); el resto del
        // filtrado se resuelve en memoria igual que la búsqueda por texto.
        List<com.GHCorp.gestor_vacaciones.entity.Empleado> base =
                empleadoRepository.findAllByOrderByNombreCompletoAsc().stream()
                        .filter(empleado -> coincideEstado(empleado, estado))
                        .filter(empleado -> coincideEmpresa(empleado, empresa))
                        .filter(empleado -> coincideDepartamento(empleado, departamento))
                        .toList();

        String consulta = TextoUtils.normalizar(texto);
        String[] tokens = consulta.isBlank() ? new String[0] : consulta.split("\\s+");
        List<com.GHCorp.gestor_vacaciones.entity.Empleado> filtrados = base.stream()
                .filter(empleado -> coincideTexto(empleado, tokens))
                .toList();

        String filtroSaldo = saldoFiltro == null || saldoFiltro.isBlank() ? "TODOS" : saldoFiltro.toUpperCase();
        if (!"TODOS".equals(filtroSaldo)) {
            Map<Long, Saldo> saldos = calculator.calcularSaldos(filtrados);
            filtrados = filtrados.stream()
                    .filter(empleado -> {
                        Saldo saldo = saldos.getOrDefault(empleado.getId(),
                                new Saldo(0, 0, 0, 0, 0, "—"));
                        return "NEGATIVO".equals(filtroSaldo)
                                ? saldo.acumuladoTotal() < 0
                                : saldo.acumuladoTotal() >= 0;
                    })
                    .toList();
        }

        int total = filtrados.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) tamano));
        int pagina = Math.min(Math.max(0, page), totalPages - 1);
        int desde = Math.min(pagina * tamano, total);
        int hasta = Math.min((pagina + 1) * tamano, total);

        Map<Long, ReglaIndividual> reglas = reglasPorEmpleado();
        List<Empleado> items = filtrados.subList(desde, hasta).stream()
                .map(empleado -> mapear(empleado, reglas.get(empleado.getId())))
                .toList();

        return new Pagina<>(items, pagina, tamano, total, totalPages);
    }

    public Empleado obtenerPorId(Long id) {
        return mapear(obtenerEntidad(id), reglaRepository.findByEmpleadoId(id).orElse(null));
    }

    public com.GHCorp.gestor_vacaciones.entity.Empleado obtenerEntidad(Long id) {
        return empleadoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el colaborador con id " + id));
    }

    public List<Empleado> listarColaboradores() {
        Map<Long, ReglaIndividual> reglas = reglasPorEmpleado();
        return empleadoRepository.findAllByOrderByNombreCompletoAsc().stream()
                .map(empleado -> mapear(empleado, reglas.get(empleado.getId())))
                .toList();
    }

    public List<Empresa> listarEmpresas() {
        return empresaRepository.findAllByOrderByNombreAsc().stream()
                .map(empresa -> new Empresa(empresa.getId(), empresa.getNombre()))
                .toList();
    }

    public List<String> listarDepartamentos() {
        return departamentoRepository.findNombresDistintos();
    }

    public long totalActivos() {
        return empleadoRepository.countByEstado(
                com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
    }

    public long totalEmpleados() {
        return empleadoRepository.count();
    }

    // ------------------------------------------------------------------ periodos / registros / saldo

    @Transactional
    public void sincronizarPeriodosActivo(Long empleadoId) {
        if (empleadoId == null) return;
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = empleadoRepository.findById(empleadoId).orElse(null);
        if (empleado == null || empleado.getEstado() != com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO
                || empleado.getFechaIngreso() == null) {
            return;
        }

        List<PeriodoAcreditado> existentes = periodoRepository
                .findByEmpleadoIdOrderByNumeroAniversarioAsc(empleadoId);

        ReglaIndividual regla = reglaRepository.findByEmpleadoId(empleadoId).orElse(null);
        BigDecimal diasBase = regla == null || regla.getDiasBase() == null
                ? new BigDecimal("15.00") : regla.getDiasBase();
        BigDecimal incAnual = regla == null || regla.getIncrementoAnual() == null
                ? BigDecimal.ZERO : regla.getIncrementoAnual();
        BigDecimal tope = regla == null || regla.getTopeMaximo() == null
                ? BigDecimal.ZERO : regla.getTopeMaximo();
        int desdeAniv = regla == null ? 0 : regla.getAniversarioInicioIncremento();

        LocalDate cursorInicio;
        int nextAniv;
        if (existentes.isEmpty()) {
            cursorInicio = empleado.getFechaIngreso();
            nextAniv = 1;
        } else {
            PeriodoAcreditado ultimo = existentes.get(existentes.size() - 1);
            cursorInicio = ultimo.getFechaFin().plusDays(1);
            nextAniv = ultimo.getNumeroAniversario() + 1;
        }

        LocalDate hoy = LocalDate.now();
        boolean nuevos = false;
        while (cursorInicio.isBefore(hoy) || cursorInicio.isEqual(hoy)) {
            LocalDate cursorFin = cursorInicio.plusYears(1).minusDays(1);
            LocalDate cursorAcred = cursorFin.plusDays(1);

            BigDecimal dias = diasBase;
            if (desdeAniv > 0 && nextAniv >= desdeAniv && incAnual.compareTo(BigDecimal.ZERO) > 0) {
                int aniosIncremento = nextAniv - desdeAniv + 1;
                dias = dias.add(incAnual.multiply(BigDecimal.valueOf(aniosIncremento)));
            }
            if (tope.compareTo(BigDecimal.ZERO) > 0 && dias.compareTo(tope) > 0) {
                dias = tope;
            }

            boolean yaAcreditado = !cursorAcred.isAfter(hoy);

            periodoRepository.save(PeriodoAcreditado.builder()
                    .empleado(empleado)
                    .numeroAniversario(nextAniv)
                    .fechaInicio(cursorInicio)
                    .fechaFin(cursorFin)
                    .fechaAcreditacion(cursorAcred)
                    .diasOtorgados(dias)
                    .pendientesDias(yaAcreditado ? dias : BigDecimal.ZERO)
                    .diasProporcionales(false)
                    .abiertoAnticipado(!yaAcreditado)
                    .build());

            nuevos = true;
            nextAniv++;
            cursorInicio = cursorFin.plusDays(1);
        }

        if (nuevos) {
            periodoRepository.flush();
        }
    }

    @Transactional
    public List<Periodo> obtenerPeriodos(Long empleadoId) {
        sincronizarPeriodosActivo(empleadoId);
        return calculator.calcularPeriodos(empleadoId);
    }

    public List<RegistroVacacion> obtenerRegistros(Long empleadoId) {
        List<VacacionRegistro> registros = registroRepository
                .findByEmpleadoIdOrderByFechaInicioDesc(empleadoId);
        if (registros.isEmpty()) {
            return List.of();
        }

        Map<Long, Anulacion> anulaciones = new HashMap<>();
        for (Anulacion anulacion : anulacionRepository
                .findByVacacionRegistroEmpleadoIdOrderByFechaAnulacionDesc(empleadoId)) {
            anulaciones.put(anulacion.getVacacionRegistro().getId(), anulacion);
        }

        VacationCalculatorService.Resultado resultado = calculator.calcularResultado(empleadoId);

        return registros.stream()
                .map(registro -> {
                    Anulacion anulacion = anulaciones.get(registro.getId());
                    String periodoOrigen = resultado.periodoPorRegistro().get(registro.getId());
                    if (periodoOrigen == null) {
                        periodoOrigen = periodoPorFecha(resultado, registro);
                    }
                    return new RegistroVacacion(
                            registro.getId(),
                            empleadoId,
                            registro.getFechaInicio(),
                            registro.getFechaFin(),
                            numero(registro.getDiasDescontados()),
                            periodoOrigen,
                            mapearEstado(registro.getEstado()),
                            registro.getNotas(),
                            anulacion == null ? null : anulacion.getMotivo(),
                            anulacion == null ? null : anulacion.getUsuarioAnulo().getNombreCompleto(),
                            anulacion == null ? null : anulacion.getFechaAnulacion().toLocalDate(),
                            registro.getEstado() == com.GHCorp.gestor_vacaciones.entity.EstadoVacacion.ANULADA);
                })
                .toList();
    }

    public List<RegistroVacacion> obtenerAnulaciones(Long empleadoId) {
        return obtenerRegistros(empleadoId).stream()
                .filter(RegistroVacacion::isAnulado)
                .toList();
    }

    public List<CambioRegla> obtenerCambiosRegla(Long empleadoId) {
        // La tabla de auditoría de reglas no forma parte del esquema actual.
        return List.of();
    }

    @Transactional
    public Saldo obtenerSaldo(Empleado empleado) {
        if (empleado != null && empleado.id() != null) {
            sincronizarPeriodosActivo(empleado.id());
            return calculator.calcularSaldo(empleado.id());
        }
        return new Saldo(0, 0, 0, 0, 0, "—");
    }

    @Transactional
    public Saldo obtenerSaldo(Long empleadoId) {
        sincronizarPeriodosActivo(empleadoId);
        return calculator.calcularSaldo(empleadoId);
    }

    public boolean tieneAvisoTresAnios(Long empleadoId) {
        return calculator.calcularPeriodos(empleadoId).stream()
                .filter(periodo -> !periodo.futuro() && periodo.pendientes() > 0)
                .anyMatch(periodo -> periodo.fin() != null
                        && periodo.fin().isBefore(VacationCalculatorService.HOY.minusYears(3)));
    }

    // ------------------------------------------------------------------ acciones

    @Transactional
    public void darDeBaja(Long empleadoId, String motivo, LocalDate fecha, String notas) {
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        empleado.setEstado(com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.DADO_DE_BAJA);
        empleado.setMotivoBaja(motivo == null || motivo.isBlank() ? "Renuncia / despido" : motivo);
        empleado.setFechaBaja(fecha == null ? VacationCalculatorService.HOY : fecha);
        empleado.setNotasBaja(notas);
        empleadoRepository.save(empleado);
        log.info("Colaborador dado de baja: id={} motivo={}", empleadoId, empleado.getMotivoBaja());
    }

    @Transactional
    public void eliminar(Long empleadoId) {
        obtenerEntidad(empleadoId);

        // El orden respeta las claves foráneas del esquema.
        anulacionRepository.deleteByEmpleadoId(empleadoId);
        distribucionRepository.deleteByEmpleadoId(empleadoId);
        comprobanteRepository.deleteByEmpleadoId(empleadoId);
        registroRepository.deleteByEmpleadoId(empleadoId);
        periodoRepository.deleteByEmpleadoId(empleadoId);
        reglaRepository.deleteByEmpleadoId(empleadoId);
        empleadoRepository.deleteById(empleadoId);
        log.info("Colaborador eliminado permanentemente: id={}", empleadoId);
    }

    @Transactional
    public void reactivar(Long empleadoId, LocalDate nuevoIngreso) {
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        empleado.setEstado(com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
        empleado.setFechaIngreso(nuevoIngreso == null ? VacationCalculatorService.HOY : nuevoIngreso);
        empleado.setMotivoBaja(null);
        empleado.setFechaBaja(null);
        empleado.setNotasBaja(null);
        empleadoRepository.save(empleado);
        log.info("Colaborador reactivado: id={} nuevoIngreso={}", empleadoId, empleado.getFechaIngreso());
    }

    @Transactional
    public void actualizarRegla(Long empleadoId, BigDecimal diasBase, BigDecimal incremento,
                                BigDecimal tope, Integer desdeAniversario) {
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        ReglaIndividual regla = reglaRepository.findByEmpleadoId(empleadoId)
                .orElseGet(() -> ReglaIndividual.builder().empleado(empleado).build());
        if (diasBase != null) {
            regla.setDiasBase(diasBase);
        }
        if (incremento != null) {
            regla.setIncrementoAnual(incremento);
        }
        if (tope != null) {
            regla.setTopeMaximo(tope);
        }
        if (desdeAniversario != null) {
            regla.setAniversarioInicioIncremento(desdeAniversario);
        }
        reglaRepository.save(regla);
        log.info("Regla individual actualizada: empleadoId={}", empleadoId);
    }

    // ------------------------------------------------------------------ mapeo a la vista

    private Map<Long, ReglaIndividual> reglasPorEmpleado() {
        Map<Long, ReglaIndividual> reglas = new HashMap<>();
        for (ReglaIndividual regla : reglaRepository.findAll()) {
            reglas.put(regla.getEmpleado().getId(), regla);
        }
        return reglas;
    }

    private static boolean coincideEstado(
            com.GHCorp.gestor_vacaciones.entity.Empleado empleado, String estado) {
        if (estado == null || estado.isBlank() || "TODOS".equalsIgnoreCase(estado)) {
            return true;
        }
        return switch (estado.toUpperCase()) {
            case "ACTIVO" -> empleado.getEstado()
                    == com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO;
            case "BAJA", "DADO_DE_BAJA" -> empleado.getEstado()
                    == com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.DADO_DE_BAJA;
            case "INACTIVO" -> empleado.getEstado()
                    == com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.INACTIVO;
            default -> true;
        };
    }

    private static boolean coincideEmpresa(
            com.GHCorp.gestor_vacaciones.entity.Empleado empleado, String empresa) {
        return empresa == null || empresa.isBlank() || "TODAS".equalsIgnoreCase(empresa)
                || empresa.equals(empleado.getEmpresa().getNombre());
    }

    private static boolean coincideDepartamento(
            com.GHCorp.gestor_vacaciones.entity.Empleado empleado, String departamento) {
        return departamento == null || departamento.isBlank() || "TODOS".equalsIgnoreCase(departamento)
                || departamento.equals(empleado.getDepartamento().getNombre());
    }

    private static boolean coincideTexto(com.GHCorp.gestor_vacaciones.entity.Empleado empleado, String[] tokens) {
        if (tokens.length == 0) {
            return true;
        }
        String texto = TextoUtils.normalizar(
                empleado.getNombreCompleto() + " "
                        + valor(empleado.getDepartamento().getNombre()) + " "
                        + valor(empleado.getEmpresa().getNombre()) + " "
                        + valor(empleado.getPuesto()));
        for (String token : tokens) {
            if (!texto.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private Empleado mapear(com.GHCorp.gestor_vacaciones.entity.Empleado empleado, ReglaIndividual regla) {
        return new Empleado(
                empleado.getId(),
                "",
                empleado.getNombreCompleto(),
                empleado.getEmpresa().getNombre(),
                empleado.getDepartamento().getNombre(),
                empleado.getPuesto(),
                empleado.getFechaIngreso(),
                mapearEstado(empleado.getEstado()),
                empleado.getCorreo(),
                empleado.getTelefono(),
                regla == null ? 15 : entero(regla.getDiasBase()),
                regla == null ? 0 : entero(regla.getIncrementoAnual()),
                regla == null ? 0 : entero(regla.getTopeMaximo()),
                regla == null ? 0 : regla.getAniversarioInicioIncremento(),
                empleado.getMotivoBaja(),
                empleado.getFechaBaja());
    }

    private static String periodoPorFecha(VacationCalculatorService.Resultado resultado,
                                          VacacionRegistro registro) {
        if (resultado == null || resultado.periodos().isEmpty()) {
            return "—";
        }        return resultado.periodos().stream()
                .filter(periodo -> !periodo.futuro())
                .filter(periodo -> !registro.getFechaInicio().isBefore(periodo.inicio())
                        && !registro.getFechaInicio().isAfter(periodo.fin()))
                .map(Periodo::etiqueta)
                .findFirst()
                .orElseGet(() -> resultado.periodos().stream()
                        .filter(periodo -> !periodo.futuro())
                        .map(Periodo::etiqueta)
                        .findFirst()
                        .orElse("—"));
    }

    private static EstadoEmpleado mapearEstado(
            com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado estado) {
        if (estado == null) {
            return EstadoEmpleado.ACTIVO;
        }
        return switch (estado) {
            case ACTIVO -> EstadoEmpleado.ACTIVO;
            case DADO_DE_BAJA -> EstadoEmpleado.BAJA;
            case INACTIVO -> EstadoEmpleado.INACTIVO;
        };
    }

    private static EstadoRegistro mapearEstado(
            com.GHCorp.gestor_vacaciones.entity.EstadoVacacion estado) {
        if (estado == null) {
            return EstadoRegistro.FINALIZADO;
        }
        return switch (estado) {
            case REGISTRADA -> EstadoRegistro.PROXIMO;
            case EN_CURSO -> EstadoRegistro.EN_CURSO;
            case FINALIZADA -> EstadoRegistro.FINALIZADO;
            case ANULADA -> EstadoRegistro.ANULADO;
        };
    }

    private static int entero(BigDecimal valor) {
        return valor == null ? 0 : valor.intValue();
    }

    private static double numero(BigDecimal valor) {
        return valor == null ? 0 : valor.doubleValue();
    }

    private static String valor(String valor) {
        return valor == null ? "" : valor;
    }
}
