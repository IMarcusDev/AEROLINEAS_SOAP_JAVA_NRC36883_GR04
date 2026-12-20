package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.Resultado;
import java.util.List;

// revisado y aprobado por Marcos Escobar
public interface CiudadRepositorio {
    Resultado<List<Ciudad>> ciudades();

    Resultado<List<Oficina>> oficinasActivas();
}
