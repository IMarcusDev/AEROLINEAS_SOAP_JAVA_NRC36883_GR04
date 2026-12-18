package ec.edu.monster.modelos.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

// revisado y aprobado por Marcos Escobar
/** Asientos que propone el servidor para el grupo (no retiene nada) y su aviso si no van juntos. */
public final class Sugerencia {

    private final Map<Integer, String> asignaciones;
    private final boolean juntos;
    private final String aviso;

    public Sugerencia(Map<Integer, String> asignaciones, boolean juntos, String aviso) {
        this.asignaciones = Collections.unmodifiableMap(new TreeMap<>(asignaciones));
        this.juntos = juntos;
        this.aviso = aviso;
    }

    public Map<Integer, String> getAsignaciones() {
        return asignaciones;
    }

    public boolean isJuntos() {
        return juntos;
    }

    public String getAviso() {
        return aviso;
    }
}
