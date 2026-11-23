package com.GHCorp.gestor_vacaciones.config;

import com.GHCorp.gestor_vacaciones.entity.Configuracion;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.repository.ConfiguracionRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpleadoRepository;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import com.GHCorp.gestor_vacaciones.service.VacacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Inicialización mínima de la base de datos.
 *
 * Garantiza que exista el usuario inicial de RRHH y la configuración base del
 * sistema. No crea empresas, departamentos, colaboradores ni registros de
 * ejemplo: la información de negocio debe capturarse desde la aplicación.
 * También completa los saldos pendientes de periodos creados antes de que
 * existiera la columna {@code pendientes_dias}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private static final String CORREO_INICIAL = "lucia.mendoza@dhic.com";
    private static final String PASSWORD_INICIAL = "dhic2026";
    private static final String NOMBRE_INICIAL = "Lucía Mendoza";

    private final UsuarioRrhhRepository usuarioRrhhRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final PeriodoAcreditadoRepository periodoAcreditadoRepository;
    private final EmpleadoRepository empleadoRepository;
    private final PasswordEncoder passwordEncoder;
    private final VacacionService vacacionService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        obtenerOCrearUsuarioInicial();
        crearConfiguracionInicial();
        completarPendientesLegacy();
    }

    private void obtenerOCrearUsuarioInicial() {
        if (usuarioRrhhRepository.findByCorreo(CORREO_INICIAL).isPresent()) {
            return;
        }

        UsuarioRrhh usuario = UsuarioRrhh.builder()
                .nombreCompleto(NOMBRE_INICIAL)
                .correo(CORREO_INICIAL)
                .passwordHash(passwordEncoder.encode(PASSWORD_INICIAL))
                .activo(true)
                .build();
        usuarioRrhhRepository.save(usuario);
        log.info("Usuario inicial de RRHH creado: {}", CORREO_INICIAL);
    }

    private void crearConfiguracionInicial() {
        if (configuracionRepository.count() > 0) {
            return;
        }

        configuracionRepository.saveAll(List.of(
                Configuracion.builder().clave("vacaciones.dias_base").valor("15")
                        .descripcion("Días base otorgados por aniversario laboral").build(),
                Configuracion.builder().clave("vacaciones.incremento_anual").valor("0")
                        .descripcion("Días adicionales por año de servicio").build(),
                Configuracion.builder().clave("vacaciones.tope_maximo").valor("0")
                        .descripcion("Máximo de días acumulables; 0 significa sin tope").build(),
                Configuracion.builder().clave("vacaciones.aniversario_inicio_incremento").valor("0")
                        .descripcion("Aniversario a partir del cual aplica el incremento anual").build(),
                Configuracion.builder().clave("vacaciones.umbral_alerta").valor("30")
                        .descripcion("Umbral de días acumulados para mostrar alertas").build(),
                Configuracion.builder().clave("sistema.zona_horaria").valor("America/Guatemala")
                        .descripcion("Zona horaria de referencia del sistema").build()));
        log.info("Configuración inicial del sistema creada.");
    }

    /**
     * Completa {@code periodos_acreditados.pendientes_dias} para bases de datos
     * anteriores a esa columna. El cálculo es idempotente y solo procesa periodos
     * con el valor nulo.
     */
    private void completarPendientesLegacy() {
        Set<Long> empleados = new LinkedHashSet<>();
        for (PeriodoAcreditado periodo : periodoAcreditadoRepository.findByPendientesDiasIsNull()) {
            empleados.add(periodo.getEmpleado().getId());
        }
        for (Long empleadoId : empleados) {
            Empleado empleado = empleadoRepository.findById(empleadoId).orElse(null);
            if (empleado != null) {
                vacacionService.sincronizarPendientes(empleado);
            }
        }
        if (!empleados.isEmpty()) {
            log.info("Saldo pendiente sincronizado para {} colaboradores.", empleados.size());
        }
    }
}
