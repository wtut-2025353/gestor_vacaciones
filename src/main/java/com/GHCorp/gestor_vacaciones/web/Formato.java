package com.GHCorp.gestor_vacaciones.web;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Utilidades de formato disponibles en todas las plantillas como ${fmt}.
 * Evita depender de módulos extra de Thymeleaf para java.time.
 */
@Component("fmt")
public class Formato {

    private static final Locale ES = new Locale("es", "GT");

    public String fecha(LocalDate fecha) {
        return fecha == null ? "—"
                : String.format("%02d/%02d/%04d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    public String fechaCorta(LocalDate fecha) {
        return fecha == null ? "—"
                : String.format("%02d/%02d/%04d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    /** Formato ISO para inputs type="date". */
    public String iso(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
    }

    public String hora(LocalDateTime fechaHora) {
        return fechaHora == null ? "—"
                : String.format("%02d/%02d/%04d %02d:%02d", fechaHora.getDayOfMonth(), fechaHora.getMonthValue(),
                        fechaHora.getYear(), fechaHora.getHour(), fechaHora.getMinute());
    }

    /** 7.0 → "7"; 0.5 → "0.5". */
    public String dias(double dias) {
        if (dias == Math.rint(dias)) {
            return String.valueOf((long) dias);
        }
        return String.valueOf(Math.round(dias * 100.0) / 100.0);
    }

    /** Con signo para saldos: -7 → "-7", 17 → "17". */
    public String saldo(double dias) {
        return dias(dias);
    }

    public String mes(Month mes) {
        if (mes == null) {
            return "—";
        }
        String nombre = mes.getDisplayName(TextStyle.FULL, ES);
        return nombre.substring(0, 1).toUpperCase() + nombre.substring(1);
    }

    public String mayusculas(String texto) {
        return texto == null ? "" : texto.toUpperCase(ES);
    }

    /** Día siguiente (para reincorporaciones). */
    public LocalDate siguiente(LocalDate fecha) {
        return fecha == null ? null : fecha.plusDays(1);
    }
}