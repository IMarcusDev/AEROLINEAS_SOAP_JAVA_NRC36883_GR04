package ec.edu.monster.pruebas.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Contenedor por HttpSession: se crea una vez por sesión, sus controladores usan el token que la web guarda en
 * los atributos token, usuario y rol, y el inicio de sesión con LoginControlador deja esos atributos al día.
 * El servidor SOAP es el falso en 127.0.0.1.
 */
class AplicacionWebTest {

    private TransporteFalso transporte;

    @AfterEach
    void cerrar() {
        if (transporte != null) {
            transporte.cerrar();
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** HttpSession en memoria: solo guarda atributos, que es lo único que usa AplicacionWeb. */
    private static HttpSession sesionHttp() {
        Map<String, Object> atributos = new HashMap<>();
        return (HttpSession) Proxy.newProxyInstance(HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class}, (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "getAttribute" -> atributos.get((String) args[0]);
                    case "setAttribute" -> {
                        if (args[1] == null) {
                            atributos.remove((String) args[0]);
                        } else {
                            atributos.put((String) args[0], args[1]);
                        }
                        yield null;
                    }
                    case "removeAttribute" -> atributos.remove((String) args[0]);
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "sesion-prueba";
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
    }

    private AplicacionWeb app(String url) {
        return new AplicacionWeb(url, null, Datos.RELOJ, () -> "clave-prueba");
    }

    @Test
    void seCreaUnaVezPorSesionHttp() {
        HttpSession sesion = sesionHttp();
        AplicacionWeb primera = AplicacionWeb.de(sesion, () -> app(Datos.URL));
        AplicacionWeb segunda = AplicacionWeb.de(sesion, () -> app(Datos.URL));

        assertSame(primera, segunda);
        assertSame(primera, sesion.getAttribute(AplicacionWeb.ATRIBUTO));
        assertNotSame(primera, AplicacionWeb.de(sesionHttp(), () -> app(Datos.URL)));
        assertFalse(primera.getSesion().estaAutenticado());
    }

    @Test
    void loginDeLaWebSincronizaSesionServicio() {
        HttpSession sesion = sesionHttp();
        // SesionController guarda estos tres atributos al iniciar sesión, como antes.
        sesion.setAttribute("token", "tok-web");
        sesion.setAttribute("usuario", "ana");
        sesion.setAttribute("rol", "CLIENTE");

        AplicacionWeb app = AplicacionWeb.de(sesion, () -> app(Datos.URL));

        assertEquals("tok-web", app.getSesion().getToken());
        assertEquals("ana", app.getSesion().getSesion().getUsuario());
        assertEquals(Perfil.CLIENTE, app.getSesion().getSesion().getPerfil());
        assertTrue(app.crearCarritoControlador().haySesion());
        assertTrue(app.crearMisViajesControlador().haySesion());
    }

    @Test
    void cerrarSesionLimpiaAtributosSesionYCarrito() {
        HttpSession sesion = sesionHttp();
        AplicacionWeb app = AplicacionWeb.de(sesion, () -> app(Datos.URL));
        app.iniciarSesion(sesion, new Sesion("tok-1", Perfil.EMPLEADO, "luis"));
        app.getCarrito().setClavePago("clave-1");

        assertEquals("tok-1", sesion.getAttribute("token"));
        assertEquals("luis", sesion.getAttribute("usuario"));
        assertEquals("EMPLEADO", sesion.getAttribute("rol"));

        AplicacionWeb.cerrarSesion(sesion);

        assertNull(sesion.getAttribute("token"));
        assertNull(sesion.getAttribute("usuario"));
        assertNull(sesion.getAttribute("rol"));
        assertFalse(app.getSesion().estaAutenticado());
        assertNull(app.getCarrito().getClavePago());
        // Sin atributos, la siguiente petición encuentra el contenedor sin sesión.
        assertFalse(AplicacionWeb.de(sesion, () -> app(Datos.URL)).getSesion().estaAutenticado());
    }

    @Test
    void otroTokenEnLaSesionHttpReemplazaAlAnterior() {
        HttpSession sesion = sesionHttp();
        AplicacionWeb app = AplicacionWeb.de(sesion, () -> app(Datos.URL));
        app.iniciarSesion(sesion, new Sesion("tok-1", Perfil.CLIENTE, "ana"));
        sesion.setAttribute("token", "tok-2");

        assertEquals("tok-2", AplicacionWeb.de(sesion, () -> app(Datos.URL)).getSesion().getToken());
    }

    @Test
    void loginConElControladorActualizaLosAtributosYElCarritoUsaElToken() {
        transporte = TransporteFalso.segun(sobre -> switch (TransporteFalso.operacion(sobre)) {
            case "login" -> TransporteFalso.respuesta("login", "<estado>OK</estado><mensaje>Sesión iniciada</mensaje>"
                    + "<token>tok-soap</token><usuario>ana</usuario><tipo>CLIENTE</tipo>");
            case "crearCarrito" -> RespuestasCarrito.creado(RespuestasCarrito.ID);
            case "agregarTramo" -> RespuestasCarrito.conTramo("agregarTramo", RespuestasCarrito.ID);
            default -> TransporteFalso.error("x", "Operación no esperada");
        });
        HttpSession sesion = sesionHttp();
        AplicacionWeb app = AplicacionWeb.de(sesion, () -> app(transporte.url()));

        Resultado<Sesion> login = app.crearLoginControlador().login("ANA", "Cliente123!");
        assertTrue(login.isExito());
        app.iniciarSesion(sesion, login.getDatos());

        assertEquals("tok-soap", sesion.getAttribute("token"));
        assertEquals("ana", sesion.getAttribute("usuario"));
        assertEquals("CLIENTE", sesion.getAttribute("rol"));

        Resultado<Carrito> carrito = app.crearCarritoControlador()
                .iniciar(List.of(Datos.vuelo(3, "CO103", "178.00", 120)));
        assertTrue(carrito.isExito(), carrito.getMensaje());
        assertEquals(List.of(3), carrito.getDatos().idsVuelos());
        assertSame(carrito.getDatos(), app.getCarrito().getCarrito());
        assertEquals("agregarTramo", TransporteFalso.operacion(transporte.ultimoSobre()));
        assertTrue(transporte.ultimoSobre().contains("<token>tok-soap</token>"));
        assertEquals("/WS_CONDOR_JAVA_SOAP/CarritoWebService", transporte.ultimaUrl());
    }
}
