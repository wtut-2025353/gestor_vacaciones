package com.GHCorp.gestor_vacaciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Regla individual de acreditación de días de vacaciones de un colaborador. */
@Entity
@Table(name = "reglas_individuales")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReglaIndividual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empleado_id", nullable = false, unique = true)
    private Empleado empleado;

    @Column(name = "dias_base", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal diasBase = new BigDecimal("15.00");

    @Column(name = "incremento_anual", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal incrementoAnual = BigDecimal.ZERO;

    @Column(name = "tope_maximo", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal topeMaximo = BigDecimal.ZERO;

    @Column(name = "aniversario_inicio_incremento", nullable = false)
    @Builder.Default
    private int aniversarioInicioIncremento = 0;

    @Column(name = "tope_maximo_pendiente", precision = 6, scale = 2)
    private BigDecimal topeMaximoPendiente;

    @Enumerated(EnumType.STRING)
    @Column(name = "tope_vigencia", length = 30)
    private TopeVigencia topeVigencia;

    @Column(name = "tope_vigencia_desde_fecha")
    private LocalDate topeVigenciaDesdeFecha;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @PrePersist
    @PreUpdate
    void touch() {
        actualizadoEn = LocalDateTime.now();
    }
}
