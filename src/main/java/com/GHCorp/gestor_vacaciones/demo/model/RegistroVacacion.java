package com.GHCorp.gestor_vacaciones.demo.model;

import java.time.LocalDate;

/**
 * Registro (goce) de vacaciones. Los días pueden ser decimales (0.5, 1.5).
 * Guarda la trazabilidad de anulación sin eliminar el registro del historial.
 */
public record RegistroVacacion(
        Long id,
        Long empleadoId,
        LocalDate inicio,
        LocalDate fin,
        double dias,
        String periodoOrigen,
        EstadoRegistro estado,
        String nota,
        String motivoAnulacion,
        String anuladoPor,
        LocalDate fechaAnulacion,
        boolean devuelveDias) {

    public boolean isAnulado() {
        return estado == EstadoRegistro.ANULADO;
    }
}
