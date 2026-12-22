package ec.edu.monster.pruebas.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.ServidorFalso;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.vista.utils.Estilo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Las pantallas de la consola de punta a punta, con la entrada escrita de antemano y el servidor Cóndor en
 * memoria: menús, mensajes del ECUD, compra con el carrito, asientos rechazados, factura y accesos.
 */
class PantallasTest {

    /** Inicia sesión, busca UIO→GYE con un adulto y un niño, elige CO103 y registra a Ana (titular) y Mateo. */
    private static final String[] HASTA_ASIENTOS = {
        "7", "1", "ana", "Cliente123!",
        "1", "1", "UIO", "GYE", "", "1", "1", "0",
        "1", "",
        "s", "",
        "Mateo Torres", "", "1750987651", "01/03/2018",
        "C",
    };

    private ServidorFalso servidor;

    @BeforeEach
    void preparar() {
        Estilo.activar(false);
        servidor = new ServidorFalso();
    }

    private static String[] con(String[] inicio, String... resto) {
        List<String> lineas = new ArrayList<>(Arrays.asList(inicio));
        lineas.addAll(Arrays.asList(resto));
        return lineas.toArray(new String[0]);
    }

    // ------------------------------------------------------------------ menú

    @Test
    void elInicioMuestraLaMarcaElMenuYSaleConCero() {
        String salida = servidor.ejecutar("0");
        assertTrue(salida.contains("╦  ╦"), "logo");
        assertTrue(salida.contains("VIAJECITOS · INICIO"));
        assertTrue(salida.contains("○ Sin sesión"));
        assertTrue(salida.contains("1. Buscar vuelos") && salida.contains("7. Iniciar sesión"));
        assertFalse(salida.contains("8. Retomar reserva"));
        assertTrue(salida.contains("¡Hasta pronto!"));
        assertFalse(salida.contains("\u001B["), "sin color no hay códigos ANSI");
    }

    @Test
    void unaOpcionInvalidaOUnaEntradaCerradaNoCierranConError() {
        String salida = servidor.ejecutar("x", "8", "0");
        assertEquals(2, salida.split("✖ Opción no válida", -1).length - 1);
        assertTrue(salida.contains("¡Hasta pronto!"));
        assertTrue(new ServidorFalso().ejecutar().contains("Hasta luego"));
    }

    // ------------------------------------------------------------------ sesión

    // revisado y aprobado por Marcos Escobar
    @Test
    void elInicioDeSesionUsaLasValidacionesYLosMensajesDelMovil() {
        servidor.responder("login", TransporteFalso.error("login", "Usuario o clave incorrectos"),
                TransporteFalso.ok("login", "<token>tok</token><tipo>CLIENTE</tipo><usuario>ana</usuario>"));
        String salida = servidor.ejecutar("7", "1", "", "", "1", "ana", "mala", "1", "ana", "Cliente123!", "0");
        assertTrue(salida.contains("✖ Ingrese el usuario"));
        assertTrue(salida.contains("✖ Usuario o clave incorrectos"));
        assertTrue(salida.contains("✔ Bienvenido, ana"));
        assertTrue(salida.contains("● Sesión de ana") && salida.contains("7. Cerrar sesión"));
        assertEquals(2, servidor.veces("login"));
    }

    @Test
    void unaSesionVencidaSeBorraYElMenuVuelveASinSesion() {
        servidor.responder("listarMisCompras", TransporteFalso.error("listarMisCompras", "Sesión inválida o vencida"));
        String salida = servidor.ejecutar("7", "1", "ana", "x", "2", "0");
        assertTrue(salida.contains("✖ Su sesión venció. Inicie sesión nuevamente."));
        assertTrue(salida.lastIndexOf("○ Sin sesión") > salida.indexOf("Su sesión venció"));
    }

    // ------------------------------------------------------------------ búsqueda

    // revisado y aprobado por Marcos Escobar
    @Test
    void laBusquedaDestacaElVueloDeMayorValorYMarcaLosAgotados() {
        String salida = servidor.ejecutar("1", "1", "UIO", "GYE", "", "1", "0", "0", "3", "0", "0");
        assertTrue(salida.contains("╔") && salida.contains("★ VUELO DE MAYOR VALOR"));
        assertTrue(salida.contains("1.  CO103") && salida.contains("$178,00"));
        assertTrue(salida.contains("Otros vuelos del día"));
        assertTrue(salida.contains("│ CO101 │") && salida.contains("Agotado"));
        assertTrue(salida.contains("✖ Vuelo no Disponible"), "el vuelo agotado no se puede elegir");
        assertEquals(0, servidor.veces("crearCarrito"));
    }

    @Test
    void sinVuelosEnLaFechaMuestraVueloNoDisponibleYLasFechasSugeridas() {
        servidor.responder("buscarVuelosPorFecha", TransporteFalso.error("buscarVuelosPorFecha", "Vuelo no Disponible"));
        String salida = servidor.ejecutar("1", "1", "UIO", "galáp", "", "", "", "", "0", "0");
        assertTrue(salida.contains("No hay vuelos de UIO a GPS el sáb 19 dic."), salida);
        assertTrue(salida.contains("✖ Vuelo no Disponible"));
        assertTrue(salida.contains("Fechas con vuelos en esta ruta:") && salida.contains("1. dom 20 dic"));
    }

    @Test
    void elCatalogoFiltraVuelosDisponiblesYUsaLaRutaYFechaElegidas() {
        String disponible = Datos.vueloXml("vuelos", 4, "CO104", "125.00", 12)
                .replace("GYE", "GPS");
        String cancelado = Datos.vueloXml("vuelos", 5, "CO105", "110.00", 12)
                .replace("</vuelos>", "<situacion>NO_DISPONIBLE</situacion></vuelos>");
        String agotado = Datos.vueloXml("vuelos", 6, "CO106", "90.00", 0);
        String vencido = Datos.vueloXml("vuelos", 7, "CO107", "95.00", 12).replace("2026-12-20", "2026-12-17");
        servidor.responder("listarCatalogoVuelos", TransporteFalso.ok("listarCatalogoVuelos",
                disponible + cancelado + agotado + vencido));

        String salida = servidor.ejecutar("10", "xyz", "GALAPAGOS 20/12/2026", "#1", "1", "", "", "",
                "", "", "", "0", "0");
        assertTrue(salida.contains("VUELOS DISPONIBLES") && salida.contains("CO104"), salida);
        assertTrue(salida.contains("No hay vuelos que coincidan") && salida.contains("Destino [GPS]"), salida);
        assertTrue(salida.contains("Enter = 20/12/2026"), salida);
        assertFalse(salida.contains("CO105") || salida.contains("CO106") || salida.contains("CO107"), salida);
        assertEquals(1, servidor.veces("listarCatalogoVuelos"));
        assertEquals(1, servidor.veces("buscarVuelosPorFecha"));
    }

    @Test
    void laBusquedaSinVuelosPermiteAbrirElCatalogoYVolver() {
        servidor.responder("buscarVuelosPorFecha", TransporteFalso.error("buscarVuelosPorFecha", "Vuelo no Disponible"));
        String salida = servidor.ejecutar("1", "1", "UIO", "GYE", "", "", "", "", "2", "0", "0", "0");
        assertTrue(salida.contains("2. Ver todos los vuelos") && salida.contains("VUELOS DISPONIBLES"), salida);
        assertTrue(salida.contains("¡Hasta pronto!"), salida);
    }

    @Test
    void laBusquedaValidaComoElMovil() {
        String salida = servidor.ejecutar("1", "1", "UIO", "uio", "", "", "", "", "0", "0");
        assertTrue(salida.contains("✖ La ciudad de origen y destino deben ser distintas"));
        salida = new ServidorFalso().ejecutar("1", "1", "UIO", "GYE", "01/01/2020", "", "", "", "0", "0");
        assertTrue(salida.contains("✖ La fecha de viaje no puede ser pasada"));
        salida = new ServidorFalso().ejecutar("1", "1", "UIO", "GYE", "", "1", "0", "2", "0", "0");
        assertTrue(salida.contains("✖ Cada infante debe viajar con un adulto distinto"));
        salida = new ServidorFalso().ejecutar("1", "1", "UIO", "xyz", "0", "0");
        assertTrue(salida.contains("✖ No hay ciudades que coincidan"));
    }

    // ------------------------------------------------------------------ compra

    // revisado y aprobado por Marcos Escobar
    @Test
    void compraCompletaACreditoConFacturaYPases() {
        String salida = servidor.ejecutar(con(HASTA_ASIENTOS, "S", "C", "2", "3", "4", "s", "", "0"));
        assertTrue(salida.contains("✔ Pasajeros registrados"));
        assertTrue(salida.contains("Usted (ana)"), "el titular se muestra como en el móvil");
        assertTrue(salida.contains("Tipo de pasajero: Niño"));
        assertTrue(salida.contains("╭") && salida.contains("Airbus A320"));
        assertTrue(salida.contains("✔ Asientos retenidos: 7B, 7A"));
        assertTrue(salida.contains("Reserva vence en 10:00"), "cuenta regresiva en las pantallas del carrito");
        assertTrue(salida.contains("VIAJECITOS · RESUMEN Y PAGO"));
        assertTrue(salida.contains("IVA 15 %") && salida.contains("$358,23"));
        assertTrue(salida.contains("−$44,50"), "descuento del niño");
        assertTrue(salida.contains("Tabla de amortización") && salida.contains("122,71"));
        assertTrue(salida.contains("Se financiarán $358,23 a crédito en 3 cuotas de $122,71."));
        assertTrue(salida.contains("✔ Compra confirmada") && salida.contains("¡Compra confirmada! Buen viaje."));
        assertTrue(salida.contains("F A S J M R") && salida.contains("Factura N.º 1147"));
        assertTrue(salida.contains("Pase 1 de 2") && salida.contains("Pase 2 de 2"));
        assertTrue(salida.contains("Embarque 16:30") && salida.contains("Puerta —") && salida.contains("Grupo 2"));
        assertTrue(salida.contains("Clase ECONÓMICA"));
        assertTrue(salida.contains("QR VIAJECITOS|BOLETO|00c90c98-40ce-4cae-a75c-782049dc557b"));
        assertTrue(salida.contains("┈"), "talón perforado");
        assertEquals(1, servidor.veces("pagarCarrito"));
        assertEquals(1, servidor.veces("asignarAsientos"));
        assertTrue(salida.lastIndexOf("8. Retomar reserva") < salida.indexOf("Compra confirmada"),
                "tras pagar ya no hay reserva en curso");
    }

    @Test
    void unAsientoOcupadoORetenidoSeRechazaSinLlamarAlServidor() {
        String salida = servidor.ejecutar(con(HASTA_ASIENTOS, "1E", "7C", "99Z", "hola", "0", "0", "0"));
        assertTrue(salida.contains("✖ Asiento ocupado: 1E"));
        assertTrue(salida.contains("✖ Asiento ocupado: 7C"));
        assertTrue(salida.contains("✖ Asiento no válido para este vuelo"));
        assertTrue(salida.contains("✖ Opción no válida"));
        assertEquals(0, servidor.veces("asignarAsientos"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void siElServidorRechazaElAsientoLaSeleccionVuelveAtrasYElMapaSeRecarga() {
        servidor.responder("asignarAsientos", TransporteFalso.error("asignarAsientos", "Asiento ocupado: 7B"));
        String salida = servidor.ejecutar(con(HASTA_ASIENTOS, "S", "C", "0", "0", "0"));
        assertTrue(salida.contains("✖ Asiento ocupado: 7B"));
        assertFalse(salida.contains("Asientos retenidos"));
        assertEquals(2, servidor.veces("listarAsientosCarrito"));
        assertTrue(salida.contains("✖ Asigne un asiento a cada pasajero"), "no se pasa al pago sin asientos");
        assertEquals(0, servidor.veces("consultarCarrito"));
    }

    @Test
    void elegirAsientoPorCodigoEnviaLaListaCompletaAlTerminar() {
        String salida = servidor.ejecutar(con(HASTA_ASIENTOS, "7b", "7A", "0", "0", "0"));
        assertEquals(1, servidor.veces("asignarAsientos"));
        assertTrue(salida.contains("✔ Asientos retenidos: 7B, 7A"));
        assertTrue(salida.contains("✔ Todos tienen asiento en este vuelo"));
    }

    @Test
    void losPasajerosSeValidanAlEscribirCadaCampo() {
        String salida = servidor.ejecutar("7", "1", "ana", "x", "1", "1", "UIO", "GYE", "", "1", "1", "0", "1", "",
                "n", "", "Ana Torres", "", "123", "1710034065", "01/01/2099", "14/05/1990",
                "Mateo Torres", "2", "A1", "AB123456", "01/03/2018", "0", "0");
        assertTrue(salida.contains("✖ Ingrese los nombres del pasajero"));
        assertTrue(salida.contains("✖ Cédula no válida"));
        assertTrue(salida.contains("✖ Fecha de nacimiento no válida"));
        assertTrue(salida.contains("✖ Pasaporte no válido"));
        assertTrue(salida.contains("Pasaporte AB123456"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void laReservaAbiertaSeRetomaYSeCancelaDesdeElInicio() {
        String salida = servidor.ejecutar(con(HASTA_ASIENTOS, "S", "0", "0", "8", "0", "0", "0", "9", "s", "0"));
        assertTrue(salida.contains("Reserva en curso") && salida.contains("8. Retomar reserva"));
        assertTrue(salida.contains("CO103  UIO → GYE"));
        assertTrue(salida.indexOf("RESUMEN Y PAGO") > salida.indexOf("Reserva en curso"), "retomar abre el pago");
        assertTrue(salida.contains("✔ Reserva cancelada"));
        assertEquals(1, servidor.veces("cancelarCarrito"));
    }

    @Test
    void laReservaVencidaEnElServidorBorraElCarritoYVuelveAlMenu() {
        servidor.responder("consultarCarrito", TransporteFalso.error("consultarCarrito",
                "Su reserva venció y los asientos fueron liberados"));
        String salida = servidor.ejecutar(con(HASTA_ASIENTOS, "S", "C", "0"));
        assertTrue(salida.contains("✖ Su reserva venció y los asientos fueron liberados"));
        String despues = salida.substring(salida.lastIndexOf("liberados"));
        assertFalse(despues.contains("8. Retomar reserva"));
    }

    // ------------------------------------------------------------------ Mis viajes y accesos

    @Test
    void misViajesSeparaProximosYPasadosYAbreLaFacturaSinCelebrar() {
        String salida = servidor.ejecutar("7", "1", "ana", "x", "2", "1", "", "0", "0");
        assertTrue(salida.contains("Próximos") && salida.contains("Pasados"));
        assertTrue(salida.indexOf("FASJMR") < salida.indexOf("Pasados"));
        assertTrue(salida.indexOf("QWERTY") > salida.indexOf("Pasados"));
        assertTrue(salida.contains("F A S J M R") && salida.contains("Pase 1 de 2"));
        assertFalse(salida.contains("Compra confirmada"));
    }

    @Test
    void misViajesVacioMuestraElMonstruoConElMensajeDelMovil() {
        servidor.responder("listarMisCompras", TransporteFalso.ok("listarMisCompras", ""));
        String salida = servidor.ejecutar("7", "1", "ana", "x", "2", "", "0");
        assertTrue(salida.contains("(o)  Aún no tiene viajes."));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void verificarBoletoNoExigeSesionYMuestraElBoleto() {
        String salida = servidor.ejecutar("3", "VIAJECITOS|BOLETO|00c9", "n", "0");
        assertTrue(salida.contains("✔ Boleto válido") && salida.contains("Ana Torres"));
        assertTrue(salida.contains("Reserva   FASJMR") && salida.contains("Grupo     2"));
        servidor.responder("consultarBoleto", TransporteFalso.error("consultarBoleto", "Boleto no registrado"));
        assertTrue(servidor.ejecutar("3", "VIAJECITOS|BOLETO|x", "0", "0").contains("✖ Boleto no registrado"));
        assertTrue(servidor.ejecutar("3", " ", "0", "0").contains("✖ Ingrese el código QR del boleto"));
    }

    @Test
    void lasRutasMarcanLaMasCortaYLaMasRapidaYComparanConElVuelo() {
        String salida = servidor.ejecutar("4", "UIO", "GYE", "n", "0");
        assertTrue(salida.contains("✈ En avión") && salida.contains("55 min"));
        assertTrue(salida.contains("MÁS RÁPIDA") && salida.contains("MÁS CORTA"));
        assertTrue(salida.contains("✔ El avión ahorra"));
        assertTrue(salida.contains("8 h 30 min") && salida.contains("421 km"));

        ServidorFalso sinRuta = new ServidorFalso().rutas((a, b, c, d) -> Resultado.error("No se pudo calcular la ruta"));
        assertTrue(sinRuta.ejecutar("4", "UIO", "GYE", "n", "0").contains("✖ No se pudo calcular la ruta"));
        assertTrue(servidor.ejecutar("4", "UIO", "UIO", "0", "0").contains("✖ Seleccione dos ciudades distintas"));
    }

    @Test
    void laConversionExigeSesionYAvisaQueEsInformativa() {
        String salida = servidor.ejecutar("6", "0", "0");
        assertTrue(salida.contains("▲ Inicie sesión para convertir importes"));
        assertEquals(0, servidor.veces("listarMonedas"));
        salida = servidor.ejecutar("7", "1", "ana", "x", "6", "abc", "EUR", "100", "", "n", "0");
        assertTrue(salida.contains("✖ Ingrese un importe válido en USD"));
        assertTrue(salida.contains("100,00 USD  =  92,35 EUR") && salida.contains("1 USD = 0,9235 EUR"));
        assertTrue(salida.contains("Valor informativo; las compras se cobran en USD."));
    }

    @Test
    void lasOficinasSeListanYSeOrdenanPorDistancia() {
        String salida = servidor.ejecutar("5", "U", "-0.2", "-78.5", "0", "0");
        assertTrue(salida.contains("Matriz Quito") && salida.contains("Ordenadas por distancia"));
        assertTrue(salida.contains(" km") || salida.contains(" m │"));
        assertTrue(servidor.ejecutar("5", "U", "200", "1", "0", "0").contains("✖ Ingrese coordenadas válidas"));
    }

    @Test
    void ningunaPruebaUsaLaRed() {
        assertEquals("http://servidor/WS_CONDOR_JAVA_SOAP/", servidor.app().getUrlBase());
        assertEquals(Datos.RELOJ, servidor.app().getReloj());
        assertTrue(RespuestasCarrito.ID.length() > 0);
    }
}
