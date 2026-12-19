package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.data.Retencion;
import ec.edu.monster.modelos.data.VueloCarrito;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.interfaces.CarritoRepository;
import ec.edu.monster.servicios.Validaciones;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
// Repositorio JDBC del carrito. No abre conexiones: usa la del controlador, que maneja la transacción.
public class CarritoImplRepository implements CarritoRepository {
    // revisado y aprobado por Marcos Escobar
    @Override
    public void crear(Connection conexion, Carrito carrito) throws SQLException {
        String sql = "INSERT INTO CARRITOS (ID_CARRITO, ID_CLIENTE, ESTADO, CREADO, VENCE, EXTENDIDO) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, carrito.idCarrito());
            consulta.setInt(2, carrito.idCliente());
            consulta.setString(3, carrito.estado());
            consulta.setObject(4, carrito.creado());
            consulta.setObject(5, carrito.vence());
            consulta.setBoolean(6, carrito.extendido());
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Carrito bloquear(Connection conexion, String idCarrito) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT * FROM CARRITOS WHERE ID_CARRITO = ? FOR UPDATE")) {
            consulta.setString(1, idCarrito);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    return null;
                }
                return new Carrito(fila.getString("ID_CARRITO"), fila.getInt("ID_CLIENTE"), fila.getString("ESTADO"),
                        fila.getObject("CREADO", LocalDateTime.class), fila.getObject("VENCE", LocalDateTime.class),
                        fila.getBoolean("EXTENDIDO"));
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public List<String> listarAbiertos(Connection conexion, int idCliente) throws SQLException {
        List<String> carritos = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT ID_CARRITO FROM CARRITOS WHERE ID_CLIENTE = ? AND ESTADO = 'ABIERTO' ORDER BY ID_CARRITO")) {
            consulta.setInt(1, idCliente);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    carritos.add(filas.getString(1));
                }
            }
        }
        return carritos;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void actualizar(Connection conexion, Carrito carrito) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "UPDATE CARRITOS SET ESTADO = ?, VENCE = ?, EXTENDIDO = ? WHERE ID_CARRITO = ?")) {
            consulta.setString(1, carrito.estado());
            consulta.setObject(2, carrito.vence());
            consulta.setBoolean(3, carrito.extendido());
            consulta.setString(4, carrito.idCarrito());
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public VueloCarrito buscarVuelo(Connection conexion, int idVuelo) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(ConsultasVuelo.VUELO_CON_AVION + " WHERE v.ID_VUELO = ?")) {
            consulta.setObject(1, ahora());
            consulta.setInt(2, idVuelo);
            try (ResultSet fila = consulta.executeQuery()) {
                return fila.next() ? leerVueloCarrito(fila) : null;
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public List<VueloCarrito> listarTramos(Connection conexion, String idCarrito) throws SQLException {
        String sql = ConsultasVuelo.VUELO_CON_AVION
                + " JOIN CARRITO_TRAMOS t ON t.ID_VUELO = v.ID_VUELO WHERE t.ID_CARRITO = ? ORDER BY t.ORDEN";
        List<VueloCarrito> tramos = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setObject(1, ahora());
            consulta.setString(2, idCarrito);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    tramos.add(leerVueloCarrito(filas));
                }
            }
        }
        return tramos;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void agregarTramo(Connection conexion, String idCarrito, int orden, int idVuelo) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "INSERT INTO CARRITO_TRAMOS (ID_CARRITO, ORDEN, ID_VUELO) VALUES (?, ?, ?)")) {
            consulta.setString(1, idCarrito);
            consulta.setInt(2, orden);
            consulta.setInt(3, idVuelo);
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Renumera de menor a mayor para que la llave (carrito, orden) nunca se repita.
    @Override
    public void quitarTramo(Connection conexion, String idCarrito, int idVuelo) throws SQLException {
        int orden;
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT ORDEN FROM CARRITO_TRAMOS WHERE ID_CARRITO = ? AND ID_VUELO = ?")) {
            consulta.setString(1, idCarrito);
            consulta.setInt(2, idVuelo);
            try (ResultSet fila = consulta.executeQuery()) {
                if (!fila.next()) {
                    return;
                }
                orden = fila.getInt(1);
            }
        }
        try (PreparedStatement consulta = conexion.prepareStatement(
                "DELETE FROM CARRITO_TRAMOS WHERE ID_CARRITO = ? AND ID_VUELO = ?")) {
            consulta.setString(1, idCarrito);
            consulta.setInt(2, idVuelo);
            consulta.executeUpdate();
        }
        try (PreparedStatement consulta = conexion.prepareStatement(
                "UPDATE CARRITO_TRAMOS SET ORDEN = ORDEN - 1 WHERE ID_CARRITO = ? AND ORDEN > ? ORDER BY ORDEN")) {
            consulta.setString(1, idCarrito);
            consulta.setInt(2, orden);
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public List<PasajeroCarrito> listarPasajeros(Connection conexion, String idCarrito) throws SQLException {
        List<PasajeroCarrito> pasajeros = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT * FROM CARRITO_PASAJEROS WHERE ID_CARRITO = ? ORDER BY NUMERO")) {
            consulta.setString(1, idCarrito);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    Object acompanante = filas.getObject("ACOMPANANTE");
                    pasajeros.add(new PasajeroCarrito(filas.getInt("NUMERO"), filas.getString("NOMBRES"),
                            filas.getString("TIPO_DOCUMENTO"), filas.getString("NUMERO_DOCUMENTO"),
                            filas.getObject("FECHA_NACIMIENTO", LocalDate.class), filas.getString("TIPO_PASAJERO"),
                            acompanante == null ? null : ((Number) acompanante).intValue(), filas.getBoolean("ES_TITULAR")));
                }
            }
        }
        return pasajeros;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void guardarPasajeros(Connection conexion, String idCarrito, List<PasajeroCarrito> pasajeros)
            throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement("DELETE FROM CARRITO_PASAJEROS WHERE ID_CARRITO = ?")) {
            consulta.setString(1, idCarrito);
            consulta.executeUpdate();
        }
        String sql = """
            INSERT INTO CARRITO_PASAJEROS (ID_CARRITO, NUMERO, NOMBRES, TIPO_DOCUMENTO, NUMERO_DOCUMENTO,
                FECHA_NACIMIENTO, TIPO_PASAJERO, ACOMPANANTE, ES_TITULAR)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (PasajeroCarrito pasajero : pasajeros) {
                consulta.setString(1, idCarrito);
                consulta.setInt(2, pasajero.numero());
                consulta.setString(3, pasajero.nombres());
                consulta.setString(4, pasajero.tipoDocumento());
                consulta.setString(5, pasajero.numeroDocumento());
                consulta.setObject(6, pasajero.fechaNacimiento());
                consulta.setString(7, pasajero.tipoPasajero());
                if (pasajero.acompanante() == null) {
                    consulta.setNull(8, Types.INTEGER);
                } else {
                    consulta.setInt(8, pasajero.acompanante());
                }
                consulta.setBoolean(9, pasajero.esTitular());
                consulta.addBatch();
            }
            consulta.executeBatch();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public List<Retencion> listarRetenciones(Connection conexion, String idCarrito) throws SQLException {
        String sql = """
            SELECT r.ID_VUELO, r.CODIGO_ASIENTO, r.NUMERO_PASAJERO, r.VENCE, a.CLASE
            FROM RETENCIONES_ASIENTO r
            JOIN ASIENTOS a ON a.ID_VUELO = r.ID_VUELO AND a.CODIGO_ASIENTO = r.CODIGO_ASIENTO
            WHERE r.ID_CARRITO = ?
            ORDER BY r.ID_VUELO, r.NUMERO_PASAJERO
            """;
        List<Retencion> retenciones = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, idCarrito);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    retenciones.add(new Retencion(filas.getInt("ID_VUELO"), filas.getString("CODIGO_ASIENTO"),
                            filas.getInt("NUMERO_PASAJERO"), filas.getObject("VENCE", LocalDateTime.class),
                            filas.getString("CLASE")));
                }
            }
        }
        return retenciones;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void borrarRetenciones(Connection conexion, String idCarrito, Integer idVuelo) throws SQLException {
        String sql = "DELETE FROM RETENCIONES_ASIENTO WHERE ID_CARRITO = ?" + (idVuelo == null ? "" : " AND ID_VUELO = ?");
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, idCarrito);
            if (idVuelo != null) {
                consulta.setInt(2, idVuelo);
            }
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void borrarRetencionesVencidas(Connection conexion, int idVuelo, LocalDateTime ahora) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "DELETE FROM RETENCIONES_ASIENTO WHERE ID_VUELO = ? AND VENCE <= ?")) {
            consulta.setInt(1, idVuelo);
            consulta.setObject(2, ahora);
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Los códigos llegan ordenados; bloquearlos siempre en el mismo orden evita interbloqueos entre carritos.
    @Override
    public List<AsientoDTO> bloquearAsientos(Connection conexion, int idVuelo, List<String> codigos)
            throws SQLException {
        List<AsientoDTO> asientos = new ArrayList<>();
        String sql = "SELECT CODIGO_ASIENTO, CLASE, FILA, LETRA, SALIDA_EMERGENCIA FROM ASIENTOS"
                + " WHERE ID_VUELO = ? AND CODIGO_ASIENTO = ? FOR UPDATE";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (String codigo : codigos) {
                consulta.setInt(1, idVuelo);
                consulta.setString(2, codigo);
                try (ResultSet fila = consulta.executeQuery()) {
                    if (fila.next()) {
                        AsientoDTO asiento = new AsientoDTO();
                        asiento.codigo = fila.getString("CODIGO_ASIENTO");
                        asiento.clase = fila.getString("CLASE");
                        asiento.fila = fila.getInt("FILA");
                        asiento.letra = fila.getString("LETRA");
                        asiento.salidaEmergencia = fila.getBoolean("SALIDA_EMERGENCIA");
                        asientos.add(asiento);
                    }
                }
            }
        }
        return asientos;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public List<String> asientosTomados(Connection conexion, int idVuelo, List<String> codigos, String idCarrito,
            LocalDateTime ahora) throws SQLException {
        String sql = """
            SELECT a.CODIGO_ASIENTO FROM ASIENTOS a
            WHERE a.ID_VUELO = ? AND a.CODIGO_ASIENTO = ?
            AND (EXISTS (SELECT 1 FROM BOLETOS b WHERE b.ID_VUELO = a.ID_VUELO AND b.ASIENTO = a.CODIGO_ASIENTO)
                 OR EXISTS (SELECT 1 FROM RETENCIONES_ASIENTO r
                            WHERE r.ID_VUELO = a.ID_VUELO AND r.CODIGO_ASIENTO = a.CODIGO_ASIENTO
                            AND r.ID_CARRITO <> ? AND r.VENCE > ?))
            """;
        List<String> tomados = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (String codigo : codigos) {
                consulta.setInt(1, idVuelo);
                consulta.setString(2, codigo);
                consulta.setString(3, idCarrito);
                consulta.setObject(4, ahora);
                try (ResultSet fila = consulta.executeQuery()) {
                    if (fila.next()) {
                        tomados.add(fila.getString(1));
                    }
                }
            }
        }
        return tomados;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void insertarRetencion(Connection conexion, String idCarrito, Retencion retencion) throws SQLException {
        String sql = """
            INSERT INTO RETENCIONES_ASIENTO (ID_VUELO, CODIGO_ASIENTO, ID_CARRITO, NUMERO_PASAJERO, VENCE)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, retencion.idVuelo());
            consulta.setString(2, retencion.codigoAsiento());
            consulta.setString(3, idCarrito);
            consulta.setInt(4, retencion.numeroPasajero());
            consulta.setObject(5, retencion.vence());
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void extenderRetenciones(Connection conexion, String idCarrito, LocalDateTime vence) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(
                "UPDATE RETENCIONES_ASIENTO SET VENCE = ? WHERE ID_CARRITO = ?")) {
            consulta.setObject(1, vence);
            consulta.setString(2, idCarrito);
            consulta.executeUpdate();
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public List<AsientoDTO> mapa(Connection conexion, int idVuelo, String idCarrito, LocalDateTime ahora)
            throws SQLException {
        return ConsultasVuelo.mapa(conexion, idVuelo, idCarrito, ahora);
    }

    // revisado y aprobado por Marcos Escobar
    // Hora de Ecuador para contar los asientos libres, igual que en el catálogo de vuelos.
    private static LocalDateTime ahora() {
        return LocalDateTime.now(Validaciones.ZONA).truncatedTo(ChronoUnit.SECONDS);
    }

    private VueloCarrito leerVueloCarrito(ResultSet fila) throws SQLException {
        return new VueloCarrito(ConsultasVuelo.leerVuelo(fila), ConsultasVuelo.leerAvion(fila), fila.getString("ESTADO"));
    }
}
