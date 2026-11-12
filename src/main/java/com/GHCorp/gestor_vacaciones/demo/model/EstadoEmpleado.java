package com.GHCorp.gestor_vacaciones.demo.model;

/**
 * Estado del colaborador dentro de la plantilla.
 * DEMO: valores usados por los datos de prueba. NO representa una tabla definitiva.
 */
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
