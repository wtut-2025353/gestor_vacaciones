package com.GHCorp.gestor_vacaciones.demo;

import java.util.List;

/** Datos agregados de la pantalla de reportes / estadísticas. */
public record ReporteVacaciones(
        String alcance,
        String periodoTexto,
        double totalGozado,
        int personas,
        int empresas,
        String notaTotal,
        String notaPersonas,
        String notaEmpresas,
        List<FilaReporte> porEmpresa,
        List<FilaReporte> detalle) {

    public record FilaReporte(
            String nombre,
            String codigo,
            String empresa,
            String departamento,
            String fechas,
            String estado,
            double dias) {
    }
}
