package ec.edu.monster.modelos.enums;

import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Estado de un asiento en el mapa del carrito: MIO son los retenidos por este mismo carrito. */
public enum EstadoAsiento {
    LIBRE("libre"),
    OCUPADO("ocupado"),
    RETENIDO("retenido por otro cliente"),
    MIO("elegido");

    private final String descripcion;

    EstadoAsiento(String descripcion) {
        this.descripcion = descripcion;
    }

    /** Texto para lectores de pantalla: «Asiento 14C, ventana, libre». */
    public String getDescripcion() {
        return descripcion;
    }

    public static EstadoAsiento desde(String texto) {
        String valor = texto == null ? "" : texto.trim().toUpperCase(Locale.ROOT);
        for (EstadoAsiento estado : values()) {
            if (estado.name().equals(valor)) {
                return estado;
            }
        }
        return OCUPADO;
    }
}
