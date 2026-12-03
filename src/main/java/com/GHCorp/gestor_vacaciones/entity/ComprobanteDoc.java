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

/** Comprobante / constancia emitida (solicitud de vacaciones o constancia histórica). */
@Entity
@Table(name = "comprobantes", indexes = {
        @Index(name = "idx_comprobantes_empleado", columnList = "empleado_id"),
        @Index(name = "idx_comprobantes_fecha_emision", columnList = "fecha_emision"),
        @Index(name = "idx_comprobantes_anulado", columnList = "anulado"),
        @Index(name = "idx_comprobantes_vacacion", columnList = "vacaciones_registro_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComprobanteDoc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoComprobante tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vacaciones_registro_id")
    private VacacionRegistro vacacionRegistro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empleado_id", nullable = false)
    private Empleado empleado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_emitio_id", nullable = false)
    private UsuarioRrhh usuarioEmitio;

    @Column(name = "codigo_verificacion", nullable = false, length = 100, unique = true)
    private String codigoVerificacion;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;

    /** Datos del goce que constan en el comprobante (se copian desde el registro). */
    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(name = "dias_descontados", precision = 6, scale = 2)
    private BigDecimal diasDescontados;

    @Column(name = "periodo_origen", length = 100)
    private String periodoOrigen;

    @Column(name = "notas", columnDefinition = "text")
    private String notas;

    @Column(name = "anulado", nullable = false)
    @Builder.Default
    private boolean anulado = false;

    @Column(name = "motivo_anulacion", columnDefinition = "text")
    private String motivoAnulacion;

    @Column(name = "anulado_por", length = 200)
    private String anuladoPor;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;

    @PrePersist
    void prePersist() {
        if (fechaEmision == null) {
            fechaEmision = LocalDateTime.now();
        }
    }
}
