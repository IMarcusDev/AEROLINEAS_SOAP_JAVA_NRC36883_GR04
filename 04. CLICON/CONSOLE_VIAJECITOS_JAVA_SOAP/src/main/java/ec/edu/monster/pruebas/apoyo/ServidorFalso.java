package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.Main;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import ec.edu.monster.vista.utils.Terminal;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// revisado y aprobado por Marcos Escobar
/**
 * Servidor Cóndor en memoria para probar las pantallas sin red: responde según la operación del sobre SOAP con
 * las respuestas reales recortadas de RespuestasCarrito. Cada prueba puede cambiar la respuesta de una
 * operación o encolar varias (la última se repite). OSRM se reemplaza por un proveedor de rutas fijo.
 */
public class ServidorFalso {

    private static final Pattern OPERACION = Pattern.compile("<ws:([A-Za-z]+)");

    private final Map<String, Deque<String>> respuestas = new HashMap<>();
    private final List<String> operaciones = new ArrayList<>();
    private ProveedorRutas rutas = (lat1, lon1, lat2, lon2) -> Resultado.ok(new ResumenRutas(List.of(
            new Ruta(436_000, 30_600, new ArrayList<>(), new ArrayList<>()),
            new Ruta(421_000, 33_000, new ArrayList<>(), new ArrayList<>())), 0, 1), "");

    // revisado y aprobado por Marcos Escobar
    public ServidorFalso() {
        responder("listarCiudades", TransporteFalso.ok("listarCiudades",
                ciudad("UIO", "Quito", "Pichincha", "-0.1292", "-78.3575")
                        + ciudad("GYE", "Guayaquil", "Guayas", "-2.1574", "-79.8837")
                        + ciudad("CUE", "Cuenca", "Azuay", "-2.8895", "-78.9847")
                        + ciudad("GPS", "Galápagos", "Galápagos", "-0.4538", "-90.2659")));
        responder("login", TransporteFalso.ok("login", "<token>tok-ana</token><tipo>CLIENTE</tipo><usuario>ana</usuario>"));
        responder("logout", TransporteFalso.ok("logout", ""));
        responder("buscarVuelosPorFecha", TransporteFalso.ok("buscarVuelosPorFecha",
                Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89) + Datos.vueloXml("vuelos", 2, "CO102", "120.00", 40)
                        + Datos.vueloXml("vuelos", 1, "CO101", "89.00", 0)));
        responder("obtenerVueloMayorValor", TransporteFalso.ok("obtenerVueloMayorValor",
                Datos.vueloXml("vuelo", 3, "CO103", "178.00", 89)));
        responder("listarCatalogoVuelos", TransporteFalso.ok("listarCatalogoVuelos",
                Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89)));
        responder("crearCarrito", RespuestasCarrito.creado(RespuestasCarrito.ID));
        responder("agregarTramo", RespuestasCarrito.conTramo("agregarTramo", RespuestasCarrito.ID));
        responder("registrarPasajeros", registrado());
        responder("listarAsientosCarrito", RespuestasCarrito.mapa());
        responder("sugerirAsientos", RespuestasCarrito.sugerencia());
        responder("asignarAsientos", RespuestasCarrito.asignado("asignarAsientos"));
        responder("consultarCarrito", RespuestasCarrito.asignado("consultarCarrito"));
        responder("cancelarCarrito", RespuestasCarrito.creado(RespuestasCarrito.ID).replace("crearCarrito",
                "cancelarCarrito").replace("ABIERTO", "CANCELADO"));
        responder("simularAmortizacion", RespuestasCarrito.amortizacion());
        responder("pagarCarrito", RespuestasCarrito.pagado());
        responder("listarMisCompras", RespuestasCarrito.misCompras());
        responder("consultarFactura", RespuestasCarrito.pagado().replace("pagarCarrito", "consultarFactura"));
        responder("consultarBoleto", TransporteFalso.ok("consultarBoleto", "<boleto><idBoleto>1171</idBoleto>"
                + "<pasajero>Ana Torres</pasajero><numeroVuelo>CO103</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen>"
                + "<ciudadDestino>GYE</ciudadDestino><horaSalida>2026-12-20T17:00</horaSalida>"
                + "<horaLlegada>2026-12-20T17:55</horaLlegada><asiento>7B</asiento><estado>EMITIDO</estado>"
                + "<codigoReserva>FASJMR</codigoReserva><tipoPasajero>ADULTO</tipoPasajero><esInfante>false</esInfante>"
                + "<codigoQr>VIAJECITOS|BOLETO|00c9</codigoQr><clase>ECONOMICA</clase>"
                + "<grupoAbordaje>2</grupoAbordaje></boleto>"));
        responder("listarMonedas", TransporteFalso.ok("listarMonedas",
                "<monedas>USD</monedas><monedas>EUR</monedas><monedas>JPY</monedas>"));
        responder("convertirMonto", TransporteFalso.ok("convertirMonto", "<monedaOrigen>USD</monedaOrigen>"
                + "<monedaDestino>EUR</monedaDestino><importe>100.00</importe><tasa>0.9235</tasa>"
                + "<convertido>92.35</convertido>"));
        responder("listarOficinasActivas", TransporteFalso.ok("listarOficinasActivas",
                "<oficinas><idOficina>1</idOficina><nombre>Matriz Quito</nombre><direccion>Av. Amazonas N34</direccion>"
                        + "<ciudad>UIO</ciudad><tipo>OFICINA</tipo><horario>08:00-18:00</horario>"
                        + "<telefono>022000000</telefono><latitud>-0.1807</latitud><longitud>-78.4678</longitud></oficinas>"));
    }

    /** Reemplaza las respuestas de una operación; con varias, se entregan en orden y la última se repite. */
    public ServidorFalso responder(String operacion, String... xml) {
        respuestas.put(operacion, new ArrayDeque<>(List.of(xml)));
        return this;
    }

    public ServidorFalso rutas(ProveedorRutas proveedor) {
        this.rutas = proveedor;
        return this;
    }

    /** Operaciones recibidas, en orden. */
    public List<String> operaciones() {
        return operaciones;
    }

    public long veces(String operacion) {
        return operaciones.stream().filter(operacion::equals).count();
    }

    // revisado y aprobado por Marcos Escobar
    public AplicacionTerminal app() {
        TransporteFalso transporte = new TransporteFalso(sobre -> {
            Matcher m = OPERACION.matcher(sobre);
            String operacion = m.find() ? m.group(1) : "";
            operaciones.add(operacion);
            Deque<String> cola = respuestas.get(operacion);
            if (cola == null || cola.isEmpty()) {
                return TransporteFalso.error(operacion, "Operación no simulada: " + operacion);
            }
            return cola.size() > 1 ? cola.poll() : cola.peek();
        });
        return new AplicacionTerminal(Datos.URL, transporte, rutas, Datos.RELOJ, () -> "clave-prueba");
    }

    /** Ejecuta la consola completa con estas líneas como entrada y devuelve todo lo que mostró. */
    public String ejecutar(String... lineas) {
        return ejecutar(app(), lineas);
    }

    public static String ejecutar(AplicacionTerminal app, String... lineas) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Terminal terminal = new Terminal(new BufferedReader(new StringReader(String.join("\n", lineas) + "\n")),
                new PrintStream(salida, true, StandardCharsets.UTF_8));
        Main.ejecutar(app, terminal);
        return salida.toString(StandardCharsets.UTF_8);
    }

    /** registrarPasajeros: el carrito con Ana (titular) y Mateo (niño), todavía sin asientos ni retención. */
    public static String registrado() {
        return RespuestasCarrito.asignado("registrarPasajeros")
                .replaceAll("<asignaciones>.*?</asignaciones>", "")
                .replaceAll("<vence>.*?</vence>", "")
                .replace("<segundosRestantes>600</segundosRestantes>", "<segundosRestantes>0</segundosRestantes>")
                .replace("<listoParaPagar>true</listoParaPagar>", "<listoParaPagar>false</listoParaPagar>");
    }

    private static String ciudad(String codigo, String nombre, String provincia, String lat, String lon) {
        return "<ciudades><codigo>" + codigo + "</codigo><nombre>" + nombre + "</nombre><provincia>" + provincia
                + "</provincia><pais>Ecuador</pais><latitud>" + lat + "</latitud><longitud>" + lon + "</longitud></ciudades>";
    }
}
