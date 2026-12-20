package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Resultado;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/** CreditoWebService.simularAmortizacion: vista previa de la tabla antes de pagar a crédito. */
public interface CreditoRepositorio {

    Resultado<Amortizacion> simular(BigDecimal importe, int plazoMeses);
}
