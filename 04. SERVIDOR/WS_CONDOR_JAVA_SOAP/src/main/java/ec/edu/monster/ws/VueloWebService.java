package ec.edu.monster.ws;

import ec.edu.monster.controladores.VueloController;
import ec.edu.monster.modelos.dto.AsientoResponseDTO;
import ec.edu.monster.modelos.dto.VueloResponseDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.Validaciones;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.time.LocalDate;

@WebService(serviceName = "VueloWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class VueloWebService {
    private final VueloController vuelos = new VueloController();

    public VueloResponseDTO listarCatalogoVuelos(@WebParam(name = "origen") String origen,
            @WebParam(name = "destino") String destino, @WebParam(name = "fecha") String fecha) {
        return RespuestaSoap.ejecutar(new VueloResponseDTO(), r -> r.vuelos = vuelos.listarCatalogo(origen, destino, fecha));
    }

    public VueloResponseDTO buscarVuelos(@WebParam(name = "origen") String origen,
            @WebParam(name = "destino") String destino) {
        return RespuestaSoap.ejecutar(new VueloResponseDTO(), r -> buscar(r, origen, destino, null));
    }

    public VueloResponseDTO buscarVuelosPorFecha(@WebParam(name = "origen") String origen,
            @WebParam(name = "destino") String destino, @WebParam(name = "fecha") String fecha) {
        return RespuestaSoap.ejecutar(new VueloResponseDTO(),
                r -> buscar(r, origen, destino, Validaciones.fechaViaje(fecha)));
    }

    public VueloResponseDTO obtenerVueloMayorValor(@WebParam(name = "origen") String origen,
            @WebParam(name = "destino") String destino, @WebParam(name = "fecha") String fecha) {
        return RespuestaSoap.ejecutar(new VueloResponseDTO(),
                r -> r.vuelo = vuelos.mayorValor(origen, destino, Validaciones.fechaViaje(fecha)));
    }

    public AsientoResponseDTO listarAsientos(@WebParam(name = "idVuelo") int idVuelo) {
        return RespuestaSoap.ejecutar(new AsientoResponseDTO(), r -> r.asientos = vuelos.listarAsientos(idVuelo));
    }

    private void buscar(VueloResponseDTO respuesta, String origen, String destino, LocalDate fecha)
            throws java.sql.SQLException {
        respuesta.vuelos = vuelos.buscar(origen, destino, fecha);
        if (respuesta.vuelos.isEmpty()) {
            respuesta.estado = EstadosEnum.ERROR;
            respuesta.mensaje = "Vuelo no Disponible";
        }
    }
}
