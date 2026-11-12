package com.GHCorp.gestor_vacaciones.demo;

import java.util.List;

/** Resultado paginado genérico para la interfaz (sustituible por Page<T> de Spring Data). */
public record Pagina<T>(List<T> items, int page, int size, int total, int totalPages) {

    public boolean isTieneAnterior() {
        return page > 0;
    }

    public boolean isTieneSiguiente() {
        return page + 1 < totalPages;
    }

    public int getDesde() {
        return total == 0 ? 0 : page * size + 1;
    }

    public int getHasta() {
        return Math.min(total, (page + 1) * size);
    }

    /** Número de página legible (1..n). */
    public int getNumeroPagina() {
        return page + 1;
    }
}
