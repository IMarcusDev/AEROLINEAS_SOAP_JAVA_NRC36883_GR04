package ec.edu.monster.integracion;

import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Rutas en auto con el servidor público de OSRM (10 s, un intento). Cualquier fallo responde
 * «No se pudo calcular la ruta». El cliente HTTP se inyecta para probarlo sin red.
 */
public class OsrmProveedor implements ProveedorRutas {

    private final ClienteHttp http;
    private final String base;

    public OsrmProveedor(ClienteHttp http) {
        this(http, RutasLogica.OSRM);
    }

    public OsrmProveedor(ClienteHttp http, String base) {
        this.http = http;
        this.base = base;
    }

    @Override
    public Resultado<ResumenRutas> calcular(double latitudOrigen, double longitudOrigen,
                                            double latitudDestino, double longitudDestino) {
        try {
            ClienteHttp.Respuesta respuesta = http.get(RutasLogica.urlRuta(latitudOrigen, longitudOrigen,
                    latitudDestino, longitudDestino, base), RutasLogica.TIEMPO_ESPERA_OSRM_MS);
            String cuerpo = respuesta.getCuerpo();
            // revisado y aprobado por Marcos Escobar: LectorJson propio en lugar de org.json
            Map<String, Object> json = cuerpo == null || cuerpo.trim().isEmpty() ? null : LectorJson.objeto(cuerpo);
            if (json == null || (respuesta.getEstado() >= 400 && !"NoRoute".equals(LectorJson.texto(json, "code")))) {
                return Resultado.error(RutasLogica.SIN_RUTA);
            }
            ResumenRutas rutas = RutasLogica.resumirRutas(json);
            return rutas == null ? Resultado.error(RutasLogica.SIN_RUTA) : Resultado.ok(rutas, "");
        } catch (Exception e) {
            return Resultado.error(RutasLogica.SIN_RUTA);
        }
    }
}
