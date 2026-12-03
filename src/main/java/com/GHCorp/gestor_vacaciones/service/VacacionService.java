package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.entity.Anulacion;
import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.DistribucionFifo;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.TipoComprobante;
import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.AnulacionRepository;
import com.GHCorp.gestor_vacaciones.repository.ComprobanteRepository;
import com.GHCorp.gestor_vacaciones.repository.DistribucionFifoRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpleadoRepository;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VacacionService {

    private final VacacionRegistroRepository registroRepository;
    private final DistribucionFifoRepository distribucionRepository;
    private final PeriodoAcreditadoRepository periodoRepository;
    private final ComprobanteRepository comprobanteRepository;
    private final AnulacionRepository anulacionRepository;
    private final UsuarioRrhhRepository usuarioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final VacationCalculatorService calculator;

    /**
     * Registra un goce, aplica FIFO, actualiza el saldo persistido de cada periodo
     * y emite el comprobante de goce.
     *
     * @param permitirNegativo si es {@code false} la operación falla cuando el goce excede el saldo.
     */
    @Transactional
    public VacacionRegistro registrar(Empleado empleado,
                                      LocalDate inicio,
                                      LocalDate fin,
                                      BigDecimal dias,
                                      String notas,
                                      boolean permitirNegativo) {
        return registrar(empleado, inicio, fin, null, dias, notas, permitirNegativo,
                VacacionRegistro.ORIGEN_MANUAL);
    }

    /**
     * Registra un goce permitiendo indicar la fecha de regreso y el origen del
     * registro (manual o importación masiva).
     */
    @Transactional
    public VacacionRegistro registrar(Empleado empleado,
                                      LocalDate inicio,
                                      LocalDate fin,
                                      LocalDate fechaRegreso,
                                      BigDecimal dias,
                                      String notas,
                                      boolean permitirNegativo,
                                      String origen) {
        if (empleado == null || empleado.getId() == null) {
            throw new IllegalArgumentException("El colaborador es obligatorio.");
        }
        if (inicio == null || fin == null) {
            throw new IllegalArgumentException("Las fechas de inicio y fin son obligatorias.");
        }
        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La fecha final no puede ser anterior a la fecha inicial.");
        }
        if (dias == null || dias.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los días a descontar deben ser mayores que cero.");
        }
        double valDias = dias.doubleValue();
        if (Math.abs((valDias * 2) - Math.round(valDias * 2)) > 1e-6) {
            throw new IllegalArgumentException("Los días de vacaciones deben ser múltiplos de 0.5 (ej. 0.5, 1, 1.5, 2, 2.5).");
        }

        // Adquirir bloqueo pesimista antes de calcular el saldo para serializar peticiones concurrentes.
        Empleado empleadoBloqueado = empleadoRepository.findByIdForUpdate(empleado.getId())
                .orElseThrow(() -> new IllegalArgumentException("No existe el colaborador con id " + empleado.getId()));

        VacationCalculatorService.Distribucion distribucion =
                calculator.distribuir(empleadoBloqueado, dias.doubleValue());

        if (distribucion.dejaSaldoNegativo() && !permitirNegativo) {
            throw new IllegalArgumentException(
                    "La solicitud excede el saldo disponible en "
                            + VacationCalculatorService.redondear(distribucion.excedente()) + " días.");
        }

        LocalDate regreso = fechaRegreso != null ? fechaRegreso : fin.plusDays(1);
        UsuarioRrhh usuario = usuarioActual();
        VacacionRegistro registro = registroRepository.save(VacacionRegistro.builder()
                .empleado(empleadoBloqueado)
                .usuarioRegistro(usuario)
                .fechaInicio(inicio)
                .fechaFin(fin)
                .fechaRegreso(regreso)
                .diasDescontados(dias)
                .notas(notas)
                .origen(origen == null || origen.isBlank()
                        ? VacacionRegistro.ORIGEN_MANUAL : origen)
                .dejaSaldoNegativo(distribucion.dejaSaldoNegativo())
                .estado(estadoPara(inicio, fin))
                .build());

        Map<Long, PeriodoAcreditado> periodosPorId = new HashMap<>();
        for (PeriodoAcreditado periodo : periodoRepository.findAllById(
                distribucion.aplicaciones().stream().map(VacationCalculatorService.Aplicacion::periodoId).toList())) {
            periodosPorId.put(periodo.getId(), periodo);
        }
        for (VacationCalculatorService.Aplicacion aplicacion : distribucion.aplicaciones()) {
            PeriodoAcreditado periodo = periodosPorId.get(aplicacion.periodoId());
            if (periodo == null) {
                continue;
            }
            distribucionRepository.save(DistribucionFifo.builder()
                    .vacacionRegistro(registro)
                    .periodoAcreditado(periodo)
                    .diasAplicados(BigDecimal.valueOf(aplicacion.dias()))
                    .build());
        }

        String periodoOrigen = distribucion.aplicaciones().isEmpty()
                ? "—"
                : distribucion.aplicaciones().get(0).etiqueta();

        generarComprobante(registro, empleadoBloqueado, usuario, periodoOrigen);

        // El registro ya está en la BD; recalculamos el saldo persistido de los periodos.
        registroRepository.flush();
        sincronizarPendientes(empleadoBloqueado);
        log.info("Vacaciones registradas: empleadoId={} registroId={} dias={} rango={}-{}",
                empleado.getId(), registro.getId(), dias, inicio, fin);
        return registro;
    }

    @Transactional
    public VacacionRegistro anular(Long registroId, String motivo) {
        VacacionRegistro registro = registroRepository.findById(registroId)
                .orElseThrow(() -> new IllegalArgumentException("No existe el registro " + registroId));

        if (registro.getEstado() == EstadoVacacion.ANULADA) {
            return registro;
        }

        String motivoFinal = motivo == null || motivo.isBlank()
                ? "Anulación registrada"
                : motivo.trim();
        UsuarioRrhh usuario = usuarioActual();
        Empleado empleado = empleadoRepository.findByIdForUpdate(registro.getEmpleado().getId())
                .orElse(registro.getEmpleado());

        // Valores que tenía cada periodo antes de anular, para poder restaurar
        // incluso si algún periodo antiguo no tenía pendientes_dias persistido.
        Map<Long, Double> pendientesAntes = new HashMap<>();
        for (com.GHCorp.gestor_vacaciones.dto.Periodo periodo
                : calculator.calcularPeriodos(empleado.getId())) {
            pendientesAntes.put(periodo.id(), periodo.pendientes());
        }

        List<DistribucionFifo> distribuciones =
                distribucionRepository.findByVacacionRegistroId(registro.getId());
        String periodoOrigenAnulacion = distribuciones.stream()
                .min(Comparator.comparingInt(d -> d.getPeriodoAcreditado().getNumeroAniversario()))
                .map(d -> VacationCalculatorService.etiquetaPeriodo(d.getPeriodoAcreditado()))
                .orElse(null);

        // Revertir FIFO: los días consumidos vuelven a su periodo.
        for (DistribucionFifo distribucion : distribuciones) {
            PeriodoAcreditado periodo = distribucion.getPeriodoAcreditado();
            double actual = periodo.getPendientesDias() != null
                    ? periodo.getPendientesDias().doubleValue()
                    : pendientesAntes.getOrDefault(periodo.getId(), 0.0);
            double restaurado = actual + (distribucion.getDiasAplicados() == null
                    ? 0.0 : distribucion.getDiasAplicados().doubleValue());
            periodo.setPendientesDias(BigDecimal.valueOf(
                    VacationCalculatorService.redondear(restaurado)));
            periodoRepository.save(periodo);
        }
        distribucionRepository.deleteByVacacionRegistroId(registro.getId());

        registro.setEstado(EstadoVacacion.ANULADA);
        registroRepository.save(registro);
        registroRepository.flush();

        if (anulacionRepository.findByVacacionRegistroId(registro.getId()).isEmpty()) {
            anulacionRepository.save(Anulacion.builder()
                    .vacacionRegistro(registro)
                    .usuarioAnulo(usuario)
                    .motivo(motivoFinal)
                    .fechaAnulacion(LocalDateTime.now())
                    .build());
        }

        for (ComprobanteDoc comprobante : comprobanteRepository.findByVacacionRegistroId(registro.getId())) {
            if (periodoOrigenAnulacion != null) {
                comprobante.setPeriodoOrigen(periodoOrigenAnulacion);
            }
            comprobante.setAnulado(true);
            comprobante.setMotivoAnulacion(motivoFinal);
            comprobante.setAnuladoPor(usuario.getNombreCompleto());
            comprobante.setFechaAnulacion(LocalDateTime.now());
            comprobanteRepository.save(comprobante);
        }

        // Recalcular desde los registros no anulados deja los saldos exactos.
        sincronizarPendientes(empleado);
        log.info("Registro de vacaciones anulado: registroId={} motivo={}", registroId, motivoFinal);
        return registro;
    }

    /**
     * Recalcula y persiste {@code periodos_acreditados.pendientes_dias}.
     * Los periodos aún no acreditados conservan sus días otorgados completos.
     */
    @Transactional
    public void sincronizarPendientes(Empleado empleado) {
        if (empleado == null || empleado.getId() == null) {
            return;
        }
        List<com.GHCorp.gestor_vacaciones.dto.Periodo> calculados =
                calculator.calcularPeriodos(empleado.getId());
        Map<Long, PeriodoAcreditado> entidades = new HashMap<>();
        for (PeriodoAcreditado entidad : periodoRepository.findAllById(
                calculados.stream().map(com.GHCorp.gestor_vacaciones.dto.Periodo::id).toList())) {
            entidades.put(entidad.getId(), entidad);
        }
        for (com.GHCorp.gestor_vacaciones.dto.Periodo periodo : calculados) {
            PeriodoAcreditado entidad = entidades.get(periodo.id());
            if (entidad == null) {
                continue;
            }
            double pendientes = periodo.futuro() ? periodo.otorgados() : periodo.pendientes();
            entidad.setPendientesDias(BigDecimal.valueOf(
                    VacationCalculatorService.redondear(pendientes)));
            periodoRepository.save(entidad);
        }
    }

    public UsuarioRrhh usuarioActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName())) {
            return usuarioRepository.findByCorreoIgnoreCase(authentication.getName())
                    .orElseGet(this::usuarioPorDefecto);
        }
        return usuarioPorDefecto();
    }

    private UsuarioRrhh usuarioPorDefecto() {
        return usuarioRepository.findFirstByActivoTrueOrderByNombreCompletoAsc()
                .or(usuarioRepository::findFirstByOrderByIdAsc)
                .orElseThrow(() -> new IllegalStateException("No hay usuarios de RRHH configurados."));
    }

    private void generarComprobante(VacacionRegistro registro,
                                    Empleado empleado,
                                    UsuarioRrhh usuario,
                                    String periodoOrigen) {
        comprobanteRepository.save(ComprobanteDoc.builder()
                .tipo(TipoComprobante.GOCE)
                .vacacionRegistro(registro)
                .empleado(empleado)
                .usuarioEmitio(usuario)
                .codigoVerificacion(siguienteFolio())
                .fechaEmision(LocalDateTime.now())
                .fechaInicio(registro.getFechaInicio())
                .fechaFin(registro.getFechaFin())
                .diasDescontados(registro.getDiasDescontados())
                .periodoOrigen(periodoOrigen)
                .notas(registro.getNotas())
                .anulado(false)
                .build());
    }

    private String siguienteFolio() {
        String folio;
        do {
            folio = "CV-" + UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase();
        } while (comprobanteRepository.existsByCodigoVerificacion(folio));
        return folio;
    }

    private static EstadoVacacion estadoPara(LocalDate inicio, LocalDate fin) {
        LocalDate hoy = VacationCalculatorService.HOY;
        if (fin.isBefore(hoy)) {
            return EstadoVacacion.FINALIZADA;
        }
        if (inicio.isAfter(hoy)) {
            return EstadoVacacion.REGISTRADA;
        }
        return EstadoVacacion.EN_CURSO;
    }
}
