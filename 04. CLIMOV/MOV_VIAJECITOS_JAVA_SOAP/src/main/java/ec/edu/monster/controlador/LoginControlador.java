package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Inicio de sesión, registro de clientes y cierre de sesión. */
public class LoginControlador extends ControladorConSesion {

    private final LoginRepositorio repositorio;

    public LoginControlador(LoginRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    public ValidacionResultado validarLogin(String usuario, String clave) {
        return ValidadorDatos.validarLogin(usuario, clave);
    }

    public Resultado<Sesion> login(String usuario, String clave) {
        ValidacionResultado validacion = validarLogin(usuario, clave);
        if (!validacion.isValido()) {
            return Resultado.error(validacion.getMensaje());
        }
        Resultado<Sesion> resultado = repositorio.login(usuario.trim().toLowerCase(Locale.ROOT), clave);
        if (resultado.isExito()) {
            sesion.iniciar(resultado.getDatos());
        }
        return resultado;
    }

    public ValidacionResultado validarRegistro(String cedula, String nombres, String correo, String usuario,
                                               String clave, String confirmacion) {
        return ValidadorDatos.validarRegistro(cedula, nombres, correo, usuario, clave, confirmacion);
    }

    /**
     * Registra al cliente y, si el servidor lo acepta, inicia su sesión con la misma clave, como hacen las
     * aplicaciones de aerolínea. Si el inicio falla, el registro sigue siendo válido.
     */
    public Resultado<Sesion> registrar(String cedula, String nombres, String correo, String usuario, String clave,
                                       String confirmacion) {
        ValidacionResultado validacion = validarRegistro(cedula, nombres, correo, usuario, clave, confirmacion);
        if (!validacion.isValido()) {
            return Resultado.error(validacion.getMensaje());
        }
        String usuarioNormalizado = usuario.trim().toLowerCase(Locale.ROOT);
        Resultado<Void> registro = repositorio.registrar(cedula.trim(), nombres.trim(),
                correo.trim().toLowerCase(Locale.ROOT), usuarioNormalizado, clave);
        if (!registro.isExito()) {
            return Resultado.error(registro.getMensaje());
        }
        Resultado<Sesion> inicio = repositorio.login(usuarioNormalizado, clave);
        if (inicio.isExito()) {
            sesion.iniciar(inicio.getDatos());
            return Resultado.ok(inicio.getDatos(), "Cliente registrado");
        }
        return Resultado.ok(null, "Cliente registrado");
    }

    /** Cierra la sesión en el servidor y la borra del teléfono aunque el servidor no responda. */
    public Resultado<Void> logout() {
        String token = getToken();
        sesion.limpiar();
        if (token == null) {
            return Resultado.ok(null, "Sesión cerrada");
        }
        repositorio.logout(token);
        return Resultado.ok(null, "Sesión cerrada");
    }
}
