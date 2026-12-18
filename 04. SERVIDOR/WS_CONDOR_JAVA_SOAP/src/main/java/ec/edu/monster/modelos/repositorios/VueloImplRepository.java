package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.VueloDTO;
import ec.edu.monster.modelos.interfaces.VueloRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.Validaciones;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class VueloImplRepository implements VueloRepository {
    @Override
    public List<VueloDTO> buscar(String origen, String destino, LocalDate fecha) throws SQLException {
        String sql = """
            SELECT * FROM VUELOS
            WHERE CIUDAD_ORIGEN = ? AND CIUDAD_DESTINO = ? AND HORA_SALIDA > ? AND ESTADO = 'PROGRAMADO'
            """;
        if (fecha != null) {
            sql += " AND HORA_SALIDA >= ? AND HORA_SALIDA < ?";
        }
        sql += " ORDER BY VALOR DESC, HORA_SALIDA, ID_VUELO";

        List<VueloDTO> vuelos = new ArrayList<>();
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            try (PreparedStatement ciudades = conexion.prepareStatement(
                    "SELECT COUNT(*) FROM CIUDADES WHERE CODIGO_CIUDAD IN (?, ?)")) {
                ciudades.setString(1, origen);
                ciudades.setString(2, destino);
                try (ResultSet fila = ciudades.executeQuery()) {
                    fila.next();
                    if (fila.getInt(1) != 2) {
                        throw new ErrorNegocio("Código de ciudad no registrado");
                    }
                }
            }

            consulta.setString(1, origen);
            consulta.setString(2, destino);
            consulta.setObject(3, LocalDateTime.now(Validaciones.ZONA));
            if (fecha != null) {
                consulta.setObject(4, fecha.atStartOfDay());
                consulta.setObject(5, fecha.plusDays(1).atStartOfDay());
            }
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    vuelos.add(leerVuelo(filas));
                }
            }
        }
        return vuelos;
    }

    @Override
    public List<VueloDTO> listarCatalogo(String origen, String destino, LocalDate fecha) throws SQLException {
        String sql = """
            SELECT v.*,
                CASE
                    WHEN v.HORA_SALIDA <= ? THEN 'VENCIDO'
                    WHEN v.ESTADO <> 'PROGRAMADO' THEN 'NO_DISPONIBLE'
                    WHEN EXISTS (
                        SELECT 1 FROM ASIENTOS a
                        WHERE a.ID_VUELO = v.ID_VUELO
                        AND NOT EXISTS (
                            SELECT 1 FROM BOLETOS b WHERE b.ID_VUELO = a.ID_VUELO AND b.ASIENTO = a.CODIGO_ASIENTO
                        )
                    ) THEN 'DISPONIBLE'
                    ELSE 'AGOTADO'
                END AS SITUACION
            FROM VUELOS v WHERE 1 = 1
            """;
        List<Object> parametros = new ArrayList<>();
        parametros.add(LocalDateTime.now(Validaciones.ZONA));
        if (origen != null) {
            sql += " AND v.CIUDAD_ORIGEN = ?";
            parametros.add(origen);
        }
        if (destino != null) {
            sql += " AND v.CIUDAD_DESTINO = ?";
            parametros.add(destino);
        }
        if (fecha != null) {
            sql += " AND v.HORA_SALIDA >= ? AND v.HORA_SALIDA < ?";
            parametros.add(fecha.atStartOfDay());
            parametros.add(fecha.plusDays(1).atStartOfDay());
        }
        sql += " ORDER BY CASE SITUACION WHEN 'DISPONIBLE' THEN 0 WHEN 'VENCIDO' THEN 2 ELSE 1 END,";
        if (fecha != null) {
            sql += " CASE WHEN SITUACION = 'DISPONIBLE' THEN v.VALOR END DESC,";
        }
        sql += """
                CASE WHEN SITUACION <> 'VENCIDO' THEN v.HORA_SALIDA END,
                CASE WHEN SITUACION = 'VENCIDO' THEN v.HORA_SALIDA END DESC, v.ID_VUELO
            """;

        List<VueloDTO> vuelos = new ArrayList<>();
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (int i = 0; i < parametros.size(); i++) {
                consulta.setObject(i + 1, parametros.get(i));
            }
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    VueloDTO vuelo = leerVuelo(filas);
                    vuelo.situacion = filas.getString("SITUACION");
                    vuelos.add(vuelo);
                }
            }
        }
        return vuelos;
    }

    private VueloDTO leerVuelo(ResultSet fila) throws SQLException {
        VueloDTO vuelo = new VueloDTO();
        vuelo.idVuelo = fila.getInt("ID_VUELO");
        vuelo.numeroVuelo = fila.getString("NUMERO_VUELO");
        vuelo.ciudadOrigen = fila.getString("CIUDAD_ORIGEN");
        vuelo.ciudadDestino = fila.getString("CIUDAD_DESTINO");
        vuelo.horaSalida = fila.getObject("HORA_SALIDA", LocalDateTime.class).toString();
        vuelo.horaLlegada = fila.getObject("HORA_LLEGADA", LocalDateTime.class).toString();
        vuelo.valor = fila.getBigDecimal("VALOR");
        vuelo.capacidad = fila.getInt("CAPACIDAD");
        return vuelo;
    }

    @Override
    public List<AsientoDTO> listarAsientos(int idVuelo) throws SQLException {
        String sql = """
            SELECT a.CODIGO_ASIENTO, a.CLASE, b.ID_BOLETO IS NOT NULL AS OCUPADO
            FROM ASIENTOS a
            LEFT JOIN BOLETOS b ON b.ID_VUELO = a.ID_VUELO AND b.ASIENTO = a.CODIGO_ASIENTO
            WHERE a.ID_VUELO = ?
            ORDER BY LENGTH(a.CODIGO_ASIENTO), a.CODIGO_ASIENTO
            """;

        List<AsientoDTO> asientos = new ArrayList<>();
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, idVuelo);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    AsientoDTO asiento = new AsientoDTO();
                    asiento.codigo = filas.getString("CODIGO_ASIENTO");
                    asiento.clase = filas.getString("CLASE");
                    asiento.ocupado = filas.getBoolean("OCUPADO");
                    asientos.add(asiento);
                }
            }
        }
        return asientos;
    }
}
