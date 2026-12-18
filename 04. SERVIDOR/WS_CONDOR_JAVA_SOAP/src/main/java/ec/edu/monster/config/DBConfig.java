package ec.edu.monster.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConfig {
    // Base local de 03. BDD/docker-compose.yml. RDS se configura solo con variables de entorno.
    private static final String URL_LOCAL = "jdbc:mariadb://localhost:3306/CONDOR";
    private static final DBConfig INSTANCIA = new DBConfig();

    private DBConfig() {
    }

    public static DBConfig getInstancia() {
        return INSTANCIA;
    }

    // revisado y aprobado por Marcos Escobar
    public Connection abrirConexion() throws SQLException {
        String url = leer("CONDOR_DB_URL", URL_LOCAL);
        boolean local = URL_LOCAL.equals(url);
        String driver = url.startsWith("jdbc:mysql:") ? "com.mysql.cj.jdbc.Driver" : "org.mariadb.jdbc.Driver";
        String usuario = leer("CONDOR_DB_USER", local ? "root" : null);
        String clave = leer("CONDOR_DB_PASSWORD", local ? "root" : null);

        if (usuario == null || clave == null) {
            throw new SQLException("No se configuró correctamente la base de datos");
        }

        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Falta el driver JDBC de " + driver, e);
        }

        return DriverManager.getConnection(url, usuario, clave);
    }

    // revisado y aprobado por Marcos Escobar
    private String leer(String nombre, String defecto) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(nombre);
        }
        return valor == null || valor.isBlank() ? defecto : valor;
    }
}
