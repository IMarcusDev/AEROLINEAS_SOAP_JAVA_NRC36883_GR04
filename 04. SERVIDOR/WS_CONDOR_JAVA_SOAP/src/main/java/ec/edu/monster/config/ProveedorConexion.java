package ec.edu.monster.config;

import java.sql.Connection;
import java.sql.SQLException;

// revisado y aprobado por Marcos Escobar
// Abre la conexión de una operación. En producción es DBConfig; las pruebas usan una conexión falsa.
@FunctionalInterface
public interface ProveedorConexion {
    Connection abrir() throws SQLException;

    static ProveedorConexion baseDeDatos() {
        return () -> DBConfig.getInstancia().abrirConexion();
    }
}
