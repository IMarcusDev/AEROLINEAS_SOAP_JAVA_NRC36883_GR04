package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import ec.edu.monster.ws.VueloWebService;
import ec.edu.monster.ws.VueloWebService_Service;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** VueloWebService: búsqueda por fecha, vuelo de mayor valor y catálogo. Las fechas viajan como yyyy-MM-dd. */
public class VueloWsRepositorio extends RepositorioWs<VueloWebService> implements VueloRepositorio {

    public VueloWsRepositorio(String urlBase) {
        this(urlBase, () -> new VueloWebService_Service().getVueloWebServicePort());
    }

    VueloWsRepositorio(String urlBase, Supplier<VueloWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_VUELO, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<List<Vuelo>> buscarPorFecha(String origen, String destino, LocalDate fecha) {
        return invocar(p -> p.buscarVuelosPorFecha(origen, destino, fecha(fecha)), "Vuelo no Disponible",
                r -> Conversor.lista(r.getVuelos(), Conversor::vuelo));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Vuelo> mayorValor(String origen, String destino, LocalDate fecha) {
        return invocar(p -> p.obtenerVueloMayorValor(origen, destino, fecha(fecha)), "Vuelo no Disponible",
                r -> Conversor.vuelo(r.getVuelo()));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<List<Vuelo>> catalogo(String origen, String destino, LocalDate fecha) {
        return invocar(p -> p.listarCatalogoVuelos(Conversor.texto(origen), Conversor.texto(destino), fecha(fecha)),
                "No se pudo consultar el catálogo de vuelos", r -> Conversor.lista(r.getVuelos(), Conversor::vuelo));
    }

    private static String fecha(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
    }
}
