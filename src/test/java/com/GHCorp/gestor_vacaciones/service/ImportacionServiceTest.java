package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.ImportacionRequest;
import com.GHCorp.gestor_vacaciones.dto.PeriodoImportado;
import com.GHCorp.gestor_vacaciones.dto.ResultadoImportacion;
import com.GHCorp.gestor_vacaciones.dto.VacacionImportada;
import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportacionServiceTest {

    @Mock
    private EmpleadoRepository empleadoRepository;
    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private DepartamentoRepository departamentoRepository;
    @Mock
    private ReglaIndividualRepository reglaRepository;
    @Mock
    private PeriodoAcreditadoRepository periodoRepository;
    @Mock
    private VacacionRegistroRepository registroRepository;
    @Mock
    private DistribucionFifoRepository distribucionRepository;
    @Mock
    private ComprobanteRepository comprobanteRepository;
    @Mock
    private AnulacionRepository anulacionRepository;
    @Mock
    private VacacionService vacacionService;
    @Mock
    private EmpleadoService empleadoService;

    @InjectMocks
    private ImportacionService service;

    @Test
    void importarCreaColaboradorConPeriodosYRegistros() {
        LocalDate ingreso = LocalDate.of(2020, 1, 15);
        LocalDate periodoInicio = LocalDate.of(2024, 1, 15);
        LocalDate periodoFin = LocalDate.of(2025, 1, 14);
        LocalDate vacacionInicio = LocalDate.of(2024, 6, 10);
        LocalDate vacacionFin = LocalDate.of(2024, 6, 14);

        ImportacionRequest solicitud = new ImportacionRequest(
                null, "juan perez", "ACME", "operaciones", "analista",
                "juan@example.com", "555-0100", ingreso, new BigDecimal("15"),
                BigDecimal.ZERO, BigDecimal.ZERO, 0, true,
                List.of(new PeriodoImportado(1, periodoInicio, periodoFin,
                        periodoFin.plusDays(1), new BigDecimal("15"),
                        List.of(new VacacionImportada(vacacionInicio, vacacionFin,
                                new BigDecimal("5"), "Inicial")))),
                null, null);

        when(empresaRepository.findByNombreIgnoreCase("Acme")).thenReturn(Optional.empty());
        when(empresaRepository.save(any(Empresa.class))).thenAnswer(invocation -> {
            Empresa empresa = invocation.getArgument(0, Empresa.class);
            empresa.setId(1L);
            return empresa;
        });
        when(departamentoRepository.findByNombreIgnoreCaseAndEmpresaId("Operaciones", 1L))
                .thenReturn(Optional.empty());
        when(departamentoRepository.save(any(Departamento.class))).thenAnswer(invocation -> {
            Departamento departamento = invocation.getArgument(0, Departamento.class);
            departamento.setId(2L);
            return departamento;
        });
        when(empleadoRepository.save(any(Empleado.class))).thenAnswer(invocation -> {
            Empleado empleado = invocation.getArgument(0, Empleado.class);
            empleado.setId(10L);
            return empleado;
        });
        when(periodoRepository.findByEmpleadoIdAndNumeroAniversario(10L, 1))
                .thenReturn(Optional.empty());
        when(periodoRepository.save(any(PeriodoAcreditado.class))).thenAnswer(invocation -> {
            PeriodoAcreditado periodo = invocation.getArgument(0, PeriodoAcreditado.class);
            periodo.setId(20L);
            return periodo;
        });
        when(registroRepository.findByEmpleadoIdAndFechaInicioAndFechaFin(
                eq(10L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());
        when(vacacionService.registrar(any(Empleado.class), any(LocalDate.class),
                any(LocalDate.class), isNull(), any(BigDecimal.class), anyString(),
                eq(true), eq(VacacionRegistro.ORIGEN_IMPORTACION)))
                .thenReturn(VacacionRegistro.builder().id(30L).build());

        ResultadoImportacion resultado = service.importar(solicitud);

        assertNotNull(resultado);
        assertEquals(10L, resultado.empleadoId());
        assertEquals("Juan Perez", resultado.empleado());
        assertEquals(1, resultado.periodosCreados());
        assertEquals(1, resultado.registrosCreados());
        assertEquals(1, resultado.comprobantesCreados());
        assertEquals(0, resultado.registrosOmitidos());

        ArgumentCaptor<Empleado> empleadoCaptor = ArgumentCaptor.forClass(Empleado.class);
        verify(empleadoRepository).save(empleadoCaptor.capture());
        Empleado empleado = empleadoCaptor.getValue();
        assertEquals("Juan Perez", empleado.getNombreCompleto());
        assertEquals("juan@example.com", empleado.getCorreo());
        assertEquals("555-0100", empleado.getTelefono());
        assertEquals("Analista", empleado.getPuesto());
        assertEquals(ingreso, empleado.getFechaIngreso());
        assertEquals(EstadoEmpleado.ACTIVO, empleado.getEstado());
        assertEquals(1L, empleado.getEmpresa().getId());
        assertEquals(2L, empleado.getDepartamento().getId());

        ArgumentCaptor<ReglaIndividual> reglaCaptor = ArgumentCaptor.forClass(ReglaIndividual.class);
        verify(reglaRepository).save(reglaCaptor.capture());
        assertEquals(0, new BigDecimal("15").compareTo(reglaCaptor.getValue().getDiasBase()));

        ArgumentCaptor<PeriodoAcreditado> periodoCaptor =
                ArgumentCaptor.forClass(PeriodoAcreditado.class);
        verify(periodoRepository).save(periodoCaptor.capture());
        PeriodoAcreditado periodo = periodoCaptor.getValue();
        assertEquals(1, periodo.getNumeroAniversario());
        assertEquals(periodoInicio, periodo.getFechaInicio());
        assertEquals(periodoFin, periodo.getFechaFin());
        assertEquals(0, new BigDecimal("15").compareTo(periodo.getDiasOtorgados()));
        assertEquals(0, new BigDecimal("10").compareTo(periodo.getPendientesDias()));

        verify(vacacionService).registrar(any(Empleado.class), eq(vacacionInicio),
                eq(vacacionFin), isNull(), eq(new BigDecimal("5")), eq("Inicial"),
                eq(true), eq(VacacionRegistro.ORIGEN_IMPORTACION));
        verify(empleadoService).sincronizarPeriodosActivo(10L);
        verify(vacacionService).sincronizarPendientes(any(Empleado.class));
    }

    @Test
    void importarActualizaDatosDeColaboradorExistente() {
        Empresa empresa = Empresa.builder().id(1L).nombre("Acme").build();
        Departamento departamento = Departamento.builder().id(2L).nombre("Operaciones").build();
        Empleado empleado = Empleado.builder()
                .id(10L)
                .nombreCompleto("Juan Perez")
                .empresa(empresa)
                .departamento(departamento)
                .puesto("Auxiliar")
                .fechaIngreso(LocalDate.of(2020, 1, 15))
                .estado(EstadoEmpleado.ACTIVO)
                .build();
        ReglaIndividual regla = ReglaIndividual.builder()
                .id(5L)
                .empleado(empleado)
                .diasBase(new BigDecimal("15"))
                .build();
        PeriodoAcreditado periodo = PeriodoAcreditado.builder()
                .id(20L)
                .empleado(empleado)
                .numeroAniversario(1)
                .fechaInicio(LocalDate.of(2024, 1, 15))
                .fechaFin(LocalDate.of(2025, 1, 14))
                .fechaAcreditacion(LocalDate.of(2025, 1, 15))
                .diasOtorgados(new BigDecimal("15"))
                .pendientesDias(new BigDecimal("10"))
                .build();

        ImportacionRequest solicitud = new ImportacionRequest(
                10L, null, null, null, "gerente de ventas",
                "nuevo@example.com", "555-0200", LocalDate.of(2021, 2, 1),
                new BigDecimal("20"), new BigDecimal("1"), new BigDecimal("30"), 2, false,
                List.of(new PeriodoImportado(1, LocalDate.of(2024, 2, 1),
                        LocalDate.of(2025, 1, 31), LocalDate.of(2025, 2, 1),
                        new BigDecimal("18"), null)),
                null, null);

        when(empleadoRepository.findById(10L)).thenReturn(Optional.of(empleado));
        when(reglaRepository.findByEmpleadoId(10L)).thenReturn(Optional.of(regla));
        when(periodoRepository.findByEmpleadoIdAndNumeroAniversario(10L, 1))
                .thenReturn(Optional.of(periodo));

        ResultadoImportacion resultado = service.importar(solicitud);

        assertEquals(10L, resultado.empleadoId());
        assertEquals(0, resultado.periodosCreados());
        assertEquals(0, resultado.registrosCreados());
        assertEquals(0, resultado.registrosOmitidos());

        assertEquals("nuevo@example.com", empleado.getCorreo());
        assertEquals("555-0200", empleado.getTelefono());
        assertEquals("Gerente de Ventas", empleado.getPuesto());
        assertEquals(LocalDate.of(2021, 2, 1), empleado.getFechaIngreso());
        verify(empleadoRepository).save(empleado);

        assertEquals(0, new BigDecimal("20").compareTo(regla.getDiasBase()));
        assertEquals(0, new BigDecimal("1").compareTo(regla.getIncrementoAnual()));
        assertEquals(0, new BigDecimal("30").compareTo(regla.getTopeMaximo()));
        assertEquals(2, regla.getAniversarioInicioIncremento());
        verify(reglaRepository).save(regla);

        assertEquals(LocalDate.of(2024, 2, 1), periodo.getFechaInicio());
        assertEquals(LocalDate.of(2025, 1, 31), periodo.getFechaFin());
        assertEquals(LocalDate.of(2025, 2, 1), periodo.getFechaAcreditacion());
        assertEquals(0, new BigDecimal("18").compareTo(periodo.getDiasOtorgados()));
        verify(periodoRepository).save(periodo);
        verify(empleadoService).sincronizarPeriodosActivo(10L);
        verify(vacacionService).sincronizarPendientes(empleado);
    }

    @Test
    void importarProcesaPeriodosYRegistrosAEliminar() {
        Empresa empresa = Empresa.builder().id(1L).nombre("Acme").build();
        Departamento departamento = Departamento.builder().id(2L).nombre("Operaciones").build();
        Empleado empleado = Empleado.builder()
                .id(10L)
                .nombreCompleto("Juan Perez")
                .empresa(empresa)
                .departamento(departamento)
                .fechaIngreso(LocalDate.of(2020, 1, 15))
                .estado(EstadoEmpleado.ACTIVO)
                .build();
        ReglaIndividual regla = ReglaIndividual.builder()
                .id(5L)
                .empleado(empleado)
                .diasBase(new BigDecimal("15"))
                .build();
        VacacionRegistro registro = VacacionRegistro.builder()
                .id(100L)
                .empleado(empleado)
                .build();
        ComprobanteDoc comprobante = ComprobanteDoc.builder()
                .id(200L)
                .vacacionRegistro(registro)
                .empleado(empleado)
                .build();
        PeriodoAcreditado periodo = PeriodoAcreditado.builder()
                .id(20L)
                .empleado(empleado)
                .numeroAniversario(1)
                .fechaInicio(LocalDate.of(2024, 1, 15))
                .fechaFin(LocalDate.of(2025, 1, 14))
                .diasOtorgados(new BigDecimal("15"))
                .build();

        ImportacionRequest solicitud = new ImportacionRequest(
                10L, null, null, null, null, null, null, null,
                null, null, null, null, false, null,
                List.of(20L), List.of(100L));

        when(empleadoRepository.findById(10L)).thenReturn(Optional.of(empleado));
        when(reglaRepository.findByEmpleadoId(10L)).thenReturn(Optional.of(regla));
        when(registroRepository.findById(100L)).thenReturn(Optional.of(registro));
        when(anulacionRepository.findByVacacionRegistroId(100L)).thenReturn(Optional.empty());
        when(comprobanteRepository.findByVacacionRegistroId(100L)).thenReturn(List.of(comprobante));
        when(periodoRepository.findById(20L)).thenReturn(Optional.of(periodo));
        when(distribucionRepository.findByPeriodoAcreditadoId(20L)).thenReturn(List.of());

        ResultadoImportacion resultado = service.importar(solicitud);

        assertEquals(0, resultado.periodosCreados());
        assertEquals(0, resultado.registrosCreados());
        assertEquals(0, resultado.registrosOmitidos());

        verify(comprobanteRepository).deleteAll(List.of(comprobante));
        verify(distribucionRepository).deleteByVacacionRegistroId(100L);
        verify(registroRepository).delete(registro);
        verify(distribucionRepository).deleteAll(List.of());
        verify(periodoRepository).delete(periodo);
        verify(vacacionService).sincronizarPendientes(empleado);
    }
}
