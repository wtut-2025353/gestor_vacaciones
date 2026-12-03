package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.Periodo;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VacacionServiceTest {

    @Mock
    private VacacionRegistroRepository registroRepository;
    @Mock
    private DistribucionFifoRepository distribucionRepository;
    @Mock
    private PeriodoAcreditadoRepository periodoRepository;
    @Mock
    private ComprobanteRepository comprobanteRepository;
    @Mock
    private AnulacionRepository anulacionRepository;
    @Mock
    private UsuarioRrhhRepository usuarioRepository;
    @Mock
    private EmpleadoRepository empleadoRepository;
    @Mock
    private VacationCalculatorService calculator;

    @InjectMocks
    private VacacionService service;

    @BeforeEach
    void limpiarContextoDeSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registrarCreaRegistroDistribucionYComprobante() {
        Empleado empleado = empleado();
        UsuarioRrhh usuario = usuario();
        PeriodoAcreditado periodo = periodo(10L, new BigDecimal("15.00"), new BigDecimal("10.00"));
        LocalDate inicio = VacationCalculatorService.HOY.plusDays(10);
        LocalDate fin = inicio.plusDays(4);

        when(empleadoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(empleado));
        when(calculator.distribuir(empleado, 5.0)).thenReturn(new VacationCalculatorService.Distribucion(
                List.of(new VacationCalculatorService.Aplicacion(10L, "2025–2026", 5.0)),
                false, 0.0));
        when(periodoRepository.findAllById(anyIterable())).thenReturn(List.of(periodo));
        when(registroRepository.save(any(VacacionRegistro.class))).thenAnswer(invocation -> {
            VacacionRegistro registro = invocation.getArgument(0, VacacionRegistro.class);
            registro.setId(100L);
            return registro;
        });
        when(comprobanteRepository.existsByCodigoVerificacion(anyString())).thenReturn(false);
        when(comprobanteRepository.save(any(ComprobanteDoc.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, ComprobanteDoc.class));
        when(usuarioRepository.findFirstByActivoTrueOrderByNombreCompletoAsc())
                .thenReturn(Optional.of(usuario));
        when(calculator.calcularPeriodos(1L)).thenReturn(List.of(
                periodoDto(10L, 15.0, 5.0, 10.0)));

        VacacionRegistro resultado = service.registrar(
                empleado, inicio, fin, new BigDecimal("5"), "Vacaciones", false);

        assertNotNull(resultado);
        assertEquals(100L, resultado.getId());
        assertEquals(EstadoVacacion.REGISTRADA, resultado.getEstado());
        assertEquals(VacacionRegistro.ORIGEN_MANUAL, resultado.getOrigen());
        assertEquals(0, new BigDecimal("5").compareTo(resultado.getDiasDescontados()));
        assertSame(empleado, resultado.getEmpleado());
        assertSame(usuario, resultado.getUsuarioRegistro());

        ArgumentCaptor<DistribucionFifo> distribucionCaptor =
                ArgumentCaptor.forClass(DistribucionFifo.class);
        verify(distribucionRepository).save(distribucionCaptor.capture());
        assertEquals(periodo, distribucionCaptor.getValue().getPeriodoAcreditado());
        assertEquals(0, new BigDecimal("5").compareTo(
                distribucionCaptor.getValue().getDiasAplicados()));

        ArgumentCaptor<ComprobanteDoc> comprobanteCaptor =
                ArgumentCaptor.forClass(ComprobanteDoc.class);
        verify(comprobanteRepository).save(comprobanteCaptor.capture());
        ComprobanteDoc comprobante = comprobanteCaptor.getValue();
        assertEquals(TipoComprobante.GOCE, comprobante.getTipo());
        assertEquals("2025–2026", comprobante.getPeriodoOrigen());
        assertEquals(100L, comprobante.getVacacionRegistro().getId());
        assertTrue(comprobante.getCodigoVerificacion().startsWith("CV-"));

        assertEquals(0, new BigDecimal("10").compareTo(periodo.getPendientesDias()));
        verify(periodoRepository).save(periodo);
        verify(registroRepository).flush();
    }

    @Test
    void registrarRechazaFechasInvalidas() {
        Empleado empleado = empleado();
        LocalDate inicio = LocalDate.of(2026, 5, 10);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrar(empleado, inicio, inicio.minusDays(1),
                        new BigDecimal("1"), null, false));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar(empleado, null, inicio,
                        new BigDecimal("1"), null, false));

        verifyNoInteractions(empleadoRepository, calculator, registroRepository);
    }

    @Test
    void registrarRechazaDiasQueNoSonMultiplosDeMedio() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar(empleado(), LocalDate.of(2026, 5, 10),
                        LocalDate.of(2026, 5, 11), new BigDecimal("1.25"), null, false));

        verifyNoInteractions(empleadoRepository, calculator, registroRepository);
    }

    @Test
    void registrarRechazaExcesoDeSaldoCuandoNoSePermiteNegativo() {
        Empleado empleado = empleado();
        when(empleadoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(empleado));
        when(calculator.distribuir(empleado, 20.0)).thenReturn(
                new VacationCalculatorService.Distribucion(
                        List.of(new VacationCalculatorService.Aplicacion(10L, "2025–2026", 20.0)),
                        true, 5.0));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.registrar(empleado, LocalDate.of(2026, 5, 10),
                        LocalDate.of(2026, 5, 30), new BigDecimal("20"), null, false));

        assertTrue(error.getMessage().contains("excede el saldo"));
        verify(registroRepository, never()).save(any(VacacionRegistro.class));
    }

    @Test
    void anularRestituyeDiasYActualizaRegistroAnulacionYComprobante() {
        Empleado empleado = empleado();
        UsuarioRrhh usuario = usuario();
        PeriodoAcreditado periodo = periodo(10L, new BigDecimal("15.00"), new BigDecimal("10.00"));
        VacacionRegistro registro = VacacionRegistro.builder()
                .id(100L)
                .empleado(empleado)
                .usuarioRegistro(usuario)
                .fechaInicio(LocalDate.of(2026, 5, 10))
                .fechaFin(LocalDate.of(2026, 5, 14))
                .diasDescontados(new BigDecimal("5.00"))
                .estado(EstadoVacacion.REGISTRADA)
                .build();
        ComprobanteDoc comprobante = ComprobanteDoc.builder()
                .id(200L)
                .tipo(TipoComprobante.GOCE)
                .vacacionRegistro(registro)
                .empleado(empleado)
                .usuarioEmitio(usuario)
                .periodoOrigen("2019–2020")
                .anulado(false)
                .build();
        DistribucionFifo distribucion = DistribucionFifo.builder()
                .vacacionRegistro(registro)
                .periodoAcreditado(periodo)
                .diasAplicados(new BigDecimal("5.00"))
                .build();

        when(registroRepository.findById(100L)).thenReturn(Optional.of(registro));
        when(empleadoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(empleado));
        when(calculator.calcularPeriodos(1L)).thenReturn(List.of(
                periodoDto(10L, 15.0, 0.0, 15.0)));
        when(distribucionRepository.findByVacacionRegistroId(100L)).thenReturn(List.of(distribucion));
        when(anulacionRepository.findByVacacionRegistroId(100L)).thenReturn(Optional.empty());
        when(comprobanteRepository.findByVacacionRegistroId(100L)).thenReturn(List.of(comprobante));
        when(usuarioRepository.findFirstByActivoTrueOrderByNombreCompletoAsc())
                .thenReturn(Optional.of(usuario));
        when(periodoRepository.findAllById(anyIterable())).thenReturn(List.of(periodo));

        VacacionRegistro resultado = service.anular(100L, "Error de captura");

        assertEquals(EstadoVacacion.ANULADA, resultado.getEstado());
        assertEquals(0, new BigDecimal("15").compareTo(periodo.getPendientesDias()));
        verify(periodoRepository, atLeastOnce()).save(periodo);
        verify(distribucionRepository).deleteByVacacionRegistroId(100L);
        verify(registroRepository).save(registro);
        verify(registroRepository).flush();

        ArgumentCaptor<Anulacion> anulacionCaptor = ArgumentCaptor.forClass(Anulacion.class);
        verify(anulacionRepository).save(anulacionCaptor.capture());
        assertEquals("Error de captura", anulacionCaptor.getValue().getMotivo());
        assertSame(registro, anulacionCaptor.getValue().getVacacionRegistro());
        assertSame(usuario, anulacionCaptor.getValue().getUsuarioAnulo());

        assertTrue(comprobante.isAnulado());
        assertEquals("Error de captura", comprobante.getMotivoAnulacion());
        assertEquals(usuario.getNombreCompleto(), comprobante.getAnuladoPor());
        assertEquals("2025–2026", comprobante.getPeriodoOrigen());
        verify(comprobanteRepository).save(comprobante);
    }

    @Test
    void anularEsIdempotenteSiElRegistroYaEstaAnulado() {
        VacacionRegistro registro = VacacionRegistro.builder()
                .id(100L)
                .empleado(empleado())
                .estado(EstadoVacacion.ANULADA)
                .build();
        when(registroRepository.findById(100L)).thenReturn(Optional.of(registro));

        VacacionRegistro resultado = service.anular(100L, "Repetida");

        assertSame(registro, resultado);
        verifyNoInteractions(empleadoRepository, calculator, distribucionRepository,
                anulacionRepository, comprobanteRepository, usuarioRepository);
    }

    private static Empleado empleado() {
        return Empleado.builder()
                .id(1L)
                .nombreCompleto("Colaborador de Prueba")
                .fechaIngreso(LocalDate.of(2020, 1, 1))
                .build();
    }

    private static UsuarioRrhh usuario() {
        return UsuarioRrhh.builder()
                .id(5L)
                .nombreCompleto("Usuario RRHH")
                .correo("rrhh@example.com")
                .passwordHash("hash")
                .activo(true)
                .rol("RRHH")
                .build();
    }

    private static PeriodoAcreditado periodo(Long id, BigDecimal otorgados, BigDecimal pendientes) {
        return PeriodoAcreditado.builder()
                .id(id)
                .empleado(empleado())
                .numeroAniversario(1)
                .fechaInicio(LocalDate.of(2025, 1, 1))
                .fechaFin(LocalDate.of(2025, 12, 31))
                .fechaAcreditacion(LocalDate.of(2026, 1, 1))
                .diasOtorgados(otorgados)
                .pendientesDias(pendientes)
                .build();
    }

    private static Periodo periodoDto(Long id, double otorgados, double utilizados, double pendientes) {
        return new Periodo(id, 1L, "2025–2026",
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                LocalDate.of(2026, 1, 1), otorgados, utilizados, pendientes,
                "Disponible", true, false, false);
    }
}
