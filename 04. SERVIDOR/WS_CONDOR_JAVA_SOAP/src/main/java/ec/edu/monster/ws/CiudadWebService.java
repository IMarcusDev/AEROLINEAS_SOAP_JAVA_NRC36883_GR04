package ec.edu.monster.ws;

import ec.edu.monster.controladores.CiudadController;
import ec.edu.monster.modelos.dto.CiudadResponseDTO;
import ec.edu.monster.modelos.dto.OficinaDTO;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;

@WebService(serviceName = "CiudadWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class CiudadWebService {
    public CiudadResponseDTO listarCiudades() {
        return RespuestaSoap.ejecutar(new CiudadResponseDTO(), r -> r.ciudades = CiudadController.listarCiudades());
    }

    public CiudadResponseDTO listarOficinasActivas() {
        return RespuestaSoap.ejecutar(new CiudadResponseDTO(), r -> r.oficinas = CiudadController.listarOficinas(null, true));
    }

    public CiudadResponseDTO listarOficinas(@WebParam(name = "token") String token) {
        return RespuestaSoap.ejecutar(new CiudadResponseDTO(), r -> r.oficinas = CiudadController.listarOficinas(token, false));
    }

    public CiudadResponseDTO registrarOficina(@WebParam(name = "token") String token,
            @WebParam(name = "oficina") OficinaDTO oficina) {
        return RespuestaSoap.ejecutar(new CiudadResponseDTO(), r -> r.oficina = CiudadController.guardar(token, oficina, true));
    }

    public CiudadResponseDTO actualizarOficina(@WebParam(name = "token") String token,
            @WebParam(name = "oficina") OficinaDTO oficina) {
        return RespuestaSoap.ejecutar(new CiudadResponseDTO(), r -> r.oficina = CiudadController.guardar(token, oficina, false));
    }

    public CiudadResponseDTO cambiarEstadoOficina(@WebParam(name = "token") String token,
            @WebParam(name = "idOficina") int idOficina, @WebParam(name = "estado") String estado) {
        return RespuestaSoap.ejecutar(new CiudadResponseDTO(),
                r -> r.oficina = CiudadController.cambiarEstado(token, idOficina, estado));
    }
}
