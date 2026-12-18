package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapTransporte;

// revisado y aprobado por Marcos Escobar
/** LoginWebService: login, registrarCliente y logout. */
public class LoginSoapRepositorio extends RepositorioSoap implements LoginRepositorio {

    public LoginSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_LOGIN, transporte, red);
    }

    @Override
    public Resultado<Sesion> login(String usuario, String clave) {
        Resultado<Sesion> resultado = invocar(peticion("login").parametro("usuario", usuario).parametro("clave", clave),
                "Usuario o clave incorrectos",
                r -> new Sesion(r.texto("token"), Perfil.desde(r.texto("tipo")), r.texto("usuario")));
        // Un usuario o clave incorrectos no es una sesión vencida, aunque el mensaje hable de sesión.
        if (resultado.isSesionExpirada()) {
            return Resultado.error("Usuario o clave incorrectos");
        }
        if (resultado.isExito() && (resultado.getDatos().getToken() == null
                || resultado.getDatos().getToken().isEmpty())) {
            return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
        }
        return resultado;
    }

    @Override
    public Resultado<Void> registrar(String cedula, String nombres, String correo, String usuario, String clave) {
        return invocar(peticion("registrarCliente")
                        .parametro("cedula", cedula)
                        .parametro("nombres", nombres)
                        .parametro("correo", correo)
                        .parametro("usuario", usuario)
                        .parametro("clave", clave),
                "No se pudo registrar el cliente", r -> null);
    }

    @Override
    public Resultado<Void> logout(String token) {
        return invocar(peticion("logout").parametro("token", token), "No se pudo cerrar la sesión", r -> null);
    }
}
