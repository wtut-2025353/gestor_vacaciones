package com.GHCorp.gestor_vacaciones.demo.model;

import java.time.LocalDate;

/**
 * Periodo laboral acreditado (o proyectado) de un colaborador.
 * Un colaborador puede tener varios periodos; cada periodo puede contener varios registros.
 */
public record Periodo(
        Long id,
        Long empleadoId,
        String etiqueta,
        LocalDate inicio,
        LocalDate fin,
        LocalDate acreditacion,
        double otorgados,
        double utilizados,
        double pendientes,
        String condicion,
        boolean vigente,
        boolean anticipado,
        boolean futuro) {

    public double getSaldo() {
        return otorgados - utilizados;
    }

    public boolean isDisponible() {
        return "Disponible".equalsIgnoreCase(condicion);
    }
}
