package ec.edu.monster.modelos.data;

import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
/** Lo que el cliente pide en el buscador: ruta, fechas y pasajeros. Sin fecha de regreso es solo ida. */
public final class SolicitudBusqueda {
    private final String origen;
    private final String destino;
    private final LocalDate ida;
    private final LocalDate regreso;
    private final ConteoPasajeros pasajeros;

    public SolicitudBusqueda(String origen, String destino, LocalDate ida, LocalDate regreso,
                             ConteoPasajeros pasajeros) {
        this.origen = origen;
        this.destino = destino;
        this.ida = ida;
        this.regreso = regreso;
        this.pasajeros = pasajeros;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public LocalDate getIda() {
        return ida;
    }

    public LocalDate getRegreso() {
        return regreso;
    }

    public ConteoPasajeros getPasajeros() {
        return pasajeros;
    }

    public boolean idaYRegreso() {
        return regreso != null;
    }
}
