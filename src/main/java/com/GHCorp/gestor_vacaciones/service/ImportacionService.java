package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.util.TextoUtils;
import com.GHCorp.gestor_vacaciones.dto.ImportacionRequest;
import com.GHCorp.gestor_vacaciones.dto.PeriodoImportado;
import com.GHCorp.gestor_vacaciones.dto.ResultadoImportacion;
import com.GHCorp.gestor_vacaciones.dto.VacacionImportada;
import com.GHCorp.gestor_vacaciones.entity.Departamento;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.Empresa;
import com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.ReglaIndividual;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.DepartamentoRepository;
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
import java.util.List;

/** Guarda en MySQL los periodos y vacaciones preparados por el importador Excel. */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImportacionService {

    private final EmpleadoRepository empleadoRepository;
    private final EmpresaRepository empresaRepository;
    private final DepartamentoRepository departamentoRepository;
    private final ReglaIndividualRepository reglaRepository;
    private final PeriodoAcreditadoRepository periodoRepository;
    private final VacacionRegistroRepository registroRepository;
    private final VacacionService vacacionService;

    @Transactional
    public ResultadoImportacion importar(ImportacionRequest solicitud) {
        if (solicitud == null || solicitud.periodos() == null || solicitud.periodos().isEmpty()) {
            throw new IllegalArgumentException("El archivo no contiene periodos para importar.");
        }

        boolean crearColaborador = Boolean.TRUE.equals(solicitud.crearColaborador());
        Empleado empleado = crearColaborador ? null : resolverEmpleado(solicitud);
        if (empleado == null) {
            if (!crearColaborador) {
                throw new IllegalArgumentException(
                        "No se encontró el colaborador indicado en la base de datos.");
            }
            empleado = crearEmpleado(solicitud);
        }

        int periodosCreados = 0;
        int registrosCreados = 0;
        int registrosOmitidos = 0;

        int indice = 1;
        for (PeriodoImportado periodoImportado : solicitud.periodos()) {
            if (periodoImportado == null
                    || periodoImportado.fechaInicio() == null
                    || periodoImportado.fechaFin() == null) {
                indice++;
                continue;
            }
            int numero = periodoImportado.numeroAniversario() != null
                    && periodoImportado.numeroAniversario() > 0
                    ? periodoImportado.numeroAniversario()
                    : indice;

            LocalDate pIni = periodoImportado.fechaInicio();
            LocalDate pFin = periodoImportado.fechaFin();
            if (pFin.isBefore(pIni)) {
                LocalDate tmp = pIni;
                pIni = pFin;
                pFin = tmp;
            }

            PeriodoAcreditado periodo = periodoRepository
                    .findByEmpleadoIdAndNumeroAniversario(empleado.getId(), numero)
                    .orElse(null);
            if (periodo == null) {
                BigDecimal otorgados = periodoImportado.diasOtorgados() == null
                        ? BigDecimal.ZERO : periodoImportado.diasOtorgados();
                BigDecimal gozados = sumaVacaciones(periodoImportado);
                LocalDate acreditacion = periodoImportado.fechaAcreditacion() != null
                        ? periodoImportado.fechaAcreditacion()
                        : pFin.plusDays(1);
                periodo = periodoRepository.save(PeriodoAcreditado.builder()
                        .empleado(empleado)
                        .numeroAniversario(numero)
                        .fechaInicio(pIni)
                        .fechaFin(pFin)
                        .fechaAcreditacion(acreditacion)
                        .diasOtorgados(otorgados)
                        .pendientesDias(otorgados.subtract(gozados))
                        .diasProporcionales(false)
                        .abiertoAnticipado(false)
                        .build());
                periodosCreados++;
            }
            if (periodoImportado.fechaAcreditacion() != null && periodo.getFechaAcreditacion() == null) {
                periodo.setFechaAcreditacion(periodoImportado.fechaAcreditacion());
                periodoRepository.save(periodo);
            }

            if (periodoImportado.vacaciones() == null) {
                indice++;
                continue;
            }
            for (VacacionImportada vacacion : periodoImportado.vacaciones()) {
                if (vacacion == null || vacacion.inicio() == null || vacacion.fin() == null) {
                    continue;
                }
                if (vacacion.dias() == null || vacacion.dias().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                LocalDate vIni = vacacion.inicio();
                LocalDate vFin = vacacion.fin();
                if (vFin.isBefore(vIni)) {
                    LocalDate tmp = vIni;
                    vIni = vFin;
                    vFin = tmp;
                }
                List<VacacionRegistro> existentes = registroRepository
                        .findByEmpleadoIdAndFechaInicioAndFechaFin(
                                empleado.getId(), vIni, vFin);
                if (!existentes.isEmpty()) {
                    registrosOmitidos++;
                    continue;
                }
                vacacionService.registrar(empleado, vIni, vFin,
                        vacacion.dias(), vacacion.notas(), true);
                registrosCreados++;
            }
            indice++;
        }

        vacacionService.sincronizarPendientes(empleado);

        ResultadoImportacion resultado = new ResultadoImportacion(
                empleado.getId(),
                empleado.getNombreCompleto(),
                periodosCreados,
                registrosCreados,
                registrosCreados,
                registrosOmitidos);
        log.info("Importación completada: empleado={} (id={}), periodos={}, registros={}, omitidos={}",
                resultado.empleado(), resultado.empleadoId(), periodosCreados,
                registrosCreados, registrosOmitidos);
        return resultado;
    }

    private static BigDecimal sumaVacaciones(PeriodoImportado periodo) {
        if (periodo.vacaciones() == null) {
            return BigDecimal.ZERO;
        }
        return periodo.vacaciones().stream()
                .filter(vacacion -> vacacion != null && vacacion.dias() != null)
                .map(VacacionImportada::dias)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------------------------------------------------ resolución del colaborador

    private Empleado resolverEmpleado(ImportacionRequest solicitud) {
        if (solicitud.empleadoId() != null) {
            Empleado porId = empleadoRepository.findById(solicitud.empleadoId()).orElse(null);
            if (porId != null) {
                return porId;
            }
        }
        String nombre = TextoUtils.normalizar(solicitud.empleadoNombre());
        if (nombre.isBlank()) {
            return null;
        }
        return empleadoRepository.findAll().stream()
                .filter(empleado -> TextoUtils.normalizar(empleado.getNombreCompleto()).equals(nombre))
                .findFirst()
                .orElse(null);
    }

    private Empleado crearEmpleado(ImportacionRequest solicitud) {
        if (solicitud.fechaIngreso() == null) {
            throw new IllegalArgumentException("La fecha de ingreso es obligatoria para crear el colaborador.");
        }
        String nombre = solicitud.empleadoNombre();
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del colaborador es obligatorio.");
        }

        if (solicitud.empresa() == null || solicitud.empresa().isBlank()) {
            throw new IllegalArgumentException("La empresa del colaborador es obligatoria.");
        }
        if (solicitud.departamento() == null || solicitud.departamento().isBlank()) {
            throw new IllegalArgumentException("El departamento del colaborador es obligatorio.");
        }
        if (solicitud.puesto() == null || solicitud.puesto().isBlank()) {
            throw new IllegalArgumentException("El puesto del colaborador es obligatorio.");
        }

        String nombreEmpresa = solicitud.empresa().trim();
        Empresa empresa = empresaRepository.findByNombreIgnoreCase(nombreEmpresa)
                .orElseGet(() -> empresaRepository.save(Empresa.builder()
                        .nombre(nombreEmpresa)
                        .activa(true)
                        .build()));

        String nombreDepartamento = solicitud.departamento().trim();
        Departamento departamento = departamentoRepository
                .findByNombreIgnoreCaseAndEmpresaId(nombreDepartamento, empresa.getId())
                .orElseGet(() -> departamentoRepository.save(Departamento.builder()
                        .nombre(nombreDepartamento)
                        .empresa(empresa)
                        .build()));

        Empleado empleado = empleadoRepository.save(Empleado.builder()
                .nombreCompleto(nombre.trim())
                .correo(solicitud.correo())
                .telefono(solicitud.telefono())
                .empresa(empresa)
                .departamento(departamento)
                .puesto(solicitud.puesto().trim())
                .fechaIngreso(solicitud.fechaIngreso())
                .estado(EstadoEmpleado.ACTIVO)
                .build());

        reglaRepository.save(ReglaIndividual.builder()
                .empleado(empleado)
                .diasBase(solicitud.diasBase() == null ? new BigDecimal("15.00") : solicitud.diasBase())
                .incrementoAnual(BigDecimal.ZERO)
                .topeMaximo(BigDecimal.ZERO)
                .aniversarioInicioIncremento(0)
                .build());

        return empleado;
    }
}
