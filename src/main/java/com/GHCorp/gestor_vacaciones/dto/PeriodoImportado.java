package com.GHCorp.gestor_vacaciones.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Periodo acreditado (aniversario laboral) dentro de una importación. */
public record PeriodoImportado(
        Integer numeroAniversario,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        LocalDate fechaAcreditacion,
        BigDecimal diasOtorgados,
        List<VacacionImportada> vacaciones) {
}
