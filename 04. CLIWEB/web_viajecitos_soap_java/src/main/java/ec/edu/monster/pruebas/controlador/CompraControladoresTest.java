package ec.edu.monster.pruebas.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.controlador.SeleccionAsientos;
import ec.edu.monster.controlador.ValidadorPasajeros;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.ErrorPasajero;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.modelos.repositorios.CarritoWsRepositorio;
import ec.edu.monster.modelos.repositorios.CompraWsRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionWsRepositorio;
import ec.edu.monster.modelos.repositorios.CreditoWsRepositorio;
import ec.edu.monster.modelos.repositorios.SoapErrores;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.servicios.CarritoServicio;
import ec.edu.monster.servicios.SesionServicio;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Compra con carrito sin red: pasajeros (cédula, pasaporte, tipo por edad e infantes), selección optimista
 * de asientos y su reversión, inicio y reanudación del carrito, idempotencia del pago y Mis viajes.
 */
// revisado y aprobado por Marcos Escobar: copiada del móvil y adaptada a JUnit 5
class CompraControladoresTest {

    private static final LocalDate PRIMER_VUELO = LocalDate.of(2026, 12, 20);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 18);

    // ------------------------------------------------------------------ pasajeros

    private static FormularioPasajero adulto(String nombres, String cedula) {
        return new FormularioPasajero(nombres, TipoDocumento.CEDULA, cedula, LocalDate.of(1990, 5, 14), null, false);
    }

    @Test
    public void tipoDePasajeroSeCalculaConLaFechaDelPrimerVuelo() {
        FormularioPasajero cumpleDosElDiaDelVuelo = new FormularioPasajero("Lía", TipoDocumento.PASAPORTE, "AB12345",
                PRIMER_VUELO.minusYears(2), null, false);
        FormularioPasajero unDiaAntes = new FormularioPasajero("Lía", TipoDocumento.PASAPORTE, "AB12345",
                PRIMER_VUELO.minusYears(2).plusDays(1), null, false);
        FormularioPasajero docePorCumplir = new FormularioPasajero("Mateo", TipoDocumento.CEDULA, "1750987651",
                PRIMER_VUELO.minusYears(12).plusDays(1), null, false);
        assertEquals(TipoPasajero.NINO, ValidadorPasajeros.tipo(cumpleDosElDiaDelVuelo, PRIMER_VUELO));
        assertEquals(TipoPasajero.INFANTE, ValidadorPasajeros.tipo(unDiaAntes, PRIMER_VUELO));
        assertEquals(TipoPasajero.NINO, ValidadorPasajeros.tipo(docePorCumplir, PRIMER_VUELO));
        assertEquals(TipoPasajero.ADULTO, ValidadorPasajeros.tipo(FormularioPasajero.titular(null), PRIMER_VUELO), "el titular sin fecha es adulto");
    }

    @Test
    public void validacionDePasajerosSenalaElCampo() {
        ErrorPasajero e = ValidadorPasajeros.validar(Arrays.asList(adulto("Ana", "1710034065"),
                adulto("Luis", "1710034066")), PRIMER_VUELO, HOY);
        assertEquals(1, e.getIndice());
        assertEquals(Campo.DOCUMENTO, e.getCampo());
        assertEquals(ValidadorPasajeros.CEDULA, e.getMensaje());

        e = ValidadorPasajeros.validar(Arrays.asList(adulto("Ana", "1710034065"),
                new FormularioPasajero("Joe", TipoDocumento.PASAPORTE, "A-1", LocalDate.of(1980, 1, 1), null, false)),
                PRIMER_VUELO, HOY);
        assertEquals(ValidadorPasajeros.PASAPORTE, e.getMensaje());

        e = ValidadorPasajeros.validar(Arrays.asList(adulto("Ana", "1710034065"), adulto("Ana B", "1710034065")),
                PRIMER_VUELO, HOY);
        assertEquals(ValidadorPasajeros.REPETIDO, e.getMensaje());

        e = ValidadorPasajeros.validar(Collections.singletonList(new FormularioPasajero("Ana", TipoDocumento.CEDULA,
                "1710034065", HOY.plusDays(1), null, false)), PRIMER_VUELO, HOY);
        assertEquals(Campo.NACIMIENTO, e.getCampo());

        e = ValidadorPasajeros.validar(Collections.singletonList(new FormularioPasajero("Mateo", TipoDocumento.CEDULA,
                "1750987651", LocalDate.of(2018, 3, 1), null, false)), PRIMER_VUELO, HOY);
        assertEquals(-1, e.getIndice());
        assertEquals(ValidadorPasajeros.SIN_ADULTO, e.getMensaje());

        assertNull(ValidadorPasajeros.validar(Arrays.asList(FormularioPasajero.titular(null),
                adulto("Luis", "1710034065")), PRIMER_VUELO, HOY));
    }

    @Test
    public void cadaInfanteViajaConUnAdultoDistinto() {
        FormularioPasajero infante = new FormularioPasajero("Lía", TipoDocumento.PASAPORTE, "AB12345",
                LocalDate.of(2026, 5, 1), null, false);
        List<FormularioPasajero> sinAcompanante = Arrays.asList(adulto("Ana", "1710034065"), infante);
        ErrorPasajero e = ValidadorPasajeros.validar(sinAcompanante, PRIMER_VUELO, HOY);
        assertEquals(1, e.getIndice());
        assertEquals(Campo.ACOMPANANTE, e.getCampo());

        List<FormularioPasajero> dosConElMismo = Arrays.asList(adulto("Ana", "1710034065"),
                infante.conAcompanante(1), new FormularioPasajero("Leo", TipoDocumento.PASAPORTE, "CD67890",
                        LocalDate.of(2026, 2, 1), 1, false));
        assertEquals(ValidadorPasajeros.INFANTE, ValidadorPasajeros.validar(dosConElMismo, PRIMER_VUELO, HOY).getMensaje());

        assertNull(ValidadorPasajeros.validar(Arrays.asList(adulto("Ana", "1710034065"), infante.conAcompanante(1)),
                PRIMER_VUELO, HOY));
    }

    // ------------------------------------------------------------------ selección de asientos

    private static MapaAvion mapa() {
        return new CarritoWsRepositorio(TransporteFalso.responde(RespuestasCarrito.mapa()).url())
                .mapa("tok", RespuestasCarrito.ID, 3).getDatos();
    }

    private static Pasajero pasajero(int numero, TipoPasajero tipo) {
        return new Pasajero(numero, "P" + numero, "CEDULA", "", null, tipo, null, false);
    }

    @Test
    public void tocarAsignaAvanzaYPideEnviarCuandoTodosTienenAsiento() {
        SeleccionAsientos s = new SeleccionAsientos(mapa(), Arrays.asList(pasajero(1, TipoPasajero.ADULTO),
                pasajero(2, TipoPasajero.ADULTO)), new HashSet<>(), new HashMap<>());
        assertEquals(1, s.getActivo());
        assertEquals(SeleccionAsientos.Tipo.PARCIAL, s.tocar("7A").getTipo());
        assertEquals(2, s.getActivo());
        SeleccionAsientos.Cambio cambio = s.tocar("7B");
        assertEquals(SeleccionAsientos.Tipo.ENVIAR, cambio.getTipo());
        assertTrue(s.completa());
        assertEquals("7B", s.actuales().get(2));
    }

    @Test
    public void tocarElAsientoDeOtroPasajeroDelCarritoIntercambia() {
        Map<Integer, String> confirmadas = new HashMap<>();
        confirmadas.put(1, "7A");
        confirmadas.put(2, "7B");
        SeleccionAsientos s = new SeleccionAsientos(mapa(), Arrays.asList(pasajero(1, TipoPasajero.ADULTO),
                pasajero(2, TipoPasajero.ADULTO)), new HashSet<>(), confirmadas);
        s.activar(1);
        SeleccionAsientos.Cambio cambio = s.tocar("7B");
        assertEquals(SeleccionAsientos.Tipo.ENVIAR, cambio.getTipo());
        assertEquals("7B", s.actuales().get(1));
        assertEquals("7A", s.actuales().get(2));
        assertEquals(new HashSet<>(Arrays.asList("7A", "7B")), cambio.getAsientos());
    }

    @Test
    public void asientoDeOtroClienteYSalidaDeEmergenciaSeRechazanSinLlamarAlServidor() {
        SeleccionAsientos s = new SeleccionAsientos(mapa(), Arrays.asList(pasajero(1, TipoPasajero.ADULTO),
                pasajero(2, TipoPasajero.NINO)), new HashSet<>(), new HashMap<>());
        SeleccionAsientos.Cambio ocupado = s.tocar("1E");
        assertEquals(SeleccionAsientos.Tipo.RECHAZADO, ocupado.getTipo());
        assertEquals("Asiento ocupado: 1E", ocupado.getMensaje());
        assertEquals(SeleccionAsientos.Tipo.RECHAZADO, s.tocar("7C").getTipo());

        s.tocar("12A");
        assertEquals(2, s.getActivo());
        SeleccionAsientos.Cambio nino = s.tocar("12B");
        assertEquals(SeleccionAsientos.Tipo.RECHAZADO, nino.getTipo());
        assertEquals(SeleccionAsientos.EMERGENCIA, nino.getMensaje());
        assertNull(s.actuales().get(2));
    }

    @Test
    public void rechazoDelServidorRevierteALaUltimaAsignacionConfirmada() {
        Map<Integer, String> confirmadas = new HashMap<>();
        confirmadas.put(1, "7A");
        SeleccionAsientos s = new SeleccionAsientos(mapa(), Collections.singletonList(pasajero(1, TipoPasajero.ADULTO)),
                new HashSet<>(), confirmadas);
        assertEquals(SeleccionAsientos.Tipo.ENVIAR, s.tocar("1A").getTipo());
        assertTrue(s.pendiente());
        assertEquals(new HashSet<>(Arrays.asList("1A", "7A")), s.revertir());
        assertEquals("7A", s.actuales().get(1));
        assertFalse(s.pendiente());

        Map<Integer, String> sugerida = new HashMap<>();
        sugerida.put(1, "7B");
        assertEquals(SeleccionAsientos.Tipo.ENVIAR, s.aplicar(sugerida).getTipo());
        s.confirmar(sugerida);
        assertEquals("7B", s.confirmadas().get(1));
        assertFalse(s.pendiente());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    public void trasUnRechazoElPasajeroActivoEsElPrimeroSinAsiento() {
        Map<Integer, String> confirmadas = new HashMap<>();
        confirmadas.put(1, "7A");
        SeleccionAsientos s = new SeleccionAsientos(mapa(), Arrays.asList(pasajero(1, TipoPasajero.ADULTO),
                pasajero(2, TipoPasajero.ADULTO), pasajero(3, TipoPasajero.ADULTO)), new HashSet<>(), confirmadas);
        assertEquals(2, s.getActivo(), "al abrir, el activo es el primero sin asiento");
        assertEquals(SeleccionAsientos.Tipo.PARCIAL, s.tocar("7B").getTipo());
        assertEquals(SeleccionAsientos.Tipo.ENVIAR, s.tocar("12A").getTipo());
        assertEquals(3, s.getActivo(), "antes del rechazo, el activo queda en el último pasajero");

        s.revertir();
        assertEquals("7A", s.actuales().get(1));
        assertNull(s.actuales().get(2));
        assertNull(s.actuales().get(3));
        assertEquals(2, s.getActivo(), "tras el rechazo, el activo es el primer pasajero sin asiento");
    }

    // ------------------------------------------------------------------ carrito y pago

    /** Responde según la operación del sobre; cuenta las llamadas de cada operación. */
    private static final class Servidor {
        final Map<String, String> respuestas = new HashMap<>();
        final List<String> operaciones = new ArrayList<>();
        final List<String> sobres = new ArrayList<>();
        IOException falla;

        TransporteFalso transporte() {
            return new TransporteFalso(sobre -> {
                String operacion = TransporteFalso.operacion(sobre);
                operaciones.add(operacion);
                sobres.add(sobre);
                if (falla != null && "pagarCarrito".equals(operacion)) {
                    throw falla;
                }
                return respuestas.get(operacion);
            });
        }
    }

    private static CarritoControlador controlador(Servidor servidor, CarritoServicio servicio, SesionServicio sesion,
                                                  AtomicInteger claves) {
        TransporteFalso t = servidor.transporte();
        return new CarritoControlador(new CarritoWsRepositorio(t.url()),
                new CreditoWsRepositorio(t.url()),
                new ConversionWsRepositorio(t.url()), sesion, servicio, Datos.RELOJ,
                () -> "clave-" + claves.incrementAndGet());
    }

    @Test
    public void iniciarRetomaElCarritoConLosMismosVuelos() {
        Servidor servidor = new Servidor();
        servidor.respuestas.put("crearCarrito", RespuestasCarrito.conTramo("crearCarrito", RespuestasCarrito.ID));
        CarritoServicio servicio = new CarritoServicio();
        Resultado<Carrito> r = controlador(servidor, servicio, Datos.cliente(), new AtomicInteger())
                .iniciar(Collections.singletonList(Datos.vuelo(3, "CO103", "178.00", 89)));
        assertTrue(r.isExito());
        assertEquals(Collections.singletonList("crearCarrito"), servidor.operaciones);
        assertEquals(RespuestasCarrito.ID, servicio.getCarrito().getId());
    }

    @Test
    public void iniciarConOtrosVuelosCancelaYAbreUnCarritoNuevo() {
        Servidor servidor = new Servidor();
        servidor.respuestas.put("crearCarrito", RespuestasCarrito.conTramo("crearCarrito", RespuestasCarrito.ID));
        servidor.respuestas.put("cancelarCarrito", TransporteFalso.ok("cancelarCarrito",
                "<carrito><idCarrito>" + RespuestasCarrito.ID + "</idCarrito><estado>CANCELADO</estado>"
                        + "<segundosRestantes>0</segundosRestantes></carrito>"));
        servidor.respuestas.put("agregarTramo", RespuestasCarrito.conTramo("agregarTramo", "nuevo"));
        CarritoServicio servicio = new CarritoServicio();
        CarritoControlador c = controlador(servidor, servicio, Datos.cliente(), new AtomicInteger());
        // Después de cancelar, el servidor devuelve un carrito vacío.
        Resultado<Carrito> r = c.iniciar(Collections.singletonList(Datos.vuelo(5, "CO105", "120.00", 50)));
        assertEquals(Arrays.asList("crearCarrito", "cancelarCarrito", "crearCarrito", "agregarTramo"),
                servidor.operaciones);
        assertTrue(servidor.sobres.get(3).contains("<idVuelo>5</idVuelo>"));
        assertTrue(r.isExito());
    }

    @Test
    public void laClaveDePagoSeConservaTrasUnFalloDeRedYSeRenuevaTrasUnRechazo() {
        Servidor servidor = new Servidor();
        servidor.respuestas.put("consultarCarrito", RespuestasCarrito.asignado("consultarCarrito"));
        CarritoServicio servicio = new CarritoServicio();
        AtomicInteger claves = new AtomicInteger();
        CarritoControlador c = controlador(servidor, servicio, Datos.cliente(), claves);
        servicio.actualizar(new CarritoWsRepositorio(servidor.transporte().url())
                .consultar("tok", RespuestasCarrito.ID).getDatos(), Datos.RELOJ.instant());

        servidor.falla = new IOException("se cortó la conexión");
        Resultado<Factura> primero = c.pagar(FormaPago.CREDITO, 3, "USD");
        assertFalse(primero.isExito());
        assertTrue(primero.getMensaje().startsWith(SoapErrores.SIN_SERVIDOR));
        assertEquals("clave-1", servicio.getClavePago());

        servidor.falla = null;
        servidor.respuestas.put("pagarCarrito", TransporteFalso.error("pagarCarrito", "Importe no válido"));
        c.pagar(FormaPago.CREDITO, 3, "USD");
        assertTrue(servidor.sobres.get(servidor.sobres.size() - 1).contains("<claveIdempotencia>clave-1</claveIdempotencia>"), "el reintento usa la misma clave");
        assertNull(servicio.getClavePago(), "el servidor respondió: la clave se descarta");

        servidor.respuestas.put("pagarCarrito", RespuestasCarrito.pagado());
        Resultado<Factura> pagado = c.pagar(FormaPago.CREDITO, 3, "USD");
        assertTrue(servidor.sobres.get(servidor.sobres.size() - 1).contains("<claveIdempotencia>clave-2</claveIdempotencia>"));
        assertTrue(pagado.isExito());
        assertEquals("FASJMR", c.ultimaCompra().getCodigoReserva());
        assertNull(c.actual(), "el carrito pagado ya no está abierto");
    }

    @Test
    public void reservaVencidaLimpiaElCarritoYPlazoFueraDeRangoNoLlamaAlServidor() {
        Servidor servidor = new Servidor();
        servidor.respuestas.put("consultarCarrito", RespuestasCarrito.asignado("consultarCarrito"));
        CarritoServicio servicio = new CarritoServicio();
        CarritoControlador c = controlador(servidor, servicio, Datos.cliente(), new AtomicInteger());
        assertTrue(c.consultar().getMensaje().equals(CarritoControlador.SIN_CARRITO));

        servicio.actualizar(new CarritoWsRepositorio(servidor.transporte().url())
                .consultar("tok", RespuestasCarrito.ID).getDatos(), Datos.RELOJ.instant());
        assertEquals(600, c.segundosRestantes());
        assertTrue(c.hayReservaAbierta());

        int antes = servidor.operaciones.size();
        assertEquals(CarritoControlador.PLAZO_INVALIDO, c.pagar(FormaPago.CREDITO, 24, "USD").getMensaje());
        assertEquals(CarritoControlador.PLAZO_INVALIDO, c.amortizacion(2).getMensaje());
        assertEquals(antes, servidor.operaciones.size());

        Resultado<Conversion> usd = c.equivalente("USD");
        assertEquals(new BigDecimal("358.23"), usd.getDatos().getConvertido());
        assertEquals(antes, servidor.operaciones.size(), "USD no consulta la tasa");

        servidor.respuestas.put("pagarCarrito", TransporteFalso.error("pagarCarrito", CarritoControlador.RESERVA_VENCIDA));
        assertEquals(CarritoControlador.RESERVA_VENCIDA, c.pagar(FormaPago.CONTADO, 0, "USD").getMensaje());
        assertNull(c.actual());
        assertFalse(c.hayReservaAbierta());
    }

    @Test
    public void sinSesionNoSeAbreElCarrito() {
        Servidor servidor = new Servidor();
        Resultado<Carrito> r = controlador(servidor, new CarritoServicio(), Datos.sinSesion(), new AtomicInteger())
                .iniciar(Collections.singletonList(Datos.vuelo(3, "CO103", "178.00", 89)));
        assertTrue(r.isSesionExpirada());
        assertTrue(servidor.operaciones.isEmpty());
    }

    @Test
    public void registrarPasajerosValidaAntesDeLlamarAlServidor() {
        Servidor servidor = new Servidor();
        servidor.respuestas.put("consultarCarrito", RespuestasCarrito.conTramo("consultarCarrito", RespuestasCarrito.ID));
        CarritoServicio servicio = new CarritoServicio();
        CarritoControlador c = controlador(servidor, servicio, Datos.cliente(), new AtomicInteger());
        servicio.actualizar(new CarritoWsRepositorio(servidor.transporte().url())
                .consultar("tok", RespuestasCarrito.ID).getDatos(), Datos.RELOJ.instant());
        int antes = servidor.operaciones.size();
        Resultado<Carrito> r = c.registrarPasajeros(Collections.singletonList(adulto("Ana", "1234567890")));
        assertEquals(ValidadorPasajeros.CEDULA, r.getMensaje());
        assertEquals(antes, servidor.operaciones.size());
        assertEquals(PRIMER_VUELO, c.primerVuelo(), "la fecha del primer vuelo sale del carrito");
    }

    // ------------------------------------------------------------------ Mis viajes

    @Test
    public void misViajesSeparaProximosYPasados() {
        SesionServicio sesion = Datos.cliente();
        MisViajesControlador c = new MisViajesControlador(new CompraWsRepositorio(TransporteFalso.responde(RespuestasCarrito.misCompras()).url()), sesion, Datos.RELOJ);
        MisViajesControlador.Viajes viajes = c.listar().getDatos();
        assertEquals(2, viajes.getProximos().size());
        assertEquals("KXPLMN", viajes.getProximos().get(0).getCodigoReserva(), "el más cercano primero");
        assertEquals("FASJMR", viajes.getProximos().get(1).getCodigoReserva());
        assertEquals("QWERTY", viajes.getPasados().get(0).getCodigoReserva());
        assertTrue(MisViajesControlador.agruparPara(new ArrayList<>(), LocalDateTime.of(2026, 12, 18, 10, 0)).vacio());

        Resultado<MisViajesControlador.Viajes> sinSesion = new MisViajesControlador(new CompraWsRepositorio(TransporteFalso.responde("").url()), Datos.sinSesion(), Datos.RELOJ).listar();
        assertTrue(sinSesion.isSesionExpirada());
        assertNotNull(sinSesion.getMensaje());
    }
}
