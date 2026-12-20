package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.CreditoRepositorio;
import ec.edu.monster.ws.CreditoWebService;
import ec.edu.monster.ws.CreditoWebService_Service;
import java.math.BigDecimal;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** CreditoWebService.simularAmortizacion: tabla de cuotas antes de pagar a crédito. */
public class CreditoWsRepositorio extends RepositorioWs<CreditoWebService> implements CreditoRepositorio {

    public CreditoWsRepositorio(String urlBase) {
        this(urlBase, () -> new CreditoWebService_Service().getCreditoWebServicePort());
    }

    CreditoWsRepositorio(String urlBase, Supplier<CreditoWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_CREDITO, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Amortizacion> simular(BigDecimal importe, int plazoMeses) {
        return invocar(p -> p.simularAmortizacion(importe, plazoMeses), "No se pudo calcular la amortización",
                Conversor::amortizacion);
    }
}
