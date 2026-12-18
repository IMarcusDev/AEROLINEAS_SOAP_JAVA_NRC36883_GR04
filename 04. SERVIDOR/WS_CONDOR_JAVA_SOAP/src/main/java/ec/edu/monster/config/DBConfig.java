package ec.edu.monster.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConfig {
    private static final DBConfig INSTANCIA = new DBConfig();

    private DBConfig() {
    }

    public static DBConfig getInstancia() {
        return INSTANCIA;
    }

    public Connection abrirConexion() throws SQLException {
        String url = leer("CONDOR_DB_URL", "jdbc:mariadb://db-aerolinea-monster.cpyuqwuimggx.us-east-2.rds.amazonaws.com:3306/CONDOR");
        boolean mysql = url.startsWith("jdbc:mysql:");
        String driver = mysql ? "com.mysql.cj.jdbc.Driver" : "org.mariadb.jdbc.Driver";
        String usuario = leer("CONDOR_DB_USER", mysql ? null : "admin");
        String clave = leer("CONDOR_DB_PASSWORD", mysql ? null : "mdvd2004156");

        if (usuario == null || clave == null) {
            throw new SQLException("No se configuro correctamente la db");
        }

        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Falta el driver JDBC de " + driver, e);
        }

        return DriverManager.getConnection(url, usuario, clave);
    }

    private String leer(String nombre, String defecto) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(nombre);
        }
        return valor == null || valor.isBlank() ? defecto : valor;
    }
}
