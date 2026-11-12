package com.GHCorp.gestor_vacaciones.demo;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Cálculos de vacaciones compartidos por la interfaz.
 *
 * Reglas implementadas (tomadas de las plantillas de Figma):
 *  - Rango de fechas inclusivo (02/11/2026 al 08/11/2026 = 7 días).
 *  - Fórmula de la regla individual: min(base + incremento × max(0, aniversario − N + 1), tope).
 *  - Distribución FIFO: primero se consume el periodo más antiguo.
 *  - El saldo puede quedar negativo sin límite inferior (se abre el siguiente periodo en 0).
 */
public final class VacationCalculator {

    private VacationCalculator() {
    }

    /** Días entre dos fechas, contando ambos extremos. Devuelve 0 si el rango es inválido. */
    public static double diasInclusivos(LocalDate inicio, LocalDate fin) {
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(inicio, fin) + 1;
    }

    /** Fecha de reincorporación: día siguiente al fin. */
    public static LocalDate reincorporacion(LocalDate fin) {
        return fin == null ? null : fin.plusDays(1);
    }

    /** Días que otorga la regla individual en un número de aniversario dado. */
    public static int diasPorRegla(int base, int incremento, int tope, int desdeAniversario, int aniversario) {
        int extra = Math.max(0, aniversario - desdeAniversario + 1);
        return Math.min(base + incremento * extra, tope);
    }

    /**
     * Distribución FIFO de una solicitud sobre los periodos acreditados (del más antiguo al más reciente).
     *
     * @param saldosPorPeriodo saldos pendientes, en orden del más antiguo al más reciente
     * @param solicitados     días solicitados (puede tener decimales)
     * @return asignaciones por periodo + días que quedan en saldo negativo
     */
    public static DistribucionFifo distribuirFifo(List<Double> saldosPorPeriodo, double solicitados) {
        double restante = solicitados;
        List<Double> aplicados = new ArrayList<>();
        double negativo = 0;
        for (Double saldo : saldosPorPeriodo) {
            double disponible = Math.max(0, saldo);
            double aplicado = Math.min(disponible, restante);
            aplicados.add(redondear(aplicado));
            restante = redondear(restante - aplicado);
        }
        if (restante > 0) {
            negativo = restante;
        }
        return new DistribucionFifo(redondear(solicitados), aplicados, redondear(negativo));
    }

    public static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    /** Formatea días: 7 → "7", 0.5 → "0.5". */
    public static String formatearDias(double dias) {
        if (dias == Math.rint(dias)) {
            return String.valueOf((long) dias);
        }
        return String.valueOf(redondear(dias));
    }

    public record DistribucionFifo(double solicitados, List<Double> aplicadosPorPeriodo, double saldoNegativo) {
    }
}
