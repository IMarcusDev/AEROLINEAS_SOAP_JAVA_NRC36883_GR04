package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.ws.LoginWebService;
import ec.edu.monster.ws.LoginWebService_Service;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** LoginWebService: inicio de sesión, registro del cliente y cierre de sesión. */
public class LoginWsRepositorio extends RepositorioWs<LoginWebService> implements LoginRepositorio {

    public LoginWsRepositorio(String urlBase) {
        this(urlBase, () -> new LoginWebService_Service().getLoginWebServicePort());
    }

    LoginWsRepositorio(String urlBase, Supplier<LoginWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_LOGIN, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Sesion> login(String usuario, String clave) {
        Resultado<Sesion> resultado = invocar(p -> p.login(usuario, clave), "Usuario o clave incorrectos",
                r -> new Sesion(r.getToken(), Perfil.desde(r.getTipo()), Conversor.texto(r.getUsuario())));
        // Un usuario o clave incorrectos no es una sesión vencida, aunque el mensaje hable de sesión.
        if (resultado.isSesionExpirada()) {
            return Resultado.error("Usuario o clave incorrectos");
        }
        if (resultado.isExito() && Conversor.vacioANull(resultado.getDatos().getToken()) == null) {
            return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
        }
        return resultado;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Void> registrar(String cedula, String nombres, String correo, String usuario, String clave) {
        return invocar(p -> p.registrarCliente(cedula, nombres, correo, usuario, clave),
                "No se pudo registrar el cliente", r -> null);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Void> logout(String token) {
        return invocar(p -> p.logout(token), "No se pudo cerrar la sesión", r -> null);
    }
}
