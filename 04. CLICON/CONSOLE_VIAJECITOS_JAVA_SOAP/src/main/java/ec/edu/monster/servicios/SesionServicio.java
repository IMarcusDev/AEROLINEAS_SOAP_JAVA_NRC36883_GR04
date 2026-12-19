package ec.edu.monster.servicios;

import ec.edu.monster.modelos.data.Sesion;

// revisado y aprobado por Marcos Escobar
/** Guarda el token mientras la aplicación está abierta. Como en REF, no se escribe en el teléfono. */
public class SesionServicio {

    private volatile Sesion sesion;

    public Sesion getSesion() {
        return sesion;
    }

    public String getToken() {
        Sesion actual = sesion;
        return actual != null ? actual.getToken() : null;
    }

    public boolean estaAutenticado() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public void iniciar(Sesion nueva) {
        sesion = nueva;
    }

    public void limpiar() {
        sesion = null;
    }
}
