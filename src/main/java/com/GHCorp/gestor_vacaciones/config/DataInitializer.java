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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Inicialización mínima de la base de datos.
 *
 * Crea la configuración base del sistema y, solo si el perfil lo habilita,
 * un usuario inicial de RRHH. En producción no se generan contraseñas por
 * defecto. No crea empresas, departamentos, colaboradores ni registros de
 * ejemplo: la información de negocio debe capturarse desde la aplicación.
 * También completa los saldos pendientes de periodos creados antes de que
 * existiera la columna {@code pendientes_dias}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final UsuarioRrhhRepository usuarioRrhhRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final PeriodoAcreditadoRepository periodoAcreditadoRepository;
    private final EmpleadoRepository empleadoRepository;
    private final PasswordEncoder passwordEncoder;
    private final VacacionService vacacionService;

    @Value("${app.bootstrap.create-admin:false}")
    private boolean crearAdmin;

    @Value("${app.bootstrap.admin-email:}")
    private String correoInicial;

    @Value("${app.bootstrap.admin-name:Administrador RRHH}")
    private String nombreInicial;

    @Value("${app.bootstrap.admin-password:}")
    private String passwordInicial;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        obtenerOCrearUsuarioInicial();
        crearConfiguracionInicial();
        completarPendientesLegacy();
    }

    private void obtenerOCrearUsuarioInicial() {
        if (correoInicial == null || correoInicial.isBlank()) {
            if (crearAdmin) {
                log.warn("No se creó el usuario inicial porque app.bootstrap.admin-email está vacío.");
            }
            return;
        }

        Optional<UsuarioRrhh> existente = usuarioRrhhRepository.findByCorreo(correoInicial);
        if (existente.isPresent()) {
            UsuarioRrhh usuario = existente.get();
            if (usuario.getRol() == null || usuario.getRol().isBlank()) {
                usuario.setRol("ADMIN");
                usuarioRrhhRepository.save(usuario);
            }
            return;
        }

        if (!crearAdmin) {
            log.warn("No existe el usuario inicial {} y la creación automática está deshabilitada. "
                    + "Crea un usuario de RRHH con una contraseña segura antes de usar el sistema.",
                    correoInicial);
            return;
        }

        if (passwordInicial == null || passwordInicial.isBlank()) {
            log.warn("No se creó el usuario inicial {} porque no se configuró una contraseña.",
                    correoInicial);
            return;
        }

        String nombre = nombreInicial == null || nombreInicial.isBlank()
                ? "Administrador RRHH"
                : nombreInicial.trim();
        UsuarioRrhh usuario = UsuarioRrhh.builder()
                .nombreCompleto(nombre)
                .correo(correoInicial)
                .passwordHash(passwordEncoder.encode(passwordInicial))
                .rol("ADMIN")
                .activo(true)
                .build();
        usuarioRrhhRepository.save(usuario);
        log.info("Usuario inicial de RRHH creado: {}", correoInicial);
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
        for (Empleado empleado : empleadoRepository.findAllById(empleados)) {
            vacacionService.sincronizarPendientes(empleado);
        }
        if (!empleados.isEmpty()) {
            log.info("Saldo pendiente sincronizado para {} colaboradores.", empleados.size());
        }
    }
}
