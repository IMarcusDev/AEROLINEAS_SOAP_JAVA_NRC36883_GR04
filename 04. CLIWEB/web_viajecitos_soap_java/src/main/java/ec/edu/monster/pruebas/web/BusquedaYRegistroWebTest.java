package ec.edu.monster.pruebas.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controladores.BusquedaWeb;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.web.AplicacionWeb;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** Pruebas de T6b: lectura y validación de búsqueda (solo ida / ida y regreso y pasajeros) y login/registro. */
class BusquedaYRegistroWebTest {

    private TransporteFalso transporte;

    @AfterEach
    void cerrar() {
        if (transporte != null) {
            transporte.cerrar();
        }
    }

    @Test
    void leeSoloIdaConPasajerosPorOmision() {
        SolicitudBusqueda s = BusquedaWeb.leerSolicitud("IDA", "UIO", "GYE", "2026-12-20", "2026-12-25",
                null, null, null);
        assertEquals("UIO", s.getOrigen());
        assertEquals("GYE", s.getDestino());
        assertEquals(LocalDate.of(2026, 12, 20), s.getIda());
        assertNull(s.getRegreso());
        assertFalse(s.idaYRegreso());
        assertEquals(new ConteoPasajeros(1, 0, 0), s.getPasajeros());
    }

    @Test
    void leeIdaYRegresoConFamilia() {
        SolicitudBusqueda s = BusquedaWeb.leerSolicitud("IDA_VUELTA", "uio", "gye", "2026-12-20", "2026-12-25",
                "2", "1", "1");
        assertTrue(s.idaYRegreso());
        assertEquals("UIO", s.getOrigen());
        assertEquals("GYE", s.getDestino());
        assertEquals(LocalDate.of(2026, 12, 25), s.getRegreso());
        assertEquals(new ConteoPasajeros(2, 1, 1), s.getPasajeros());
    }

    @Test
    void calculaElegibilidadPorAsientosLibresYAgotado() {
        Vuelo lleno = Datos.vuelo(1, "CO112", "90.00", 0);
        Vuelo justo = Datos.vuelo(2, "CO102", "132.50", 2);
        ConteoPasajeros familia = new ConteoPasajeros(2, 1, 1);

        assertEquals("Vuelo no Disponible", BusquedaWeb.motivoNoElegible(lleno, familia));
        assertEquals("No hay asientos suficientes en este vuelo", BusquedaWeb.motivoNoElegible(justo, familia));
        assertNull(BusquedaWeb.motivoNoElegible(justo, new ConteoPasajeros(1, 1, 1)));
    }

    @Test
    void rechazaFechaInvalidaYRegresoSinFecha() {
        assertNull(BusquedaWeb.leerFecha("2026-02-30"));
        assertNull(BusquedaWeb.leerFecha(""));
        assertEquals(LocalDate.of(2026, 12, 22), BusquedaWeb.leerFecha("2026-12-22"));
        assertNotNull(BusquedaWeb.validarTipoYRegreso("IDA_VUELTA", null));
        assertNull(BusquedaWeb.validarTipoYRegreso("IDA_VUELTA", LocalDate.of(2026, 12, 25)));
        assertNull(BusquedaWeb.validarTipoYRegreso("IDA", null));
    }

    @Test
    void loginExigeUsuarioYClaveYRegistroIniciaSesionAutomaticamente() {
        List<String> llamadas = new java.util.ArrayList<>();
        transporte = TransporteFalso.segun(sobre -> {
            String op = TransporteFalso.operacion(sobre);
            llamadas.add(op);
            return switch (op) {
                case "registrarCliente" -> TransporteFalso.respuesta("registrarCliente",
                        "<estado>OK</estado><mensaje>Cliente registrado</mensaje>");
                case "login" -> TransporteFalso.respuesta("login", "<estado>OK</estado><mensaje>Sesión iniciada</mensaje>"
                        + "<token>tok-nuevo</token><usuario>maria</usuario><tipo>CLIENTE</tipo>");
                default -> TransporteFalso.error("x", "Operación no esperada");
            };
        });
        AplicacionWeb app = new AplicacionWeb(transporte.url(), null, Datos.RELOJ, () -> "clave-1");

        Resultado<Sesion> sinUsuario = app.crearLoginControlador().login("   ", "Clave123!");
        assertFalse(sinUsuario.isExito());
        assertEquals("Ingrese el usuario", sinUsuario.getMensaje());

        Resultado<Sesion> sinClave = app.crearLoginControlador().login("ana", "");
        assertFalse(sinClave.isExito());
        assertEquals("Ingrese la clave", sinClave.getMensaje());

        Resultado<Sesion> registro = app.crearLoginControlador().registrar(
                "1710034065", "María López", "maria@correo.ec", "MARIA", "ClaveSegura1", "ClaveSegura1");
        assertTrue(registro.isExito(), registro.getMensaje());
        assertNotNull(registro.getDatos());
        assertEquals("tok-nuevo", registro.getDatos().getToken());
        assertEquals("maria", registro.getDatos().getUsuario());
        assertEquals(List.of("registrarCliente", "login"), llamadas);
    }
}
