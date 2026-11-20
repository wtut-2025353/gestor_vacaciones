package com.GHCorp.gestor_vacaciones.util;

import java.text.Normalizer;
import java.util.Locale;

/** Utilidades de texto compartidas por los servicios. */
public final class TextoUtils {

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
}
