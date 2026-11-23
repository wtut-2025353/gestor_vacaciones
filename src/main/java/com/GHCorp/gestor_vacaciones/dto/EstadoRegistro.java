package com.GHCorp.gestor_vacaciones.dto;

/** Estado de un registro de vacaciones para las vistas. */
public enum EstadoRegistro {
    PROXIMO("Próximo(a) a gozar"),
    EN_CURSO("En vacaciones"),
    FINALIZADO("Finalizado"),
    ANULADO("Anulado");

    private final String etiqueta;

    EstadoRegistro(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
