package com.GHCorp.gestor_vacaciones.dto;

import jakarta.validation.constraints.NotNull;

/** Solicitud de anulación de un registro de vacaciones. */
public record AnularRegistroRequest(
        @NotNull(message = "Selecciona el registro que deseas anular.") Long registroId,
        String motivo) {
}
