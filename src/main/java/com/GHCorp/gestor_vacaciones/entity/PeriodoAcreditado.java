package com.GHCorp.gestor_vacaciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Periodo laboral acreditado (o por acreditar) de un colaborador.
 * El par (empleado, número de aniversario) es único.
 */
@Entity
@Table(name = "periodos_acreditados",
        uniqueConstraints = @UniqueConstraint(name = "uq_empleado_aniversario",
                columnNames = {"empleado_id", "numero_aniversario"}),
        indexes = @Index(name = "idx_periodos_empleado", columnList = "empleado_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PeriodoAcreditado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empleado_id", nullable = false)
    private Empleado empleado;

    @Column(name = "numero_aniversario", nullable = false)
    private int numeroAniversario;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    @Column(name = "fecha_acreditacion")
    private LocalDate fechaAcreditacion;

    @Column(name = "dias_otorgados", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal diasOtorgados = BigDecimal.ZERO;

    /** Días que aún quedan disponibles en este periodo (se mantiene al aplicar/anular FIFO). */
    @Column(name = "pendientes_dias", precision = 6, scale = 2)
    private BigDecimal pendientesDias;

    @Column(name = "dias_proporcionales", nullable = false)
    @Builder.Default
    private boolean diasProporcionales = false;

    @Column(name = "abierto_anticipado", nullable = false)
    @Builder.Default
    private boolean abiertoAnticipado = false;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private int version = 0;
}
