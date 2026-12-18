package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.EstadoAsiento;

// revisado y aprobado por Marcos Escobar
/** Asiento del mapa del avión, con su estado para este carrito. */
public final class Asiento {

    public static final String PREFERENTE = "PREFERENTE";

    private final String codigo;
    private final String clase;
    private final EstadoAsiento estado;
    private final int fila;
    private final String letra;
    private final boolean salidaEmergencia;
    private final boolean ventana;
    private final Integer numeroPasajero;

    public Asiento(String codigo, String clase, EstadoAsiento estado, int fila, String letra,
                   boolean salidaEmergencia, boolean ventana, Integer numeroPasajero) {
        this.codigo = codigo;
        this.clase = clase;
        this.estado = estado;
        this.fila = fila;
        this.letra = letra;
        this.salidaEmergencia = salidaEmergencia;
        this.ventana = ventana;
        this.numeroPasajero = numeroPasajero;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getClase() {
        return clase;
    }

    public EstadoAsiento getEstado() {
        return estado;
    }

    public int getFila() {
        return fila;
    }

    public String getLetra() {
        return letra;
    }

    public boolean isSalidaEmergencia() {
        return salidaEmergencia;
    }

    public boolean isVentana() {
        return ventana;
    }

    public Integer getNumeroPasajero() {
        return numeroPasajero;
    }

    public boolean preferente() {
        return PREFERENTE.equals(clase);
    }

    /** Un asiento de otro cliente (vendido o retenido) no se puede elegir. */
    public boolean deOtro() {
        return estado == EstadoAsiento.OCUPADO || estado == EstadoAsiento.RETENIDO;
    }
}
