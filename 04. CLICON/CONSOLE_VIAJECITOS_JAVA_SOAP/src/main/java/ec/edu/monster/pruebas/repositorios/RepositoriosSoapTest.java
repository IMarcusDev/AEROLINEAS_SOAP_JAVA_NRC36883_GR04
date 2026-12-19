package ec.edu.monster.pruebas.repositorios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.modelos.repositorios.BoletoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CiudadSoapRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionSoapRepositorio;
import ec.edu.monster.modelos.repositorios.LoginSoapRepositorio;
import ec.edu.monster.modelos.repositorios.SoapErrores;
import ec.edu.monster.modelos.repositorios.VueloSoapRepositorio;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** Armado y lectura de cada mensaje SOAP que usa el móvil en esta fase, sin red. */
// revisado y aprobado por Marcos Escobar: copiada del móvil y adaptada a JUnit 5
class RepositoriosSoapTest {

    @Test
    public void loginArmaElSobreYLeeLaSesion() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.respuesta("login",
                "<estado>OK</estado><mensaje>Sesión iniciada</mensaje><token>abc</token><usuario>ana</usuario>"
                        + "<tipo>CLIENTE</tipo>"));
        Resultado<Sesion> r = new LoginSoapRepositorio(Datos.URL, t, Datos.CON_RED).login("ana", "Cliente123!");

        assertTrue(r.isExito());
        assertEquals("abc", r.getDatos().getToken());
        assertEquals(Perfil.CLIENTE, r.getDatos().getPerfil());
        assertEquals("Sesión iniciada", r.getMensaje());
        assertEquals(Datos.URL + "LoginWebService", t.ultimaUrl());
        assertTrue(t.ultimoSobre().contains("<ws:login><usuario>ana</usuario><clave>Cliente123!</clave></ws:login>"));
        assertTrue(t.ultimoSobre().contains("xmlns:ws=\"http://ws.condor.monster.edu.ec/\""));
    }

    @Test
    public void loginRechazadoYCaracteresEscapados() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.error("login", "Usuario o clave incorrectos"));
        Resultado<Sesion> r = new LoginSoapRepositorio(Datos.URL, t, Datos.CON_RED).login("ana", "a<b&c");
        assertFalse(r.isExito());
        assertFalse(r.isSesionExpirada());
        assertEquals("Usuario o clave incorrectos", r.getMensaje());
        assertTrue(t.ultimoSobre().contains("<clave>a&lt;b&amp;c</clave>"));
    }

    @Test
    public void registrarEnviaLosCincoCamposEnOrden() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.respuesta("registrarCliente",
                "<estado>OK</estado><mensaje>Cliente registrado</mensaje>"));
        Resultado<Void> r = new LoginSoapRepositorio(Datos.URL, t, Datos.CON_RED)
                .registrar("1712345675", "Ana Pérez", "ana@correo.ec", "ana", "Clave123!");
        assertTrue(r.isExito());
        assertEquals("Cliente registrado", r.getMensaje());
        assertTrue(t.ultimoSobre().contains("<ws:registrarCliente><cedula>1712345675</cedula><nombres>Ana Pérez</nombres>"
                + "<correo>ana@correo.ec</correo><usuario>ana</usuario><clave>Clave123!</clave></ws:registrarCliente>"));
    }

    @Test
    public void buscarPorFechaLeeSoloLosVuelosDeLaLista() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.ok("buscarVuelosPorFecha",
                Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89) + Datos.vueloXml("vuelos", 1, "CO101", "89.00", 0)));
        Resultado<List<Vuelo>> r = new VueloSoapRepositorio(Datos.URL, t, Datos.CON_RED)
                .buscarPorFecha("UIO", "GYE", LocalDate.of(2026, 12, 20));

        assertTrue(r.isExito());
        assertEquals(2, r.getDatos().size());
        Vuelo v = r.getDatos().get(0);
        assertEquals("CO103", v.getNumero());
        assertEquals(new BigDecimal("178.00"), v.getValor());
        assertEquals(LocalDateTime.of(2026, 12, 20, 17, 0), v.getSalida());
        assertEquals(55, v.getDuracionMinutos());
        assertTrue(r.getDatos().get(1).agotado());
        assertTrue(t.ultimoSobre().contains("<ws:buscarVuelosPorFecha><origen>UIO</origen><destino>GYE</destino>"
                + "<fecha>2026-12-20</fecha></ws:buscarVuelosPorFecha>"));
    }

    @Test
    public void mayorValorLeeElElementoVueloYVueloNoDisponibleEsUnError() {
        VueloSoapRepositorio repo = new VueloSoapRepositorio(Datos.URL, TransporteFalso.segun(sobre ->
                sobre.contains("GPS") ? TransporteFalso.error("obtenerVueloMayorValor", "Vuelo no Disponible")
                        : TransporteFalso.ok("obtenerVueloMayorValor", Datos.vueloXml("vuelo", 3, "CO103", "178.00", 89))),
                Datos.CON_RED);

        assertEquals(3, repo.mayorValor("UIO", "GYE", LocalDate.of(2026, 12, 20)).getDatos().getId());
        Resultado<Vuelo> sinVuelo = repo.mayorValor("GPS", "GYE", LocalDate.of(2026, 12, 20));
        assertFalse(sinVuelo.isExito());
        assertEquals("Vuelo no Disponible", sinVuelo.getMensaje());
    }

    @Test
    public void elCatalogoEnviaLosFiltrosVaciosYLeeLaSituacion() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.ok("listarCatalogoVuelos",
                "<vuelos><idVuelo>12</idVuelo><numeroVuelo>CO112</numeroVuelo><situacion>AGOTADO</situacion>"
                        + "<asientosLibres>0</asientosLibres></vuelos>"));
        Resultado<List<Vuelo>> r = new VueloSoapRepositorio(Datos.URL, t, Datos.CON_RED).catalogo("UIO", null, null);
        assertEquals("AGOTADO", r.getDatos().get(0).getSituacion());
        assertTrue(t.ultimoSobre().contains("<origen>UIO</origen><destino></destino><fecha></fecha>"));
    }

    @Test
    public void ciudadesYOficinasConCoordenadas() {
        CiudadSoapRepositorio repo = new CiudadSoapRepositorio(Datos.URL, TransporteFalso.segun(sobre ->
                sobre.contains("listarCiudades") ? TransporteFalso.ok("listarCiudades",
                        "<ciudades><codigo>UIO</codigo><nombre>Quito</nombre><provincia>Pichincha</provincia>"
                                + "<pais>Ecuador</pais><latitud>-0.1292</latitud><longitud>-78.3575</longitud></ciudades>")
                        : TransporteFalso.ok("listarOficinasActivas",
                        "<oficinas><idOficina>2</idOficina><nombre>Mostrador UIO</nombre><direccion>Tababela</direccion>"
                                + "<ciudad>UIO</ciudad><tipo>AEROPUERTO</tipo><horario>24 h</horario>"
                                + "<telefono>022944900</telefono><estado>ACTIVA</estado><latitud>-0.1292</latitud>"
                                + "<longitud>-78.3575</longitud></oficinas>")), Datos.CON_RED);

        Ciudad uio = repo.ciudades().getDatos().get(0);
        assertEquals("Quito", uio.getNombre());
        assertEquals(-0.1292, uio.getLatitud(), 1e-9);
        Oficina o = repo.oficinasActivas().getDatos().get(0);
        assertTrue(o.esAeropuerto());
        assertEquals("022944900", o.getTelefono());
    }

    @Test
    public void monedasYConversionConElToken() {
        ConversionSoapRepositorio repo = new ConversionSoapRepositorio(Datos.URL, TransporteFalso.segun(sobre ->
                sobre.contains("listarMonedas") ? TransporteFalso.ok("listarMonedas",
                        "<monedas>USD</monedas><monedas>EUR</monedas><monedas>JPY</monedas>")
                        : TransporteFalso.ok("convertirMonto", "<monedaOrigen>USD</monedaOrigen>"
                        + "<monedaDestino>JPY</monedaDestino><importe>100.00</importe><tasa>156.32</tasa>"
                        + "<convertido>15632</convertido>")), Datos.CON_RED);

        assertEquals(Arrays.asList("USD", "EUR", "JPY"), repo.monedas().getDatos());
        Conversion c = repo.convertir("tok", new BigDecimal("100.00"), "JPY").getDatos();
        assertEquals(new BigDecimal("15632"), c.getConvertido());
        assertEquals("JPY", c.getMonedaDestino());
    }

    @Test
    public void sesionVencidaEnLaConversionSeMarcaComoTal() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.error("convertirMonto", "Sesión inválida o vencida"));
        Resultado<Conversion> r = new ConversionSoapRepositorio(Datos.URL, t, Datos.CON_RED)
                .convertir("viejo", BigDecimal.TEN, "EUR");
        assertTrue(r.isSesionExpirada());
        assertEquals(SoapErrores.SESION_EXPIRADA, r.getMensaje());
        assertTrue(t.ultimoSobre().contains("<token>viejo</token><importe>10</importe><monedaDestino>EUR</monedaDestino>"));
    }

    @Test
    public void boletoDeInfanteSinAsiento() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.ok("consultarBoleto",
                "<boleto><idBoleto>77</idBoleto><pasajero>LUCAS PÉREZ</pasajero><numeroVuelo>CO106</numeroVuelo>"
                        + "<ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>CUE</ciudadDestino>"
                        + "<horaSalida>2026-12-20T08:30</horaSalida><estado>EMITIDO</estado>"
                        + "<codigoReserva>K7M2QX</codigoReserva><tipoPasajero>INFANTE</tipoPasajero>"
                        + "<esInfante>true</esInfante><acompanante>ANA PÉREZ</acompanante>"
                        + "<codigoQr>VIAJECITOS|BOLETO|x</codigoQr><qrPng>iVBORw0KGgo=</qrPng>"
                        + "<clase>ECONOMICA</clase><grupoAbordaje>2</grupoAbordaje></boleto>"));
        Resultado<Boleto> r = new BoletoSoapRepositorio(Datos.URL, t, Datos.CON_RED).consultar("VIAJECITOS|BOLETO|x");

        Boleto b = r.getDatos();
        assertTrue(b.esInfante());
        assertEquals(TipoPasajero.INFANTE, b.getTipo());
        assertNull(b.getAsiento());
        assertEquals(2, b.getGrupoAbordaje());
        assertEquals("K7M2QX", b.getCodigoReserva());
        assertEquals(Datos.URL + "CompraWebService", t.ultimaUrl());
        assertTrue(t.ultimoSobre().contains("<codigoQr>VIAJECITOS|BOLETO|x</codigoQr>"));
    }

    @Test
    public void erroresDeTransporteSinRedFaultYRespuestaIncompleta() {
        assertEquals(SoapErrores.SIN_CONEXION, new CiudadSoapRepositorio(Datos.URL,
                TransporteFalso.responde("no se usa"), Datos.SIN_RED).ciudades().getMensaje());
        assertTrue(new CiudadSoapRepositorio(Datos.URL, TransporteFalso.lanza(new IOException("caído")), Datos.CON_RED)
                .ciudades().getMensaje().startsWith(SoapErrores.SIN_SERVIDOR));
        assertTrue(new CiudadSoapRepositorio(Datos.URL, TransporteFalso.responde(TransporteFalso.falla("NPE")),
                Datos.CON_RED).ciudades().getMensaje().startsWith("Servicio no disponible, intente más tarde"));
        assertEquals(SoapErrores.RESPUESTA_INCOMPLETA, new CiudadSoapRepositorio(Datos.URL,
                TransporteFalso.responde(TransporteFalso.respuesta("listarCiudades", "")), Datos.CON_RED)
                .ciudades().getMensaje());
        assertTrue(new CiudadSoapRepositorio(Datos.URL, TransporteFalso.responde("<html>"), Datos.CON_RED)
                .ciudades().getMensaje().startsWith(SoapErrores.RESPUESTA_INCOMPLETA));
    }
}
