package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.Saldo;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VacationCalculatorServiceTest {

    @Mock
    private PeriodoAcreditadoRepository periodoRepository;

    @Mock
    private VacacionRegistroRepository registroRepository;

    @InjectMocks
    private VacationCalculatorService calculator;

    private static PeriodoAcreditado periodo(long id, int aniversario, LocalDate inicio, LocalDate fin,
                                             LocalDate acreditacion, double otorgados) {
        return PeriodoAcreditado.builder()
                .id(id)
                .numeroAniversario(aniversario)
                .fechaInicio(inicio)
                .fechaFin(fin)
                .fechaAcreditacion(acreditacion)
                .diasOtorgados(BigDecimal.valueOf(otorgados))
                .build();
    }

    private static VacacionRegistro registro(long id, LocalDate inicio, double dias, EstadoVacacion estado) {
        return VacacionRegistro.builder()
                .id(id)
                .fechaInicio(inicio)
                .fechaFin(inicio.plusDays((long) Math.max(0, dias - 1)))
                .diasDescontados(BigDecimal.valueOf(dias))
                .estado(estado)
                .build();
    }

    @Test
    void aplicaFifoYMarcaGozadoCuandoPendientesEsCero() {
        LocalDate hoy = VacationCalculatorService.HOY;
        PeriodoAcreditado p1 = periodo(1L, 1, hoy.minusYears(2), hoy.minusYears(1).minusDays(1), hoy.minusYears(1), 15);
        PeriodoAcreditado p2 = periodo(2L, 2, hoy.minusYears(1), hoy.minusDays(1), hoy, 15);
        PeriodoAcreditado p3Futuro = periodo(3L, 3, hoy, hoy.plusYears(1).minusDays(1), hoy.plusYears(1), 15);

        VacacionRegistro r1 = registro(10L, hoy.minusMonths(4), 15, EstadoVacacion.FINALIZADA);
        VacacionRegistro r2 = registro(11L, hoy.minusMonths(1), 3, EstadoVacacion.FINALIZADA);
        VacacionRegistro r3Anulado = registro(12L, hoy.minusMonths(2), 10, EstadoVacacion.ANULADA);

        when(periodoRepository.findByEmpleadoIdOrderByNumeroAniversarioAsc(1L))
                .thenReturn(List.of(p1, p2, p3Futuro));
        when(registroRepository.findByEmpleadoIdAndEstadoNotOrderByFechaInicioDesc(1L, EstadoVacacion.ANULADA))
                .thenReturn(List.of(r1, r2));

        VacationCalculatorService.Resultado res = calculator.calcularResultado(1L);
        List<Periodo> periodos = res.periodos();
        Saldo saldo = res.saldo();

        assertEquals(3, periodos.size());
        assertEquals("Gozado", periodos.get(0).condicion());
        assertEquals(0.0, periodos.get(0).pendientes());
        assertFalse(periodos.get(0).isDisponible());

        assertEquals("Disponible", periodos.get(1).condicion());
        assertEquals(12.0, periodos.get(1).pendientes());
        assertTrue(periodos.get(1).isDisponible());

        assertEquals("Próximo aniversario", periodos.get(2).condicion());
        assertTrue(periodos.get(2).futuro());

        assertEquals(12.0, saldo.acumuladoTotal());
        assertEquals(12.0, saldo.disponiblePeriodoNoCerrado());
        assertEquals(30.0, saldo.otorgados());
        assertEquals(18.0, saldo.utilizados());
        assertFalse(res.periodoPorRegistro().containsKey(r3Anulado.getId()));
    }

    @Test
    void excedenteDeDiasGeneraSaldoNegativoEnUltimoPeriodoAcreditado() {
        LocalDate hoy = VacationCalculatorService.HOY;
        PeriodoAcreditado p1 = periodo(1L, 1, hoy.minusYears(1), hoy.minusDays(1), hoy, 15);
        VacacionRegistro r1 = registro(10L, hoy.minusDays(5), 20, EstadoVacacion.FINALIZADA);

        when(periodoRepository.findByEmpleadoIdOrderByNumeroAniversarioAsc(2L))
                .thenReturn(List.of(p1));
        when(registroRepository.findByEmpleadoIdAndEstadoNotOrderByFechaInicioDesc(2L, EstadoVacacion.ANULADA))
                .thenReturn(List.of(r1));

        VacationCalculatorService.Resultado res = calculator.calcularResultado(2L);
        Periodo primero = res.periodos().get(0);

        assertEquals("Saldo negativo", primero.condicion());
        assertEquals(-5.0, primero.pendientes());
        assertEquals(-5.0, res.saldo().acumuladoTotal());
    }
}
