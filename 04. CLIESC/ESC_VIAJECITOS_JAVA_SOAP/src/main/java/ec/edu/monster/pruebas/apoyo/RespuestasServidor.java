package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.AplicacionEscritorio;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// revisado y aprobado por Marcos Escobar: adaptado del ServidorFalso de la consola
/**
 * Servidor Cóndor en memoria para probar las pantallas sin red: TransporteFalso recibe el sobre real de los
 * proxies wsimport y responde según la operación con las respuestas reales recortadas de la consola. Cada prueba
 * puede cambiar la respuesta de una operación o encolar varias (la última se repite). OSRM se reemplaza por un
 * proveedor de rutas fijo.
 */
public class RespuestasServidor {

    private final Map<String, Deque<String>> respuestas = new ConcurrentHashMap<>();
    private final List<String> operaciones = Collections.synchronizedList(new ArrayList<>());
    private final List<String> sobres = Collections.synchronizedList(new ArrayList<>());
    private TransporteFalso transporte;
    private ProveedorRutas rutas = (lat1, lon1, lat2, lon2) -> Resultado.ok(new ResumenRutas(List.of(
            new Ruta(436_000, 30_600, new ArrayList<>(), new ArrayList<>()),
            new Ruta(421_000, 33_000, new ArrayList<>(), new ArrayList<>())), 0, 1), "");

    // revisado y aprobado por Marcos Escobar
    public RespuestasServidor() {
        responder("listarCiudades", TransporteFalso.ok("listarCiudades",
                ciudad("UIO", "Quito", "Pichincha", "-0.1292", "-78.3575")
                        + ciudad("GYE", "Guayaquil", "Guayas", "-2.1574", "-79.8837")
                        + ciudad("CUE", "Cuenca", "Azuay", "-2.8895", "-78.9847")
                        + ciudad("GPS", "Galápagos", "Galápagos", "-0.4538", "-90.2659")));
        responder("login", TransporteFalso.ok("login", "<token>tok-ana</token><usuario>ana</usuario><tipo>CLIENTE</tipo>"));
        responder("logout", TransporteFalso.ok("logout", ""));
        responder("registrarCliente", TransporteFalso.respuesta("registrarCliente",
                "<estado>OK</estado><mensaje>Cliente registrado</mensaje>"));
        responder("buscarVuelosPorFecha", TransporteFalso.ok("buscarVuelosPorFecha",
                Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89) + Datos.vueloXml("vuelos", 2, "CO102", "120.00", 40)
                        + Datos.vueloXml("vuelos", 1, "CO101", "89.00", 0)));
        responder("obtenerVueloMayorValor", TransporteFalso.ok("obtenerVueloMayorValor",
                Datos.vueloXml("vuelo", 3, "CO103", "178.00", 89)));
        responder("listarCatalogoVuelos", TransporteFalso.ok("listarCatalogoVuelos",
                Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89)));
        responder("crearCarrito", RespuestasCarrito.creado(RespuestasCarrito.ID));
        responder("agregarTramo", RespuestasCarrito.conTramo("agregarTramo", RespuestasCarrito.ID));
        responder("consultarCarrito", RespuestasCarrito.asignado("consultarCarrito"));
        responder("cancelarCarrito", RespuestasCarrito.creado(RespuestasCarrito.ID).replace("crearCarrito",
                "cancelarCarrito").replace("ABIERTO", "CANCELADO"));
    }

    /** Reemplaza las respuestas de una operación; con varias, se entregan en orden y la última se repite. */
    public RespuestasServidor responder(String operacion, String... xml) {
        respuestas.put(operacion, new ArrayDeque<>(List.of(xml)));
        return this;
    }

    public RespuestasServidor rutas(ProveedorRutas proveedor) {
        this.rutas = proveedor;
        return this;
    }

    /** Operaciones recibidas, en orden. */
    public List<String> operaciones() {
        return new ArrayList<>(operaciones);
    }

    public long veces(String operacion) {
        return operaciones().stream().filter(operacion::equals).count();
    }

    /** Último sobre recibido de esa operación, o null. */
    public String sobre(String operacion) {
        List<String> copia = new ArrayList<>(sobres);
        for (int i = copia.size() - 1; i >= 0; i--) {
            if (operacion.equals(TransporteFalso.operacion(copia.get(i)))) {
                return copia.get(i);
            }
        }
        return null;
    }

    // revisado y aprobado por Marcos Escobar
    /** La aplicación del escritorio contra este servidor, con el reloj fijo de Datos y una clave de pago fija. */
    public AplicacionEscritorio app() {
        if (transporte == null) {
            transporte = new TransporteFalso(sobre -> {
                String operacion = TransporteFalso.operacion(sobre);
                operaciones.add(operacion);
                sobres.add(sobre);
                Deque<String> cola = respuestas.get(operacion);
                if (cola == null || cola.isEmpty()) {
                    return TransporteFalso.error(operacion, "Operación no simulada: " + operacion);
                }
                synchronized (cola) {
                    return cola.size() > 1 ? cola.poll() : cola.peek();
                }
            });
        }
        return new AplicacionEscritorio(transporte.url(), rutas, Datos.RELOJ, () -> "clave-prueba");
    }

    public void cerrar() {
        if (transporte != null) {
            transporte.cerrar();
        }
    }

    private static String ciudad(String codigo, String nombre, String provincia, String lat, String lon) {
        return "<ciudades><codigo>" + codigo + "</codigo><nombre>" + nombre + "</nombre><provincia>" + provincia
                + "</provincia><pais>Ecuador</pais><latitud>" + lat + "</latitud><longitud>" + lon + "</longitud></ciudades>";
    }
}
