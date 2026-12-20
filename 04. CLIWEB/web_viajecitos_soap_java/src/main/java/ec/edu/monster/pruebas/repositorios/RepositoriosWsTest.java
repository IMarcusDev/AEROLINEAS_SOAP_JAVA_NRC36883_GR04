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
import ec.edu.monster.modelos.repositorios.CompraWsRepositorio;
import ec.edu.monster.modelos.repositorios.CiudadWsRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionWsRepositorio;
import ec.edu.monster.modelos.repositorios.LoginWsRepositorio;
import ec.edu.monster.modelos.repositorios.SoapErrores;
import ec.edu.monster.modelos.repositorios.VueloWsRepositorio;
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
/**
 * Sobres que arman los proxies de wsimport y lectura de sus respuestas, contra el servidor SOAP falso en
 * 127.0.0.1. Son las mismas pruebas de la consola, con los repositorios del escritorio.
 */
class RepositoriosWsTest {

    @Test
    public void loginArmaElSobreYLeeLaSesion() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.respuesta("login",
                "<estado>OK</estado><mensaje>Sesión iniciada</mensaje><token>abc</token><usuario>ana</usuario>"
                        + "<tipo>CLIENTE</tipo>"));
        Resultado<Sesion> r = new LoginWsRepositorio(t.url()).login("ana", "Cliente123!");

        assertTrue(r.isExito());
        assertEquals("abc", r.getDatos().getToken());
        assertEquals(Perfil.CLIENTE, r.getDatos().getPerfil());
        assertEquals("Sesión iniciada", r.getMensaje());
        assertEquals("/WS_CONDOR_JAVA_SOAP/LoginWebService", t.ultimaUrl());
        assertEquals("login", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<usuario>ana</usuario><clave>Cliente123!</clave>"));
    }

    @Test
    public void loginRechazadoYCaracteresEscapados() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.error("login", "Usuario o clave incorrectos"));
        Resultado<Sesion> r = new LoginWsRepositorio(t.url()).login("ana", "a<b&c");
        assertFalse(r.isExito());
        assertFalse(r.isSesionExpirada());
        assertEquals("Usuario o clave incorrectos", r.getMensaje());
        assertTrue(t.ultimoSobre().contains("<clave>a&lt;b&amp;c</clave>"));
    }

    @Test
    public void registrarEnviaLosCincoCamposEnOrden() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.respuesta("registrarCliente",
                "<estado>OK</estado><mensaje>Cliente registrado</mensaje>"));
        Resultado<Void> r = new LoginWsRepositorio(t.url())
                .registrar("1712345675", "Ana Pérez", "ana@correo.ec", "ana", "Clave123!");
        assertTrue(r.isExito());
        assertEquals("Cliente registrado", r.getMensaje());
        assertEquals("registrarCliente", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<cedula>1712345675</cedula><nombres>Ana Pérez</nombres>"
                + "<correo>ana@correo.ec</correo><usuario>ana</usuario><clave>Clave123!</clave>"));
    }

    @Test
    public void buscarPorFechaLeeSoloLosVuelosDeLaLista() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.ok("buscarVuelosPorFecha",
                Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89) + Datos.vueloXml("vuelos", 1, "CO101", "89.00", 0)));
        Resultado<List<Vuelo>> r = new VueloWsRepositorio(t.url())
                .buscarPorFecha("UIO", "GYE", LocalDate.of(2026, 12, 20));

        assertTrue(r.isExito());
        assertEquals(2, r.getDatos().size());
        Vuelo v = r.getDatos().get(0);
        assertEquals("CO103", v.getNumero());
        assertEquals(new BigDecimal("178.00"), v.getValor());
        assertEquals(LocalDateTime.of(2026, 12, 20, 17, 0), v.getSalida());
        assertEquals(55, v.getDuracionMinutos());
        assertTrue(r.getDatos().get(1).agotado());
        assertEquals("buscarVuelosPorFecha", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<origen>UIO</origen><destino>GYE</destino><fecha>2026-12-20</fecha>"));
    }

    @Test
    public void mayorValorLeeElElementoVueloYVueloNoDisponibleEsUnError() {
        VueloWsRepositorio repo = new VueloWsRepositorio(TransporteFalso.segun(sobre ->
                sobre.contains("GPS") ? TransporteFalso.error("obtenerVueloMayorValor", "Vuelo no Disponible")
                        : TransporteFalso.ok("obtenerVueloMayorValor", Datos.vueloXml("vuelo", 3, "CO103", "178.00", 89))).url());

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
        Resultado<List<Vuelo>> r = new VueloWsRepositorio(t.url()).catalogo("UIO", null, null);
        assertEquals("AGOTADO", r.getDatos().get(0).getSituacion());
        assertTrue(t.ultimoSobre().contains("<origen>UIO</origen><destino></destino><fecha></fecha>"));
    }

    @Test
    public void ciudadesYOficinasConCoordenadas() {
        CiudadWsRepositorio repo = new CiudadWsRepositorio(TransporteFalso.segun(sobre ->
                sobre.contains("listarCiudades") ? TransporteFalso.ok("listarCiudades",
                        "<ciudades><codigo>UIO</codigo><nombre>Quito</nombre><provincia>Pichincha</provincia>"
                                + "<pais>Ecuador</pais><latitud>-0.1292</latitud><longitud>-78.3575</longitud></ciudades>")
                        : TransporteFalso.ok("listarOficinasActivas",
                        "<oficinas><idOficina>2</idOficina><nombre>Mostrador UIO</nombre><direccion>Tababela</direccion>"
                                + "<ciudad>UIO</ciudad><tipo>AEROPUERTO</tipo><horario>24 h</horario>"
                                + "<telefono>022944900</telefono><estado>ACTIVA</estado><latitud>-0.1292</latitud>"
                                + "<longitud>-78.3575</longitud></oficinas>")).url());

        Ciudad uio = repo.ciudades().getDatos().get(0);
        assertEquals("Quito", uio.getNombre());
        assertEquals(-0.1292, uio.getLatitud(), 1e-9);
        Oficina o = repo.oficinasActivas().getDatos().get(0);
        assertTrue(o.esAeropuerto());
        assertEquals("022944900", o.getTelefono());
    }

    @Test
    public void monedasYConversionConElToken() {
        ConversionWsRepositorio repo = new ConversionWsRepositorio(TransporteFalso.segun(sobre ->
                sobre.contains("listarMonedas") ? TransporteFalso.ok("listarMonedas",
                        "<monedas>USD</monedas><monedas>EUR</monedas><monedas>JPY</monedas>")
                        : TransporteFalso.ok("convertirMonto", "<monedaOrigen>USD</monedaOrigen>"
                        + "<monedaDestino>JPY</monedaDestino><importe>100.00</importe><tasa>156.32</tasa>"
                        + "<convertido>15632</convertido>")).url());

        assertEquals(Arrays.asList("USD", "EUR", "JPY"), repo.monedas().getDatos());
        Conversion c = repo.convertir("tok", new BigDecimal("100.00"), "JPY").getDatos();
        assertEquals(new BigDecimal("15632"), c.getConvertido());
        assertEquals("JPY", c.getMonedaDestino());
    }

    @Test
    public void sesionVencidaEnLaConversionSeMarcaComoTal() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.error("convertirMonto", "Sesión inválida o vencida"));
        Resultado<Conversion> r = new ConversionWsRepositorio(t.url())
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
        Resultado<Boleto> r = new CompraWsRepositorio(t.url()).consultar("VIAJECITOS|BOLETO|x");

        Boleto b = r.getDatos();
        assertTrue(b.esInfante());
        assertEquals(TipoPasajero.INFANTE, b.getTipo());
        assertNull(b.getAsiento());
        assertEquals(2, b.getGrupoAbordaje());
        assertEquals("K7M2QX", b.getCodigoReserva());
        assertEquals("/WS_CONDOR_JAVA_SOAP/CompraWebService", t.ultimaUrl());
        assertTrue(t.ultimoSobre().contains("<codigoQr>VIAJECITOS|BOLETO|x</codigoQr>"));
    }

    @Test
    public void erroresDeServidorCaidoFaultYRespuestaIncompleta() {
        assertEquals(SoapErrores.SIN_SERVIDOR, new CiudadWsRepositorio(
                TransporteFalso.lanza(new IOException("caído")).url()).ciudades().getMensaje());
        assertEquals(SoapErrores.NO_DISPONIBLE, new CiudadWsRepositorio(
                TransporteFalso.responde(TransporteFalso.falla("NPE")).url()).ciudades().getMensaje());
        assertEquals(SoapErrores.RESPUESTA_INCOMPLETA, new CiudadWsRepositorio(
                TransporteFalso.responde(TransporteFalso.respuesta("listarCiudades", "")).url()).ciudades().getMensaje());
        // Una página que no es un sobre SOAP: Metro no la puede leer y se informa como servidor no disponible.
        assertEquals(SoapErrores.SIN_SERVIDOR, new CiudadWsRepositorio(TransporteFalso.responde("<html>").url())
                .ciudades().getMensaje());
    }
}
