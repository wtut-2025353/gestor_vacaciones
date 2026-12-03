package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.Dashboard;
import com.GHCorp.gestor_vacaciones.dto.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.entity.Configuracion;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.ConfiguracionRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpleadoRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Métricas reales del dashboard calculadas desde MySQL. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final String CLAVE_UMBRAL_ALERTA = "vacaciones.umbral_alerta";
    private static final int UMBRAL_ALERTA_DEFECTO = 30;

    private final EmpleadoRepository empleadoRepository;
    private final VacacionRegistroRepository registroRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final VacationCalculatorService calculator;

    public Dashboard obtenerDashboard() {
        LocalDate hoy = VacationCalculatorService.HOY;
        LocalDate semanaDesde = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate semanaHasta = hoy.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        List<Empleado> activos = empleadoRepository.findByEstado(
                com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
        List<Long> idsActivos = activos.stream().map(Empleado::getId).toList();
        Map<Long, VacationCalculatorService.Resultado> resultados =
                calculator.calcularResultadosPorIds(idsActivos);

        int plantillaActiva = activos.size();
        int empresas = (int) empleadoRepository.countEmpresasDistintasPorEstado(
                com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
        int deVacacionesHoy = (int) registroRepository.contarEmpleadosDeVacaciones(
                hoy, EstadoVacacion.ANULADA);
        int vacacionesSemana = (int) registroRepository.contarEmpleadosConVacacionesEntre(
                semanaDesde, semanaHasta, EstadoVacacion.ANULADA);
        int personasRegresan = (int) registroRepository.contarEmpleadosQueRegresanEntre(
                hoy, semanaHasta, EstadoVacacion.ANULADA);
        int saldosNegativos = (int) resultados.values().stream()
                .filter(res -> res.saldo().acumuladoTotal() < 0)
                .count();

        List<VacacionRegistro> proximos = registroRepository
                .findByEstadoNotAndFechaFinGreaterThanEqualOrderByFechaFinAsc(EstadoVacacion.ANULADA, hoy);
        LocalDate proximoRegreso = proximos.stream()
                .filter(registro -> !registro.getFechaFin().isAfter(semanaHasta))
                .findFirst()
                .map(DashboardService::fechaRegreso)
                .orElseGet(() -> proximos.stream().findFirst().map(DashboardService::fechaRegreso).orElse(null));

        List<Dashboard.AvisoRegreso> regresos = new ArrayList<>();
        List<VacacionRegistro> regresosSemana = proximos.stream()
                .filter(registro -> !registro.getFechaFin().isAfter(semanaHasta))
                .limit(4)
                .toList();
        if (regresosSemana.isEmpty()) {
            regresosSemana = proximos.stream().limit(4).toList();
        }
        for (VacacionRegistro registro : regresosSemana) {
            Empleado empleado = registro.getEmpleado();
            regresos.add(new Dashboard.AvisoRegreso(
                    iniciales(empleado.getNombreCompleto()),
                    empleado.getNombreCompleto(),
                    empleado.getDepartamento().getNombre(),
                    fechaRegreso(registro)));
        }

        // Las cargas masivas de Excel son historial, no solicitudes nuevas.
        // El dashboard prioriza los registros capturados manualmente.
        List<VacacionRegistro> recientes = registroRepository
                .findRecientesExcluyendoOrigen(EstadoVacacion.ANULADA,
                        VacacionRegistro.ORIGEN_IMPORTACION,
                        PageRequest.of(0, 5));
        List<Dashboard.SolicitudReciente> solicitudes = recientes.stream()
                .limit(4)
                .map(this::mapearSolicitud)
                .toList();

        String ultimoRegistro = recientes.stream()
                .findFirst()
                .map(registro -> registro.getEmpleado().getNombreCompleto()
                        + " · " + formato(registro.getFechaRegistro() == null
                        ? null : registro.getFechaRegistro().toLocalDate())
                        + " · " + registro.getUsuarioRegistro().getNombreCompleto())
                .orElse("Sin solicitudes manuales recientes");

        List<Empleado> conAlertaAntiguedad = activos.stream()
                .filter(empleado -> {
                    VacationCalculatorService.Resultado res = resultados.get(empleado.getId());
                    return res != null && EmpleadoService.tieneTresAniosAcumulados(res.periodos());
                })
                .toList();
        int totalAvisos = conAlertaAntiguedad.size();
        String avisoNombre = totalAvisos > 0 ? conAlertaAntiguedad.get(0).getNombreCompleto() : "—";
        int avisoAnios = totalAvisos;

        return new Dashboard(
                plantillaActiva,
                empresas,
                deVacacionesHoy,
                hoy,
                vacacionesSemana,
                semanaDesde,
                semanaHasta,
                personasRegresan,
                proximoRegreso,
                saldosNegativos,
                solicitudes,
                ultimoRegistro,
                regresos,
                avisoNombre,
                avisoAnios,
                obtenerUmbralAlerta());
    }

    private Dashboard.SolicitudReciente mapearSolicitud(VacacionRegistro registro) {
        EstadoRegistro estado = mapearEstado(registro.getEstado());
        return new Dashboard.SolicitudReciente(
                registro.getEmpleado().getNombreCompleto(),
                "",
                formato(registro.getFechaInicio()) + " - " + formato(registro.getFechaFin()),
                registro.getDiasDescontados() == null ? 0 : registro.getDiasDescontados().doubleValue(),
                estado.getEtiqueta(),
                claseEstado(estado));
    }

    public int obtenerUmbralAlerta() {
        return configuracionRepository.findById(CLAVE_UMBRAL_ALERTA)
                .map(configuracion -> {
                    String valor = configuracion.getValor();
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

    @Transactional
    public void guardarUmbralAlerta(int umbral) {
        if (umbral < 1 || umbral > 100) {
            throw new IllegalArgumentException("El umbral de alerta debe estar entre 1 y 100.");
        }
        Configuracion configuracion = configuracionRepository.findById(CLAVE_UMBRAL_ALERTA)
                .orElseGet(() -> Configuracion.builder()
                        .clave(CLAVE_UMBRAL_ALERTA)
                        .descripcion("Umbral porcentual para alertas de coincidencia departamental")
                        .build());
        configuracion.setValor(String.valueOf(umbral));
        configuracionRepository.save(configuracion);
    }

    private static LocalDate fechaRegreso(VacacionRegistro registro) {
        return registro.getFechaRegreso() != null
                ? registro.getFechaRegreso()
                : registro.getFechaFin().plusDays(1);
    }

    private static EstadoRegistro mapearEstado(EstadoVacacion estado) {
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

    private static String claseEstado(EstadoRegistro estado) {
        return switch (estado) {
            case PROXIMO -> "wine";
            case EN_CURSO -> "warn";
            case FINALIZADO -> "green";
            case ANULADO -> "error";
        };
    }

    private static String iniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "—";
        }
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        return (partes[0].charAt(0) + "" + partes[partes.length - 1].charAt(0)).toUpperCase();
    }

    private static String formato(LocalDate fecha) {
        return fecha == null ? "—" : String.format("%02d/%02d/%04d",
                fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }
}
