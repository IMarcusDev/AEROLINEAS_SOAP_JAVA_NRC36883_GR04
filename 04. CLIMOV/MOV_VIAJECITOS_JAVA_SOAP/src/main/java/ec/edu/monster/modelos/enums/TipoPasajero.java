package ec.edu.monster.modelos.enums;

import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Tipo de pasajero según la edad a la fecha del primer vuelo, con los mismos límites del servidor. */
public enum TipoPasajero {
    ADULTO("Adulto"),
    NINO("Niño"),
    INFANTE("Infante");

    private final String etiqueta;

    TipoPasajero(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static TipoPasajero desde(String texto) {
        String valor = texto == null ? "" : texto.trim().toUpperCase(Locale.ROOT);
        for (TipoPasajero tipo : values()) {
            if (tipo.name().equals(valor)) {
                return tipo;
            }
        }
        return ADULTO;
    }
}
