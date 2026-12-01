package com.GHCorp.gestor_vacaciones.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextoUtilsTest {

    @Test
    void normalizarEliminaTildesYMayusculas() {
        assertEquals("jose lopez", TextoUtils.normalizar("  José López  "));
        assertEquals("", TextoUtils.normalizar(null));
    }

    @Test
    void foneticaIgualaVariantesEnEspanol() {
        assertEquals(TextoUtils.fonetica("Carla"), TextoUtils.fonetica("Karla"));
        assertEquals(TextoUtils.fonetica("Sofia"), TextoUtils.fonetica("Sophia"));
        assertEquals(TextoUtils.fonetica("Elena"), TextoUtils.fonetica("Helena"));
        assertEquals(TextoUtils.fonetica("Valeria"), TextoUtils.fonetica("Baleria"));
        assertEquals(TextoUtils.fonetica("Wilson"), TextoUtils.fonetica("Wilzon"));
    }

    @Test
    void coincideBusquedaSoportaFoneticaYToleranciaATipografia() {
        String objetivo = "Karla Sofía López Contabilidad";

        assertTrue(TextoUtils.coincideBusqueda(objetivo, "carla"));
        assertTrue(TextoUtils.coincideBusqueda(objetivo, "sophia lopez"));
        assertTrue(TextoUtils.coincideBusqueda(objetivo, "karlA"));
        assertTrue(TextoUtils.coincideBusqueda("Wilson Ronaldo Tut", "wislon"));
        assertFalse(TextoUtils.coincideBusqueda(objetivo, "roberto"));
    }
}
