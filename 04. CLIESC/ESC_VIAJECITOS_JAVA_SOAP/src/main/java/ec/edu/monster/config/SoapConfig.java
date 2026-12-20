package ec.edu.monster.config;

// revisado y aprobado por Marcos Escobar
/**
 * Dirección del servidor de Cóndor, nombres de los servicios y límites del cliente. Los valores de negocio
 * son los mismos de la consola y el móvil; la URL se recibe como primer argumento del programa.
 */
public final class SoapConfig {

    /** Payara en el mismo equipo; se cambia con el primer argumento: java -jar ... http://IP:8080/WS_CONDOR_JAVA_SOAP/ */
    public static final String URL_POR_OMISION = "http://localhost:8080/WS_CONDOR_JAVA_SOAP/";

    public static final String NAMESPACE = "http://ws.condor.monster.edu.ec/";
    public static final String SERVICIO_LOGIN = "LoginWebService";
    public static final String SERVICIO_VUELO = "VueloWebService";
    public static final String SERVICIO_COMPRA = "CompraWebService";
    public static final String SERVICIO_CREDITO = "CreditoWebService";
    public static final String SERVICIO_CIUDAD = "CiudadWebService";
    public static final String SERVICIO_CONVERSION = "ConversionWebService";
    public static final String SERVICIO_CARRITO = "CarritoWebService";

    /** OSRM pide identificar la aplicación. */
    public static final String AGENTE_USUARIO = "Viajecitos-Escritorio/1.0 (ESPE NRC36883)";

    /** El cliente deja de esperar al servidor a los 15 segundos. */
    public static final int TIEMPO_ESPERA_SEGUNDOS = 15;
    public static final int TIEMPO_ESPERA_MS = TIEMPO_ESPERA_SEGUNDOS * 1000;

    /** Plazos del crédito: los mismos CONDOR_PLAZO_MINIMO y CONDOR_PLAZO_MAXIMO del servidor. */
    public static final int PLAZO_MINIMO = 3;
    public static final int PLAZO_MAXIMO = 18;

    /** Monedas de referencia de la factura, las mismas de ConversionWebService. */
    public static final String[] MONEDAS = {"USD", "EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY", "RUB"};

    /** Texto que lleva el QR de cada boleto antes de su código. */
    public static final String PREFIJO_QR = "VIAJECITOS|BOLETO|";

    private SoapConfig() { }

    // revisado y aprobado por Marcos Escobar
    /** Acepta la URL con o sin la barra final; vacía o nula, usa la de omisión. */
    public static String normalizarUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return URL_POR_OMISION;
        }
        String limpia = url.trim();
        return limpia.endsWith("/") ? limpia : limpia + "/";
    }
}
