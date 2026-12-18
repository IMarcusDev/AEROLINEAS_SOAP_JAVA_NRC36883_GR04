package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.CuotaDTO;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CreditoImplRepository implements CreditoRepository {
    @Override
    public long guardar(Connection conexion, long factura, CreditoResponseDTO credito) throws SQLException {
        String sql = """
            INSERT INTO CREDITOS (NUMERO_FACTURA, MONTO, TASA_ANUAL, PLAZO_MESES, VALOR_CUOTA)
            VALUES (?, ?, ?, ?, ?)
            """;
        long idCredito;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setLong(1, factura);
            consulta.setBigDecimal(2, credito.monto);
            consulta.setBigDecimal(3, credito.tasaAnual);
            consulta.setInt(4, credito.plazoMeses);
            consulta.setBigDecimal(5, credito.valorCuota);
            consulta.executeUpdate();
            try (ResultSet clave = consulta.getGeneratedKeys()) {
                if (!clave.next()) {
                    throw new SQLException("No se obtuvo el identificador del crédito");
                }
                idCredito = clave.getLong(1);
            }
        }

        sql = """
            INSERT INTO CUOTAS_AMORTIZACION (ID_CREDITO, NUMERO_CUOTA, FECHA_PAGO, CUOTA, INTERES, CAPITAL, SALDO)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (CuotaDTO cuota : credito.cuotas) {
                consulta.setLong(1, idCredito);
                consulta.setInt(2, cuota.numeroCuota);
                consulta.setObject(3, LocalDate.parse(cuota.fechaPago));
                consulta.setBigDecimal(4, cuota.cuota);
                consulta.setBigDecimal(5, cuota.interes);
                consulta.setBigDecimal(6, cuota.capital);
                consulta.setBigDecimal(7, cuota.saldo);
                consulta.addBatch();
            }
            consulta.executeBatch();
        }
        return idCredito;
    }

    @Override
    public CreditoResponseDTO consultar(long idCredito, int idCliente) throws SQLException {
        String sql = """
            SELECT c.MONTO, c.TASA_ANUAL, c.PLAZO_MESES, c.VALOR_CUOTA
            FROM CREDITOS c
            JOIN FACTURAS f ON f.NUMERO_FACTURA = c.NUMERO_FACTURA
            JOIN BOLETOS b ON b.ID_BOLETO = f.ID_BOLETO
            WHERE c.ID_CREDITO = ? AND b.ID_CLIENTE = ?
            """;
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, idCredito);
            consulta.setInt(2, idCliente);
            CreditoResponseDTO credito = new CreditoResponseDTO();
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Crédito no disponible");
                }
                credito.idCredito = idCredito;
                credito.monto = fila.getBigDecimal("MONTO");
                credito.tasaAnual = fila.getBigDecimal("TASA_ANUAL");
                credito.plazoMeses = fila.getInt("PLAZO_MESES");
                credito.valorCuota = fila.getBigDecimal("VALOR_CUOTA");
            }
            credito.cuotas = listarCuotas(conexion, idCredito);
            return credito;
        }
    }

    @Override
    public List<CuotaDTO> listarCuotas(Connection conexion, long idCredito) throws SQLException {
        List<CuotaDTO> cuotas = new ArrayList<>();
        String sql = "SELECT * FROM CUOTAS_AMORTIZACION WHERE ID_CREDITO = ? ORDER BY NUMERO_CUOTA";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, idCredito);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    CuotaDTO cuota = new CuotaDTO();
                    cuota.numeroCuota = filas.getInt("NUMERO_CUOTA");
                    cuota.fechaPago = filas.getObject("FECHA_PAGO", LocalDate.class).toString();
                    cuota.cuota = filas.getBigDecimal("CUOTA");
                    cuota.interes = filas.getBigDecimal("INTERES");
                    cuota.capital = filas.getBigDecimal("CAPITAL");
                    cuota.saldo = filas.getBigDecimal("SALDO");
                    cuotas.add(cuota);
                }
            }
        }
        return cuotas;
    }
}
