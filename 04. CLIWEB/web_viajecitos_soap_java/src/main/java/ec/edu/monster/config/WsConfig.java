package ec.edu.monster.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Properties;

public final class WsConfig {
    private static final Properties CONFIG = cargar();

    private WsConfig() {
    }

    public static String endpoint(String servicio) {
        return endpoint(ajuste("CONDOR_SOAP_URL", "ws.url"), servicio);
    }

    // revisado y aprobado por Marcos Escobar
    /** URL base del servidor, validada y con la barra final, para los repositorios de AplicacionWeb. */
    public static String urlBase() {
        return endpoint(ajuste("CONDOR_SOAP_URL", "ws.url"), "");
    }

    public static String endpoint(String base, String servicio) {
        URI uri = URI.create(base.strip());
        if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme()) || uri.getHost() == null
                || uri.getQuery() != null || uri.getFragment() != null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("url no válida");
        }
        String raiz = uri.toString();
        return (raiz.endsWith("/") ? raiz : raiz + "/") + servicio;
    }

    public static BigDecimal iva() {
        return new BigDecimal(ajuste("CONDOR_IVA", "compra.iva"));
    }

    public static int plazoMinimo() {
        return Integer.parseInt(ajuste("CONDOR_PLAZO_MINIMO", "compra.plazoMinimo"));
    }

    public static int plazoMaximo() {
        return Integer.parseInt(ajuste("CONDOR_PLAZO_MAXIMO", "compra.plazoMaximo"));
    }

    private static String ajuste(String variable, String propiedad) {
        String valor = System.getenv(variable);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(variable);
        }
        return valor == null || valor.isBlank() ? CONFIG.getProperty(propiedad) : valor.strip();
    }

    private static Properties cargar() {
        Properties datos = new Properties();
        try (InputStream archivo = WsConfig.class.getResourceAsStream("/config.properties")) {
            datos.load(archivo);
            return datos;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la configuración web", e);
        }
    }
}
