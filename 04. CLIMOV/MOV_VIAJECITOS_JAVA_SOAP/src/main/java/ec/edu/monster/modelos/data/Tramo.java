package ec.edu.monster.modelos.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

// revisado y aprobado por Marcos Escobar
/** Vuelo del carrito con los asientos que este carrito retiene en él (número de pasajero → asiento). */
public final class Tramo {

    private final int orden;
    private final Vuelo vuelo;
    private final Map<Integer, String> asignaciones;

    public Tramo(int orden, Vuelo vuelo, Map<Integer, String> asignaciones) {
        this.orden = orden;
        this.vuelo = vuelo;
        this.asignaciones = Collections.unmodifiableMap(new TreeMap<>(asignaciones));
    }

    public int getOrden() {
        return orden;
    }

    public Vuelo getVuelo() {
        return vuelo;
    }

    public Map<Integer, String> getAsignaciones() {
        return asignaciones;
    }
}
