package ec.edu.monster.modelos.repositorios;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class PagoQrRepository {
    public record Solicitud(String idCarrito, int cliente, String codigo, BigDecimal total, String moneda,
                            LocalDateTime vence, boolean pagado) { }

    public Solicitud porCodigo(Connection conexion, String codigo) throws SQLException {
        return buscar(conexion, "p.CODIGO", codigo);
    }

    public Solicitud porCarrito(Connection conexion, String carrito) throws SQLException {
        return buscar(conexion, "p.ID_CARRITO", carrito);
    }

    private Solicitud buscar(Connection conexion, String campo, String valor) throws SQLException {
        String sql = """
                SELECT p.*, c.ID_CLIENTE FROM PAGOS_QR p
                JOIN CARRITOS c ON c.ID_CARRITO = p.ID_CARRITO
                WHERE
                """ + campo + " = ?";
        try (var consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, valor);
            try (var fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    return null;
                }
                return new Solicitud(fila.getString("ID_CARRITO"), fila.getInt("ID_CLIENTE"), fila.getString("CODIGO"),
                        fila.getBigDecimal("TOTAL"), fila.getString("MONEDA"),
                        fila.getObject("VENCE", LocalDateTime.class), fila.getBoolean("PAGADO"));
            }
        }
    }

    public void guardar(Connection conexion, Solicitud pago, boolean nuevo) throws SQLException {
        String sql = nuevo
                ? "INSERT INTO PAGOS_QR (CODIGO, TOTAL, MONEDA, VENCE, ID_CARRITO) VALUES (?, ?, ?, ?, ?)"
                : "UPDATE PAGOS_QR SET CODIGO = ?, TOTAL = ?, MONEDA = ?, VENCE = ? WHERE ID_CARRITO = ?";
        try (var consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, pago.codigo());
            consulta.setBigDecimal(2, pago.total());
            consulta.setString(3, pago.moneda());
            consulta.setObject(4, pago.vence());
            consulta.setString(5, pago.idCarrito());
            consulta.executeUpdate();
        }
    }

    public void marcarPagado(Connection conexion, Solicitud pago) throws SQLException {
        try (var consulta = conexion.prepareStatement("UPDATE PAGOS_QR SET PAGADO = TRUE WHERE CODIGO = ?")) {
            consulta.setString(1, pago.codigo());
            consulta.executeUpdate();
        }
    }
}
