package ec.edu.monster.controladores;

import com.google.zxing.WriterException;
import ec.edu.monster.config.ProveedorConexion;
import ec.edu.monster.modelos.data.BoletoPorEmitir;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.servicios.CodigoQrService;
import ec.edu.monster.servicios.CodigoReservaService;
import ec.edu.monster.servicios.ConversionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TarifaService;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
// Emisión común de comprarBoleto y pagarCarrito: compra con PNR, pasajeros, un boleto por pasajero y
// tramo, factura con una línea por boleto y, a crédito, la tabla de amortización sobre el total con IVA.
public final class EmisionCompra {
    static final int INTENTOS_PNR = 5;
    private static Supplier<String> generadorPnr = CodigoReservaService::generar;

    private EmisionCompra() {
    }

    // revisado y aprobado por Marcos Escobar
    // Solo para pruebas: permite forzar un PNR repetido.
    public static void setGeneradorPnr(Supplier<String> generador) {
        generadorPnr = generador == null ? CodigoReservaService::generar : generador;
    }

    // revisado y aprobado por Marcos Escobar
    // claveEnBoleto: comprarBoleto guarda la clave del cliente también en su único boleto, como antes;
    // en el carrito cada boleto lleva un UUID propio porque BOLETOS mantiene UNIQUE (cliente, clave).
    static long emitir(Connection conexion, CompraRepository compras, CreditoRepository creditos, int cliente,
            String idCarrito, String clave, boolean claveEnBoleto, List<PasajeroCarrito> pasajeros,
            List<BoletoPorEmitir> boletos, FormaPago formaPago, int plazo, String moneda, BigDecimal tasa,
            LocalDateTime ahora) throws SQLException {
        long idCompra = guardarCompra(conexion, compras, cliente, idCarrito, clave, ahora);

        Map<Integer, Long> idPasajeros = new HashMap<>();
        Map<Integer, String> tipos = new HashMap<>();
        for (PasajeroCarrito pasajero : pasajeros) {
            if (pasajero.acompanante() == null) {
                idPasajeros.put(pasajero.numero(), compras.guardarPasajero(conexion, idCompra, pasajero, null));
            }
            tipos.put(pasajero.numero(), pasajero.tipoPasajero());
        }
        for (PasajeroCarrito pasajero : pasajeros) {
            if (pasajero.acompanante() != null) {
                idPasajeros.put(pasajero.numero(), compras.guardarPasajero(conexion, idCompra, pasajero,
                        idPasajeros.get(pasajero.acompanante())));
            }
        }

        List<DetalleFacturaDTO> lineas = new ArrayList<>();
        long principal = 0;
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
        for (BoletoPorEmitir boleto : boletos) {
            String claveBoleto = claveEnBoleto ? clave : UUID.randomUUID().toString();
            long idBoleto;
            try {
                idBoleto = compras.guardarBoleto(conexion, cliente, idCompra, idPasajeros.get(boleto.numeroPasajero()),
                        tipos.get(boleto.numeroPasajero()), boleto, CodigoQrService.crear(), claveBoleto, ahora);
            } catch (SQLException e) {
                if (e.getErrorCode() == 1062 && boleto.asiento() != null) {
                    throw new ErrorNegocio("Asiento ocupado: " + boleto.asiento());
                }
                throw e;
            }
            if (principal == 0 && boleto.asiento() != null) {
                principal = idBoleto;
            }
            boleto.precio().idBoleto = idBoleto;
            boleto.precio().linea = lineas.size() + 1;
            lineas.add(boleto.precio());
            subtotal = subtotal.add(boleto.precio().subtotal);
        }

        FacturaDTO factura = new FacturaDTO();
        factura.subtotal = subtotal;
        factura.iva = TarifaService.iva(subtotal);
        factura.total = subtotal.add(factura.iva);
        factura.formaPago = formaPago.name();
        factura.monedaReferencia = moneda;
        factura.tasa = tasa;
        factura.totalReferencia = ConversionService.convertir(factura.total, tasa, moneda);
        long numero = compras.guardarFactura(conexion, idCompra, principal, factura, ahora);
        compras.guardarDetalle(conexion, numero, lineas);

        if (formaPago == FormaPago.CREDITO) {
            CreditoResponseDTO credito = CreditoController.simular(factura.total, plazo, ahora.toLocalDate());
            creditos.guardar(conexion, numero, credito);
        }
        return numero;
    }

    // revisado y aprobado por Marcos Escobar
    // El PNR se genera al azar; si choca con el UNIQUE se intenta con otro, hasta cinco veces.
    private static long guardarCompra(Connection conexion, CompraRepository compras, int cliente, String idCarrito,
            String clave, LocalDateTime ahora) throws SQLException {
        for (int intento = 1; ; intento++) {
            try {
                return compras.guardarCompra(conexion, generadorPnr.get(), cliente, idCarrito, clave, ahora);
            } catch (SQLException e) {
                boolean repetido = e.getErrorCode() == 1062 && String.valueOf(e.getMessage()).contains("CODIGO_RESERVA");
                if (!repetido || intento == INTENTOS_PNR) {
                    throw e;
                }
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    static FacturaDTO consultar(Connection conexion, CompraRepository compras, CreditoRepository creditos, int cliente,
            long numero) throws SQLException {
        FacturaDTO factura = compras.consultarFactura(conexion, cliente, numero);
        if (factura.idCredito > 0) {
            factura.cuotas = creditos.listarCuotas(conexion, factura.idCredito);
        }
        return factura;
    }

    // revisado y aprobado por Marcos Escobar
    static FacturaDTO consultar(ProveedorConexion conexiones, CompraRepository compras, CreditoRepository creditos,
            int cliente, long numero) throws SQLException {
        try (Connection conexion = conexiones.abrir()) {
            return consultar(conexion, compras, creditos, cliente, numero);
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Agrega la imagen QR del boleto principal y de cada boleto de la compra.
    static FacturaDTO conQr(FacturaDTO factura) throws WriterException, IOException {
        factura.qrPng = CodigoQrService.generarPng(factura.codigoQr);
        for (BoletoDTO boleto : factura.boletos) {
            boleto.qrPng = CodigoQrService.generarPng(boleto.codigoQr);
        }
        return factura;
    }

    // revisado y aprobado por Marcos Escobar
    // Interbloqueo (1213) o transacción serializable rechazada (40001): la operación se puede repetir.
    static boolean sePuedeRepetir(Exception e) {
        return e instanceof SQLException sql && (sql.getErrorCode() == 1213 || "40001".equals(sql.getSQLState()));
    }
}
