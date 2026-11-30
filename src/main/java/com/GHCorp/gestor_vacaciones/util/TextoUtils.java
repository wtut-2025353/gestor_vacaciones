package com.GHCorp.gestor_vacaciones.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

/** Utilidades de texto compartidas por los servicios. */
public final class TextoUtils {

    private static final Set<String> CONECTORES_CARGO = Set.of(
            "a", "al", "de", "del", "e", "el", "en", "la", "las", "los",
            "para", "por", "y");

    private TextoUtils() {
    }

    /**
     * Normaliza un texto para búsquedas: elimina acentos, convierte a minúsculas
     * y recorta espacios. Devuelve una cadena vacía si el valor es nulo.
     */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String nfd = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    /**
     * Capitaliza nombres propios ("JUAN DE LA CRUZ" → "Juan De La Cruz").
     * Mantiene tildes y conserva los espacios internos normalizados.
     */
    public static String capitalizarNombre(String texto) {
        return capitalizarPorPalabras(texto, false);
    }

    /**
     * Capitaliza cargos con estilo oración ("GERENTE DE VENTAS" → "Gerente de
     * ventas"). Los conectores internos se mantienen en minúsculas.
     */
    public static String capitalizarCargo(String texto) {
        return capitalizarPorPalabras(texto, true);
    }

    private static String capitalizarPorPalabras(String texto, boolean estiloCargo) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim().replaceAll("\\s+", " ");
        if (limpio.isEmpty()) {
            return "";
        }
        String[] palabras = limpio.split(" ");
        StringBuilder resultado = new StringBuilder(limpio.length());
        for (int i = 0; i < palabras.length; i++) {
            String palabra = palabras[i];
            String minuscula = palabra.toLowerCase(Locale.ROOT);
            if (estiloCargo && i > 0 && CONECTORES_CARGO.contains(minuscula)) {
                resultado.append(minuscula);
            } else {
                resultado.append(capitalizarPalabra(minuscula));
            }
            if (i < palabras.length - 1) {
                resultado.append(' ');
            }
        }
        return resultado.toString();
    }

    private static String capitalizarPalabra(String palabra) {
        StringBuilder resultado = new StringBuilder(palabra);
        boolean siguienteMayuscula = true;
        for (int i = 0; i < resultado.length(); i++) {
            char caracter = resultado.charAt(i);
            if (Character.isLetter(caracter)) {
                if (siguienteMayuscula) {
                    resultado.setCharAt(i, Character.toUpperCase(caracter));
                    siguienteMayuscula = false;
                }
            } else if (caracter == '-' || caracter == '\'' || caracter == '’') {
                siguienteMayuscula = true;
            } else if (!Character.isDigit(caracter)) {
                siguienteMayuscula = true;
            }
        }
        return resultado.toString();
    }
}
