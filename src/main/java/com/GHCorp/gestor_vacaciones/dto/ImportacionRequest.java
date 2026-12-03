package com.GHCorp.gestor_vacaciones.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Petición JSON del importador interactivo de Excel.
 * La identidad del colaborador se resuelve por {@code empleadoId} o
 * {@code empleadoNombre}; no existe campo de código manual.
 */
public record ImportacionRequest(
        Long empleadoId,
        String empleadoNombre,
        String empresa,
        String departamento,
        String puesto,
        String correo,
        String telefono,
        LocalDate fechaIngreso,
        BigDecimal diasBase,
        BigDecimal incrementoAnual,
        BigDecimal topeMaximo,
        Integer aniversarioInicioIncremento,
        Boolean crearColaborador,
        @NotNull(message = "El archivo no contiene periodos para importar.")
        List<@Valid PeriodoImportado> periodos,
        List<Long> periodosAEliminar,
        List<Long> registrosAEliminar) {
}
