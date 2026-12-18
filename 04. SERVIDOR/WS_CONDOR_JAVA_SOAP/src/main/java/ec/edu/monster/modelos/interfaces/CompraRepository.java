package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.SolicitudCompra;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface CompraRepository {
    void bloquearCliente(Connection conexion, int cliente) throws SQLException;

    FacturaDTO buscarPorClave(Connection conexion, int cliente, String clave) throws SQLException;

    BigDecimal bloquearVueloYAsiento(Connection conexion, int vuelo, String asiento, LocalDateTime ahora)
            throws SQLException;

    long guardarBoleto(Connection conexion, SolicitudCompra solicitud, String qr, LocalDateTime fecha)
            throws SQLException;

    long guardarFactura(Connection conexion, FacturaDTO factura, LocalDateTime fecha) throws SQLException;

    FacturaDTO consultarFactura(Connection conexion, int cliente, long numero) throws SQLException;

    List<FacturaDTO> listarCompras(Connection conexion, int cliente) throws SQLException;

    BoletoDTO consultarBoleto(String qr) throws SQLException;
}
