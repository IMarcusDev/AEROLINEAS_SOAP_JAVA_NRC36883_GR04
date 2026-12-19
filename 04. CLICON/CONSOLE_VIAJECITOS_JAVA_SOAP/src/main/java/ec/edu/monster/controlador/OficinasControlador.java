package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.OficinaUbicada;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.interfaces.CiudadRepositorio;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Oficinas y mostradores activos, ordenados por cercanía al GPS o a un punto marcado, o por nombre. */
public class OficinasControlador {

    public static final String SIN_PUNTO = "Use su ubicación o marque un punto en el mapa";

    private final CiudadRepositorio repositorio;
    private final ProveedorRutas rutas;

    public OficinasControlador(CiudadRepositorio repositorio, ProveedorRutas rutas) {
        this.repositorio = repositorio;
        this.rutas = rutas;
    }

    public Resultado<List<Oficina>> oficinas() {
        Resultado<List<Oficina>> resultado = repositorio.oficinasActivas();
        if (resultado.isExito() && (resultado.getDatos() == null || resultado.getDatos().isEmpty())) {
            return Resultado.error(RutasLogica.SIN_OFICINAS);
        }
        return resultado;
    }

    /** Sin punto de referencia (NaN), se ordenan por nombre. */
    public List<OficinaUbicada> ordenar(List<Oficina> oficinas, double latitud, double longitud) {
        return RutasLogica.ordenar(oficinas, latitud, longitud);
    }

    // revisado y aprobado por Marcos Escobar
    /** «Cómo llegar»: ruta por carretera desde el punto de referencia hasta la oficina. */
    public Resultado<ResumenRutas> comoLlegar(double latitud, double longitud, Oficina oficina) {
        if (!RutasLogica.coordenadasValidas(latitud, longitud)) {
            return Resultado.error(SIN_PUNTO);
        }
        return rutas.calcular(latitud, longitud, oficina.getLatitud(), oficina.getLongitud());
    }

    /** Coordenadas escritas a mano como {latitud, longitud}, o null si no son válidas. */
    public static double[] leerCoordenadas(String latitud, String longitud) {
        Double lat = RutasLogica.leerCoordenada(latitud);
        Double lon = RutasLogica.leerCoordenada(longitud);
        return RutasLogica.coordenadasValidas(lat, lon) ? new double[] {lat, lon} : null;
    }
}
