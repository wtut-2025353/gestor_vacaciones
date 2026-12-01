package com.GHCorp.gestor_vacaciones.dto;

import java.time.LocalDate;
import java.util.List;

/** Métricas y listas de la vista general (Dashboard). */
public record Dashboard(
        int plantillaActiva,
        int empresas,
        int deVacacionesHoy,
        LocalDate deVacacionesFecha,
        int vacacionesSemana,
        LocalDate semanaDesde,
        LocalDate semanaHasta,
        int personasRegresan,
        LocalDate proximoRegreso,
        int saldosNegativos,
        List<SolicitudReciente> solicitudes,
        String ultimoRegistro,
        List<AvisoRegreso> proximosRegresos,
        String avisoAcumuladoNombre,
        int avisoAcumuladoAnios,
        int umbralAlerta) {

    public boolean tieneAvisosAntiguedad() {
        return avisoAcumuladoAnios > 0;
    }

    public record SolicitudReciente(
            String empleado,
            String codigo,
            String rango,
            double dias,
            String estado,
            String estadoClase) {
    }

    public record AvisoRegreso(String iniciales, String nombre, String departamento, LocalDate fecha) {
    }
}
