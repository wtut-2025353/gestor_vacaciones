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
     * Normalización fonética para español (carla/karla, sofia/sophia, wilzon/wilson,
     * helena/elena, valeria/baleria, enrique/enrike).
     */
    public static String fonetica(String texto) {
        String s = normalizar(texto);
        if (s.isEmpty()) {
            return "";
        }
        return s.replace("qu", "k")
                .replace("ph", "f")
                .replace("ch", "\u0001")
                .replace("ll", "y")
                .replaceAll("c([ei])", "s$1")
                .replace("c", "k")
                .replace("z", "s")
                .replace("v", "b")
                .replaceAll("g([ei])", "j$1")
                .replace("h", "")
                .replace("\u0001", "ch")
                .replaceAll("([a-z])\\1+", "$1");
    }

    /** Verifica coincidencia exacta sin tildes, fonética o con 1 error de escritura en palabras de >= 4 letras. */
    public static boolean coincideBusqueda(String textoObjetivo, String consulta) {
        String q = normalizar(consulta);
        if (q.isEmpty()) {
            return true;
        }
        String normObjetivo = normalizar(textoObjetivo);
        String fonObjetivo = fonetica(textoObjetivo);
        String[] palabrasFon = fonObjetivo.split("\\s+");

        for (String token : q.split("\\s+")) {
            if (token.isEmpty()) {
                continue;
            }
            if (normObjetivo.contains(token)) {
                continue;
            }
            String tokenFon = fonetica(token);
            if (!tokenFon.isEmpty() && fonObjetivo.contains(tokenFon)) {
                continue;
            }
            if (tokenFon.length() >= 4 && algunaPalabraCercana(palabrasFon, tokenFon)) {
                continue;
            }
            return false;
        }
        return true;
    }

    private static boolean algunaPalabraCercana(String[] palabras, String token) {
        for (String palabra : palabras) {
            if (Math.abs(palabra.length() - token.length()) <= 1 && distanciaLevenshtein(palabra, token) <= 1) {
                return true;
            }
        }
        return false;
    }

    private static int distanciaLevenshtein(String a, String b) {
        int m = a.length();
        int n = b.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                int costo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int dist = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + costo);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    dist = Math.min(dist, dp[i - 2][j - 2] + costo);
                }
                dp[i][j] = dist;
            }
        }
        return dp[m][n];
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
