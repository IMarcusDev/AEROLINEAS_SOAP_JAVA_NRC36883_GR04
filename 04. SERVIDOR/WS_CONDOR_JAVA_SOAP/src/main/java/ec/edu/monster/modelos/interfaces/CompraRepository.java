package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.BoletoPorEmitir;
import ec.edu.monster.modelos.data.CompraRegistrada;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

// revisado y aprobado por Marcos Escobar
public interface CompraRepository {
    void bloquearCliente(Connection conexion, int cliente) throws SQLException;

    // Compra hecha con esa clave de idempotencia; null si no existe.
    CompraRegistrada buscarPorClave(Connection conexion, int cliente, String clave) throws SQLException;

    // Bloquea el vuelo y el asiento de comprarBoleto, rechaza un asiento vendido o retenido y devuelve el valor.
    BigDecimal bloquearVueloYAsiento(Connection conexion, int vuelo, String asiento, LocalDateTime ahora)
            throws SQLException;

    // Datos del cliente como pasajero titular: nombres, cédula y fecha de nacimiento.
    PasajeroCarrito titular(Connection conexion, int cliente) throws SQLException;

    long guardarCompra(Connection conexion, String codigoReserva, int cliente, String idCarrito, String clave,
            LocalDateTime fecha) throws SQLException;

    long guardarPasajero(Connection conexion, long idCompra, PasajeroCarrito pasajero, Long idAcompanante)
            throws SQLException;

    long guardarBoleto(Connection conexion, int cliente, long idCompra, long idPasajero, String tipoPasajero,
            BoletoPorEmitir boleto, String qr, String clave, LocalDateTime fecha) throws SQLException;

    long guardarFactura(Connection conexion, long idCompra, long idBoleto, FacturaDTO factura, LocalDateTime fecha)
            throws SQLException;

    void guardarDetalle(Connection conexion, long numeroFactura, List<DetalleFacturaDTO> lineas) throws SQLException;

    // Factura con su detalle y sus boletos.
    FacturaDTO consultarFactura(Connection conexion, int cliente, long numero) throws SQLException;

    long buscarFacturaPorReserva(Connection conexion, int cliente, String codigoReserva) throws SQLException;

    List<FacturaDTO> listarCompras(Connection conexion, int cliente) throws SQLException;

    BoletoDTO consultarBoleto(Connection conexion, String qr) throws SQLException;
}
