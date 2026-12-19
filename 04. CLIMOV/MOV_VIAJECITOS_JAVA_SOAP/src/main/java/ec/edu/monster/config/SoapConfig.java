package ec.edu.monster.config;

import ec.edu.monster.BuildConfig;

// revisado y aprobado por Marcos Escobar
/** Dirección del servidor de Cóndor, nombres de los servicios y límites del cliente. */
public final class SoapConfig {

    /** Se define en gradle.properties o con -Pservidor= al compilar. */
    public static final String URL_BASE = BuildConfig.URL_SERVIDOR;

    public static final String NAMESPACE = "http://ws.condor.monster.edu.ec/";
    public static final String SERVICIO_LOGIN = "LoginWebService";
    public static final String SERVICIO_VUELO = "VueloWebService";
    public static final String SERVICIO_COMPRA = "CompraWebService";
    public static final String SERVICIO_CREDITO = "CreditoWebService";
    public static final String SERVICIO_CIUDAD = "CiudadWebService";
    public static final String SERVICIO_CONVERSION = "ConversionWebService";
    public static final String SERVICIO_CARRITO = "CarritoWebService";

    /** OpenStreetMap y OSRM piden identificar la aplicación. */
    public static final String AGENTE_USUARIO = "Viajecitos-Movil/1.0 (ESPE NRC36883)";

    /** El cliente deja de esperar al servidor a los 15 segundos. */
    public static final int TIEMPO_ESPERA_SEGUNDOS = 15;
    public static final int TIEMPO_ESPERA_MS = TIEMPO_ESPERA_SEGUNDOS * 1000;

    // revisado y aprobado por Marcos Escobar
    /** Plazos del crédito: los mismos CONDOR_PLAZO_MINIMO y CONDOR_PLAZO_MAXIMO del servidor. */
    public static final int PLAZO_MINIMO = 3;
    public static final int PLAZO_MAXIMO = 18;

    /** Monedas de referencia de la factura, las mismas de ConversionWebService. */
    public static final String[] MONEDAS = {"USD", "EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY", "RUB"};

    /** Texto que lleva el QR de cada boleto antes de su código. */
    public static final String PREFIJO_QR = "VIAJECITOS|BOLETO|";

    private SoapConfig() { }
}
