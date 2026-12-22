package ec.edu.monster.pruebas;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import ec.edu.monster.controladores.CarritoController;
import ec.edu.monster.controladores.EmisionCompra;
import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.dto.AsignacionAsientoDTO;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.CarritoDTO;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.CuotaDTO;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.dto.PagoQrResponseDTO;
import ec.edu.monster.modelos.dto.PasajeroDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.repositorios.PagoQrRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TokenService;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import static org.junit.jupiter.api.Assertions.*;

// revisado y aprobado por Marcos Escobar
// Pruebas del carrito con la base en memoria y un reloj controlado; ninguna usa la base real.
class CarritoControllerTest {
    private static final String VENCIDO = "Su reserva venció y los asientos fueron liberados";

    private final BaseEnMemoria base = new BaseEnMemoria();
    private final RelojPrueba reloj = new RelojPrueba(LocalDateTime.of(2026, 12, 18, 9, 0));
    private final LocalDateTime dia = LocalDateTime.of(2026, 12, 20, 8, 0);
    private CarritoController carritos;
    private String ana;
    private String luis;

    @BeforeEach
    void preparar() {
        carritos = new CarritoController(base, base, base, BaseEnMemoria.conexiones(), reloj, new PagosQrEnMemoria());
        base.agregarCliente(1, "Ana Torres", "1710034065", LocalDate.of(1990, 5, 14));
        base.agregarCliente(2, "Luis Mena", "0912345675", LocalDate.of(1985, 9, 2));
        ana = TokenService.crear(new Usuario(1, "ana", "x", "CLIENTE"));
        luis = TokenService.crear(new Usuario(2, "luis", "x", "CLIENTE"));
        base.agregarVuelo(1, "CO102", "UIO", "GYE", "100.00", dia, BaseEnMemoria.A320);
        base.agregarVuelo(2, "CO105", "GYE", "UIO", "80.00", dia.plusHours(6), BaseEnMemoria.A320);
        for (int i = 0; i < 4; i++) {
            base.agregarVuelo(11 + i, "CO9" + i, "UIO", "GYE", "70.00", dia.plusDays(1 + i), BaseEnMemoria.E190);
        }
    }

    @AfterEach
    void limpiar() {
        EmisionCompra.setGeneradorPnr(null);
    }

    @Test
    void dosHilosRetienenElMismoAsientoYSoloUnoGana() throws Exception {
        String deAna = carritoConAdulto(ana, "Ana Torres", "1710034065");
        String deLuis = carritoConAdulto(luis, "Luis Mena", "0912345675");
        base.barreraAntesDeRetener = new CyclicBarrier(2);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            Future<String> uno = hilos.submit(() -> intentar(ana, deAna, "15C"));
            Future<String> otro = hilos.submit(() -> intentar(luis, deLuis, "15C"));
            List<String> resultados = new ArrayList<>(List.of(uno.get(10, TimeUnit.SECONDS), otro.get(10, TimeUnit.SECONDS)));
            resultados.sort(null);
            assertEquals(List.of("Asiento ocupado: 15C", "OK"), resultados);
        } finally {
            base.barreraAntesDeRetener = null;
            hilos.shutdownNow();
        }
        assertEquals(1, base.retenciones.keySet().stream().filter("1|15C"::equals).count());
    }

    @Test
    void laRetencionVenceYLiberaElAsiento() throws Exception {
        String deAna = carritoConAdulto(ana, "Ana Torres", "1710034065");
        CarritoDTO conAsiento = carritos.asignarAsientos(ana, deAna, 1, List.of(asignar(1, "15C")));
        assertEquals("2026-12-18T09:10", conAsiento.vence);
        assertEquals(600, conAsiento.segundosRestantes);
        assertTrue(conAsiento.listoParaPagar);

        reloj.avanzar(Duration.ofMinutes(10).plusSeconds(1));
        String deLuis = carritoConAdulto(luis, "Luis Mena", "0912345675");
        assertEquals("OK", intentar(luis, deLuis, "15C"));

        assertEquals("VENCIDO", carritos.consultar(ana, deAna).estado);
        assertMensaje(VENCIDO, () -> carritos.asignarAsientos(ana, deAna, 1, List.of(asignar(1, "16C"))));
        assertMensaje(VENCIDO, () -> carritos.pagar(ana, deAna, FormaPago.CONTADO, 0, "USD", "clave-vencida"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void crearCarritoDevuelveElAbiertoVigenteYAbreOtroSiVencio() throws Exception {
        String deAna = carritoConAdulto(ana, "Ana Torres", "1710034065");
        carritos.asignarAsientos(ana, deAna, 1, List.of(asignar(1, "15C")));
        reloj.avanzar(Duration.ofMinutes(5));

        CarritoDTO mismo = carritos.crear(ana);
        assertEquals(deAna, mismo.idCarrito);
        assertEquals(1, mismo.tramos.size());
        assertEquals(300, mismo.segundosRestantes);

        reloj.avanzar(Duration.ofMinutes(6));
        CarritoDTO nuevo = carritos.crear(ana);
        assertNotEquals(deAna, nuevo.idCarrito);
        assertEquals("VENCIDO", carritos.consultar(ana, deAna).estado);
        assertFalse(base.retenciones.containsKey("1|15C"));
    }

    @Test
    void laRetencionSeExtiendeUnaSolaVez() throws Exception {
        String deAna = carritoConAdulto(ana, "Ana Torres", "1710034065");
        carritos.asignarAsientos(ana, deAna, 1, List.of(asignar(1, "15C")));
        reloj.avanzar(Duration.ofMinutes(8));
        CarritoDTO extendido = carritos.extenderRetencion(ana, deAna);
        assertEquals("2026-12-18T09:18", extendido.vence);
        assertTrue(extendido.extendido);
        assertEquals("2026-12-18T09:18", base.retenciones.get("1|15C").retencion().vence().toString());
        assertMensaje("La reserva ya fue extendida", () -> carritos.extenderRetencion(ana, deAna));
    }

    @Test
    void pagarCarritoEmiteFacturaConDetalleYCreditoSobreElTotal() throws Exception {
        String carrito = familiaEnDosVuelos();
        CarritoDTO vista = carritos.consultar(ana, carrito);
        assertEquals(new BigDecimal("375.00"), vista.subtotal);
        assertTrue(vista.listoParaPagar);

        FacturaDTO factura = carritos.pagar(ana, carrito, FormaPago.CREDITO, 6, "USD", "familia-1");
        assertEquals(6, factura.detalle.size());
        assertEquals(List.of("100.00", "75.00", "10.00", "104.00", "78.00", "8.00"),
                factura.detalle.stream().map(l -> l.subtotal.toPlainString()).toList());
        DetalleFacturaDTO ninoPreferente = factura.detalle.get(4);
        assertEquals(new BigDecimal("20.00"), ninoPreferente.descuento);
        assertEquals(new BigDecimal("18.00"), ninoPreferente.recargo);
        assertEquals(new BigDecimal("375.00"), factura.subtotal);
        assertEquals(new BigDecimal("56.25"), factura.iva);
        assertEquals(new BigDecimal("431.25"), factura.total);
        assertTrue(factura.codigoReserva.matches("[A-HJ-NP-Z2-9]{6}"));
        assertEquals("15A", factura.asiento);
        assertNotNull(factura.qrPng);

        assertEquals(6, factura.boletos.size());
        List<BoletoDTO> infantes = factura.boletos.stream().filter(b -> b.esInfante).toList();
        assertEquals(2, infantes.size());
        assertTrue(infantes.stream().allMatch(b -> b.asiento == null && b.qrPng != null));

        CreditoResponseDTO credito = base.creditosPorFactura.get(factura.numeroFactura);
        assertEquals(new BigDecimal("431.25"), credito.monto);
        assertEquals(new BigDecimal("431.25"),
                credito.cuotas.stream().map((CuotaDTO c) -> c.capital).reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(6, factura.cuotas.size());

        assertEquals("PAGADO", base.carritos.get(carrito).estado());
        assertTrue(base.retenciones.isEmpty());
        assertTrue(base.vendidos.containsKey("2|2B"));
    }

    @Test
    void pagarCarritoEsIdempotente() throws Exception {
        String carrito = familiaEnDosVuelos();
        FacturaDTO primera = carritos.pagar(ana, carrito, FormaPago.CONTADO, 0, "USD", "familia-2");
        FacturaDTO repetida = carritos.pagar(ana, carrito, FormaPago.CONTADO, 0, "USD", "familia-2");
        assertEquals(primera.numeroFactura, repetida.numeroFactura);
        assertEquals(primera.codigoReserva, repetida.codigoReserva);
        assertEquals(1, base.compras.size());
        assertEquals(6, base.boletos.size());

        assertMensaje("Ya se realizó en otra compra",
                () -> carritos.pagar(ana, carrito, FormaPago.CREDITO, 6, "USD", "familia-2"));
        String otro = carritoConAdulto(ana, "Ana Torres", "1710034065");
        assertMensaje("Ya se realizó en otra compra",
                () -> carritos.pagar(ana, otro, FormaPago.CONTADO, 0, "USD", "familia-2"));
    }

    @Test
    void unPnrRepetidoSeVuelveAGenerar() throws Exception {
        Iterator<String> codigos = List.of("CND4QX", "CND4QX", "LMR8TZ").iterator();
        EmisionCompra.setGeneradorPnr(codigos::next);
        String deAna = carritoConAdulto(ana, "Ana Torres", "1710034065");
        carritos.asignarAsientos(ana, deAna, 1, List.of(asignar(1, "15C")));
        String deLuis = carritoConAdulto(luis, "Luis Mena", "0912345675");
        carritos.asignarAsientos(luis, deLuis, 1, List.of(asignar(1, "15D")));

        assertEquals("CND4QX", carritos.pagar(ana, deAna, FormaPago.CONTADO, 0, "USD", "a-1").codigoReserva);
        assertEquals("LMR8TZ", carritos.pagar(luis, deLuis, FormaPago.CONTADO, 0, "USD", "l-1").codigoReserva);
    }

    @Test
    void unAsientoVendidoNoSeRetieneYNoSeRetieneNingunoDelGrupo() throws Exception {
        base.vender(1, "15C");
        String carrito = carritos.crear(ana).idCarrito;
        carritos.agregarTramo(ana, carrito, 1);
        carritos.registrarPasajeros(ana, carrito, List.of(titular(), adulto("Luis Mena", "0912345675")));
        assertMensaje("Asiento ocupado: 15C",
                () -> carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "15B"), asignar(2, "15C"))));
        assertTrue(base.retenciones.isEmpty());
    }

    @Test
    void validaVuelosDelCarrito() throws Exception {
        String carrito = carritos.crear(ana).idCarrito;
        carritos.agregarTramo(ana, carrito, 2);
        assertMensaje("Los vuelos deben estar en orden de fecha", () -> carritos.agregarTramo(ana, carrito, 1));
        assertMensaje("El vuelo ya está en el carrito", () -> carritos.agregarTramo(ana, carrito, 2));
        for (int i = 0; i < 3; i++) {
            carritos.agregarTramo(ana, carrito, 11 + i);
        }
        assertMensaje("El carrito admite hasta 4 vuelos", () -> carritos.agregarTramo(ana, carrito, 14));
        CarritoDTO sinUno = carritos.quitarTramo(ana, carrito, 11);
        assertEquals(List.of(2, 12, 13), sinUno.tramos.stream().map(t -> t.vuelo.idVuelo).toList());
        assertEquals(List.of(1, 2, 3), sinUno.tramos.stream().map(t -> t.orden).toList());
        assertMensaje("El vuelo no está en el carrito", () -> carritos.quitarTramo(ana, carrito, 11));
    }

    @Test
    void validaPasajerosDelCarrito() throws Exception {
        String carrito = carritos.crear(ana).idCarrito;
        assertMensaje("Agregue un vuelo al carrito", () -> carritos.registrarPasajeros(ana, carrito, List.of(titular())));
        carritos.agregarTramo(ana, carrito, 1);

        List<PasajeroDTO> diez = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            diez.add(pasajero("Pasajero " + i, "PASAPORTE", "EC100000" + i, "1980-01-01", null));
        }
        assertMensaje("El carrito admite hasta 9 pasajeros", () -> carritos.registrarPasajeros(ana, carrito, diez));
        assertMensaje("Debe viajar al menos un adulto", () -> carritos.registrarPasajeros(ana, carrito,
                List.of(pasajero("Mateo Torres", "CEDULA", "1750987651", "2018-03-01", null))));
        assertMensaje("Cada infante debe viajar con un adulto distinto", () -> carritos.registrarPasajeros(ana, carrito,
                List.of(titular(), pasajero("Emilia", "CEDULA", "1751234566", "2026-03-01", 1),
                        pasajero("Bruno", "PASAPORTE", "EC2000001", "2026-01-10", 1))));
        assertMensaje("Cada infante debe viajar con un adulto distinto", () -> carritos.registrarPasajeros(ana, carrito,
                List.of(titular(), pasajero("Emilia", "CEDULA", "1751234566", "2026-03-01", null))));
        assertMensaje("El documento ya está en el carrito", () -> carritos.registrarPasajeros(ana, carrito,
                List.of(titular(), adulto("Otra persona", "1710034065"))));
        assertMensaje("Pasaporte no válido", () -> carritos.registrarPasajeros(ana, carrito,
                List.of(titular(), pasajero("Viajero", "PASAPORTE", "EC-12", "1980-01-01", null))));

        CarritoDTO registrado = carritos.registrarPasajeros(ana, carrito, List.of(titular(),
                pasajero("Mateo Torres", "CEDULA", "1750987651", "2018-03-01", null),
                pasajero("Emilia Torres", "CEDULA", "1751234566", "2026-03-01", 1)));
        assertEquals(List.of("ADULTO", "NINO", "INFANTE"), registrado.pasajeros.stream().map(p -> p.tipoPasajero).toList());
        assertEquals("1710034065", registrado.pasajeros.get(0).numeroDocumento);
        assertEquals(2, registrado.asientosNecesarios);
    }

    @Test
    void validaAsientosDelCarrito() throws Exception {
        String carrito = carritos.crear(ana).idCarrito;
        carritos.agregarTramo(ana, carrito, 1);
        carritos.registrarPasajeros(ana, carrito, List.of(titular(),
                pasajero("Mateo Torres", "CEDULA", "1750987651", "2018-03-01", null),
                pasajero("Emilia Torres", "CEDULA", "1751234566", "2026-03-01", 1)));
        assertMensaje("Asigne un asiento a cada pasajero",
                () -> carritos.pagar(ana, carrito, FormaPago.CONTADO, 0, "USD", "sin-asientos"));
        assertMensaje("Asigne un asiento a cada pasajero",
                () -> carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "15A"))));
        assertMensaje("Asigne un asiento a cada pasajero",
                () -> carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "15A"), asignar(3, "15B"))));
        assertMensaje("Un niño o un adulto con infante no puede ir en la salida de emergencia",
                () -> carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "15A"), asignar(2, "12B"))));
        assertMensaje("Un niño o un adulto con infante no puede ir en la salida de emergencia",
                () -> carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "13A"), asignar(2, "15B"))));
        assertMensaje("Asiento no válido para este vuelo",
                () -> carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "31A"), asignar(2, "15B"))));
        assertMensaje("El vuelo no está en el carrito",
                () -> carritos.asignarAsientos(ana, carrito, 2, List.of(asignar(1, "15A"), asignar(2, "15B"))));

        CarritoDTO sugerido = carritos.asignarAsientos(ana, carrito, 1,
                carritos.sugerirAsientos(ana, carrito, 1, false).asignaciones);
        assertTrue(sugerido.listoParaPagar);
        assertEquals("MIO", carritos.listarAsientos(ana, carrito, 1).asientos.stream()
                .filter(a -> a.codigo.equals(sugerido.tramos.get(0).asignaciones.get(0).codigoAsiento))
                .findFirst().orElseThrow().estado);
    }

    @Test
    void otroClienteNoVeElCarrito() throws Exception {
        String carrito = carritos.crear(ana).idCarrito;
        assertMensaje("Carrito no disponible", () -> carritos.consultar(luis, carrito));
        assertMensaje("Carrito no disponible", () -> carritos.agregarTramo(luis, carrito, 1));
    }

    @Test
    void otraSesionConfirmaElQrYElCompradorRecibeUnaSolaFactura() throws Exception {
        String id = carritoConAdulto(ana, "Ana Torres", "1710034065");
        carritos.asignarAsientos(ana, id, 1, List.of(asignar(1, "15C")));
        PagoQrResponseDTO generado = new PagoQrResponseDTO();
        carritos.generarPagoQr(ana, id, "USD", generado);
        var imagen = ImageIO.read(new ByteArrayInputStream(generado.qrPng));
        var qr = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen)));
        assertEquals(generado.codigo, new MultiFormatReader().decode(qr).getText());
        assertEquals("PENDIENTE", generado.estadoQr);
        assertEquals(new BigDecimal("115.00"), generado.total);
        assertTrue(base.compras.isEmpty());

        PagoQrResponseDTO lectura = new PagoQrResponseDTO();
        carritos.leerPagoQr(luis, generado.codigo, lectura);
        assertEquals(generado.total, lectura.total);
        assertNull(lectura.factura);
        assertMensaje("Carrito no disponible", () -> carritos.consultarPagoQr(luis, id, new PagoQrResponseDTO()));

        PagoQrResponseDTO confirmado = new PagoQrResponseDTO();
        carritos.confirmarPagoQr(luis, generado.codigo, confirmado);
        carritos.confirmarPagoQr(luis, generado.codigo, new PagoQrResponseDTO());
        assertEquals("PAGADO", confirmado.estadoQr);
        assertNull(confirmado.factura);
        assertEquals(1, base.compras.size());

        PagoQrResponseDTO consulta = new PagoQrResponseDTO();
        carritos.consultarPagoQr(ana, id, consulta);
        assertEquals("PAGADO", consulta.estadoQr);
        assertEquals(generado.total, consulta.factura.total);
        assertEquals("CONTADO", consulta.factura.formaPago);
    }

    @Test
    void unQrConTotalModificadoOVencidoNoEmiteBoletos() throws Exception {
        String id = carritoConAdulto(ana, "Ana Torres", "1710034065");
        carritos.asignarAsientos(ana, id, 1, List.of(asignar(1, "15C")));
        PagoQrResponseDTO generado = new PagoQrResponseDTO();
        carritos.generarPagoQr(ana, id, "USD", generado);
        carritos.asignarAsientos(ana, id, 1, List.of(asignar(1, "2A")));
        assertMensaje("El total de la reserva cambió. Genere otro código QR",
                () -> carritos.confirmarPagoQr(luis, generado.codigo, new PagoQrResponseDTO()));
        PagoQrResponseDTO actualizado = new PagoQrResponseDTO();
        carritos.generarPagoQr(ana, id, "USD", actualizado);
        assertNotEquals(generado.codigo, actualizado.codigo);
        reloj.avanzar(Duration.ofMinutes(11));
        assertMensaje(VENCIDO, () -> carritos.confirmarPagoQr(luis, actualizado.codigo, new PagoQrResponseDTO()));
        assertTrue(base.compras.isEmpty());
    }

    private static class PagosQrEnMemoria extends PagoQrRepository {
        private final Map<String, Solicitud> solicitudes = new HashMap<>();

        @Override
        public Solicitud porCodigo(Connection conexion, String codigo) {
            return solicitudes.values().stream().filter(p -> p.codigo().equals(codigo)).findFirst().orElse(null);
        }

        @Override
        public Solicitud porCarrito(Connection conexion, String id) {
            return solicitudes.get(id);
        }

        @Override
        public void guardar(Connection conexion, Solicitud pago, boolean nuevo) {
            solicitudes.put(pago.idCarrito(), pago);
        }

        @Override
        public void marcarPagado(Connection conexion, Solicitud p) {
            solicitudes.put(p.idCarrito(), new Solicitud(p.idCarrito(), p.cliente(), p.codigo(), p.total(), p.moneda(),
                    p.vence(), true));
        }
    }

    private String familiaEnDosVuelos() throws Exception {
        String carrito = carritos.crear(ana).idCarrito;
        carritos.agregarTramo(ana, carrito, 1);
        carritos.agregarTramo(ana, carrito, 2);
        carritos.registrarPasajeros(ana, carrito, List.of(titular(),
                pasajero("Mateo Torres", "CEDULA", "1750987651", "2018-03-01", null),
                pasajero("Emilia Torres", "CEDULA", "1751234566", "2026-03-01", 1)));
        carritos.asignarAsientos(ana, carrito, 1, List.of(asignar(1, "15A"), asignar(2, "15B")));
        carritos.asignarAsientos(ana, carrito, 2, List.of(asignar(1, "2A"), asignar(2, "2B")));
        return carrito;
    }

    private String carritoConAdulto(String token, String nombres, String cedula) throws Exception {
        String carrito = carritos.crear(token).idCarrito;
        carritos.agregarTramo(token, carrito, 1);
        carritos.registrarPasajeros(token, carrito, List.of(adulto(nombres, cedula)));
        return carrito;
    }

    private String intentar(String token, String carrito, String asiento) {
        try {
            carritos.asignarAsientos(token, carrito, 1, List.of(asignar(1, asiento)));
            return "OK";
        } catch (ErrorNegocio e) {
            return e.getMessage();
        } catch (Exception e) {
            return e.toString();
        }
    }

    private static PasajeroDTO titular() {
        PasajeroDTO titular = new PasajeroDTO();
        titular.esTitular = true;
        return titular;
    }

    private static PasajeroDTO adulto(String nombres, String cedula) {
        return pasajero(nombres, "CEDULA", cedula, "1985-01-01", null);
    }

    private static PasajeroDTO pasajero(String nombres, String tipo, String documento, String nacimiento,
            Integer acompanante) {
        PasajeroDTO pasajero = new PasajeroDTO();
        pasajero.nombres = nombres;
        pasajero.tipoDocumento = tipo;
        pasajero.numeroDocumento = documento;
        pasajero.fechaNacimiento = nacimiento;
        pasajero.acompanante = acompanante;
        return pasajero;
    }

    private static AsignacionAsientoDTO asignar(int numero, String asiento) {
        AsignacionAsientoDTO asignacion = new AsignacionAsientoDTO();
        asignacion.numeroPasajero = numero;
        asignacion.codigoAsiento = asiento;
        return asignacion;
    }

    private static void assertMensaje(String mensaje, Executable accion) {
        assertEquals(mensaje, assertThrows(ErrorNegocio.class, accion).getMessage());
    }
}
