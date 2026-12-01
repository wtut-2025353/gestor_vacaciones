package com.GHCorp.gestor_vacaciones.dto;

import java.time.LocalDate;

public record BajaEmpleadoRequest(
        String motivo,
        LocalDate fecha,
        String notas) {
}
