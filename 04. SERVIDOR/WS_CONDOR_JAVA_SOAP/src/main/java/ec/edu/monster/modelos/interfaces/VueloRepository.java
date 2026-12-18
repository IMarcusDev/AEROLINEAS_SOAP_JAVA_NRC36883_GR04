package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.VueloDTO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface VueloRepository {
    List<VueloDTO> buscar(String origen, String destino, LocalDate fecha) throws SQLException;

    List<VueloDTO> listarCatalogo(String origen, String destino, LocalDate fecha) throws SQLException;

    List<AsientoDTO> listarAsientos(int idVuelo) throws SQLException;
}
