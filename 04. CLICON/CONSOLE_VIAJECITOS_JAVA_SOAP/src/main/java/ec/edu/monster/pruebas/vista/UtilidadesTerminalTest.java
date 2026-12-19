package ec.edu.monster.pruebas.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.Main;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Recuadro;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import ec.edu.monster.vista.utils.Texto;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** Anchos de tablas y recuadros, colores, lectura de fechas y números, y argumentos de la línea de comandos. */
class UtilidadesTerminalTest {

    @AfterEach
    void sinColor() {
        Estilo.activar(false);
    }

    @Test
    void elAnchoIgnoraLosColoresYLasTildesCombinadas() {
        assertEquals(4, Texto.ancho("\u001B[31mhola\u001B[0m"));
        assertEquals(6, Texto.ancho("Cóndor"));
        assertEquals(1, Texto.ancho("e\u0301"));
        assertEquals("R L 3 W Q 6", Texto.espaciado("RL3WQ6"));
        assertEquals("ab…", Texto.cortar("abcdef", 3));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void lasLineasDeUnaTablaTienenElMismoAnchoConYSinColor() {
        for (boolean color : new boolean[] {false, true}) {
            Estilo.activar(color);
            String tabla = new Tabla("Pasajero", "Asiento", "Subtotal").derecha(2)
                    .fila("Ana Torres", Estilo.verde("7B"), "$178,00")
                    .fila("Mateo Peñaherrera", "", "$133,50")
                    .separador()
                    .fila("Total", "", "$358,23").resaltar()
                    .toString();
            String[] lineas = tabla.split("\n");
            assertEquals(8, lineas.length);
            for (String linea : lineas) {
                assertEquals(Texto.ancho(lineas[0]), Texto.ancho(linea), linea);
            }
            assertTrue(lineas[0].startsWith("┌") && lineas[0].contains("┬") && lineas[0].endsWith("┐"));
            assertEquals(color, tabla.contains("\u001B["));
        }
        Estilo.activar(false);
        String tabla = new Tabla("Concepto", "Valor").derecha(1).fila("IVA", "$1,00").fila("Total", "$100,00").toString();
        assertTrue(tabla.contains("│ IVA      │   $1,00 │"), tabla);
    }

    @Test
    void elRecuadroCierraTodasSusLineasYDibujaElTalonPerforado() {
        String recuadro = Recuadro.de(Recuadro.Marco.REDONDO, "Pase", 30, List.of("UIO ✈ GYE", Recuadro.PERFORADA,
                "Reserva FASJMR"));
        String[] lineas = recuadro.split("\n");
        assertTrue(lineas[0].startsWith("╭") && lineas[0].contains(" Pase ") && lineas[0].endsWith("╮"));
        assertTrue(lineas[2].startsWith("├") && lineas[2].contains("┈") && lineas[2].endsWith("┤"));
        assertTrue(lineas[lineas.length - 1].startsWith("╰"));
        for (String linea : lineas) {
            assertEquals(Texto.ancho(lineas[0]), Texto.ancho(linea), linea);
        }
        assertTrue(Recuadro.de(Recuadro.Marco.DOBLE, null, "x").startsWith("╔"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elColorSeApagaConSinColorONoColorYEnLaConsolaClasica() {
        String[] nada = {};
        assertFalse(Estilo.soportaColor(new String[] {"--sin-color"}, Map.of("WT_SESSION", "1"), true, true));
        assertFalse(Estilo.soportaColor(nada, Map.of("NO_COLOR", "1"), true, false));
        assertTrue(Estilo.soportaColor(new String[] {"--color"}, Map.of(), false, true));
        assertFalse(Estilo.soportaColor(nada, Map.of(), false, false), "salida redirigida a un archivo");
        assertFalse(Estilo.soportaColor(nada, Map.of(), true, true), "consola clásica de Windows");
        assertTrue(Estilo.soportaColor(nada, Map.of("WT_SESSION", "x"), true, true), "Windows Terminal");
        assertTrue(Estilo.soportaColor(nada, Map.of(), true, false));
        assertFalse(Estilo.soportaColor(nada, Map.of("TERM", "dumb"), true, false));

        Estilo.activar(false);
        assertEquals("✖ x", Texto.sinEstilo(Estilo.rojo("✖ x")));
        assertEquals("hola", Estilo.rojo("hola"));
        Estilo.activar(true);
        assertEquals("\u001B[31mhola\u001B[0m", Estilo.rojo("hola"));
    }

    @Test
    void lasFechasSeAceptanEnLosFormatosHabituales() {
        assertEquals(LocalDate.of(2026, 12, 20), Terminal.leerFecha("20/12/2026"));
        assertEquals(LocalDate.of(2026, 12, 20), Terminal.leerFecha("20-12-2026"));
        assertEquals(LocalDate.of(2026, 12, 20), Terminal.leerFecha("2026-12-20"));
        assertEquals(LocalDate.of(2018, 3, 1), Terminal.leerFecha("1/3/2018"));
        assertNull(Terminal.leerFecha("31/02/2026"));
        assertNull(Terminal.leerFecha("mañana"));
        assertEquals("20/12/2026", Terminal.fecha(LocalDate.of(2026, 12, 20)));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void unNumeroFueraDeRangoSePideDeNuevoSinCerrarLaAplicacion() {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Terminal t = new Terminal(new BufferedReader(new StringReader("x\n12\n3\n\nquizá\nn\n")),
                new PrintStream(salida, true, StandardCharsets.UTF_8));
        assertEquals(3, t.pedirEntero("Adultos", 1, 9, null));
        assertTrue(t.confirmar("¿Continuar?", true));
        assertFalse(t.confirmar("¿Pagar?", true));
        String texto = salida.toString(StandardCharsets.UTF_8);
        assertEquals(2, texto.split("Ingrese un número de 1 a 9", -1).length - 1);
        assertTrue(texto.contains("Responda S o N"));
    }

    @Test
    void laUrlSaleDelPrimerArgumentoQueNoEsUnaOpcion() {
        assertEquals("http://10.0.0.5:8080/WS_CONDOR_JAVA_SOAP",
                Main.url(new String[] {"--sin-color", "http://10.0.0.5:8080/WS_CONDOR_JAVA_SOAP"}));
        assertNull(Main.url(new String[] {"--sin-color"}));
        assertEquals(SoapConfig.URL_POR_OMISION, SoapConfig.normalizarUrl(null));
        assertEquals("http://10.0.0.5:8080/WS_CONDOR_JAVA_SOAP/",
                SoapConfig.normalizarUrl("http://10.0.0.5:8080/WS_CONDOR_JAVA_SOAP"));
    }
}
