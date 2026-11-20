package com.GHCorp.gestor_vacaciones.dto;

/** Estado del colaborador dentro de la plantilla. */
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
