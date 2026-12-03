package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.AnulacionRepository;
import com.GHCorp.gestor_vacaciones.repository.ComprobanteRepository;
import com.GHCorp.gestor_vacaciones.repository.DistribucionFifoRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpleadoRepository;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VacacionServiceConcurrencyTest {

    private static class EntornoConcurrencia {
        final Empleado empleado;
        final PeriodoAcreditado periodo;
        final List<VacacionRegistro> registrosEnBd = Collections.synchronizedList(new ArrayList<>());
        final ReentrantLock dbRowLock = new ReentrantLock(true);
        final VacacionService vacacionService;

        EntornoConcurrencia(double diasDisponibles) {
            LocalDate hoy = VacationCalculatorService.HOY;
            this.empleado = Empleado.builder().id(1L).nombreCompleto("Wilson Tut").build();
            this.periodo = PeriodoAcreditado.builder()
                    .id(10L)
                    .empleado(empleado)
                    .numeroAniversario(1)
                    .fechaInicio(hoy.minusYears(1))
                    .fechaFin(hoy.minusDays(1))
                    .fechaAcreditacion(hoy)
                    .diasOtorgados(BigDecimal.valueOf(diasDisponibles))
                    .pendientesDias(BigDecimal.valueOf(diasDisponibles))
                    .build();

            PeriodoAcreditadoRepository periodoRepo = mock(PeriodoAcreditadoRepository.class);
            VacacionRegistroRepository registroRepo = mock(VacacionRegistroRepository.class);
            DistribucionFifoRepository distRepo = mock(DistribucionFifoRepository.class);
            ComprobanteRepository compRepo = mock(ComprobanteRepository.class);
            AnulacionRepository anulacionRepo = mock(AnulacionRepository.class);
            UsuarioRrhhRepository usuarioRepo = mock(UsuarioRrhhRepository.class);
            EmpleadoRepository empRepo = mock(EmpleadoRepository.class);

            when(periodoRepo.findByEmpleadoIdOrderByNumeroAniversarioAsc(1L))
                    .thenAnswer(inv -> List.of(periodo));
            when(periodoRepo.findAllById(anyIterable()))
                    .thenAnswer(inv -> List.of(periodo));
            when(periodoRepo.save(any(PeriodoAcreditado.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            when(registroRepo.findByEmpleadoIdAndEstadoNotOrderByFechaInicioDesc(eq(1L), eq(EstadoVacacion.ANULADA)))
                    .thenAnswer(inv -> {
                        synchronized (registrosEnBd) {
                            return new ArrayList<>(registrosEnBd);
                        }
                    });
            AtomicLong seq = new AtomicLong(100);
            when(registroRepo.save(any(VacacionRegistro.class))).thenAnswer(inv -> {
                VacacionRegistro r = inv.getArgument(0);
                if (r.getId() == null) r.setId(seq.incrementAndGet());
                registrosEnBd.add(r);
                return r;
            });
            when(compRepo.save(any(ComprobanteDoc.class))).thenAnswer(inv -> inv.getArgument(0));
            when(distRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UsuarioRrhh usuario = UsuarioRrhh.builder().id(1L).correo("rrhh@empresa.com").nombreCompleto("RRHH").build();
            when(usuarioRepo.findFirstByActivoTrueOrderByNombreCompletoAsc()).thenReturn(Optional.of(usuario));

            // Simula SELECT ... FOR UPDATE en BD: serializa transacciones concurrentes del mismo empleado.
            when(empRepo.findByIdForUpdate(1L)).thenAnswer(inv -> {
                dbRowLock.lock();
                return Optional.of(empleado);
            });

            VacationCalculatorService calculator = new VacationCalculatorService(periodoRepo, registroRepo);
            this.vacacionService = new VacacionService(
                    registroRepo, distRepo, periodoRepo, compRepo, anulacionRepo, usuarioRepo, empRepo, calculator);
        }

        VacacionRegistro registrarConBloqueoTransaccional(LocalDate inicio, LocalDate fin, double dias, boolean permitirNegativo) {
            try {
                return vacacionService.registrar(
                        empleado, inicio, fin, null, BigDecimal.valueOf(dias), null, permitirNegativo, VacacionRegistro.ORIGEN_MANUAL);
            } finally {
                if (dbRowLock.isHeldByCurrentThread()) {
                    dbRowLock.unlock();
                }
            }
        }
    }

    @Test
    void dosSolicitudesSimultaneasQueExcedenSaldoSoloUnaDebeAprobarse() throws Exception {
        EntornoConcurrencia env = new EntornoConcurrencia(15.0);
        LocalDate hoy = VacationCalculatorService.HOY;

        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        AtomicInteger exitos = new AtomicInteger();
        AtomicInteger rechazosSaldo = new AtomicInteger();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Runnable tarea = () -> {
                listos.countDown();
                try {
                    iniciar.await(5, TimeUnit.SECONDS);
                    env.registrarConBloqueoTransaccional(hoy.plusDays(1), hoy.plusDays(10), 10.0, false);
                    exitos.incrementAndGet();
                } catch (IllegalArgumentException e) {
                    if (e.getMessage() != null && e.getMessage().contains("excede el saldo disponible")) {
                        rechazosSaldo.incrementAndGet();
                    } else {
                        throw new RuntimeException(e);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            };

            Future<?> f1 = pool.submit(tarea);
            Future<?> f2 = pool.submit(tarea);
            assertTrue(listos.await(5, TimeUnit.SECONDS));
            iniciar.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        }

        assertEquals(1, exitos.get(), "Solo una solicitud de 10 días debe aprobarse sobre un saldo de 15");
        assertEquals(1, rechazosSaldo.get(), "La segunda solicitud debe rechazarse al ver el saldo actualizado (5 días)");
        assertEquals(1, env.registrosEnBd.size());
        assertEquals(5.0, env.periodo.getPendientesDias().doubleValue());
    }

    @Test
    void dosSolicitudesSimultaneasDentroDelSaldoSeSerializanYActualizanFifo() throws Exception {
        EntornoConcurrencia env = new EntornoConcurrencia(15.0);
        LocalDate hoy = VacationCalculatorService.HOY;

        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        AtomicInteger exitos = new AtomicInteger();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Runnable tarea = () -> {
                listos.countDown();
                try {
                    iniciar.await(5, TimeUnit.SECONDS);
                    env.registrarConBloqueoTransaccional(hoy.plusDays(1), hoy.plusDays(6), 6.0, false);
                    exitos.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            };

            Future<?> f1 = pool.submit(tarea);
            Future<?> f2 = pool.submit(tarea);
            assertTrue(listos.await(5, TimeUnit.SECONDS));
            iniciar.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        }

        assertEquals(2, exitos.get());
        assertEquals(2, env.registrosEnBd.size());
        assertEquals(3.0, env.periodo.getPendientesDias().doubleValue());
    }

    @Test
    void registrarAdquiereBloqueoPesimistaAntesDeCalcularFifo() {
        Empleado emp = Empleado.builder().id(7L).nombreCompleto("Ana López").build();
        EmpleadoRepository empRepo = mock(EmpleadoRepository.class);
        VacationCalculatorService calc = mock(VacationCalculatorService.class);
        VacacionRegistroRepository regRepo = mock(VacacionRegistroRepository.class);
        DistribucionFifoRepository distRepo = mock(DistribucionFifoRepository.class);
        PeriodoAcreditadoRepository perRepo = mock(PeriodoAcreditadoRepository.class);
        ComprobanteRepository compRepo = mock(ComprobanteRepository.class);
        AnulacionRepository anuRepo = mock(AnulacionRepository.class);
        UsuarioRrhhRepository usrRepo = mock(UsuarioRrhhRepository.class);

        when(empRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(emp));
        when(calc.distribuir(emp, 2.0)).thenReturn(new VacationCalculatorService.Distribucion(List.of(), false, 0.0));
        when(regRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(compRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(usrRepo.findFirstByActivoTrueOrderByNombreCompletoAsc())
                .thenReturn(Optional.of(UsuarioRrhh.builder().id(1L).nombreCompleto("RRHH").build()));

        VacacionService service = new VacacionService(
                regRepo, distRepo, perRepo, compRepo, anuRepo, usrRepo, empRepo, calc);
        LocalDate hoy = VacationCalculatorService.HOY;

        service.registrar(emp, hoy, hoy.plusDays(1), BigDecimal.valueOf(2.0), null, false);

        InOrder orden = inOrder(empRepo, calc);
        orden.verify(empRepo).findByIdForUpdate(7L);
        orden.verify(calc).distribuir(emp, 2.0);
    }
}
