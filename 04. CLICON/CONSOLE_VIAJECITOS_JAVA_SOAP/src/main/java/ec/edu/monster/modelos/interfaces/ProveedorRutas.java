package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Resultado;

// revisado y aprobado por Marcos Escobar
/** Rutas por carretera con OSRM. La ubicación del teléfono nunca va al servidor de Cóndor. */
public interface ProveedorRutas {
    Resultado<ResumenRutas> calcular(double latitudOrigen, double longitudOrigen,
                                     double latitudDestino, double longitudDestino);
}
