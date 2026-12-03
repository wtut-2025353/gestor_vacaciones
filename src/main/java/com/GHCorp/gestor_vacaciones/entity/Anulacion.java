package com.GHCorp.gestor_vacaciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Anulación de un registro de vacaciones. Un registro solo puede anularse una vez. */
@Entity
@Table(name = "anulaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Anulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vacaciones_registro_id", nullable = false, unique = true)
    private VacacionRegistro vacacionRegistro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_anulo_id", nullable = false)
    private UsuarioRrhh usuarioAnulo;

    @Column(name = "motivo", nullable = false, columnDefinition = "text")
    private String motivo;

    @Column(name = "fecha_anulacion", nullable = false)
    private LocalDateTime fechaAnulacion;

    @PrePersist
    void prePersist() {
        if (fechaAnulacion == null) {
            fechaAnulacion = LocalDateTime.now();
        }
    }
}
