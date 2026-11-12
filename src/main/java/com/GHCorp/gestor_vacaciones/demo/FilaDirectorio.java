package com.GHCorp.gestor_vacaciones.demo;

import com.GHCorp.gestor_vacaciones.demo.model.Empleado;
import com.GHCorp.gestor_vacaciones.demo.model.Saldo;

/** Fila del directorio de colaboradores (empleado + saldo calculado). */
public record FilaDirectorio(Empleado empleado, Saldo saldo) {
}
