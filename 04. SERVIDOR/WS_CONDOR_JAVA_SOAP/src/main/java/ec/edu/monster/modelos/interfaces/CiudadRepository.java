package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.dto.CiudadDTO;
import ec.edu.monster.modelos.dto.OficinaDTO;
import java.sql.SQLException;
import java.util.List;

public interface CiudadRepository {
    List<CiudadDTO> listarCiudades() throws SQLException;

    List<OficinaDTO> listarOficinas(boolean soloActivas) throws SQLException;

    OficinaDTO guardar(OficinaDTO oficina) throws SQLException;

    OficinaDTO cambiarEstado(int idOficina, String estado) throws SQLException;
}
