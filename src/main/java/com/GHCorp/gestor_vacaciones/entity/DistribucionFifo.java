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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Distribución FIFO de los días descontados entre los periodos acreditados. */
@Entity
@Table(name = "distribucion_fifo", indexes = {
        @Index(name = "idx_fifo_vacacion", columnList = "vacaciones_registro_id"),
        @Index(name = "idx_fifo_periodo", columnList = "periodo_acreditado_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DistribucionFifo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vacaciones_registro_id", nullable = false)
    private VacacionRegistro vacacionRegistro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "periodo_acreditado_id", nullable = false)
    private PeriodoAcreditado periodoAcreditado;

    @Column(name = "dias_aplicados", nullable = false, precision = 6, scale = 2)
    private BigDecimal diasAplicados;
}
