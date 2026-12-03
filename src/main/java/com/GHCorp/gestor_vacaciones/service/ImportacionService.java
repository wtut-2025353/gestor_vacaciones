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
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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
    private final DistribucionFifoRepository distribucionRepository;
    private final ComprobanteRepository comprobanteRepository;
    private final AnulacionRepository anulacionRepository;
    private final VacacionService vacacionService;
    private final EmpleadoService empleadoService;

    @Transactional
    @CacheEvict(value = {"colaboradores", "empresas", "departamentos", "totalActivos"}, allEntries = true)
    public ResultadoImportacion importar(ImportacionRequest solicitud) {
        boolean tieneEliminaciones = (solicitud != null) && (
                (solicitud.periodosAEliminar() != null && !solicitud.periodosAEliminar().isEmpty())
                || (solicitud.registrosAEliminar() != null && !solicitud.registrosAEliminar().isEmpty()));
        if (solicitud == null || ((solicitud.periodos() == null || solicitud.periodos().isEmpty()) && !tieneEliminaciones)) {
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

        if (!crearColaborador) {
            actualizarDatosExistente(empleado, solicitud);
            procesarEliminaciones(empleado.getId(), solicitud);
        }

        int periodosCreados = 0;
        int registrosCreados = 0;
        int registrosOmitidos = 0;

        List<PeriodoImportado> periodosImportados = solicitud.periodos() == null
                ? List.of() : solicitud.periodos();
        int indice = 1;
        for (PeriodoImportado periodoImportado : periodosImportados) {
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
            BigDecimal otorgados = periodoImportado.diasOtorgados() == null
                    ? BigDecimal.ZERO : periodoImportado.diasOtorgados();
            LocalDate acreditacion = periodoImportado.fechaAcreditacion() != null
                    ? periodoImportado.fechaAcreditacion()
                    : pFin.plusDays(1);
            if (periodo == null) {
                BigDecimal gozados = sumaVacaciones(periodoImportado);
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
            } else {
                // Permitir editar fechas y días otorgados de un periodo ya existente
                periodo.setFechaInicio(pIni);
                periodo.setFechaFin(pFin);
                periodo.setFechaAcreditacion(acreditacion);
                if (periodoImportado.diasOtorgados() != null) {
                    periodo.setDiasOtorgados(otorgados);
                }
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
                    VacacionRegistro existente = existentes.get(0);
                    boolean cambio = false;
                    if (vacacion.dias() != null && existente.getDiasDescontados() != null
                            && vacacion.dias().compareTo(existente.getDiasDescontados()) != 0) {
                        existente.setDiasDescontados(vacacion.dias());
                        cambio = true;
                    }
                    if (vacacion.notas() != null && !vacacion.notas().equals(existente.getNotas())) {
                        existente.setNotas(vacacion.notas());
                        cambio = true;
                    }
                    if (cambio) {
                        registroRepository.save(existente);
                    }
                    registrosOmitidos++;
                    continue;
                }
                vacacionService.registrar(empleado, vIni, vFin, null,
                        vacacion.dias(), vacacion.notas(), true,
                        VacacionRegistro.ORIGEN_IMPORTACION);
                registrosCreados++;
            }
            indice++;
        }

        if (solicitud.periodosAEliminar() == null || solicitud.periodosAEliminar().isEmpty()) {
            empleadoService.sincronizarPeriodosActivo(empleado.getId());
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

    private void procesarEliminaciones(Long empleadoId, ImportacionRequest solicitud) {
        if (solicitud.registrosAEliminar() != null) {
            for (Long regId : solicitud.registrosAEliminar()) {
                if (regId == null) continue;
                registroRepository.findById(regId).ifPresent(reg -> {
                    if (reg.getEmpleado() != null && empleadoId.equals(reg.getEmpleado().getId())) {
                        anulacionRepository.findByVacacionRegistroId(regId).ifPresent(anulacionRepository::delete);
                        comprobanteRepository.deleteAll(comprobanteRepository.findByVacacionRegistroId(regId));
                        distribucionRepository.deleteByVacacionRegistroId(regId);
                        registroRepository.delete(reg);
                    }
                });
            }
        }
        if (solicitud.periodosAEliminar() != null) {
            for (Long perId : solicitud.periodosAEliminar()) {
                if (perId == null) continue;
                periodoRepository.findById(perId).ifPresent(per -> {
                    if (per.getEmpleado() != null && empleadoId.equals(per.getEmpleado().getId())) {
                        distribucionRepository.deleteAll(distribucionRepository.findByPeriodoAcreditadoId(perId));
                        periodoRepository.delete(per);
                    }
                });
            }
        }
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


    private Empleado resolverEmpleado(ImportacionRequest solicitud) {
        if (solicitud.empleadoId() != null) {
            Empleado porId = empleadoRepository.findById(solicitud.empleadoId()).orElse(null);
            if (porId != null) {
                return porId;
            }
        }
        String nombreOriginal = solicitud.empleadoNombre() == null
                ? "" : solicitud.empleadoNombre().trim();
        String nombre = TextoUtils.normalizar(nombreOriginal);
        if (nombre.isBlank()) {
            return null;
        }

        Empleado exacto = empleadoRepository.findByNombreCompletoIgnoreCase(nombreOriginal)
                .orElse(null);
        if (exacto != null) {
            return exacto;
        }

        // Búsqueda acotada por la primera palabra para no cargar toda la tabla.
        String primerToken = nombreOriginal.split("\\s+")[0];
        return empleadoRepository
                .findByNombreCompletoContainingIgnoreCaseOrderByNombreCompletoAsc(primerToken)
                .stream()
                .filter(empleado -> TextoUtils.normalizar(empleado.getNombreCompleto()).equals(nombre))
                .findFirst()
                .orElse(null);
    }

    private Empleado crearEmpleado(ImportacionRequest solicitud) {
        if (solicitud.fechaIngreso() == null) {
            throw new IllegalArgumentException("La fecha de ingreso es obligatoria para crear el colaborador.");
        }
        String nombre = TextoUtils.capitalizarNombre(solicitud.empleadoNombre());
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

        Empresa empresa = resolverEmpresa(solicitud.empresa());
        Departamento departamento = resolverDepartamento(solicitud.departamento(), empresa);

        Empleado empleado = empleadoRepository.save(Empleado.builder()
                .nombreCompleto(nombre)
                .correo(solicitud.correo())
                .telefono(solicitud.telefono())
                .empresa(empresa)
                .departamento(departamento)
                .puesto(TextoUtils.capitalizarCargo(solicitud.puesto()))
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

    private void actualizarDatosExistente(Empleado empleado, ImportacionRequest solicitud) {
        if (solicitud.correo() != null) {
            empleado.setCorreo(solicitud.correo().isBlank() ? null : solicitud.correo().trim());
        }
        if (solicitud.telefono() != null) {
            empleado.setTelefono(solicitud.telefono().isBlank() ? null : solicitud.telefono().trim());
        }
        Empresa empresa = (solicitud.empresa() != null && !solicitud.empresa().isBlank())
                ? resolverEmpresa(solicitud.empresa())
                : empleado.getEmpresa();
        empleado.setEmpresa(empresa);
        if (solicitud.departamento() != null && !solicitud.departamento().isBlank()) {
            empleado.setDepartamento(resolverDepartamento(solicitud.departamento(), empresa));
        }
        if (solicitud.puesto() != null && !solicitud.puesto().isBlank()) {
            empleado.setPuesto(TextoUtils.capitalizarCargo(solicitud.puesto()));
        }
        if (solicitud.fechaIngreso() != null) {
            empleado.setFechaIngreso(solicitud.fechaIngreso());
        }
        empleadoRepository.save(empleado);

        ReglaIndividual regla = reglaRepository.findByEmpleadoId(empleado.getId())
                .orElseGet(() -> ReglaIndividual.builder().empleado(empleado).build());
        if (solicitud.diasBase() != null) {
            regla.setDiasBase(solicitud.diasBase());
        }
        if (solicitud.incrementoAnual() != null) {
            regla.setIncrementoAnual(solicitud.incrementoAnual());
        }
        if (solicitud.topeMaximo() != null) {
            regla.setTopeMaximo(solicitud.topeMaximo());
        }
        if (solicitud.aniversarioInicioIncremento() != null) {
            regla.setAniversarioInicioIncremento(solicitud.aniversarioInicioIncremento());
        }
        reglaRepository.save(regla);
    }

    private Empresa resolverEmpresa(String nombreRaw) {
        String nombreEmpresa = TextoUtils.capitalizarNombre(nombreRaw);
        return empresaRepository.findByNombreIgnoreCase(nombreEmpresa)
                .orElseGet(() -> empresaRepository.save(Empresa.builder()
                        .nombre(nombreEmpresa)
                        .activa(true)
                        .build()));
    }

    private Departamento resolverDepartamento(String nombreRaw, Empresa empresa) {
        String nombreDepartamento = TextoUtils.capitalizarNombre(nombreRaw);
        return departamentoRepository
                .findByNombreIgnoreCaseAndEmpresaId(nombreDepartamento, empresa.getId())
                .orElseGet(() -> departamentoRepository.save(Departamento.builder()
                        .nombre(nombreDepartamento)
                        .empresa(empresa)
                        .build()));
    }
}
