package com.GHCorp.gestor_vacaciones.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Formulario de registro de un goce de vacaciones. */
public record RegistrarVacacionRequest(
        @NotNull(message = "La fecha de inicio es obligatoria.") LocalDate inicio,
        @NotNull(message = "La fecha de fin es obligatoria.") LocalDate fin,
        LocalDate fechaRegreso,
        @NotNull(message = "Los días a descontar son obligatorios.")
        @Positive(message = "Los días a descontar deben ser mayores que cero.")
        BigDecimal dias,
        String notas,
        boolean confirmarNegativo) {
}
