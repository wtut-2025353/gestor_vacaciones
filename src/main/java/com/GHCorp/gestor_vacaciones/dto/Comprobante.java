package com.GHCorp.gestor_vacaciones.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
        double restituidos,
        LocalDate fechaRegreso,
        LocalDateTime emisionHora,
        String usuarioEmitio) {

    /** Código único que se codifica en el QR de verificación. */
    public String codigoVerificacion() {
        return folio;
    }

    public String getCodigoVerificacion() {
        return folio;
    }
}
