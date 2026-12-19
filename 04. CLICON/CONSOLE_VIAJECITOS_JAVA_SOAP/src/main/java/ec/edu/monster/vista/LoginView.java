package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.vista.utils.Terminal;

// revisado y aprobado por Marcos Escobar
/** ECUD1 y registro de cliente, con las validaciones y los mensajes del móvil. */
public class LoginView extends Pantalla {

    private final LoginControlador login;

    public LoginView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        this.login = app.crearLoginControlador();
    }

    // revisado y aprobado por Marcos Escobar
    /** Devuelve true si al salir hay sesión. Un error mantiene el formulario para otro intento. */
    public boolean mostrar() {
        while (!login.haySesion()) {
            t.titulo("INICIAR SESIÓN", "");
            t.linea("1. Iniciar sesión");
            t.linea("2. Registrarme como cliente");
            t.linea("0. Volver");
            String opcion = t.pedir("\nSeleccione una opción");
            switch (opcion) {
                case "1":
                    iniciarSesion();
                    break;
                case "2":
                    registrar();
                    break;
                case "0":
                    return false;
                default:
                    t.error(Terminal.OPCION_INVALIDA);
            }
        }
        return true;
    }

    private void iniciarSesion() {
        String usuario = t.pedir("Usuario");
        String clave = t.pedirClave("Clave");
        ValidacionResultado validacion = login.validarLogin(usuario, clave);
        if (!validacion.isValido()) {
            t.error(validacion.getMensaje());
            return;
        }
        t.procesando();
        Resultado<Sesion> r = login.login(usuario, clave);
        if (r.isExito()) {
            t.exito("Bienvenido, " + r.getDatos().getUsuario());
        } else {
            t.error(r.getMensaje());
        }
    }

    private void registrar() {
        t.vacia();
        t.linea("Complete sus datos. Al terminar, la sesión se inicia sola.");
        String cedula = t.pedir("Cédula");
        String nombres = t.pedir("Nombres y apellidos");
        String correo = t.pedir("Correo");
        String usuario = t.pedir("Usuario");
        String clave = t.pedirClave("Clave");
        String confirmacion = t.pedirClave("Confirme la clave");
        ValidacionResultado validacion = login.validarRegistro(cedula, nombres, correo, usuario, clave, confirmacion);
        if (!validacion.isValido()) {
            t.error(validacion.getMensaje());
            return;
        }
        t.procesando();
        Resultado<Sesion> r = login.registrar(cedula, nombres, correo, usuario, clave, confirmacion);
        if (!r.isExito()) {
            t.error(r.getMensaje());
            return;
        }
        t.exito(r.getMensaje());
        if (r.getDatos() == null) {
            t.aviso("Inicie sesión con su usuario y clave.");
        }
    }

    /** Cierra la sesión; el carrito del equipo se borra, pero el servidor lo conserva mientras siga vigente. */
    public void cerrarSesion() {
        login.logout();
        app.getCarrito().limpiar();
        t.exito("Sesión cerrada");
    }
}
