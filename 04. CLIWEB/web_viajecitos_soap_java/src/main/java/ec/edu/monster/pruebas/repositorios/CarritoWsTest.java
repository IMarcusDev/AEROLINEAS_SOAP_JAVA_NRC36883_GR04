package ec.edu.monster.pruebas.repositorios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.PagoQr;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.modelos.repositorios.CarritoWsRepositorio;
import ec.edu.monster.modelos.repositorios.CompraWsRepositorio;
import ec.edu.monster.modelos.repositorios.CreditoWsRepositorio;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Armado y lectura de cada mensaje del carrito, la compra y el crédito con respuestas reales grabadas. Son las
 * pruebas de CarritoSoapTest de la consola con los repositorios wsimport: en lugar del literal {@code <ws:op>}
 * se comprueba la operación con TransporteFalso.operacion y el contenido del sobre que arma Metro.
 */
class CarritoWsTest {

    private static final String ID = RespuestasCarrito.ID;

    private static CarritoWsRepositorio carritos(TransporteFalso t) {
        return new CarritoWsRepositorio(t.url());
    }

    @Test
    void generarPagoQrLeeLaImagenYElImporteDelServidor() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.ok("generarPagoQr",
                "<codigo>VIAJECITOS|PAGO|" + ID + "</codigo><estadoQr>PENDIENTE</estadoQr>"
                        + "<total>115.00</total><qrPng>AQID</qrPng>"));
        PagoQr pago = carritos(t).generarPagoQr("tok", ID, "USD").getDatos();
        assertFalse(pago.pagado());
        assertEquals(new BigDecimal("115.00"), pago.total());
        assertEquals(3, pago.imagen().length);
        assertNull(pago.factura());
        assertEquals("generarPagoQr", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<token>tok</token><idCarrito>" + ID
                + "</idCarrito><monedaReferencia>USD</monedaReferencia>"));
    }

    @Test
    public void crearYAgregarTramoLeenElCarrito() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.creado(ID));
        Resultado<Carrito> creado = carritos(t).crear("tok");
        assertTrue(creado.isExito());
        assertEquals(ID, creado.getDatos().getId());
        assertTrue(creado.getDatos().abierto());
        assertFalse(creado.getDatos().retieneAsientos());
        assertEquals("/WS_CONDOR_JAVA_SOAP/CarritoWebService", t.ultimaUrl());
        assertEquals("crearCarrito", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<token>tok</token>"));

        t = TransporteFalso.responde(RespuestasCarrito.conTramo("agregarTramo", ID));
        Resultado<Carrito> agregado = carritos(t).agregarTramo("tok", ID, 3);
        assertEquals("agregarTramo", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<token>tok</token><idCarrito>" + ID + "</idCarrito><idVuelo>3</idVuelo>"));
        assertEquals(Arrays.asList(3), agregado.getDatos().idsVuelos());
        assertEquals("CO103", agregado.getDatos().getTramos().get(0).getVuelo().getNumero());
        assertEquals(LocalDateTime.of(2026, 12, 20, 17, 0), agregado.getDatos().getTramos().get(0).getVuelo().getSalida());
    }

    @Test
    public void registrarPasajerosEnviaUnRegistroPorPasajeroYOmiteLosNulos() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.asignado("registrarPasajeros"));
        List<FormularioPasajero> pasajeros = Arrays.asList(
                FormularioPasajero.titular(null),
                new FormularioPasajero("Mateo Torres", TipoDocumento.CEDULA, "1750987651",
                        LocalDate.of(2018, 3, 1), null, false),
                new FormularioPasajero("Lía Torres", TipoDocumento.PASAPORTE, "AB12345",
                        LocalDate.of(2026, 5, 1), 1, false));
        carritos(t).registrarPasajeros("tok", ID, pasajeros);
        String sobre = t.ultimoSobre();
        assertEquals("registrarPasajeros", TransporteFalso.operacion(sobre));
        // El número es obligatorio en el XSD, así que Metro lo envía en 0; lo asigna el servidor.
        assertTrue(sobre.contains("<idCarrito>" + ID + "</idCarrito><pasajeros><numero>0</numero>"
                + "<esTitular>true</esTitular></pasajeros>"), sobre);
        assertTrue(sobre.contains("<pasajeros><numero>0</numero><nombres>Mateo Torres</nombres>"
                + "<tipoDocumento>CEDULA</tipoDocumento><numeroDocumento>1750987651</numeroDocumento>"
                + "<fechaNacimiento>2018-03-01</fechaNacimiento><esTitular>false</esTitular></pasajeros>"), sobre);
        assertTrue(sobre.contains("<tipoDocumento>PASAPORTE</tipoDocumento><numeroDocumento>AB12345</numeroDocumento>"
                + "<fechaNacimiento>2026-05-01</fechaNacimiento><acompanante>1</acompanante>"), sobre);
    }

    @Test
    public void carritoConRetencionLeePasajerosAsientosYDesglose() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.asignado("consultarCarrito"));
        Carrito c = carritos(t).consultar("tok", ID).getDatos();
        assertTrue(c.retieneAsientos());
        assertEquals(600, c.getSegundosRestantes());
        assertEquals(LocalDateTime.of(2026, 12, 18, 17, 39, 29), c.getVence());
        assertEquals(2, c.getPasajeros().size());
        assertTrue(c.getPasajeros().get(0).esTitular());
        assertEquals(TipoPasajero.NINO, c.pasajero(2).getTipo());
        assertEquals("7B", c.tramo(3).getAsignaciones().get(1));
        assertEquals("7A", c.tramo(3).getAsignaciones().get(2));
        LineaFactura nino = c.getLineas().get(1);
        assertEquals(new BigDecimal("44.50"), nino.getDescuento());
        assertEquals(new BigDecimal("133.50"), nino.getSubtotal());
        assertEquals(new BigDecimal("358.23"), c.getTotal());
        assertTrue(c.isListoParaPagar());
        assertEquals("consultarCarrito", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<token>tok</token><idCarrito>" + ID + "</idCarrito>"));
    }

    @Test
    public void mapaLeeCabinaFilasDeEmergenciaYEstados() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.mapa());
        MapaAvion m = carritos(t).mapa("tok", ID, 3).getDatos();
        assertEquals("Airbus A320", m.getModelo());
        assertEquals(30, m.getFilas());
        assertEquals('C', m.getPasilloDespuesDe());
        assertEquals(3, m.columnasIzquierda());
        assertTrue(m.getFilasEmergencia().contains(12) && m.getFilasEmergencia().contains(13));
        assertEquals(new BigDecimal("0.30"), m.getRecargoPreferente());
        Asiento preferente = m.asiento("1A");
        assertTrue(preferente.preferente());
        assertTrue(preferente.isVentana());
        assertEquals(EstadoAsiento.OCUPADO, m.asiento("1E").getEstado());
        assertEquals(EstadoAsiento.RETENIDO, m.asiento("7C").getEstado());
        assertTrue(m.asiento("7C").deOtro());
        assertTrue(m.asiento("12A").isSalidaEmergencia());
        assertEquals("listarAsientosCarrito", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<token>tok</token><idCarrito>" + ID + "</idCarrito><idVuelo>3</idVuelo>"));
    }

    @Test
    public void sugerirYAsignarUsanLaListaCompleta() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.sugerencia());
        Sugerencia s = carritos(t).sugerir("tok", ID, 3, true).getDatos();
        assertTrue(s.isJuntos());
        assertNull(s.getAviso());
        assertEquals("7B", s.getAsignaciones().get(1));
        assertEquals("sugerirAsientos", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<idVuelo>3</idVuelo><incluirPreferente>true</incluirPreferente>"));

        t = TransporteFalso.responde(RespuestasCarrito.asignado("asignarAsientos"));
        Map<Integer, String> asignaciones = new TreeMap<>();
        asignaciones.put(2, "7A");
        asignaciones.put(1, "7B");
        carritos(t).asignar("tok", ID, 3, asignaciones);
        assertEquals("asignarAsientos", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<idVuelo>3</idVuelo>"
                + "<asignaciones><numeroPasajero>1</numeroPasajero><codigoAsiento>7B</codigoAsiento></asignaciones>"
                + "<asignaciones><numeroPasajero>2</numeroPasajero><codigoAsiento>7A</codigoAsiento></asignaciones>"));
    }

    @Test
    public void asientoRechazadoDevuelveElMensajeDelServidor() {
        TransporteFalso t = TransporteFalso.responde(TransporteFalso.error("asignarAsientos", "Asiento ocupado: 7B"));
        Map<Integer, String> asignaciones = new TreeMap<>();
        asignaciones.put(1, "7B");
        Resultado<Carrito> r = carritos(t).asignar("tok", ID, 3, asignaciones);
        assertFalse(r.isExito());
        assertEquals("Asiento ocupado: 7B", r.getMensaje());
    }

    @Test
    public void pagarEnviaLaClaveYLeeFacturaCuotasYBoletos() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.pagado());
        Resultado<Factura> r = carritos(t).pagar("tok", ID, FormaPago.CREDITO, 3, "USD", "clave-1");
        assertEquals("pagarCarrito", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<formaPago>CREDITO</formaPago><plazoMeses>3</plazoMeses>"
                + "<monedaReferencia>USD</monedaReferencia><claveIdempotencia>clave-1</claveIdempotencia>"));
        Factura f = r.getDatos();
        assertEquals(1147, f.getNumero());
        assertEquals("FASJMR", f.getCodigoReserva());
        assertTrue(f.aCredito());
        assertEquals(3, f.getCuotas().size());
        assertEquals(new BigDecimal("122.71"), f.getValorCuota());
        assertEquals(2, f.getDetalle().size());
        assertEquals(2, f.getBoletos().size());
        Boleto nino = f.getBoletos().get(1);
        assertEquals("Mateo Torres", nino.getPasajero());
        assertEquals("7A", nino.getAsiento());
        assertEquals(2, nino.getGrupoAbordaje());
        assertEquals(LocalDateTime.of(2026, 12, 20, 17, 55), nino.getLlegada());
        assertTrue(nino.getCodigoQr().startsWith("VIAJECITOS|BOLETO|"));

        t = TransporteFalso.responde(RespuestasCarrito.pagado());
        carritos(t).pagar("tok", ID, FormaPago.CONTADO, 6, "EUR", "clave-2");
        assertTrue(t.ultimoSobre().contains("<formaPago>CONTADO</formaPago><plazoMeses>0</plazoMeses>"),
                "al contado el plazo viaja en 0");
    }

    @Test
    public void amortizacionLeeCuotasYTotales() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.amortizacion());
        Amortizacion a = new CreditoWsRepositorio(t.url()).simular(new BigDecimal("358.23"), 3).getDatos();
        assertEquals("/WS_CONDOR_JAVA_SOAP/CreditoWebService", t.ultimaUrl());
        assertEquals("simularAmortizacion", TransporteFalso.operacion(t.ultimoSobre()));
        assertTrue(t.ultimoSobre().contains("<importe>358.23</importe><plazoMeses>3</plazoMeses>"));
        assertEquals(3, a.getPlazoMeses());
        assertEquals(new BigDecimal("0.165"), a.getTasaAnual());
        assertEquals(LocalDate.of(2027, 1, 18), a.getCuotas().get(0).getFechaPago());
        assertEquals(new BigDecimal("9.90"), a.totalInteres());
        assertEquals(new BigDecimal("358.23"), a.totalCapital());
        assertEquals(new BigDecimal("368.13"), a.totalPagado());
    }

    @Test
    public void misComprasLeeLasCabeceras() {
        TransporteFalso t = TransporteFalso.responde(RespuestasCarrito.misCompras());
        Resultado<List<Factura>> r = new CompraWsRepositorio(t.url()).misCompras("tok");
        assertEquals("/WS_CONDOR_JAVA_SOAP/CompraWebService", t.ultimaUrl());
        assertEquals("listarMisCompras", TransporteFalso.operacion(t.ultimoSobre()));
        assertEquals(3, r.getDatos().size());
        assertEquals("FASJMR", r.getDatos().get(0).getCodigoReserva());
        assertTrue(r.getDatos().get(0).getBoletos().isEmpty());
        assertFalse(r.getDatos().get(1).aCredito());
    }
}
