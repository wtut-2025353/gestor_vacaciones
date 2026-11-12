package com.GHCorp.gestor_vacaciones.demo.model;

/**
 * Saldo calculado de un colaborador.
 *
 * @param disponiblePeriodoNoCerrado pendiente del periodo no cerrado (columna "Disponibles del periodo no cerrado")
 * @param acumuladoTotal             acumulado en todo el historial laboral
 * @param otorgados                  total de días otorgados/acreditados
 * @param utilizados                 total de días gozados activos (excluye anulados)
 * @param pendientes                 total de días pendientes de gozar
 */
public record Saldo(
        double disponiblePeriodoNoCerrado,
        double acumuladoTotal,
        double otorgados,
        double utilizados,
        double pendientes,
        String periodoNoCerrado) {

    public boolean isNegativo() {
        return acumuladoTotal < 0;
    }
}
