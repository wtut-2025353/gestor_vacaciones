package com.GHCorp.gestor_vacaciones.dto;

import java.time.LocalDate;

/**
 * Colaborador para las vistas. Incluye la regla individual de acreditación de
 * días.
 */
public record Empleado(
        Long id,
        String codigo,
        String nombre,
        String empresa,
        String departamento,
        String puesto,
        LocalDate ingreso,
        EstadoEmpleado estado,
        String correo,
        String telefono,
        int reglaBase,
        int reglaIncremento,
        int reglaTope,
        int reglaDesdeAniversario,
        String motivoBaja,
        LocalDate fechaBaja) {

    /** Iniciales para el avatar (LM, AS, ...). */
    public String getIniciales() {
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        return (partes[0].charAt(0) + "" + partes[partes.length - 1].charAt(0)).toUpperCase();
    }

    public String getNombreCorto() {
        String[] partes = nombre.trim().split("\\s+");
        return partes.length <= 2 ? nombre : partes[0] + " " + partes[partes.length - 1];
    }

    public boolean isActivo() {
        return estado == EstadoEmpleado.ACTIVO;
    }

    public boolean isBaja() {
        return estado == EstadoEmpleado.BAJA;
    }

    public boolean isInactivo() {
        return estado == EstadoEmpleado.INACTIVO;
    }

    /** Descripción de la regla individual (fórmula base/incremento/tope). */
    public String getReglaDescripcion() {
        return "base " + reglaBase + ", incremento " + reglaIncremento + ", tope " + reglaTope
                + ", incremento desde aniversario " + reglaDesdeAniversario;
    }

    public LocalDate getFechaIngreso() {
        return ingreso;
    }
}
