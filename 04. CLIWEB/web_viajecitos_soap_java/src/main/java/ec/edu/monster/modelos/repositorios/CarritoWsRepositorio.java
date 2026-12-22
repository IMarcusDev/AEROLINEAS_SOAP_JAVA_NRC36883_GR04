package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.PagoQr;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CarritoRepositorio;
import ec.edu.monster.ws.AsignacionAsientoDTO;
import ec.edu.monster.ws.CarritoWebService;
import ec.edu.monster.ws.CarritoWebService_Service;
import ec.edu.monster.ws.PagoQrResponseDTO;
import ec.edu.monster.ws.PasajeroDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** CarritoWebService: las 11 operaciones de la compra, con los mismos mensajes que la consola y el móvil. */
public class CarritoWsRepositorio extends RepositorioWs<CarritoWebService> implements CarritoRepositorio {

    private static final String NO_DISPONIBLE = "Carrito no disponible";

    public CarritoWsRepositorio(String urlBase) {
        this(urlBase, () -> new CarritoWebService_Service().getCarritoWebServicePort());
    }

    CarritoWsRepositorio(String urlBase, Supplier<CarritoWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_CARRITO, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Carrito> crear(String token) {
        return carrito(invocar(p -> p.crearCarrito(token), NO_DISPONIBLE, r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Carrito> agregarTramo(String token, String idCarrito, int idVuelo) {
        return carrito(invocar(p -> p.agregarTramo(token, idCarrito, idVuelo), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Carrito> quitarTramo(String token, String idCarrito, int idVuelo) {
        return carrito(invocar(p -> p.quitarTramo(token, idCarrito, idVuelo), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    /** Envía lo que escribió el cliente; el número y el tipo de pasajero los calcula el servidor. */
    @Override
    public Resultado<Carrito> registrarPasajeros(String token, String idCarrito, List<FormularioPasajero> pasajeros) {
        List<PasajeroDTO> dtos = new ArrayList<>();
        for (FormularioPasajero f : pasajeros) {
            PasajeroDTO dto = new PasajeroDTO();
            dto.setNombres(Conversor.vacioANull(f.getNombres()));
            dto.setTipoDocumento(f.getTipoDocumento() == null ? null : f.getTipoDocumento().name());
            dto.setNumeroDocumento(Conversor.vacioANull(f.getNumeroDocumento()));
            dto.setFechaNacimiento(f.getFechaNacimiento() == null ? null : f.getFechaNacimiento().toString());
            dto.setAcompanante(f.getAcompanante());
            dto.setEsTitular(f.esTitular());
            dtos.add(dto);
        }
        return carrito(invocar(p -> p.registrarPasajeros(token, idCarrito, dtos), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<MapaAvion> mapa(String token, String idCarrito, int idVuelo) {
        Resultado<MapaAvion> resultado = invocar(p -> p.listarAsientosCarrito(token, idCarrito, idVuelo),
                NO_DISPONIBLE, r -> Conversor.mapa(r.getMapa()));
        return resultado.isExito() && resultado.getDatos() == null ? Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA)
                : resultado;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Sugerencia> sugerir(String token, String idCarrito, int idVuelo, boolean incluirPreferente) {
        Resultado<Sugerencia> resultado = invocar(p -> p.sugerirAsientos(token, idCarrito, idVuelo,
                incluirPreferente), NO_DISPONIBLE, r -> Conversor.sugerencia(r.getSugerencia()));
        return resultado.isExito() && resultado.getDatos() == null ? Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA)
                : resultado;
    }

    // revisado y aprobado por Marcos Escobar
    /** Las asignaciones van ordenadas por número de pasajero, como en la consola. */
    @Override
    public Resultado<Carrito> asignar(String token, String idCarrito, int idVuelo, Map<Integer, String> asignaciones) {
        List<AsignacionAsientoDTO> dtos = new ArrayList<>();
        new TreeMap<>(asignaciones).forEach((numero, codigo) -> {
            AsignacionAsientoDTO dto = new AsignacionAsientoDTO();
            dto.setNumeroPasajero(numero);
            dto.setCodigoAsiento(codigo);
            dtos.add(dto);
        });
        return carrito(invocar(p -> p.asignarAsientos(token, idCarrito, idVuelo, dtos), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Carrito> extender(String token, String idCarrito) {
        return carrito(invocar(p -> p.extenderRetencion(token, idCarrito), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Carrito> consultar(String token, String idCarrito) {
        return carrito(invocar(p -> p.consultarCarrito(token, idCarrito), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    // revisado y aprobado por Marcos Escobar
    /** El plazo solo se envía a crédito; la clave de idempotencia evita cobrar dos veces el mismo carrito. */
    @Override
    public Resultado<Factura> pagar(String token, String idCarrito, FormaPago formaPago, int plazoMeses,
                                    String monedaReferencia, String claveIdempotencia) {
        int plazo = formaPago == FormaPago.CREDITO ? plazoMeses : 0;
        Resultado<Factura> resultado = invocar(p -> p.pagarCarrito(token, idCarrito, formaPago.name(), plazo,
                monedaReferencia, claveIdempotencia), "No se pudo completar el pago",
                r -> Conversor.factura(r.getFactura()));
        return resultado.isExito() && resultado.getDatos() == null ? Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA)
                : resultado;
    }

    public Resultado<PagoQr> generarPagoQr(String token, String idCarrito, String moneda) {
        return invocar(p -> p.generarPagoQr(token, idCarrito, moneda), "No se pudo generar el QR",
                CarritoWsRepositorio::pagoQr);
    }

    public Resultado<PagoQr> consultarPagoQr(String token, String idCarrito) {
        return invocar(p -> p.consultarPagoQr(token, idCarrito), "No se pudo consultar el pago QR",
                CarritoWsRepositorio::pagoQr);
    }

    private static PagoQr pagoQr(PagoQrResponseDTO respuesta) {
        return new PagoQr(respuesta.getEstadoQr(), respuesta.getTotal(), respuesta.getQrPng(),
                Conversor.factura(respuesta.getFactura()));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Carrito> cancelar(String token, String idCarrito) {
        return carrito(invocar(p -> p.cancelarCarrito(token, idCarrito), NO_DISPONIBLE,
                r -> Conversor.carrito(r.getCarrito())));
    }

    /** Igual que la consola: una respuesta OK sin carrito llega con datos nulos y la decide el controlador. */
    private static Resultado<Carrito> carrito(Resultado<Carrito> resultado) {
        return resultado;
    }
}
