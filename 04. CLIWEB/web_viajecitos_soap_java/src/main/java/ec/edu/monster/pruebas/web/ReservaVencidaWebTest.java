package ec.edu.monster.pruebas.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controladores.CarritoController;
import ec.edu.monster.controladores.VuelosController;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Reserva vencida en la web sin contenedor: GET /carrito con un carrito que el servidor da por vencido redirige
 * a /vuelos?vencida=1, y GET /vuelos con vencida muestra «Su reserva venció y los asientos fueron liberados».
 * Los servlets se ejecutan con HttpServlet.service sobre una solicitud, una respuesta y una sesión en memoria, y
 * el servidor SOAP es el falso en 127.0.0.1.
 */
class ReservaVencidaWebTest {

    private static final String URL_SOAP = "CONDOR_SOAP_URL";

    private TransporteFalso transporte;
    private String consultaCarrito;
    private HttpSession sesion;
    private final Map<String, Object> atributos = new HashMap<>();
    private final List<String> redirecciones = new ArrayList<>();
    private final List<String> vistas = new ArrayList<>();

    @BeforeEach
    void preparar() {
        consultaCarrito = TransporteFalso.error("consultarCarrito", CarritoControlador.RESERVA_VENCIDA);
        transporte = TransporteFalso.segun(sobre -> switch (TransporteFalso.operacion(sobre)) {
            case "crearCarrito" -> RespuestasCarrito.creado(RespuestasCarrito.ID);
            case "agregarTramo" -> RespuestasCarrito.conTramo("agregarTramo", RespuestasCarrito.ID);
            case "consultarCarrito" -> consultaCarrito;
            case "generarPagoQr" -> TransporteFalso.ok("generarPagoQr",
                    "<estadoQr>PENDIENTE</estadoQr><total>358.23</total><qrPng>AQID</qrPng>");
            case "listarMonedas" -> TransporteFalso.ok("listarMonedas", "<monedas>USD</monedas>");
            case "listarCiudades" -> TransporteFalso.ok("listarCiudades",
                    "<ciudades><codigo>UIO</codigo><nombre>Quito</nombre><provincia>Pichincha</provincia>"
                            + "<pais>Ecuador</pais><latitud>-0.1292</latitud><longitud>-78.3575</longitud></ciudades>");
            case "listarCatalogoVuelos" -> TransporteFalso.ok("listarCatalogoVuelos", "");
            default -> TransporteFalso.error("x", "Operación no esperada");
        });
        sesion = sesionHttp();
        sesion.setAttribute("token", "tok-ana");
        sesion.setAttribute("usuario", "ana");
        sesion.setAttribute("rol", "CLIENTE");
        AplicacionWeb.de(sesion, () -> new AplicacionWeb(transporte.url(), null, Datos.RELOJ, () -> "clave-prueba"));
    }

    @AfterEach
    void cerrar() {
        System.clearProperty(URL_SOAP);
        transporte.cerrar();
    }

    // ------------------------------------------------------------------ apoyo

    /** HttpSession en memoria con sus atributos; invalidate no hace nada. */
    private static HttpSession sesionHttp() {
        Map<String, Object> datos = new HashMap<>();
        return (HttpSession) Proxy.newProxyInstance(HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class}, (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "getAttribute" -> datos.get((String) args[0]);
                    case "setAttribute" -> {
                        if (args[1] == null) {
                            datos.remove((String) args[0]);
                        } else {
                            datos.put((String) args[0], args[1]);
                        }
                        yield null;
                    }
                    case "removeAttribute" -> datos.remove((String) args[0]);
                    case "invalidate" -> null;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "sesion-prueba";
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
    }

    /** Ejecuta un GET sobre el servlet; guarda los atributos de la solicitud, las redirecciones y las vistas. */
    private void get(HttpServlet servlet, Map<String, String> parametros) throws Exception {
        solicitar(servlet, "GET", parametros);
    }

    private void solicitar(HttpServlet servlet, String tipo, Map<String, String> parametros) throws Exception {
        HttpServletRequest req = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "getMethod" -> tipo;
                    case "getSession" -> sesion;
                    case "getParameter" -> parametros.get((String) args[0]);
                    case "getAttribute" -> atributos.get((String) args[0]);
                    case "setAttribute" -> {
                        atributos.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "removeAttribute" -> atributos.remove((String) args[0]);
                    case "getContextPath" -> "";
                    case "getRequestDispatcher" -> {
                        String ruta = (String) args[0];
                        yield Proxy.newProxyInstance(RequestDispatcher.class.getClassLoader(),
                                new Class<?>[]{RequestDispatcher.class}, (p, m, a) -> {
                                    vistas.add(ruta);
                                    return null;
                                });
                    }
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "solicitud-prueba";
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
        HttpServletResponse resp = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "setHeader" -> null;
                    case "sendRedirect" -> {
                        redirecciones.add((String) args[0]);
                        yield null;
                    }
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "respuesta-prueba";
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
        servlet.service(req, resp);
    }

    private AplicacionWeb app() {
        return (AplicacionWeb) sesion.getAttribute(AplicacionWeb.ATRIBUTO);
    }

    private void abrirCarrito() {
        Resultado<Carrito> carrito = app().crearCarritoControlador()
                .iniciar(List.of(Datos.vuelo(3, "CO103", "178.00", 120)));
        assertTrue(carrito.isExito(), carrito.getMensaje());
    }

    /** /vuelos lee el catálogo con CondorSoap, que toma la URL de CONDOR_SOAP_URL; aquí apunta al servidor falso. */
    private void catalogoEnElServidorFalso() {
        assumeTrue(System.getenv(URL_SOAP) == null || System.getenv(URL_SOAP).isBlank(),
                "CONDOR_SOAP_URL del entorno tiene prioridad sobre la propiedad de la prueba");
        System.setProperty(URL_SOAP, transporte.url());
    }

    // ------------------------------------------------------------------ pruebas

    @Test
    void contadoSinMetodoVuelveAPagoYDeunaGeneraUnQr() throws Exception {
        abrirCarrito();
        consultaCarrito = RespuestasCarrito.asignado("consultarCarrito");
        assertTrue(app().crearCarritoControlador().consultar().isExito());

        solicitar(new CarritoController(), "POST", Map.of("accion", "pagar", "formaPago", "CONTADO"));
        assertEquals("Elige Efectivo o De una para pagar al contado.", atributos.get("error"));
        assertTrue(vistas.get(vistas.size() - 1).endsWith("/carrito-pago.jsp"));
        assertEquals("listarMonedas", TransporteFalso.operacion(transporte.ultimoSobre()));

        solicitar(new CarritoController(), "POST", Map.of("accion", "pagar", "formaPago", "CONTADO",
                "metodoContado", "DEUNA"));
        assertEquals("generarPagoQr", TransporteFalso.operacion(transporte.ultimoSobre()));
        assertTrue(vistas.get(vistas.size() - 1).endsWith("/carrito-pago-qr.jsp"));
        assertEquals("AQID", atributos.get("imagenPagoQr"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void carritoVencidoRedirigeAVuelosConElAvisoDeReservaVencida() throws Exception {
        abrirCarrito();

        get(new CarritoController(), Map.of());

        assertEquals("consultarCarrito", TransporteFalso.operacion(transporte.ultimoSobre()));
        assertEquals(List.of("/vuelos?vencida=1"), redirecciones);
        assertEquals(CarritoControlador.RESERVA_VENCIDA, atributos.get("error"));
        assertNull(app().getCarrito().getCarrito(), "el carrito vencido se borra de la sesión");
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void sinCarritoRedirigeAVuelosSinElAviso() throws Exception {
        get(new CarritoController(), Map.of());

        assertEquals(0, transporte.peticiones(), "sin carrito no se consulta al servidor");
        assertEquals(List.of("/vuelos"), redirecciones);
        assertNull(atributos.get("error"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void carritoNoDisponibleRedirigeAVuelosSinElAviso() throws Exception {
        consultaCarrito = TransporteFalso.error("consultarCarrito", CarritoControlador.SIN_CARRITO);
        abrirCarrito();

        get(new CarritoController(), Map.of());

        assertEquals(List.of("/vuelos"), redirecciones);
        assertNull(atributos.get("error"));
        assertNull(app().getCarrito().getCarrito());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void vuelosConVencidaMuestraElMensajeDeReservaVencida() throws Exception {
        catalogoEnElServidorFalso();

        get(new VuelosController(), Map.of("vencida", "1"));

        assertEquals(List.of("/WEB-INF/ec/edu/monster/vista/vuelos.jsp"), vistas);
        assertTrue(redirecciones.isEmpty());
        assertEquals("Su reserva venció y los asientos fueron liberados", atributos.get("error"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void vuelosSinVencidaNoMuestraError() throws Exception {
        catalogoEnElServidorFalso();

        get(new VuelosController(), Map.of());

        assertEquals(List.of("/WEB-INF/ec/edu/monster/vista/vuelos.jsp"), vistas);
        assertNull(atributos.get("error"));
        assertEquals(List.of(), atributos.get("vuelos"));
    }
}
