package ec.edu.monster.config;

// revisado y aprobado por Marcos Escobar: adaptado del SoapConfig del escritorio
/**
 * Nombres de los servicios de Cóndor y límites que usan las capas copiadas del escritorio. La URL del servidor
 * y los plazos del crédito los sigue dando WsConfig (variable CONDOR_*, propiedad del sistema o
 * config.properties), para que la web tenga una sola fuente de configuración.
 */
public final class SoapConfig {

    public static final String NAMESPACE = "http://ws.condor.monster.edu.ec/";
    public static final String SERVICIO_LOGIN = "LoginWebService";
    public static final String SERVICIO_VUELO = "VueloWebService";
    public static final String SERVICIO_COMPRA = "CompraWebService";
    public static final String SERVICIO_CREDITO = "CreditoWebService";
    public static final String SERVICIO_CIUDAD = "CiudadWebService";
    public static final String SERVICIO_CONVERSION = "ConversionWebService";
    public static final String SERVICIO_CARRITO = "CarritoWebService";

    /** OSRM pide identificar la aplicación. */
    public static final String AGENTE_USUARIO = "Viajecitos-Web/1.0 (ESPE NRC36883)";

    /** El cliente deja de esperar al servidor a los 15 segundos, igual que CondorSoap. */
    public static final int TIEMPO_ESPERA_SEGUNDOS = 15;
    public static final int TIEMPO_ESPERA_MS = TIEMPO_ESPERA_SEGUNDOS * 1000;

    /** Plazos del crédito: los mismos CONDOR_PLAZO_MINIMO y CONDOR_PLAZO_MAXIMO que lee WsConfig. */
    public static final int PLAZO_MINIMO = WsConfig.plazoMinimo();
    public static final int PLAZO_MAXIMO = WsConfig.plazoMaximo();

    /** Monedas de referencia de la factura, las mismas de ConversionWebService. */
    public static final String[] MONEDAS = {"USD", "EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY", "RUB"};

    /** Texto que lleva el QR de cada boleto antes de su código. */
    public static final String PREFIJO_QR = "VIAJECITOS|BOLETO|";

    private SoapConfig() { }
}
