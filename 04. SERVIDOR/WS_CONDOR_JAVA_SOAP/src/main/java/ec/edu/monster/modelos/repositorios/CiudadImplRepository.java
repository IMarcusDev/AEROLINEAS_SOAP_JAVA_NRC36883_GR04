package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.dto.CiudadDTO;
import ec.edu.monster.modelos.dto.OficinaDTO;
import ec.edu.monster.modelos.interfaces.CiudadRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CiudadImplRepository implements CiudadRepository {
    @Override
    public List<CiudadDTO> listarCiudades() throws SQLException {
        List<CiudadDTO> ciudades = new ArrayList<>();
        String sql = "SELECT * FROM CIUDADES ORDER BY NOMBRE";
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet filas = consulta.executeQuery()) {
            while (filas.next()) {
                CiudadDTO ciudad = new CiudadDTO();
                ciudad.codigo = filas.getString("CODIGO_CIUDAD");
                ciudad.nombre = filas.getString("NOMBRE");
                ciudad.provincia = filas.getString("PROVINCIA");
                ciudad.pais = filas.getString("PAIS");
                ciudad.latitud = filas.getBigDecimal("LATITUD");
                ciudad.longitud = filas.getBigDecimal("LONGITUD");
                ciudades.add(ciudad);
            }
        }
        return ciudades;
    }

    @Override
    public List<OficinaDTO> listarOficinas(boolean soloActivas) throws SQLException {
        String sql = "SELECT * FROM OFICINAS";
        if (soloActivas) {
            sql += " WHERE ESTADO = 'ACTIVA'";
        }
        sql += " ORDER BY NOMBRE";
        List<OficinaDTO> oficinas = new ArrayList<>();
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet filas = consulta.executeQuery()) {
            while (filas.next()) {
                oficinas.add(leer(filas));
            }
        }
        return oficinas;
    }

    @Override
    public OficinaDTO guardar(OficinaDTO oficina) throws SQLException {
        String sql;
        if (oficina.idOficina == 0) {
            sql = "INSERT INTO OFICINAS (NOMBRE, DIRECCION, CIUDAD, TIPO, LATITUD, LONGITUD, HORARIO, TELEFONO)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        } else {
            sql = "UPDATE OFICINAS SET NOMBRE=?, DIRECCION=?, CIUDAD=?, TIPO=?, LATITUD=?, LONGITUD=?, HORARIO=?, TELEFONO=?"
                    + " WHERE ID_OFICINA=?";
        }

        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, oficina.nombre);
            consulta.setString(2, oficina.direccion);
            consulta.setString(3, oficina.ciudad);
            consulta.setString(4, oficina.tipo);
            consulta.setBigDecimal(5, oficina.latitud);
            consulta.setBigDecimal(6, oficina.longitud);
            consulta.setString(7, oficina.horario);
            consulta.setString(8, oficina.telefono);
            if (oficina.idOficina != 0) {
                consulta.setInt(9, oficina.idOficina);
            }
            consulta.executeUpdate();
            if (oficina.idOficina == 0) {
                try (ResultSet claves = consulta.getGeneratedKeys()) {
                    if (!claves.next()) {
                        throw new SQLException("No se obtuvo el identificador de la oficina");
                    }
                    oficina.idOficina = claves.getInt(1);
                }
            }
            return buscar(conexion, oficina.idOficina);
        } catch (SQLException e) {
            if (e.getErrorCode() == 1452) {
                throw new ErrorNegocio("Código de ciudad no registrado");
            }
            throw e;
        }
    }

    @Override
    public OficinaDTO cambiarEstado(int idOficina, String estado) throws SQLException {
        String sql = "UPDATE OFICINAS SET ESTADO = ? WHERE ID_OFICINA = ?";
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, estado);
            consulta.setInt(2, idOficina);
            consulta.executeUpdate();
            return buscar(conexion, idOficina);
        }
    }

    private OficinaDTO buscar(Connection conexion, int idOficina) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement("SELECT * FROM OFICINAS WHERE ID_OFICINA = ?")) {
            consulta.setInt(1, idOficina);
            try (ResultSet fila = consulta.executeQuery()) {
                if (fila.next()) {
                    return leer(fila);
                }
                throw new ErrorNegocio("Oficina no registrada");
            }
        }
    }

    private OficinaDTO leer(ResultSet fila) throws SQLException {
        OficinaDTO oficina = new OficinaDTO();
        oficina.idOficina = fila.getInt("ID_OFICINA");
        oficina.nombre = fila.getString("NOMBRE");
        oficina.direccion = fila.getString("DIRECCION");
        oficina.ciudad = fila.getString("CIUDAD");
        oficina.tipo = fila.getString("TIPO");
        oficina.latitud = fila.getBigDecimal("LATITUD");
        oficina.longitud = fila.getBigDecimal("LONGITUD");
        oficina.horario = fila.getString("HORARIO");
        oficina.telefono = fila.getString("TELEFONO");
        oficina.estado = fila.getString("ESTADO");
        return oficina;
    }
}
