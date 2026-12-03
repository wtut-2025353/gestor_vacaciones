package com.GHCorp.gestor_vacaciones.dto;

public enum EstadoEmpleado {
    ACTIVO("Activo"),
    BAJA("Dado de baja"),
    INACTIVO("Inactivo");

    private final String etiqueta;

    EstadoEmpleado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
