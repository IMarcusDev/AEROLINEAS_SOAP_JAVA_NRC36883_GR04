package ec.edu.monster.modelos.data;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Resultado de buscar un tramo: el vuelo de mayor valor (que da obtenerVueloMayorValor), el resto
 * ordenado por valor y, si no hay vuelos ese día, las fechas con vuelos de la misma ruta.
 */
public final class ResultadoBusqueda {
    private final Vuelo mayorValor;
    private final List<Vuelo> otros;
    private final List<LocalDate> fechasConVuelos;

    public ResultadoBusqueda(Vuelo mayorValor, List<Vuelo> otros, List<LocalDate> fechasConVuelos) {
        this.mayorValor = mayorValor;
        this.otros = Collections.unmodifiableList(otros);
        this.fechasConVuelos = Collections.unmodifiableList(fechasConVuelos);
    }

    public Vuelo getMayorValor() {
        return mayorValor;
    }

    public List<Vuelo> getOtros() {
        return otros;
    }

    public List<LocalDate> getFechasConVuelos() {
        return fechasConVuelos;
    }

    public boolean sinVuelos() {
        return mayorValor == null && otros.isEmpty();
    }
}
