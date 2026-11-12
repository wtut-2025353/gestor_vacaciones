package com.GHCorp.gestor_vacaciones.demo.model;

import java.time.LocalDate;

/** Comprobante / constancia emitida. */
public record Comprobante(
        Long id,
        String folio,
        Long empleadoId,
        String empleado,
        String codigo,
        String empresa,
        String departamento,
        String puesto,
        LocalDate ingreso,
        LocalDate emision,
        LocalDate goceInicio,
        LocalDate goceFin,
        double dias,
        EstadoRegistro estado,
        String periodoOrigen,
        String nota,
        String motivoAnulacion,
        String anuladoPor,
        LocalDate fechaAnulacion,
        double restituidos) {
}
