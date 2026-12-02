package com.GHCorp.gestor_vacaciones.dto;

/** Coincidencia de vacaciones entre los colaboradores activos de un departamento. */
public record CoincidenciaDepartamental(
        int activos,
        int coinciden,
        int porcentaje,
        int umbral,
        boolean alerta) {
}
