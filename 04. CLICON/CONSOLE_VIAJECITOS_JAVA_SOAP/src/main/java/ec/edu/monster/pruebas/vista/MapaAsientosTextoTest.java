package ec.edu.monster.pruebas.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.MapaAsientosTexto;
import ec.edu.monster.vista.utils.Texto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * El mapa de asientos en texto: fuselaje, letras con el pasillo, [ ] libre, [X] ocupado, [R] retenido, [n] de los
 * pasajeros, ≡ en las filas del ala, »SALIDA« en las de emergencia y la zona preferente con su recargo.
 */
class MapaAsientosTextoTest {

    private MapaAvion mapa;

    @BeforeEach
    void mapa() {
        Estilo.activar(false);
        List<Asiento> asientos = new ArrayList<>();
        for (int fila = 1; fila <= 14; fila++) {
            for (char letra : "ABCDEF".toCharArray()) {
                String codigo = fila + String.valueOf(letra);
                EstadoAsiento estado = "1E".equals(codigo) ? EstadoAsiento.OCUPADO
                        : "7C".equals(codigo) ? EstadoAsiento.RETENIDO : EstadoAsiento.LIBRE;
                asientos.add(new Asiento(codigo, fila <= 4 ? "PREFERENTE" : "ECONOMICA", estado, fila,
                        String.valueOf(letra), fila == 12, letra == 'A' || letra == 'F', null));
            }
        }
        mapa = new MapaAvion(3, "Airbus A320", 14, "ABCDEF", 'C', 10, 13, Set.of(12), 4, new BigDecimal("0.30"),
                asientos);
    }

    @AfterEach
    void sinColor() {
        Estilo.activar(false);
    }

    private String fila(String texto, int numero) {
        for (String linea : texto.split("\n")) {
            if (linea.contains("│") && linea.matches(".*\\]\\s+" + numero + " \\[.*")) {
                return linea;
            }
        }
        throw new AssertionError("Sin fila " + numero + ":\n" + texto);
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void dibujaLosEstadosYLosPasajerosDeLaCompra() {
        String texto = MapaAsientosTexto.dibujar(mapa, Map.of(1, "7B", 2, "7A"), Map.of(1, "7B"), 2);
        assertTrue(texto.contains("Airbus A320"));
        assertTrue(fila(texto, 1).contains("[ ] [ ]  1 [ ] [X] [ ]"), fila(texto, 1));
        assertTrue(fila(texto, 7).contains("[2] [1] [R]  7 [ ] [ ] [ ]"), fila(texto, 7));
        assertTrue(fila(texto, 1).endsWith("+30 %"));
        assertFalse(fila(texto, 5).contains("+30 %"));
        assertEquals(1, texto.split("fin de la zona preferente", -1).length - 1);
    }

    @Test
    void marcaLasAlasYLasSalidasDeEmergenciaAAmbosLados() {
        String texto = MapaAsientosTexto.dibujar(mapa, Map.of(), Map.of(), 0);
        String emergencia = fila(texto, 12);
        assertTrue(emergencia.strip().startsWith("»SALIDA«") && emergencia.endsWith("»SALIDA«"), emergencia);
        assertTrue(emergencia.contains("≡≡│") && emergencia.contains("│≡≡"), emergencia);
        assertTrue(fila(texto, 10).contains("≡≡"));
        assertFalse(fila(texto, 9).contains("≡"));
        assertFalse(fila(texto, 14).contains("≡"));
        assertTrue(texto.contains(" A   B   C      D   E   F "), texto);
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elFuselajeQuedaAlineadoConYSinColor() {
        String sinColor = MapaAsientosTexto.dibujar(mapa, Map.of(1, "7B", 2, "7A"), Map.of(1, "7B"), 2);
        Estilo.activar(true);
        String conColor = MapaAsientosTexto.dibujar(mapa, Map.of(1, "7B", 2, "7A"), Map.of(1, "7B"), 2);
        assertTrue(conColor.contains("\u001B[32m[1]"), "el asiento confirmado va en verde");
        assertTrue(conColor.contains("\u001B[33m[2]"), "el asiento por enviar va en amarillo");
        String[] a = sinColor.split("\n");
        String[] b = conColor.split("\n");
        assertEquals(a.length, b.length);
        int izquierdo = -1;
        int derecho = -1;
        for (int i = 0; i < a.length; i++) {
            assertEquals(a[i], Texto.sinEstilo(b[i]));
            if (a[i].matches(".*\\]\\s+\\d+ \\[.*")) {
                izquierdo = izquierdo < 0 ? a[i].indexOf('│') : izquierdo;
                derecho = derecho < 0 ? a[i].lastIndexOf('│') : derecho;
                assertEquals(izquierdo, a[i].indexOf('│'), "fila desalineada: " + a[i]);
                assertEquals(derecho, a[i].lastIndexOf('│'), "fila desalineada: " + a[i]);
            }
        }
        assertTrue(MapaAsientosTexto.LEYENDA.contains("[R] retenido"));
    }
}
