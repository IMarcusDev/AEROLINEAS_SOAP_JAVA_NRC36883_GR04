package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import java.math.BigDecimal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
public interface ConversionRepositorio {
    Resultado<List<String>> monedas();

    Resultado<Conversion> convertir(String token, BigDecimal importe, String monedaDestino);
}
