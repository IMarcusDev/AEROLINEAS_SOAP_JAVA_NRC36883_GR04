package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.CiudadRepositorio;
import ec.edu.monster.ws.CiudadWebService;
import ec.edu.monster.ws.CiudadWebService_Service;
import java.util.List;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** CiudadWebService: ciudades del buscador y oficinas activas. */
public class CiudadWsRepositorio extends RepositorioWs<CiudadWebService> implements CiudadRepositorio {

    public CiudadWsRepositorio(String urlBase) {
        this(urlBase, () -> new CiudadWebService_Service().getCiudadWebServicePort());
    }

    CiudadWsRepositorio(String urlBase, Supplier<CiudadWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_CIUDAD, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<List<Ciudad>> ciudades() {
        return invocar(CiudadWebService::listarCiudades, "No se pudieron cargar las ciudades",
                r -> Conversor.lista(r.getCiudades(), Conversor::ciudad));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<List<Oficina>> oficinasActivas() {
        return invocar(CiudadWebService::listarOficinasActivas, "No hay oficinas disponibles",
                r -> Conversor.lista(r.getOficinas(), Conversor::oficina));
    }
}
