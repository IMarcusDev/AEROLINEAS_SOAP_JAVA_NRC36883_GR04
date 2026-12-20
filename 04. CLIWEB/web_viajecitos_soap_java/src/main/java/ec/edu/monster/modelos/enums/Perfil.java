package ec.edu.monster.modelos.enums;

import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Tipo de usuario que devuelve el login de Cóndor. */
public enum Perfil {
    CLIENTE,
    EMPLEADO;

    public static Perfil desde(String texto) {
        String valor = texto == null ? "" : texto.trim().toUpperCase(Locale.ROOT);
        return valor.contains("EMPLEADO") ? EMPLEADO : CLIENTE;
    }
}
