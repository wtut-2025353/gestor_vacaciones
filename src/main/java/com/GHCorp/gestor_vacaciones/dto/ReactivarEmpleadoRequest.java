package com.GHCorp.gestor_vacaciones.dto;

import java.time.LocalDate;

/** Datos del formulario de reactivación de un colaborador. */
public record ReactivarEmpleadoRequest(LocalDate nuevoIngreso) {
}
