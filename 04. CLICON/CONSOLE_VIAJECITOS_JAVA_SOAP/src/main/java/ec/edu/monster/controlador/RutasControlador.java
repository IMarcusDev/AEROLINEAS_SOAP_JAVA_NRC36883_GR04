package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ComparacionRutas;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Rutas entre ciudades: ruta por carretera con OSRM desde el teléfono y duración del vuelo directo
 * según el catálogo de Cóndor. Si OSRM falla, se devuelve la comparación sin rutas y con el mensaje.
 */
public class RutasControlador {

    private final VueloRepositorio vuelos;
    private final ProveedorRutas proveedor;

    public RutasControlador(VueloRepositorio vuelos, ProveedorRutas proveedor) {
        this.vuelos = vuelos;
        this.proveedor = proveedor;
    }

    public static String validar(Ciudad origen, Ciudad destino) {
        if (origen == null || destino == null || origen.getCodigo().equalsIgnoreCase(destino.getCodigo())) {
            return RutasLogica.CIUDADES_DISTINTAS;
        }
        if (!origen.tieneUbicacion() || !destino.tieneUbicacion()) {
            return RutasLogica.SIN_RUTA;
        }
        return null;
    }

    public Resultado<ComparacionRutas> comparar(Ciudad origen, Ciudad destino) {
        String error = validar(origen, destino);
        if (error != null) {
            return Resultado.error(error);
        }
        double recta = RutasLogica.distanciaKm(origen.getLatitud(), origen.getLongitud(),
                destino.getLatitud(), destino.getLongitud());
        long minutosVuelo = minutosVuelo(origen.getCodigo(), destino.getCodigo());

        Resultado<ResumenRutas> rutas = proveedor.calcular(origen.getLatitud(), origen.getLongitud(),
                destino.getLatitud(), destino.getLongitud());
        return Resultado.ok(new ComparacionRutas(origen, destino, recta, minutosVuelo,
                rutas.isExito() ? rutas.getDatos() : null, rutas.isExito() ? null : RutasLogica.SIN_RUTA), "");
    }

    /** Duración más corta de los vuelos directos de la ruta (pasados o futuros); -1 si no hay. */
    private long minutosVuelo(String origen, String destino) {
        Resultado<List<Vuelo>> catalogo = vuelos.catalogo(origen, destino, null);
        long minimo = -1;
        if (catalogo.isExito()) {
            for (Vuelo v : catalogo.getDatos()) {
                if (v.getDuracionMinutos() > 0 && (minimo < 0 || v.getDuracionMinutos() < minimo)) {
                    minimo = v.getDuracionMinutos();
                }
            }
        }
        return minimo;
    }
}
