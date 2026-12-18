package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Usuario;
import java.sql.SQLException;

public interface UsuarioRepository {
    Usuario buscar(String usuario) throws SQLException;

    void registrar(String cedula, String nombres, String correo, String usuario, String clave) throws SQLException;
}
