package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.CuotaDTO;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface CreditoRepository {
    long guardar(Connection conexion, long factura, CreditoResponseDTO credito) throws SQLException;

    CreditoResponseDTO consultar(long idCredito, int idCliente) throws SQLException;

    List<CuotaDTO> listarCuotas(Connection conexion, long idCredito) throws SQLException;
}
