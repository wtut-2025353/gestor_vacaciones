package com.GHCorp.gestor_vacaciones.dto;

/** Resultado de una importación exitosa. */
public record ResultadoImportacion(
        Long empleadoId,
        String empleado,
        int periodosCreados,
        int registrosCreados,
        int comprobantesCreados,
        int registrosOmitidos) {
}
