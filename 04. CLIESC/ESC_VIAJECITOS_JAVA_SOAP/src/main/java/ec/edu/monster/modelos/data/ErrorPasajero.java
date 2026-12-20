package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.Campo;

// revisado y aprobado por Marcos Escobar
/** Primer error del formulario de pasajeros: en qué tarjeta (desde 0), en qué campo y con qué mensaje. */
public final class ErrorPasajero {

    private final int indice;
    private final Campo campo;
    private final String mensaje;

    public ErrorPasajero(int indice, Campo campo, String mensaje) {
        this.indice = indice;
        this.campo = campo;
        this.mensaje = mensaje;
    }

    /** -1 si el error es del grupo (por ejemplo, ningún adulto). */
    public int getIndice() {
        return indice;
    }

    public Campo getCampo() {
        return campo;
    }

    public String getMensaje() {
        return mensaje;
    }
}
