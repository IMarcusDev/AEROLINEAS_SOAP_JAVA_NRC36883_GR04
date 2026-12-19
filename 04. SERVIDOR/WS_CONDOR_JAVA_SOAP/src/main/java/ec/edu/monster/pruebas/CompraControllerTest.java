package ec.edu.monster.pruebas;

import ec.edu.monster.config.ProveedorConexion;
import ec.edu.monster.controladores.CarritoController;
import ec.edu.monster.controladores.CompraController;
import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.dto.AsignacionAsientoDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.dto.PasajeroDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.repositorios.CompraImplRepository;
import ec.edu.monster.modelos.repositorios.CreditoImplRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// revisado y aprobado por Marcos Escobar
// comprarBoleto sigue igual para la web: un asiento, sin recargo preferente, idempotente y ahora con PNR.
class CompraControllerTest {
    private final BaseEnMemoria base = new BaseEnMemoria();
    private final RelojPrueba reloj = new RelojPrueba(LocalDateTime.of(2026, 12, 18, 9, 0));
    private String ana;
    private String luis;

    @BeforeEach
    void preparar() {
        CompraController.setRepositorios(base, base, BaseEnMemoria.conexiones(), reloj);
        base.agregarCliente(1, "Ana Torres", "1710034065", LocalDate.of(1990, 5, 14));
        base.agregarCliente(2, "Luis Mena", "0912345675", null);
        ana = TokenService.crear(new Usuario(1, "ana", "x", "CLIENTE"));
        luis = TokenService.crear(new Usuario(2, "luis", "x", "CLIENTE"));
        base.agregarVuelo(1, "CO102", "UIO", "GYE", "100.00", LocalDateTime.of(2026, 12, 20, 8, 0), BaseEnMemoria.A320);
    }

    @AfterEach
    void restaurar() {
        CompraController.setRepositorios(new CompraImplRepository(), new CreditoImplRepository(),
                ProveedorConexion.baseDeDatos(), Clock.system(Validaciones.ZONA));
    }

    @Test
    void facturaDeUnAsientoPreferenteSinRecargo() throws Exception {
        FacturaDTO factura = CompraController.comprar(ana, 1, "2a", FormaPago.CONTADO, 0, "", "web-1");
        assertEquals("2A", factura.asiento);
        assertEquals(new BigDecimal("100.00"), factura.subtotal);
        assertEquals(new BigDecimal("15.00"), factura.iva);
        assertEquals(new BigDecimal("115.00"), factura.total);
        assertEquals("USD", factura.monedaReferencia);
        assertEquals(1, factura.detalle.size());
        assertEquals(new BigDecimal("0.00"), factura.detalle.get(0).recargo);
        assertTrue(factura.codigoReserva.matches("[A-HJ-NP-Z2-9]{6}"));
        assertNotNull(factura.qrPng);
        assertEquals("web-1", base.boletos.get(factura.idBoleto).clave());
    }

    @Test
    void laMismaClaveDevuelveLaMismaFacturaYOtraSolicitudSeRechaza() throws Exception {
        FacturaDTO primera = CompraController.comprar(ana, 1, "15A", FormaPago.CREDITO, 6, "USD", "web-2");
        FacturaDTO repetida = CompraController.comprar(ana, 1, "15A", FormaPago.CREDITO, 6, "USD", "web-2");
        assertEquals(primera.numeroFactura, repetida.numeroFactura);
        assertEquals(1, base.compras.size());
        assertEquals(new BigDecimal("115.00"), base.creditosPorFactura.get(primera.numeroFactura).monto);

        ErrorNegocio error = assertThrows(ErrorNegocio.class,
                () -> CompraController.comprar(ana, 1, "15B", FormaPago.CREDITO, 6, "USD", "web-2"));
        assertEquals("Ya se realizó en otra compra", error.getMessage());
    }

    @Test
    void unAsientoVendidoORetenidoEstaOcupado() throws Exception {
        CompraController.comprar(ana, 1, "15A", FormaPago.CONTADO, 0, "USD", "web-3");
        ErrorNegocio vendido = assertThrows(ErrorNegocio.class,
                () -> CompraController.comprar(luis, 1, "15A", FormaPago.CONTADO, 0, "USD", "web-4"));
        assertEquals("Asiento ocupado", vendido.getMessage());

        CarritoController carritos = new CarritoController(base, base, base, BaseEnMemoria.conexiones(), reloj);
        String carrito = carritos.crear(ana).idCarrito;
        carritos.agregarTramo(ana, carrito, 1);
        PasajeroDTO titular = new PasajeroDTO();
        titular.esTitular = true;
        carritos.registrarPasajeros(ana, carrito, List.of(titular));
        AsignacionAsientoDTO asignacion = new AsignacionAsientoDTO();
        asignacion.numeroPasajero = 1;
        asignacion.codigoAsiento = "16C";
        carritos.asignarAsientos(ana, carrito, 1, List.of(asignacion));

        ErrorNegocio retenido = assertThrows(ErrorNegocio.class,
                () -> CompraController.comprar(luis, 1, "16C", FormaPago.CONTADO, 0, "USD", "web-5"));
        assertEquals("Asiento ocupado", retenido.getMessage());
    }

    @Test
    void consultaLaCompraPorSuPnr() throws Exception {
        FacturaDTO factura = CompraController.comprar(ana, 1, "15A", FormaPago.CONTADO, 0, "USD", "web-6");
        FacturaDTO porPnr = CompraController.consultarCompra(ana, factura.codigoReserva.toLowerCase());
        assertEquals(factura.numeroFactura, porPnr.numeroFactura);
        assertEquals(1, porPnr.boletos.size());
        assertEquals("Reserva no registrada",
                assertThrows(ErrorNegocio.class, () -> CompraController.consultarCompra(luis, factura.codigoReserva))
                        .getMessage());
        assertEquals("Código de reserva no válido",
                assertThrows(ErrorNegocio.class, () -> CompraController.consultarCompra(ana, "OO0011")).getMessage());
    }
}
