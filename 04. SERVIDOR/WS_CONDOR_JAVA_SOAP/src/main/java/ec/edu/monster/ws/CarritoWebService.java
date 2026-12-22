package ec.edu.monster.ws;

import ec.edu.monster.controladores.CarritoController;
import ec.edu.monster.modelos.dto.AsignacionAsientoDTO;
import ec.edu.monster.modelos.dto.CarritoResponseDTO;
import ec.edu.monster.modelos.dto.CompraResponseDTO;
import ec.edu.monster.modelos.dto.MapaAsientosResponseDTO;
import ec.edu.monster.modelos.dto.PagoQrResponseDTO;
import ec.edu.monster.modelos.dto.PasajeroDTO;
import ec.edu.monster.modelos.dto.SugerenciaResponseDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.util.List;

// revisado y aprobado por Marcos Escobar
// Carrito de varios vuelos y pasajeros. Todas las operaciones exigen un token de CLIENTE.
@WebService(serviceName = "CarritoWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class CarritoWebService {
    private static final CarritoController CARRITOS = new CarritoController();

    public CarritoResponseDTO crearCarrito(@WebParam(name = "token") String token) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(), r -> r.carrito = CARRITOS.crear(token));
    }

    public CarritoResponseDTO agregarTramo(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "idVuelo") int idVuelo) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(),
                r -> r.carrito = CARRITOS.agregarTramo(token, idCarrito, idVuelo));
    }

    public CarritoResponseDTO quitarTramo(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "idVuelo") int idVuelo) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(),
                r -> r.carrito = CARRITOS.quitarTramo(token, idCarrito, idVuelo));
    }

    public CarritoResponseDTO registrarPasajeros(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "pasajeros") List<PasajeroDTO> pasajeros) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(),
                r -> r.carrito = CARRITOS.registrarPasajeros(token, idCarrito, pasajeros));
    }

    public MapaAsientosResponseDTO listarAsientosCarrito(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "idVuelo") int idVuelo) {
        return RespuestaSoap.ejecutar(new MapaAsientosResponseDTO(),
                r -> r.mapa = CARRITOS.listarAsientos(token, idCarrito, idVuelo));
    }

    public SugerenciaResponseDTO sugerirAsientos(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "idVuelo") int idVuelo,
            @WebParam(name = "incluirPreferente") boolean incluirPreferente) {
        return RespuestaSoap.ejecutar(new SugerenciaResponseDTO(),
                r -> r.sugerencia = CARRITOS.sugerirAsientos(token, idCarrito, idVuelo, incluirPreferente));
    }

    public CarritoResponseDTO asignarAsientos(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "idVuelo") int idVuelo,
            @WebParam(name = "asignaciones") List<AsignacionAsientoDTO> asignaciones) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(),
                r -> r.carrito = CARRITOS.asignarAsientos(token, idCarrito, idVuelo, asignaciones));
    }

    public CarritoResponseDTO extenderRetencion(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(),
                r -> r.carrito = CARRITOS.extenderRetencion(token, idCarrito));
    }

    // revisado y aprobado por Marcos Escobar
    // Un carrito vencido se devuelve con estado ERROR y el mensaje de vencimiento.
    public CarritoResponseDTO consultarCarrito(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(), r -> {
            r.carrito = CARRITOS.consultar(token, idCarrito);
            if ("VENCIDO".equals(r.carrito.estado)) {
                r.estado = EstadosEnum.ERROR;
                r.mensaje = "Su reserva venció y los asientos fueron liberados";
            }
        });
    }

    public CompraResponseDTO pagarCarrito(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "formaPago") String formaPago,
            @WebParam(name = "plazoMeses") int plazoMeses, @WebParam(name = "monedaReferencia") String monedaReferencia,
            @WebParam(name = "claveIdempotencia") String claveIdempotencia) {
        return RespuestaSoap.ejecutar(new CompraResponseDTO(), r -> r.factura = CARRITOS.pagar(token, idCarrito,
                CompraWebService.leerFormaPago(formaPago), plazoMeses, monedaReferencia, claveIdempotencia));
    }

    public PagoQrResponseDTO generarPagoQr(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito, @WebParam(name = "monedaReferencia") String monedaReferencia) {
        return RespuestaSoap.ejecutar(new PagoQrResponseDTO(), r -> CARRITOS.generarPagoQr(token, idCarrito, monedaReferencia, r));
    }

    public PagoQrResponseDTO consultarPagoQr(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito) {
        return RespuestaSoap.ejecutar(new PagoQrResponseDTO(), r -> CARRITOS.consultarPagoQr(token, idCarrito, r));
    }

    public PagoQrResponseDTO leerPagoQr(@WebParam(name = "token") String token, @WebParam(name = "codigo") String codigo) {
        return RespuestaSoap.ejecutar(new PagoQrResponseDTO(), r -> CARRITOS.leerPagoQr(token, codigo, r));
    }

    public PagoQrResponseDTO confirmarPagoQr(@WebParam(name = "token") String token,
            @WebParam(name = "codigo") String codigo) {
        return RespuestaSoap.ejecutar(new PagoQrResponseDTO(), r -> CARRITOS.confirmarPagoQr(token, codigo, r));
    }

    public CarritoResponseDTO cancelarCarrito(@WebParam(name = "token") String token,
            @WebParam(name = "idCarrito") String idCarrito) {
        return RespuestaSoap.ejecutar(new CarritoResponseDTO(), r -> r.carrito = CARRITOS.cancelar(token, idCarrito));
    }
}
