package com.GHCorp.gestor_vacaciones.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VacacionImportada(
        LocalDate inicio,
        LocalDate fin,
        BigDecimal dias,
        String notas) {
}
