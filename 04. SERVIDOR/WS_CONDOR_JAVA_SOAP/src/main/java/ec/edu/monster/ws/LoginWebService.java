package ec.edu.monster.ws;

import ec.edu.monster.controladores.LoginController;
import ec.edu.monster.modelos.dto.LoginResponseDTO;
import ec.edu.monster.modelos.dto.ResponseDTO;
import ec.edu.monster.servicios.TokenService;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;

@WebService(serviceName = "LoginWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class LoginWebService {
    public ResponseDTO registrarCliente(@WebParam(name = "cedula") String cedula,
            @WebParam(name = "nombres") String nombres, @WebParam(name = "correo") String correo,
            @WebParam(name = "usuario") String usuario, @WebParam(name = "clave") String clave) {
        return RespuestaSoap.ejecutar(new ResponseDTO(), respuesta -> {
            LoginController.registrar(cedula, nombres, correo, usuario, clave);
            respuesta.mensaje = "Cliente registrado";
        });
    }

    public LoginResponseDTO login(@WebParam(name = "usuario") String usuario,
            @WebParam(name = "clave") String clave) {
        return RespuestaSoap.ejecutar(new LoginResponseDTO(), r -> LoginController.login(usuario, clave, r));
    }

    public ResponseDTO logout(@WebParam(name = "token") String token) {
        return RespuestaSoap.ejecutar(new ResponseDTO(), respuesta -> {
            TokenService.cerrar(token);
            respuesta.mensaje = "Sesión cerrada";
        });
    }
}
