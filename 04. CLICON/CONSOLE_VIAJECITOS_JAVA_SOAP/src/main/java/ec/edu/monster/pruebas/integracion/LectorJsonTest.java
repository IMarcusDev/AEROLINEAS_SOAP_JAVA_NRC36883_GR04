package ec.edu.monster.pruebas.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.integracion.LectorJson;
import ec.edu.monster.pruebas.apoyo.RespuestasOsrm;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** El lector JSON propio que reemplaza a org.json en la consola, con las respuestas de OSRM grabadas. */
class LectorJsonTest {

    @Test
    void leeObjetosArreglosNumerosYLiterales() {
        Map<String, Object> json = LectorJson.objeto(
                "{ \"a\": 1, \"b\": [true, false, null], \"c\": {\"d\": -12.5e2}, \"e\": \"\" }");
        assertEquals(1.0, LectorJson.numero(json, "a"));
        List<Object> b = LectorJson.arreglo(json, "b");
        assertEquals(3, b.size());
        assertEquals(Boolean.TRUE, b.get(0));
        assertNull(b.get(2));
        assertEquals(-1250.0, LectorJson.numero(LectorJson.objeto(json, "c"), "d"));
        assertEquals("", LectorJson.texto(json, "e"));
        assertTrue(LectorJson.leer("[1, 2]") instanceof List);
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void interpretaLosEscapesYLosCaracteresUnicode() {
        Map<String, Object> json = LectorJson.objeto(
                "{\"t\":\"Av. 10 de Agosto \\u00e1 \\\"Norte\\\"\\n\\ttramo\\/1\\\\\"}");
        assertEquals("Av. 10 de Agosto á \"Norte\"\n\ttramo/1\\", LectorJson.texto(json, "t"));
        assertEquals("Cóndor ✈", LectorJson.texto(LectorJson.objeto("{\"n\":\"Cóndor ✈\"}"), "n"));
    }

    @Test
    void losAccesosSonTolerantesAClavesYTiposQueNoExisten() {
        Map<String, Object> json = LectorJson.objeto("{\"a\":\"texto\",\"n\":3}");
        assertEquals("", LectorJson.texto(json, "falta"));
        assertTrue(Double.isNaN(LectorJson.numero(json, "falta")));
        assertTrue(Double.isNaN(LectorJson.numero(json, "a")));
        assertNull(LectorJson.objeto(json, "n"));
        assertNull(LectorJson.arreglo(json, "a"));
        assertNull(LectorJson.objeto("no es un mapa", "a"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void unTextoQueNoEsJsonFallaConLaPosicion() {
        for (String malo : new String[] {"{\"a\":}", "{} x", "[1, 2", "{\"a\" 1}", "", "tru", "\"sin cierre"}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> LectorJson.leer(malo),
                    malo);
            assertTrue(e.getMessage().startsWith("JSON no válido en la posición"), e.getMessage());
        }
        assertThrows(IllegalArgumentException.class, () -> LectorJson.objeto("[1]"));
    }

    @Test
    void leeLasRespuestasDeOsrmGrabadas() {
        Map<String, Object> json = LectorJson.objeto(RespuestasOsrm.TRES_RUTAS);
        assertEquals("Ok", LectorJson.texto(json, "code"));
        List<Object> rutas = LectorJson.arreglo(json, "routes");
        assertEquals(3, rutas.size());
        List<Object> coordenadas = LectorJson.arreglo(LectorJson.objeto(rutas.get(0), "geometry"), "coordinates");
        assertEquals(3, coordenadas.size());
        assertEquals("NoRoute", LectorJson.texto(LectorJson.objeto(RespuestasOsrm.SIN_RUTA), "code"));
    }
}
