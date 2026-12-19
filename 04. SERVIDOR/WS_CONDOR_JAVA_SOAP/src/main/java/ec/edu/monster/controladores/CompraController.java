package ec.edu.monster.controladores;

import com.google.zxing.WriterException;
import ec.edu.monster.config.ProveedorConexion;
import ec.edu.monster.modelos.data.BoletoPorEmitir;
import ec.edu.monster.modelos.data.CompraRegistrada;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.data.SolicitudCompra;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.modelos.repositorios.CompraImplRepository;
import ec.edu.monster.modelos.repositorios.CreditoImplRepository;
import ec.edu.monster.servicios.CodigoQrService;
import ec.edu.monster.servicios.CodigoReservaService;
import ec.edu.monster.servicios.ConversionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TarifaService;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

public final class CompraController {
    private static CompraRepository compras = new CompraImplRepository();
    private static CreditoRepository creditos = new CreditoImplRepository();
    private static ProveedorConexion conexiones = ProveedorConexion.baseDeDatos();
    private static Clock reloj = Clock.system(Validaciones.ZONA);

    private CompraController() {
    }

    // revisado y aprobado por Marcos Escobar
    // Para las pruebas, como en EurekaBank: repositorios en memoria y una conexión falsa.
    public static void setRepositorios(CompraRepository compra, CreditoRepository credito, ProveedorConexion proveedor,
            Clock nuevoReloj) {
        compras = compra;
        creditos = credito;
        conexiones = proveedor;
        reloj = nuevoReloj;
    }

    // revisado y aprobado por Marcos Escobar
    // Compra de un asiento para el cliente. Ahora registra la compra con PNR, el titular como pasajero y una
    // línea de factura. No cobra recargo por asiento preferente para coincidir con la vista previa de la web.
    public static FacturaDTO comprar(String token, int idVuelo, String asiento, FormaPago formaPago,
            int plazo, String moneda, String clave) throws SQLException, IOException, InterruptedException, WriterException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        asiento = Validaciones.texto(asiento, 5, "Asiento").toUpperCase(Locale.ROOT);
        moneda = moneda == null || moneda.isBlank() ? "USD" : ConversionService.moneda(moneda);

        if (formaPago == null) {
            throw new ErrorNegocio("Forma de pago no válida");
        }
        Validaciones.claveIdempotencia(clave);
        if (formaPago == FormaPago.CONTADO) {
            plazo = 0;
        }
        SolicitudCompra solicitud = new SolicitudCompra(cliente, idVuelo, asiento, formaPago, plazo, moneda, clave);

        FacturaDTO factura;
        try (Connection conexion = conexiones.abrir()) {
            factura = repetida(conexion, solicitud);
        }
        if (factura == null) {
            if (formaPago == FormaPago.CREDITO) {
                CreditoController.validarPlazo(plazo);
            }
            BigDecimal tasa = ConversionService.tasa(moneda);
            factura = comprarEnTransaccion(solicitud, tasa);
        }
        return EmisionCompra.conQr(factura);
    }

    // revisado y aprobado por Marcos Escobar
    private static FacturaDTO comprarEnTransaccion(SolicitudCompra solicitud, BigDecimal tasa) throws SQLException {
        for (int intento = 1; ; intento++) {
            try (Connection conexion = conexiones.abrir()) {
                conexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                conexion.setAutoCommit(false);
                try {
                    compras.bloquearCliente(conexion, solicitud.idCliente());
                    FacturaDTO factura = repetida(conexion, solicitud);
                    if (factura == null) {
                        factura = guardarCompra(conexion, solicitud, tasa);
                    }
                    conexion.commit();
                    return factura;
                } catch (SQLException | RuntimeException e) {
                    try {
                        conexion.rollback();
                    } catch (SQLException rollback) {
                        e.addSuppressed(rollback);
                    }
                    if (intento < 3 && EmisionCompra.sePuedeRepetir(e)) {
                        continue;
                    }
                    throw e;
                }
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    private static FacturaDTO guardarCompra(Connection conexion, SolicitudCompra solicitud, BigDecimal tasa)
            throws SQLException {
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        BigDecimal valor = compras.bloquearVueloYAsiento(conexion, solicitud.idVuelo(), solicitud.asiento(), ahora);
        PasajeroCarrito titular = compras.titular(conexion, solicitud.idCliente());
        BoletoPorEmitir boleto = new BoletoPorEmitir(titular.numero(), solicitud.idVuelo(), solicitud.asiento(),
                TarifaService.linea(valor, "ADULTO", null));
        long numero = EmisionCompra.emitir(conexion, compras, creditos, solicitud.idCliente(), null, solicitud.clave(),
                true, List.of(titular), List.of(boleto), solicitud.formaPago(), solicitud.plazoMeses(),
                solicitud.moneda(), tasa, ahora);
        return EmisionCompra.consultar(conexion, compras, creditos, solicitud.idCliente(), numero);
    }

    // revisado y aprobado por Marcos Escobar
    // Una clave ya usada devuelve la misma factura si la solicitud es igual; si no, se rechaza.
    private static FacturaDTO repetida(Connection conexion, SolicitudCompra solicitud) throws SQLException {
        CompraRegistrada registrada = compras.buscarPorClave(conexion, solicitud.idCliente(), solicitud.clave());
        if (registrada == null) {
            return null;
        }
        if (registrada.idCarrito() != null) {
            throw new ErrorNegocio("Ya se realizó en otra compra");
        }
        FacturaDTO factura = EmisionCompra.consultar(conexion, compras, creditos, solicitud.idCliente(),
                registrada.numeroFactura());
        if (factura.idVuelo != solicitud.idVuelo() || !solicitud.asiento().equals(factura.asiento)
                || !factura.formaPago.equals(solicitud.formaPago().name()) || factura.plazoMeses != solicitud.plazoMeses()
                || !factura.monedaReferencia.equals(solicitud.moneda())) {
            throw new ErrorNegocio("Ya se realizó en otra compra");
        }
        return factura;
    }

    // revisado y aprobado por Marcos Escobar
    public static FacturaDTO consultarFactura(String token, long numero) throws SQLException, IOException, WriterException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        return EmisionCompra.conQr(EmisionCompra.consultar(conexiones, compras, creditos, cliente, numero));
    }

    // revisado y aprobado por Marcos Escobar
    // Factura, detalle y boletos de una compra a partir de su PNR.
    public static FacturaDTO consultarCompra(String token, String codigoReserva)
            throws SQLException, IOException, WriterException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        String codigo = CodigoReservaService.validar(codigoReserva);
        try (Connection conexion = conexiones.abrir()) {
            long numero = compras.buscarFacturaPorReserva(conexion, cliente, codigo);
            return EmisionCompra.conQr(EmisionCompra.consultar(conexion, compras, creditos, cliente, numero));
        }
    }

    // revisado y aprobado por Marcos Escobar
    public static List<FacturaDTO> listarCompras(String token) throws SQLException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        try (Connection conexion = conexiones.abrir()) {
            return compras.listarCompras(conexion, cliente);
        }
    }

    // revisado y aprobado por Marcos Escobar
    public static BoletoDTO consultarBoleto(String qr) throws SQLException {
        String codigo = CodigoQrService.validar(qr);
        try (Connection conexion = conexiones.abrir()) {
            return compras.consultarBoleto(conexion, codigo);
        }
    }
}
