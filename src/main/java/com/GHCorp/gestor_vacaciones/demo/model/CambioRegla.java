package com.GHCorp.gestor_vacaciones.demo.model;

import java.time.LocalDateTime;

/** Cambio registrado en la regla individual de un colaborador (auditoría). */
public record CambioRegla(
        Long id,
        Long empleadoId,
        LocalDateTime fechaHora,
        String usuario,
        String campo,
        String anterior,
        String nuevo,
        String vigencia) {
}
