package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CarritoRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.NodoXml;
import ec.edu.monster.modelos.soap.SoapConstructorPeticion;
import ec.edu.monster.modelos.soap.SoapLectorRespuesta;
import ec.edu.monster.modelos.soap.SoapTransporte;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// revisado y aprobado por Marcos Escobar
/** CarritoWebService. Los mensajes de error del servidor (asiento ocupado, reserva vencida…) llegan tal cual. */
public class CarritoSoapRepositorio extends RepositorioSoap implements CarritoRepositorio {

    private static final String NO_DISPONIBLE = "Carrito no disponible";

    public CarritoSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_CARRITO, transporte, red);
    }

    @Override
    public Resultado<Carrito> crear(String token) {
        return carrito(peticion("crearCarrito").parametro("token", token));
    }

    @Override
    public Resultado<Carrito> agregarTramo(String token, String idCarrito, int idVuelo) {
        return carrito(conCarrito("agregarTramo", token, idCarrito).parametro("idVuelo", String.valueOf(idVuelo)));
    }

    @Override
    public Resultado<Carrito> quitarTramo(String token, String idCarrito, int idVuelo) {
        return carrito(conCarrito("quitarTramo", token, idCarrito).parametro("idVuelo", String.valueOf(idVuelo)));
    }

    @Override
    public Resultado<Carrito> registrarPasajeros(String token, String idCarrito, List<FormularioPasajero> pasajeros) {
        SoapConstructorPeticion peticion = conCarrito("registrarPasajeros", token, idCarrito);
        for (FormularioPasajero p : pasajeros) {
            Map<String, String> campos = new LinkedHashMap<>();
            campos.put("nombres", vacioANull(p.getNombres()));
            campos.put("tipoDocumento", p.getTipoDocumento() == null ? null : p.getTipoDocumento().name());
            campos.put("numeroDocumento", vacioANull(p.getNumeroDocumento()));
            campos.put("fechaNacimiento", p.getFechaNacimiento() == null ? null : p.getFechaNacimiento().toString());
            campos.put("acompanante", p.getAcompanante() == null ? null : String.valueOf(p.getAcompanante()));
            campos.put("esTitular", String.valueOf(p.esTitular()));
            peticion.registro("pasajeros", campos);
        }
        return carrito(peticion);
    }

    @Override
    public Resultado<MapaAvion> mapa(String token, String idCarrito, int idVuelo) {
        return invocar(conCarrito("listarAsientosCarrito", token, idCarrito)
                        .parametro("idVuelo", String.valueOf(idVuelo)),
                NO_DISPONIBLE, r -> LectorCompra.mapa(hijo(r, "mapa")));
    }

    @Override
    public Resultado<Sugerencia> sugerir(String token, String idCarrito, int idVuelo, boolean incluirPreferente) {
        return invocar(conCarrito("sugerirAsientos", token, idCarrito)
                        .parametro("idVuelo", String.valueOf(idVuelo))
                        .parametro("incluirPreferente", String.valueOf(incluirPreferente)),
                NO_DISPONIBLE, r -> LectorCompra.sugerencia(hijo(r, "sugerencia")));
    }

    @Override
    public Resultado<Carrito> asignar(String token, String idCarrito, int idVuelo, Map<Integer, String> asignaciones) {
        SoapConstructorPeticion peticion = conCarrito("asignarAsientos", token, idCarrito)
                .parametro("idVuelo", String.valueOf(idVuelo));
        for (Map.Entry<Integer, String> a : new TreeMap<>(asignaciones).entrySet()) {
            Map<String, String> campos = new LinkedHashMap<>();
            campos.put("numeroPasajero", String.valueOf(a.getKey()));
            campos.put("codigoAsiento", a.getValue());
            peticion.registro("asignaciones", campos);
        }
        return carrito(peticion);
    }

    @Override
    public Resultado<Carrito> extender(String token, String idCarrito) {
        return carrito(conCarrito("extenderRetencion", token, idCarrito));
    }

    @Override
    public Resultado<Carrito> consultar(String token, String idCarrito) {
        return carrito(conCarrito("consultarCarrito", token, idCarrito));
    }

    @Override
    public Resultado<Factura> pagar(String token, String idCarrito, FormaPago formaPago, int plazoMeses,
                                    String monedaReferencia, String claveIdempotencia) {
        return invocar(conCarrito("pagarCarrito", token, idCarrito)
                        .parametro("formaPago", formaPago.name())
                        .parametro("plazoMeses", String.valueOf(formaPago == FormaPago.CREDITO ? plazoMeses : 0))
                        .parametro("monedaReferencia", monedaReferencia)
                        .parametro("claveIdempotencia", claveIdempotencia),
                "No se pudo completar el pago", r -> LectorCompra.factura(hijo(r, "factura")));
    }

    @Override
    public Resultado<Carrito> cancelar(String token, String idCarrito) {
        return carrito(conCarrito("cancelarCarrito", token, idCarrito));
    }

    private SoapConstructorPeticion conCarrito(String operacion, String token, String idCarrito) {
        return peticion(operacion).parametro("token", token).parametro("idCarrito", idCarrito);
    }

    private Resultado<Carrito> carrito(SoapConstructorPeticion peticion) {
        return invocar(peticion, NO_DISPONIBLE, r -> LectorCompra.carrito(hijo(r, "carrito")));
    }

    static NodoXml hijo(SoapLectorRespuesta respuesta, String nombre) {
        NodoXml retorno = respuesta.retorno();
        return retorno == null ? null : retorno.hijo(nombre);
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.trim().isEmpty() ? null : texto.trim();
    }
}
