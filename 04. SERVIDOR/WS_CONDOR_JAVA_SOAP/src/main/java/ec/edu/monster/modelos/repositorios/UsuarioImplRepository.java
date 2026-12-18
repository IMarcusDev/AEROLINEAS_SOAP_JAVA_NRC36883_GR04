package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.interfaces.UsuarioRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioImplRepository implements UsuarioRepository {
    @Override
    public Usuario buscar(String usuario) throws SQLException {
        String sql = "SELECT ID_USUARIO, USUARIO, CLAVE, TIPO FROM USUARIOS WHERE USUARIO = ?";
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, usuario);
            try (ResultSet fila = consulta.executeQuery()) {
                if (fila.next()) {
                    return new Usuario(fila.getInt(1), fila.getString(2), fila.getString(3), fila.getString(4));
                }
                return null;
            }
        }
    }

    @Override
    public void registrar(String cedula, String nombres, String correo, String usuario, String clave) throws SQLException {
        String sql = """
            INSERT INTO USUARIOS (CEDULA, NOMBRES, CORREO, USUARIO, CLAVE, TIPO)
            VALUES (?, ?, ?, ?, ?, 'CLIENTE')
            """;
        try (Connection conexion = DBConfig.getInstancia().abrirConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, cedula);
            consulta.setString(2, nombres);
            consulta.setString(3, correo);
            consulta.setString(4, usuario);
            consulta.setString(5, clave);
            consulta.executeUpdate();
        }
    }
}
