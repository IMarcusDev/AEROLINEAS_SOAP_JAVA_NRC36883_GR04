package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.servicios.SesionServicio;

// revisado y aprobado por Marcos Escobar: tomado de REF sin los datos de cuenta bancaria
public abstract class ControladorConSesion {

    public static final String MENSAJE_SESION_EXPIRADA = "Sesión inválida o vencida";

    protected final SesionServicio sesion;

    protected ControladorConSesion(SesionServicio sesion) {
        this.sesion = sesion;
    }

    protected String getToken() {
        return sesion.getToken();
    }

    public boolean haySesion() {
        return sesion.estaAutenticado();
    }

    public Sesion getSesion() {
        return sesion.getSesion();
    }

    /** Si el servidor rechazó el token, se borra la sesión local. */
    protected <T> Resultado<T> revisarSesion(Resultado<T> resultado) {
        if (resultado.isSesionExpirada()) {
            sesion.limpiar();
        }
        return resultado;
    }
}
