package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.BoletoPorEmitir;
import ec.edu.monster.modelos.data.CompraRegistrada;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CompraImplRepository implements CompraRepository {
    // revisado y aprobado por Marcos Escobar
    // La factura se lee por su boleto principal; el PNR viene de COMPRAS.
    private static final String FACTURAS = """
        SELECT f.*, b.ID_VUELO, b.ASIENTO, b.CODIGO_QR, u.NOMBRES, u.CORREO,
               v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA,
               c.ID_CREDITO, c.PLAZO_MESES, c.VALOR_CUOTA, co.CODIGO_RESERVA
        FROM FACTURAS f
        JOIN BOLETOS b ON b.ID_BOLETO = f.ID_BOLETO
        JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO
        JOIN USUARIOS u ON u.ID_USUARIO = b.ID_CLIENTE
        LEFT JOIN CREDITOS c ON c.NUMERO_FACTURA = f.NUMERO_FACTURA
        LEFT JOIN COMPRAS co ON co.ID_COMPRA = f.ID_COMPRA
        WHERE b.ID_CLIENTE = ?
        """;

    // revisado y aprobado por Marcos Escobar
    private static final String BOLETOS = """
        SELECT b.ID_BOLETO, b.ID_VUELO, b.ASIENTO, b.ESTADO, b.CODIGO_QR, b.TIPO_PASAJERO,
               COALESCE(p.NOMBRES, u.NOMBRES) AS PASAJERO, acp.NOMBRES AS ACOMPANANTE, co.CODIGO_RESERVA,
               v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA, v.HORA_LLEGADA,
               a.CLASE, a.FILA, av.FILAS,
               EXISTS (SELECT 1 FROM BOLETOS h
                       WHERE h.ID_COMPRA = b.ID_COMPRA AND h.TIPO_PASAJERO IN ('NINO', 'INFANTE')) AS FAMILIA
        FROM BOLETOS b
        JOIN USUARIOS u ON u.ID_USUARIO = b.ID_CLIENTE
        JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO
        JOIN AVIONES av ON av.ID_AVION = v.ID_AVION
        LEFT JOIN ASIENTOS a ON a.ID_VUELO = b.ID_VUELO AND a.CODIGO_ASIENTO = b.ASIENTO
        LEFT JOIN PASAJEROS p ON p.ID_PASAJERO = b.ID_PASAJERO
        LEFT JOIN PASAJEROS acp ON acp.ID_PASAJERO = p.ID_ACOMPANANTE
        LEFT JOIN COMPRAS co ON co.ID_COMPRA = b.ID_COMPRA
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

    // revisado y aprobado por Marcos Escobar
    // La idempotencia se controla en COMPRAS. Si no hay compra, se busca un boleto con la clave por si la
    // emitió el servidor anterior mientras se desplegaba este.
    @Override
    public CompraRegistrada buscarPorClave(Connection conexion, int cliente, String clave) throws SQLException {
        String sql = """
            SELECT co.ID_COMPRA, co.CODIGO_RESERVA, co.ID_CARRITO, f.NUMERO_FACTURA
            FROM COMPRAS co JOIN FACTURAS f ON f.ID_COMPRA = co.ID_COMPRA
            WHERE co.ID_CLIENTE = ? AND co.CLAVE_IDEMPOTENCIA = ?
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, cliente);
            consulta.setString(2, clave);
            try (ResultSet fila = consulta.executeQuery()) {
                if (fila.next()) {
                    return new CompraRegistrada(fila.getLong(1), fila.getString(2), fila.getString(3), fila.getLong(4));
                }
            }
        }
        sql = """
            SELECT f.NUMERO_FACTURA FROM BOLETOS b JOIN FACTURAS f ON f.ID_BOLETO = b.ID_BOLETO
            WHERE b.ID_CLIENTE = ? AND b.CLAVE_IDEMPOTENCIA = ?
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, cliente);
            consulta.setString(2, clave);
            try (ResultSet fila = consulta.executeQuery()) {
                return fila.next() ? new CompraRegistrada(0, null, null, fila.getLong(1)) : null;
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Un asiento retenido por un carrito vigente tampoco se vende por comprarBoleto.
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

        sql = """
            SELECT 1 FROM BOLETOS WHERE ID_VUELO = ? AND ASIENTO = ?
            UNION ALL
            SELECT 1 FROM RETENCIONES_ASIENTO WHERE ID_VUELO = ? AND CODIGO_ASIENTO = ? AND VENCE > ?
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, vuelo);
            consulta.setString(2, asiento);
            consulta.setInt(3, vuelo);
            consulta.setString(4, asiento);
            consulta.setObject(5, ahora);
            try (ResultSet fila = consulta.executeQuery()) {
                if (fila.next()) {
                    throw new ErrorNegocio("Asiento ocupado");
                }
            }
        }
        return valor;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public PasajeroCarrito titular(Connection conexion, int cliente) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT NOMBRES, CEDULA, FECHA_NACIMIENTO FROM USUARIOS WHERE ID_USUARIO = ?")) {
            consulta.setInt(1, cliente);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Cliente no registrado");
                }
                return new PasajeroCarrito(1, fila.getString("NOMBRES"), "CEDULA", fila.getString("CEDULA"),
                        fila.getObject("FECHA_NACIMIENTO", LocalDate.class), "ADULTO", null, true);
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public long guardarCompra(Connection conexion, String codigoReserva, int cliente, String idCarrito, String clave,
            LocalDateTime fecha) throws SQLException {
        String sql = """
            INSERT INTO COMPRAS (CODIGO_RESERVA, ID_CLIENTE, ID_CARRITO, CLAVE_IDEMPOTENCIA, FECHA)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, codigoReserva);
            consulta.setInt(2, cliente);
            consulta.setString(3, idCarrito);
            consulta.setString(4, clave);
            consulta.setObject(5, fecha);
            return insertar(consulta);
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public long guardarPasajero(Connection conexion, long idCompra, PasajeroCarrito pasajero, Long idAcompanante)
            throws SQLException {
        String sql = """
            INSERT INTO PASAJEROS (ID_COMPRA, NUMERO, NOMBRES, TIPO_DOCUMENTO, NUMERO_DOCUMENTO, FECHA_NACIMIENTO,
                TIPO_PASAJERO, ID_ACOMPANANTE)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setLong(1, idCompra);
            consulta.setInt(2, pasajero.numero());
            consulta.setString(3, pasajero.nombres());
            consulta.setString(4, pasajero.tipoDocumento());
            consulta.setString(5, pasajero.numeroDocumento());
            consulta.setObject(6, pasajero.fechaNacimiento());
            consulta.setString(7, pasajero.tipoPasajero());
            if (idAcompanante == null) {
                consulta.setNull(8, Types.BIGINT);
            } else {
                consulta.setLong(8, idAcompanante);
            }
            return insertar(consulta);
        }
    }

    // revisado y aprobado por Marcos Escobar
    // TARIFA guarda lo que paga el pasajero en ese tramo (el subtotal de su línea de factura).
    @Override
    public long guardarBoleto(Connection conexion, int cliente, long idCompra, long idPasajero, String tipoPasajero,
            BoletoPorEmitir boleto, String qr, String clave, LocalDateTime fecha) throws SQLException {
        String sql = """
            INSERT INTO BOLETOS (ID_VUELO, ID_CLIENTE, ASIENTO, CODIGO_QR, CLAVE_IDEMPOTENCIA, FECHA_COMPRA,
                ID_COMPRA, ID_PASAJERO, TIPO_PASAJERO, TARIFA)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setInt(1, boleto.idVuelo());
            consulta.setInt(2, cliente);
            consulta.setString(3, boleto.asiento());
            consulta.setString(4, qr);
            consulta.setString(5, clave);
            consulta.setObject(6, fecha);
            consulta.setLong(7, idCompra);
            consulta.setLong(8, idPasajero);
            consulta.setString(9, tipoPasajero);
            consulta.setBigDecimal(10, boleto.precio().subtotal);
            return insertar(consulta);
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public long guardarFactura(Connection conexion, long idCompra, long idBoleto, FacturaDTO factura,
            LocalDateTime fecha) throws SQLException {
        String sql = """
            INSERT INTO FACTURAS (ID_BOLETO, SUBTOTAL, IVA, TOTAL, FORMA_PAGO, MONEDA_REFERENCIA, TASA,
                TOTAL_REFERENCIA, FECHA, ID_COMPRA)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setLong(1, idBoleto);
            consulta.setBigDecimal(2, factura.subtotal);
            consulta.setBigDecimal(3, factura.iva);
            consulta.setBigDecimal(4, factura.total);
            consulta.setString(5, factura.formaPago);
            consulta.setString(6, factura.monedaReferencia);
            consulta.setBigDecimal(7, factura.tasa);
            consulta.setBigDecimal(8, factura.totalReferencia);
            consulta.setObject(9, fecha);
            consulta.setLong(10, idCompra);
            return insertar(consulta);
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void guardarDetalle(Connection conexion, long numeroFactura, List<DetalleFacturaDTO> lineas)
            throws SQLException {
        String sql = """
            INSERT INTO FACTURA_DETALLE (NUMERO_FACTURA, LINEA, ID_BOLETO, TARIFA_BASE, DESCUENTO, RECARGO, SUBTOTAL)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (DetalleFacturaDTO linea : lineas) {
                consulta.setLong(1, numeroFactura);
                consulta.setInt(2, linea.linea);
                consulta.setLong(3, linea.idBoleto);
                consulta.setBigDecimal(4, linea.tarifaBase);
                consulta.setBigDecimal(5, linea.descuento);
                consulta.setBigDecimal(6, linea.recargo);
                consulta.setBigDecimal(7, linea.subtotal);
                consulta.addBatch();
            }
            consulta.executeBatch();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public FacturaDTO consultarFactura(Connection conexion, int cliente, long numero) throws SQLException {
        FacturaDTO factura;
        try (PreparedStatement consulta = conexion.prepareStatement(FACTURAS + " AND f.NUMERO_FACTURA = ?")) {
            consulta.setInt(1, cliente);
            consulta.setLong(2, numero);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Factura no disponible");
                }
                factura = leerFactura(fila);
            }
        }
        factura.detalle = leerDetalle(conexion, numero);
        String sql = BOLETOS + """
            WHERE b.ID_BOLETO = ? OR b.ID_BOLETO IN (SELECT ID_BOLETO FROM FACTURA_DETALLE WHERE NUMERO_FACTURA = ?)
            ORDER BY v.HORA_SALIDA, b.ID_VUELO, p.NUMERO, b.ID_BOLETO
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, factura.idBoleto);
            consulta.setLong(2, numero);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    factura.boletos.add(leerBoleto(filas));
                }
            }
        }
        return factura;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public long buscarFacturaPorReserva(Connection conexion, int cliente, String codigoReserva) throws SQLException {
        String sql = """
            SELECT f.NUMERO_FACTURA FROM COMPRAS co JOIN FACTURAS f ON f.ID_COMPRA = co.ID_COMPRA
            WHERE co.ID_CLIENTE = ? AND co.CODIGO_RESERVA = ?
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, cliente);
            consulta.setString(2, codigoReserva);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Reserva no registrada");
                }
                return fila.getLong(1);
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Una fila por factura, y cada compra tiene una sola factura, así que la lista queda agrupada por PNR.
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

    // revisado y aprobado por Marcos Escobar
    @Override
    public BoletoDTO consultarBoleto(Connection conexion, String qr) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(BOLETOS + " WHERE b.CODIGO_QR = ?")) {
            consulta.setString(1, qr);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    throw new ErrorNegocio("Boleto no registrado");
                }
                return leerBoleto(fila);
            }
        }
    }

    private List<DetalleFacturaDTO> leerDetalle(Connection conexion, long numero) throws SQLException {
        String sql = """
            SELECT d.LINEA, d.ID_BOLETO, d.TARIFA_BASE, d.DESCUENTO, d.RECARGO, d.SUBTOTAL,
                   b.ID_VUELO, b.ASIENTO, b.TIPO_PASAJERO, a.CLASE, p.NUMERO,
                   COALESCE(p.NOMBRES, u.NOMBRES) AS PASAJERO, v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO
            FROM FACTURA_DETALLE d
            JOIN BOLETOS b ON b.ID_BOLETO = d.ID_BOLETO
            JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO
            JOIN USUARIOS u ON u.ID_USUARIO = b.ID_CLIENTE
            LEFT JOIN PASAJEROS p ON p.ID_PASAJERO = b.ID_PASAJERO
            LEFT JOIN ASIENTOS a ON a.ID_VUELO = b.ID_VUELO AND a.CODIGO_ASIENTO = b.ASIENTO
            WHERE d.NUMERO_FACTURA = ?
            ORDER BY d.LINEA
            """;
        List<DetalleFacturaDTO> lineas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, numero);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    DetalleFacturaDTO linea = new DetalleFacturaDTO();
                    linea.linea = filas.getInt("LINEA");
                    linea.idBoleto = filas.getLong("ID_BOLETO");
                    linea.tarifaBase = filas.getBigDecimal("TARIFA_BASE");
                    linea.descuento = filas.getBigDecimal("DESCUENTO");
                    linea.recargo = filas.getBigDecimal("RECARGO");
                    linea.subtotal = filas.getBigDecimal("SUBTOTAL");
                    linea.idVuelo = filas.getInt("ID_VUELO");
                    linea.asiento = filas.getString("ASIENTO");
                    linea.tipoPasajero = filas.getString("TIPO_PASAJERO");
                    linea.clase = filas.getString("CLASE");
                    linea.numeroPasajero = filas.getInt("NUMERO");
                    linea.pasajero = filas.getString("PASAJERO");
                    linea.numeroVuelo = filas.getString("NUMERO_VUELO");
                    linea.ciudadOrigen = filas.getString("CIUDAD_ORIGEN");
                    linea.ciudadDestino = filas.getString("CIUDAD_DESTINO");
                    lineas.add(linea);
                }
            }
        }
        return lineas;
    }

    // revisado y aprobado por Marcos Escobar
    // Grupo de abordaje: 1 preferente, 2 compras con niños o infantes, 3 mitad trasera y 4 mitad delantera.
    private BoletoDTO leerBoleto(ResultSet fila) throws SQLException {
        BoletoDTO boleto = new BoletoDTO();
        boleto.idBoleto = fila.getLong("ID_BOLETO");
        boleto.asiento = fila.getString("ASIENTO");
        boleto.estado = fila.getString("ESTADO");
        boleto.pasajero = fila.getString("PASAJERO");
        boleto.numeroVuelo = fila.getString("NUMERO_VUELO");
        boleto.ciudadOrigen = fila.getString("CIUDAD_ORIGEN");
        boleto.ciudadDestino = fila.getString("CIUDAD_DESTINO");
        boleto.horaSalida = fila.getObject("HORA_SALIDA", LocalDateTime.class).toString();
        boleto.codigoReserva = fila.getString("CODIGO_RESERVA");
        boleto.tipoPasajero = fila.getString("TIPO_PASAJERO");
        boleto.esInfante = "INFANTE".equals(boleto.tipoPasajero);
        boleto.acompanante = fila.getString("ACOMPANANTE");
        boleto.codigoQr = fila.getString("CODIGO_QR");
        boleto.idVuelo = fila.getInt("ID_VUELO");
        boleto.horaLlegada = fila.getObject("HORA_LLEGADA", LocalDateTime.class).toString();
        boleto.clase = fila.getString("CLASE");
        if ("PREFERENTE".equals(boleto.clase)) {
            boleto.grupoAbordaje = 1;
        } else if (fila.getBoolean("FAMILIA")) {
            boleto.grupoAbordaje = 2;
        } else {
            boleto.grupoAbordaje = fila.getInt("FILA") > fila.getInt("FILAS") / 2 ? 3 : 4;
        }
        return boleto;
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
        factura.codigoReserva = fila.getString("CODIGO_RESERVA");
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
