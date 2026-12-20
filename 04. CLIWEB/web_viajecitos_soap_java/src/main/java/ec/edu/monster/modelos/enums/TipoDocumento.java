package ec.edu.monster.modelos.enums;

// revisado y aprobado por Marcos Escobar
/** Documento de un pasajero del carrito: cédula ecuatoriana (módulo 10) o pasaporte (5 a 20 caracteres). */
public enum TipoDocumento {
    CEDULA("Cédula"),
    PASAPORTE("Pasaporte");

    private final String etiqueta;

    TipoDocumento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    // revisado y aprobado por Marcos Escobar
    /** Lee el tipo que envía el servidor; cualquier valor distinto de PASAPORTE se trata como cédula. */
    public static TipoDocumento desde(String texto) {
        return texto != null && PASAPORTE.name().equalsIgnoreCase(texto.trim()) ? PASAPORTE : CEDULA;
    }
}
