package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.TipoPasajero;
import java.time.LocalDateTime;

// revisado y aprobado por Marcos Escobar
/** Boleto que devuelve consultarBoleto: uno por pasajero y tramo. Los infantes no tienen asiento. */
public final class Boleto {
    private final long id;
    private final String pasajero;
    private final String numeroVuelo;
    private final String origen;
    private final String destino;
    private final LocalDateTime salida;
    private final LocalDateTime llegada;
    private final String asiento;
    private final String estado;
    private final String codigoReserva;
    private final TipoPasajero tipo;
    private final String acompanante;
    private final String codigoQr;
    private final String clase;
    private final int grupoAbordaje;
    private final byte[] qrPng;

    public Boleto(long id, String pasajero, String numeroVuelo, String origen, String destino, LocalDateTime salida,
                  LocalDateTime llegada, String asiento, String estado, String codigoReserva, TipoPasajero tipo,
                  String acompanante, String codigoQr, String clase, int grupoAbordaje, byte[] qrPng) {
        this.id = id;
        this.pasajero = pasajero;
        this.numeroVuelo = numeroVuelo;
        this.origen = origen;
        this.destino = destino;
        this.salida = salida;
        this.llegada = llegada;
        this.asiento = asiento;
        this.estado = estado;
        this.codigoReserva = codigoReserva;
        this.tipo = tipo;
        this.acompanante = acompanante;
        this.codigoQr = codigoQr;
        this.clase = clase;
        this.grupoAbordaje = grupoAbordaje;
        this.qrPng = qrPng;
    }

    /** Imagen PNG del código QR que genera el servidor, o null si la operación no la envía. */
    public byte[] getQrPng() {
        return qrPng;
    }

    public long getId() {
        return id;
    }

    public String getPasajero() {
        return pasajero;
    }

    public String getNumeroVuelo() {
        return numeroVuelo;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public LocalDateTime getSalida() {
        return salida;
    }

    public LocalDateTime getLlegada() {
        return llegada;
    }

    public String getAsiento() {
        return asiento;
    }

    public String getEstado() {
        return estado;
    }

    public String getCodigoReserva() {
        return codigoReserva;
    }

    public TipoPasajero getTipo() {
        return tipo;
    }

    public String getAcompanante() {
        return acompanante;
    }

    public String getCodigoQr() {
        return codigoQr;
    }

    public String getClase() {
        return clase;
    }

    public int getGrupoAbordaje() {
        return grupoAbordaje;
    }

    public boolean esInfante() {
        return tipo == TipoPasajero.INFANTE;
    }
}
