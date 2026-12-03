package com.GHCorp.gestor_vacaciones.dto;

import java.math.BigDecimal;

/** Actualización de la regla individual de vacaciones de un colaborador. */
public record ActualizarReglaRequest(
        BigDecimal diasBase,
        BigDecimal incrementoAnual,
        BigDecimal topeMaximo,
        Integer desdeAniversario) {
}
