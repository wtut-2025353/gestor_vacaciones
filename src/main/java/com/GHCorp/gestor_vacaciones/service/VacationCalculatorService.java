package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.Saldo;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Cálculo de periodos, saldos y distribución FIFO sobre las entidades JPA.
 *
 * <p>La fecha de corte es la fecha real del servidor. No se usa información de
 * demostración en la lógica de negocio.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VacationCalculatorService {

    /** Fecha de corte real usada para acreditaciones, estados y reportes. */
    public static final LocalDate HOY = LocalDate.now();

    private final PeriodoAcreditadoRepository periodoRepository;
    private final VacacionRegistroRepository registroRepository;

    // ------------------------------------------------------------------ API pública

    public List<Periodo> calcularPeriodos(Long empleadoId) {
        Resultado resultado = calcular(empleadoId);
        return resultado.periodos();
    }

    /** Resultado completo (periodos, saldo y origen FIFO por registro). */
    public Resultado calcularResultado(Long empleadoId) {
        return calcular(empleadoId);
    }

    public List<Periodo> calcularPeriodos(Empleado empleado) {
        return calcular(empleado.getId()).periodos();
    }

    public Saldo calcularSaldo(Long empleadoId) {
        return calcular(empleadoId).saldo();
    }

    public Saldo calcularSaldo(Empleado empleado) {
        return calcular(empleado.getId()).saldo();
    }

    /** Calcula los saldos de varios colaboradores con tres consultas en total. */
    public Map<Long, Saldo> calcularSaldos(Collection<Empleado> empleados) {
        if (empleados == null || empleados.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = empleados.stream().map(Empleado::getId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<PeriodoAcreditado>> periodosPorEmpleado = new HashMap<>();
        for (PeriodoAcreditado periodo : periodoRepository
                .findByEmpleadoIdInOrderByEmpleadoIdAscNumeroAniversarioAsc(ids)) {
            periodosPorEmpleado.computeIfAbsent(periodo.getEmpleado().getId(), key -> new ArrayList<>())
                    .add(periodo);
        }

        Map<Long, List<VacacionRegistro>> registrosPorEmpleado = new HashMap<>();
        for (VacacionRegistro registro : registroRepository
                .findByEmpleadoIdInAndEstadoNotOrderByEmpleadoIdAscFechaInicioAsc(ids, EstadoVacacion.ANULADA)) {
            registrosPorEmpleado.computeIfAbsent(registro.getEmpleado().getId(), key -> new ArrayList<>())
                    .add(registro);
        }

        Map<Long, Saldo> saldos = new LinkedHashMap<>();
        for (Empleado empleado : empleados) {
            Resultado resultado = calcular(empleado.getId(),
                    periodosPorEmpleado.getOrDefault(empleado.getId(), List.of()),
                    registrosPorEmpleado.getOrDefault(empleado.getId(), List.of()));
            saldos.put(empleado.getId(), resultado.saldo());
        }
        return saldos;
    }

    /** Etiqueta del periodo aplicado a cada registro (para "periodo de origen"). */
    public Map<Long, String> periodosPorRegistro(Long empleadoId) {
        return calcular(empleadoId).periodoPorRegistro();
    }

    /**
     * Distribuye una solicitud FIFO sobre los periodos ya acreditados.
     * El excedente se refleja como saldo negativo en el último periodo acreditado.
     */
    public Distribucion distribuir(Empleado empleado, double diasSolicitados) {
        Resultado resultado = calcular(empleado.getId());
        List<Periodo> acreditados = resultado.periodos().stream()
                .filter(periodo -> !periodo.futuro())
                .toList();

        List<Aplicacion> aplicaciones = new ArrayList<>();
        double restante = Math.max(0, diasSolicitados);
        for (Periodo periodo : acreditados) {
            double disponible = Math.max(0, periodo.pendientes());
            double aplicado = Math.min(disponible, restante);
            if (aplicado > 0.0001) {
                aplicaciones.add(new Aplicacion(periodo.id(), periodo.etiqueta(), redondear(aplicado)));
                restante = redondear(restante - aplicado);
            }
            if (restante <= 0.0001) {
                break;
            }
        }

        boolean dejaSaldoNegativo = restante > 0.0001;
        if (dejaSaldoNegativo && !acreditados.isEmpty()) {
            Periodo ultimo = acreditados.get(acreditados.size() - 1);
            aplicaciones.add(new Aplicacion(ultimo.id(), ultimo.etiqueta(), redondear(restante)));
            restante = 0;
        }

        return new Distribucion(aplicaciones, dejaSaldoNegativo, redondear(restante));
    }

    // ------------------------------------------------------------------ cálculo central

    private Resultado calcular(Long empleadoId) {
        List<PeriodoAcreditado> periodos = periodoRepository
                .findByEmpleadoIdOrderByNumeroAniversarioAsc(empleadoId);
        List<VacacionRegistro> registros = registroRepository
                .findByEmpleadoIdAndEstadoNotOrderByFechaInicioDesc(empleadoId, EstadoVacacion.ANULADA);
        return calcular(empleadoId, periodos, registros);
    }

    private Resultado calcular(Long empleadoId,
                               List<PeriodoAcreditado> periodos,
                               List<VacacionRegistro> registros) {
        List<PeriodoAcreditado> ordenados = new ArrayList<>(periodos == null ? List.of() : periodos);
        ordenados.sort(Comparator
                .comparingInt(PeriodoAcreditado::getNumeroAniversario)
                .thenComparing(PeriodoAcreditado::getFechaInicio));

        int totalPeriodos = ordenados.size();
        boolean[] futuro = new boolean[totalPeriodos];
        double[] otorgados = new double[totalPeriodos];
        double[] utilizados = new double[totalPeriodos];
        String[] etiquetas = new String[totalPeriodos];
        int ultimoAcreditado = -1;
        double totalOtorgado = 0;

        for (int i = 0; i < totalPeriodos; i++) {
            PeriodoAcreditado periodo = ordenados.get(i);
            LocalDate acreditacion = periodo.getFechaAcreditacion();
            futuro[i] = acreditacion == null || acreditacion.isAfter(HOY);
            otorgados[i] = numero(periodo.getDiasOtorgados());
            etiquetas[i] = etiqueta(periodo);
            if (!futuro[i]) {
                ultimoAcreditado = i;
                totalOtorgado += otorgados[i];
            }
        }

        List<VacacionRegistro> registrosOrdenados = new ArrayList<>(
                registros == null ? List.of() : registros);
        registrosOrdenados.sort(Comparator
                .comparing(VacacionRegistro::getFechaInicio)
                .thenComparing(VacacionRegistro::getId));

        Map<Long, String> periodoPorRegistro = new HashMap<>();
        double totalUtilizado = 0;

        for (VacacionRegistro registro : registrosOrdenados) {
            if (registro.getEstado() == EstadoVacacion.ANULADA) {
                continue;
            }
            double dias = numero(registro.getDiasDescontados());
            totalUtilizado += dias;
            double restante = dias;
            String primerPeriodo = null;

            for (int i = 0; i < totalPeriodos && restante > 0.0001; i++) {
                if (futuro[i]) {
                    continue;
                }
                double disponible = Math.max(0, otorgados[i] - utilizados[i]);
                double aplicado = Math.min(disponible, restante);
                if (aplicado > 0.0001) {
                    utilizados[i] += aplicado;
                    restante = redondear(restante - aplicado);
                    if (primerPeriodo == null) {
                        primerPeriodo = etiquetas[i];
                    }
                }
            }

            if (restante > 0.0001 && ultimoAcreditado >= 0) {
                // El excedente se descuenta del último periodo acreditado y deja saldo negativo.
                utilizados[ultimoAcreditado] += restante;
                if (primerPeriodo == null) {
                    primerPeriodo = etiquetas[ultimoAcreditado];
                }
            }

            periodoPorRegistro.put(registro.getId(),
                    primerPeriodo != null ? primerPeriodo : primerPeriodoAcreditado(etiquetas, futuro));
        }

        List<Periodo> periodosDto = new ArrayList<>(totalPeriodos);
        for (int i = 0; i < totalPeriodos; i++) {
            PeriodoAcreditado periodo = ordenados.get(i);
            LocalDate acreditacion = periodo.getFechaAcreditacion() != null
                    ? periodo.getFechaAcreditacion()
                    : periodo.getFechaFin().plusDays(1);
            double pendientes = futuro[i] ? 0 : redondear(otorgados[i] - utilizados[i]);
            String condicion = futuro[i]
                    ? "Próximo aniversario"
                    : (pendientes < 0 ? "Saldo negativo" : "Disponible");
            periodosDto.add(new Periodo(
                    periodo.getId(),
                    empleadoId,
                    etiquetas[i],
                    periodo.getFechaInicio(),
                    periodo.getFechaFin(),
                    acreditacion,
                    redondear(otorgados[i]),
                    redondear(utilizados[i]),
                    pendientes,
                    condicion,
                    i == ultimoAcreditado,
                    periodo.isAbiertoAnticipado(),
                    futuro[i]));
        }

        double pendientesTotal = redondear(totalOtorgado - totalUtilizado);
        double disponibleNoCerrado = ultimoAcreditado >= 0
                ? redondear(otorgados[ultimoAcreditado] - utilizados[ultimoAcreditado])
                : 0;
        String periodoNoCerrado = ultimoAcreditado >= 0 ? etiquetas[ultimoAcreditado] : "—";

        Saldo saldo = new Saldo(
                disponibleNoCerrado,
                pendientesTotal,
                redondear(totalOtorgado),
                redondear(totalUtilizado),
                pendientesTotal,
                periodoNoCerrado);

        return new Resultado(List.copyOf(periodosDto), saldo, Map.copyOf(periodoPorRegistro));
    }

    private static String primerPeriodoAcreditado(String[] etiquetas, boolean[] futuro) {
        for (int i = 0; i < etiquetas.length; i++) {
            if (!futuro[i]) {
                return etiquetas[i];
            }
        }
        return "—";
    }

    private static String etiqueta(PeriodoAcreditado periodo) {
        LocalDate inicio = periodo.getFechaInicio();
        LocalDate acreditacion = periodo.getFechaAcreditacion() != null
                ? periodo.getFechaAcreditacion()
                : periodo.getFechaFin().plusDays(1);
        return inicio.getYear() + "–" + acreditacion.getYear();
    }

    private static double numero(BigDecimal valor) {
        return valor == null ? 0 : valor.doubleValue();
    }

    public static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    // ------------------------------------------------------------------ records auxiliares

    public record Aplicacion(Long periodoId, String etiqueta, double dias) {
    }

    public record Distribucion(List<Aplicacion> aplicaciones, boolean dejaSaldoNegativo, double excedente) {
    }

    public record Resultado(List<Periodo> periodos, Saldo saldo, Map<Long, String> periodoPorRegistro) {
    }
}
