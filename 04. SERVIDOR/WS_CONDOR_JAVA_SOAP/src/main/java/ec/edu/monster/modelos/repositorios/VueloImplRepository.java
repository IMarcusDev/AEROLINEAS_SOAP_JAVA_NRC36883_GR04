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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class VueloImplRepository implements VueloRepository {
    // revisado y aprobado por Marcos Escobar
    // Agrega el modelo del avión y los asientos libres (sin boleto ni retención vigente).
    @Override
    public List<VueloDTO> buscar(String origen, String destino, LocalDate fecha) throws SQLException {
        String sql = "SELECT v.*, av.MODELO, " + ConsultasVuelo.ASIENTOS_LIBRES + """
            FROM VUELOS v JOIN AVIONES av ON av.ID_AVION = v.ID_AVION
            WHERE v.CIUDAD_ORIGEN = ? AND v.CIUDAD_DESTINO = ? AND v.HORA_SALIDA > ? AND v.ESTADO = 'PROGRAMADO'
            """;
        if (fecha != null) {
            sql += " AND v.HORA_SALIDA >= ? AND v.HORA_SALIDA < ?";
        }
        sql += " ORDER BY v.VALOR DESC, v.HORA_SALIDA, v.ID_VUELO";

        LocalDateTime ahora = ahora();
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

            consulta.setObject(1, ahora);
            consulta.setString(2, origen);
            consulta.setString(3, destino);
            consulta.setObject(4, ahora);
            if (fecha != null) {
                consulta.setObject(5, fecha.atStartOfDay());
                consulta.setObject(6, fecha.plusDays(1).atStartOfDay());
            }
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    vuelos.add(ConsultasVuelo.leerVuelo(filas));
                }
            }
        }
        return vuelos;
    }

    // revisado y aprobado por Marcos Escobar
    // Un vuelo sin asientos libres (vendidos o retenidos por un carrito vigente) aparece como AGOTADO.
    @Override
    public List<VueloDTO> listarCatalogo(String origen, String destino, LocalDate fecha) throws SQLException {
        String sql = "SELECT v.*, av.MODELO, " + ConsultasVuelo.ASIENTOS_LIBRES
                + " FROM VUELOS v JOIN AVIONES av ON av.ID_AVION = v.ID_AVION WHERE 1 = 1";
        LocalDateTime ahora = ahora();
        List<Object> parametros = new ArrayList<>();
        parametros.add(ahora);
        parametros.add(ahora);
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
        sql = """
            SELECT x.*,
                CASE
                    WHEN x.HORA_SALIDA <= ? THEN 'VENCIDO'
                    WHEN x.ESTADO <> 'PROGRAMADO' THEN 'NO_DISPONIBLE'
                    WHEN x.ASIENTOS_LIBRES > 0 THEN 'DISPONIBLE'
                    ELSE 'AGOTADO'
                END AS SITUACION
            FROM (""" + sql + ") x ORDER BY CASE SITUACION WHEN 'DISPONIBLE' THEN 0 WHEN 'VENCIDO' THEN 2 ELSE 1 END,";
        if (fecha != null) {
            sql += " CASE WHEN SITUACION = 'DISPONIBLE' THEN x.VALOR END DESC,";
        }
        sql += """
                CASE WHEN SITUACION <> 'VENCIDO' THEN x.HORA_SALIDA END,
                CASE WHEN SITUACION = 'VENCIDO' THEN x.HORA_SALIDA END DESC, x.ID_VUELO
            """;

        List<VueloDTO> vuelos = new ArrayList<>();
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (int i = 0; i < parametros.size(); i++) {
                consulta.setObject(i + 1, parametros.get(i));
            }
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    VueloDTO vuelo = ConsultasVuelo.leerVuelo(filas);
                    vuelo.situacion = filas.getString("SITUACION");
                    vuelos.add(vuelo);
                }
            }
        }
        return vuelos;
    }

    // revisado y aprobado por Marcos Escobar
    // Un asiento retenido por un carrito vigente también se marca como ocupado.
    @Override
    public List<AsientoDTO> listarAsientos(int idVuelo) throws SQLException {
        try (Connection conexion = DBConfig.getInstancia().abrirConexion()) {
            return ConsultasVuelo.mapa(conexion, idVuelo, null, ahora());
        }
    }

    private static LocalDateTime ahora() {
        return LocalDateTime.now(Validaciones.ZONA).truncatedTo(ChronoUnit.SECONDS);
    }
}
