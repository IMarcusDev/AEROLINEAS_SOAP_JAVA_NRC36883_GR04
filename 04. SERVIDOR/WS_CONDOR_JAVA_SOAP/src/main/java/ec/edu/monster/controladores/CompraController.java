package ec.edu.monster.controladores;

import com.google.zxing.WriterException;
import ec.edu.monster.config.DBConfig;
import ec.edu.monster.config.Parametros;
import ec.edu.monster.modelos.data.SolicitudCompra;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.modelos.repositorios.CompraImplRepository;
import ec.edu.monster.modelos.repositorios.CreditoImplRepository;
import ec.edu.monster.servicios.CodigoQrService;
import ec.edu.monster.servicios.ConversionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

public final class CompraController {
    private static final CompraRepository COMPRAS = new CompraImplRepository();
    private static final CreditoRepository CREDITOS = new CreditoImplRepository();

    private CompraController() {
    }

    public static FacturaDTO comprar(String token, int idVuelo, String asiento, FormaPago formaPago,
            int plazo, String moneda, String clave) throws SQLException, IOException, InterruptedException, WriterException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        asiento = Validaciones.texto(asiento, 5, "Asiento").toUpperCase(Locale.ROOT);
        moneda = moneda == null || moneda.isBlank() ? "USD" : ConversionService.moneda(moneda);

        if (formaPago == null) {
            throw new ErrorNegocio("Forma de pago no válida");
        }
        if (clave == null || !clave.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new ErrorNegocio("Clave no válida");
        }
        if (formaPago == FormaPago.CONTADO) {
            plazo = 0;
        }
        SolicitudCompra solicitud = new SolicitudCompra(cliente, idVuelo, asiento, formaPago, plazo, moneda, clave);

        FacturaDTO factura;
        try (Connection conexion = DBConfig.getInstancia().abrirConexion()) {
            factura = COMPRAS.buscarPorClave(conexion, cliente, clave);
            if (factura != null) {
                validarReintento(factura, solicitud);
                cargarCuotas(conexion, factura);
            }
        }
        if (factura == null) {
            if (formaPago == FormaPago.CREDITO) {
                CreditoController.validarPlazo(plazo);
            }
            BigDecimal tasa = ConversionService.tasa(moneda);
            factura = comprarEnTransaccion(solicitud, tasa);
        }
        factura.qrPng = CodigoQrService.generarPng(factura.codigoQr);
        return factura;
    }

    private static FacturaDTO comprarEnTransaccion(SolicitudCompra solicitud, BigDecimal tasa) throws SQLException {
        try (Connection conexion = DBConfig.getInstancia().abrirConexion()) {
            conexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conexion.setAutoCommit(false);
            try {
                COMPRAS.bloquearCliente(conexion, solicitud.idCliente());
                FacturaDTO factura = COMPRAS.buscarPorClave(conexion, solicitud.idCliente(), solicitud.clave());
                if (factura == null) {
                    LocalDateTime ahora = LocalDateTime.now(Validaciones.ZONA);
                    factura = guardarCompra(conexion, solicitud, tasa, ahora);
                } else {
                    validarReintento(factura, solicitud);
                }
                cargarCuotas(conexion, factura);
                conexion.commit();
                return factura;
            } catch (SQLException | RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                throw e;
            }
        }
    }

    private static FacturaDTO guardarCompra(Connection conexion, SolicitudCompra solicitud, BigDecimal tasa,
            LocalDateTime ahora) throws SQLException {
        BigDecimal valor = COMPRAS.bloquearVueloYAsiento(conexion, solicitud.idVuelo(), solicitud.asiento(), ahora);
        FacturaDTO factura = new FacturaDTO();
        factura.subtotal = valor;
        factura.iva = valor.multiply(Parametros.IVA).setScale(2, RoundingMode.HALF_UP);
        factura.total = valor.add(factura.iva);
        factura.monedaReferencia = solicitud.moneda();
        factura.tasa = tasa;
        factura.totalReferencia = ConversionService.convertir(factura.total, tasa, solicitud.moneda());
        factura.formaPago = solicitud.formaPago().name();
        factura.codigoQr = CodigoQrService.crear();
        factura.idBoleto = COMPRAS.guardarBoleto(conexion, solicitud, factura.codigoQr, ahora);

        long numero = COMPRAS.guardarFactura(conexion, factura, ahora);
        if (solicitud.formaPago() == FormaPago.CREDITO) {
            CreditoResponseDTO credito = CreditoController.simular(factura.total, solicitud.plazoMeses(), ahora.toLocalDate());
            CREDITOS.guardar(conexion, numero, credito);
        }
        return COMPRAS.consultarFactura(conexion, solicitud.idCliente(), numero);
    }

    public static FacturaDTO consultarFactura(String token, long numero) throws SQLException, IOException, WriterException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        FacturaDTO factura;
        try (Connection conexion = DBConfig.getInstancia().abrirConexion()) {
            factura = COMPRAS.consultarFactura(conexion, cliente, numero);
            cargarCuotas(conexion, factura);
        }
        factura.qrPng = CodigoQrService.generarPng(factura.codigoQr);
        return factura;
    }

    public static List<FacturaDTO> listarCompras(String token) throws SQLException {
        int cliente = TokenService.validarTipo(token, "CLIENTE").idUsuario();
        try (Connection conexion = DBConfig.getInstancia().abrirConexion()) {
            return COMPRAS.listarCompras(conexion, cliente);
        }
    }

    public static BoletoDTO consultarBoleto(String qr) throws SQLException {
        return COMPRAS.consultarBoleto(CodigoQrService.validar(qr));
    }

    private static void cargarCuotas(Connection conexion, FacturaDTO factura) throws SQLException {
        if (factura.idCredito > 0) {
            factura.cuotas = CREDITOS.listarCuotas(conexion, factura.idCredito);
        }
    }

    private static void validarReintento(FacturaDTO factura, SolicitudCompra solicitud) {
        if (factura.idVuelo != solicitud.idVuelo() || !factura.asiento.equals(solicitud.asiento())
                || !factura.formaPago.equals(solicitud.formaPago().name()) || factura.plazoMeses != solicitud.plazoMeses()
                || !factura.monedaReferencia.equals(solicitud.moneda())) {
            throw new ErrorNegocio("Ya se realizó en otra compra");
        }
    }
}
