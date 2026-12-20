package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Vuelo;
import java.time.LocalDate;
import java.util.List;

// revisado y aprobado por Marcos Escobar
public interface VueloRepositorio {
    /** buscarVuelosPorFecha: vuelos programados del día, ordenados por valor de mayor a menor. */
    Resultado<List<Vuelo>> buscarPorFecha(String origen, String destino, LocalDate fecha);

    /** obtenerVueloMayorValor: el vuelo más caro del día que todavía tiene asientos. */
    Resultado<Vuelo> mayorValor(String origen, String destino, LocalDate fecha);

    /** listarCatalogoVuelos: todos los vuelos con su situación; origen, destino y fecha son opcionales. */
    Resultado<List<Vuelo>> catalogo(String origen, String destino, LocalDate fecha);
}
