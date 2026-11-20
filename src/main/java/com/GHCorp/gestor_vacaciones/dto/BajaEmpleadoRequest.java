package com.GHCorp.gestor_vacaciones.dto;

import java.time.LocalDate;

/** Datos del formulario de baja de un colaborador. */
public record BajaEmpleadoRequest(
        String motivo,
        LocalDate fecha,
        String notas) {
}
