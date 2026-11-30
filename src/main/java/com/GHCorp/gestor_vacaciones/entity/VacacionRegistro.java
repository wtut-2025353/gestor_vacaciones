package com.GHCorp.gestor_vacaciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Registro (goce) de vacaciones de un colaborador. */
@Entity
@Table(name = "vacaciones_registros", indexes = {
        @Index(name = "idx_vacaciones_empleado", columnList = "empleado_id"),
        @Index(name = "idx_vacaciones_fechas", columnList = "fecha_inicio,fecha_fin"),
        @Index(name = "idx_vacaciones_estado", columnList = "estado"),
        @Index(name = "idx_vacaciones_empleado_estado", columnList = "empleado_id,estado"),
        @Index(name = "idx_vacaciones_empleado_fechas", columnList = "empleado_id,fecha_inicio,fecha_fin")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VacacionRegistro {

    public static final String ORIGEN_MANUAL = "MANUAL";
    public static final String ORIGEN_IMPORTACION = "IMPORTACION";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empleado_id", nullable = false)
    private Empleado empleado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_registro_id", nullable = false)
    private UsuarioRrhh usuarioRegistro;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    @Column(name = "fecha_regreso")
    private LocalDate fechaRegreso;

    @Column(name = "dias_descontados", nullable = false, precision = 6, scale = 2)
    private BigDecimal diasDescontados;

    @Column(name = "notas", columnDefinition = "text")
    private String notas;

    /**
     * Distingue los registros capturados manualmente de los importados en lote
     * desde Excel. Los registros históricos sin valor se consideran manuales.
     */
    @Column(name = "origen", length = 20)
    @Builder.Default
    private String origen = ORIGEN_MANUAL;

    @Column(name = "deja_saldo_negativo", nullable = false)
    @Builder.Default
    private boolean dejaSaldoNegativo = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    @Builder.Default
    private EstadoVacacion estado = EstadoVacacion.REGISTRADA;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @PrePersist
    void prePersist() {
        if (fechaRegistro == null) {
            fechaRegistro = LocalDateTime.now();
        }
        if (origen == null || origen.isBlank()) {
            origen = ORIGEN_MANUAL;
        }
    }
}
