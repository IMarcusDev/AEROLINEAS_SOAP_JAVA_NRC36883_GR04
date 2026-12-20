package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;

// revisado y aprobado por Marcos Escobar
public interface LoginRepositorio {
    Resultado<Sesion> login(String usuario, String clave);

    Resultado<Void> registrar(String cedula, String nombres, String correo, String usuario, String clave);

    Resultado<Void> logout(String token);
}
