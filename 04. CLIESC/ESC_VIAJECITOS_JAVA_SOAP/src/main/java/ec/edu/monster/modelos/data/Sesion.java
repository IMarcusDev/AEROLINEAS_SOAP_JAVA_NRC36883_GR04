package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.Perfil;

// revisado y aprobado por Marcos Escobar
/** Token y datos del usuario mientras dura la sesión; solo vive en memoria, como en REF. */
public class Sesion {
    private final String token;
    private final Perfil perfil;
    private final String usuario;

    public Sesion(String token, Perfil perfil, String usuario) {
        this.token = token;
        this.perfil = perfil;
        this.usuario = usuario;
    }

    public String getToken() {
        return token;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public String getUsuario() {
        return usuario;
    }

    public boolean esEmpleado() {
        return perfil == Perfil.EMPLEADO;
    }
}
