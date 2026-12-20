package ec.edu.monster.servicios;

import ec.edu.monster.modelos.data.Ciudad;
import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Ciudades ya descargadas, compartidas por Inicio, Rutas y Resultados para no pedirlas en cada pantalla. */
public class CatalogoServicio {

    private volatile List<Ciudad> ciudades;

    public List<Ciudad> getCiudades() {
        return ciudades;
    }

    public void guardarCiudades(List<Ciudad> lista) {
        ciudades = lista == null ? null : Collections.unmodifiableList(lista);
    }

    public Ciudad ciudad(String codigo) {
        List<Ciudad> lista = ciudades;
        if (lista == null || codigo == null) {
            return null;
        }
        for (Ciudad c : lista) {
            if (c.getCodigo().equalsIgnoreCase(codigo)) {
                return c;
            }
        }
        return null;
    }
}
