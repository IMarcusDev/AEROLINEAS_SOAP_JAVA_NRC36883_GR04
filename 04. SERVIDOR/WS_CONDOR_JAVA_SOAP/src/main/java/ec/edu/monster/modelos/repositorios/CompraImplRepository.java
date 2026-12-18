package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.SolicitudCompra;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CompraImplRepository implements CompraRepository {
    private static final String FACTURAS = """
        SELECT f.*, b.ID_VUELO, b.ASIENTO, b.CODIGO_QR, u.NOMBRES, u.CORREO,
               v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA,
               c.ID_CREDITO, c.PLAZO_MESES, c.VALOR_CUOTA
        FROM FACTURAS f
        JOIN BOLETOS b ON b.ID_BOLETO = f.ID_BOLETO
        JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO
        JOIN USUARIOS u ON u.ID_USUARIO = b.ID_CLIENTE
        LEFT JOIN CREDITOS c ON c.NUMERO_FACTURA = f.NUMERO_FACTURA
        WHERE b.ID_CLIENTE = ?
        """;

    @Override
    public void bloquearCliente(Connection conexion, int cliente) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT ID_USUARIO FROM USUARIOS WHERE ID_USUARIO = ? AND TIPO = 'CLIENTE' FOR UPDATE")) {
            consulta.setInt(1, cliente);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Cliente no registrado");
                }
            }
        }
    }

    @Override
    public FacturaDTO buscarPorClave(Connection conexion, int cliente, String clave) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(FACTURAS + " AND b.CLAVE_IDEMPOTENCIA = ?")) {
            consulta.setInt(1, cliente);
            consulta.setString(2, clave);
            try (ResultSet fila = consulta.executeQuery()) {
                return fila.next() ? leerFactura(fila) : null;
            }
        }
    }

    @Override
    public BigDecimal bloquearVueloYAsiento(Connection conexion, int vuelo, String asiento, LocalDateTime ahora)
            throws SQLException {
        String sql = """
            SELECT VALOR FROM VUELOS
            WHERE ID_VUELO = ? AND HORA_SALIDA > ? AND ESTADO = 'PROGRAMADO' FOR UPDATE
            """;
        BigDecimal valor;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, vuelo);
            consulta.setObject(2, ahora);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Vuelo no Disponible");
                }
                valor = fila.getBigDecimal("VALOR");
            }
        }

        sql = "SELECT CODIGO_ASIENTO FROM ASIENTOS WHERE ID_VUELO = ? AND CODIGO_ASIENTO = ? FOR UPDATE";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, vuelo);
            consulta.setString(2, asiento);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Asiento no válido para este vuelo");
                }
            }
        }

        sql = "SELECT ID_BOLETO FROM BOLETOS WHERE ID_VUELO = ? AND ASIENTO = ? FOR UPDATE";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, vuelo);
            consulta.setString(2, asiento);
            try (ResultSet fila = consulta.executeQuery()) {
                if (fila.next()) {
                    throw new ErrorNegocio("Asiento ocupado");
                }
            }
        }
        return valor;
    }

    @Override
    public long guardarBoleto(Connection conexion, SolicitudCompra solicitud, String qr, LocalDateTime fecha)
            throws SQLException {
        String sql = """
            INSERT INTO BOLETOS (ID_VUELO, ID_CLIENTE, ASIENTO, CODIGO_QR, CLAVE_IDEMPOTENCIA, FECHA_COMPRA)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setInt(1, solicitud.idVuelo());
            consulta.setInt(2, solicitud.idCliente());
            consulta.setString(3, solicitud.asiento());
            consulta.setString(4, qr);
            consulta.setString(5, solicitud.clave());
            consulta.setObject(6, fecha);
            return insertar(consulta);
        }
    }

    @Override
    public long guardarFactura(Connection conexion, FacturaDTO factura, LocalDateTime fecha) throws SQLException {
        String sql = """
            INSERT INTO FACTURAS (ID_BOLETO, SUBTOTAL, IVA, TOTAL, FORMA_PAGO, MONEDA_REFERENCIA, TASA, TOTAL_REFERENCIA, FECHA)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setLong(1, factura.idBoleto);
            consulta.setBigDecimal(2, factura.subtotal);
            consulta.setBigDecimal(3, factura.iva);
            consulta.setBigDecimal(4, factura.total);
            consulta.setString(5, factura.formaPago);
            consulta.setString(6, factura.monedaReferencia);
            consulta.setBigDecimal(7, factura.tasa);
            consulta.setBigDecimal(8, factura.totalReferencia);
            consulta.setObject(9, fecha);
            return insertar(consulta);
        }
    }

    @Override
    public FacturaDTO consultarFactura(Connection conexion, int cliente, long numero) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(FACTURAS + " AND f.NUMERO_FACTURA = ?")) {
            consulta.setInt(1, cliente);
            consulta.setLong(2, numero);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Factura no disponible");
                }
                return leerFactura(fila);
            }
        }
    }

    @Override
    public List<FacturaDTO> listarCompras(Connection conexion, int cliente) throws SQLException {
        List<FacturaDTO> facturas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(FACTURAS + " ORDER BY f.NUMERO_FACTURA DESC")) {
            consulta.setInt(1, cliente);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    facturas.add(leerFactura(filas));
                }
            }
        }
        return facturas;
    }

    @Override
    public BoletoDTO consultarBoleto(String qr) throws SQLException {
        String sql = """
            SELECT b.ID_BOLETO, b.ASIENTO, b.ESTADO, u.NOMBRES,
                   v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA
            FROM BOLETOS b JOIN USUARIOS u ON u.ID_USUARIO = b.ID_CLIENTE
            JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO WHERE b.CODIGO_QR = ?
            """;
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, qr);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Boleto no registrado");
                }
                BoletoDTO boleto = new BoletoDTO();
                boleto.idBoleto = fila.getLong("ID_BOLETO");
                boleto.asiento = fila.getString("ASIENTO");
                boleto.estado = fila.getString("ESTADO");
                boleto.pasajero = fila.getString("NOMBRES");
                boleto.numeroVuelo = fila.getString("NUMERO_VUELO");
                boleto.ciudadOrigen = fila.getString("CIUDAD_ORIGEN");
                boleto.ciudadDestino = fila.getString("CIUDAD_DESTINO");
                boleto.horaSalida = fila.getObject("HORA_SALIDA", LocalDateTime.class).toString();
                return boleto;
            }
        }
    }

    private FacturaDTO leerFactura(ResultSet fila) throws SQLException {
        FacturaDTO factura = new FacturaDTO();
        factura.numeroFactura = fila.getLong("NUMERO_FACTURA");
        factura.idBoleto = fila.getLong("ID_BOLETO");
        factura.idCredito = fila.getLong("ID_CREDITO");
        factura.idVuelo = fila.getInt("ID_VUELO");
        factura.plazoMeses = fila.getInt("PLAZO_MESES");
        factura.pasajero = fila.getString("NOMBRES");
        factura.correo = fila.getString("CORREO");
        factura.numeroVuelo = fila.getString("NUMERO_VUELO");
        factura.ciudadOrigen = fila.getString("CIUDAD_ORIGEN");
        factura.ciudadDestino = fila.getString("CIUDAD_DESTINO");
        factura.horaSalida = fila.getObject("HORA_SALIDA", LocalDateTime.class).toString();
        factura.asiento = fila.getString("ASIENTO");
        factura.fecha = fila.getObject("FECHA", LocalDateTime.class).toString();
        factura.formaPago = fila.getString("FORMA_PAGO");
        factura.monedaReferencia = fila.getString("MONEDA_REFERENCIA");
        factura.codigoQr = fila.getString("CODIGO_QR");
        factura.subtotal = fila.getBigDecimal("SUBTOTAL");
        factura.iva = fila.getBigDecimal("IVA");
        factura.total = fila.getBigDecimal("TOTAL");
        factura.tasa = fila.getBigDecimal("TASA");
        factura.totalReferencia = fila.getBigDecimal("TOTAL_REFERENCIA");
        factura.valorCuota = fila.getBigDecimal("VALOR_CUOTA");
        return factura;
    }

    private long insertar(PreparedStatement consulta) throws SQLException {
        consulta.executeUpdate();
        try (ResultSet clave = consulta.getGeneratedKeys()) {
            if (clave.next()) {
                return clave.getLong(1);
            }
            throw new SQLException("No se obtuvo el identificador insertado");
        }
    }
}
