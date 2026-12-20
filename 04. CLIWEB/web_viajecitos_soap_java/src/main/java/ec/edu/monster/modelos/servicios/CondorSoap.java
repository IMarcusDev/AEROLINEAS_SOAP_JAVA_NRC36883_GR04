package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
// revisado y aprobado por Marcos Escobar: proxies del paquete único ec.edu.monster.ws
import ec.edu.monster.ws.CarritoWebService;
import ec.edu.monster.ws.CiudadWebService;
import ec.edu.monster.ws.CompraWebService;
import ec.edu.monster.ws.ConversionWebService;
import ec.edu.monster.ws.CreditoWebService;
import ec.edu.monster.ws.LoginWebService;
import ec.edu.monster.ws.VueloWebService;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.xml.namespace.QName;

public final class CondorSoap {
    private static final String ESPACIO = "http://ws.condor.monster.edu.ec/";
    private static final Map<String, Service> SERVICIOS = new ConcurrentHashMap<>();

    private CondorSoap() {
    }

    public static LoginWebService login() {
        return puerto("LoginWebService", LoginWebService.class);
    }

    public static VueloWebService vuelos() {
        return puerto("VueloWebService", VueloWebService.class);
    }

    public static CompraWebService compra() {
        return puerto("CompraWebService", CompraWebService.class);
    }

    public static CreditoWebService credito() {
        return puerto("CreditoWebService", CreditoWebService.class);
    }

    public static CiudadWebService ciudades() {
        return puerto("CiudadWebService", CiudadWebService.class);
    }

    public static ConversionWebService conversion() {
        return puerto("ConversionWebService", ConversionWebService.class);
    }

    // revisado y aprobado por Marcos Escobar
    public static CarritoWebService carrito() {
        return puerto("CarritoWebService", CarritoWebService.class);
    }

    private static <T> T puerto(String nombre, Class<T> tipo) {
        Service servicio = SERVICIOS.computeIfAbsent(nombre, n ->
                Service.create(CondorSoap.class.getResource("/wsdl/" + n + ".wsdl"), new QName(ESPACIO, n)));
        T puerto;
        synchronized (servicio) {
            puerto = servicio.getPort(new QName(ESPACIO, nombre + "Port"), tipo);
        }
        Map<String, Object> contexto = ((BindingProvider) puerto).getRequestContext();
        contexto.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, WsConfig.endpoint(nombre));
        contexto.put("com.sun.xml.ws.connect.timeout", 15000);
        contexto.put("com.sun.xml.ws.request.timeout", 15000);
        return puerto;
    }

    public static void verificar(Enum<?> estado, String mensaje) {
        if (estado == null || !"OK".equals(estado.name())) {
            throw new ErrorWeb(mensaje == null || mensaje.isBlank() ? "Servicio no disponible" : mensaje);
        }
    }
}
