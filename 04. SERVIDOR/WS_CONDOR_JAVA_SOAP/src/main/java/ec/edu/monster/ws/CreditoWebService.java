package ec.edu.monster.ws;

import ec.edu.monster.controladores.CreditoController;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.servicios.Validaciones;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import java.time.LocalDate;

@WebService(serviceName = "CreditoWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class CreditoWebService {
    public CreditoResponseDTO simularAmortizacion(@WebParam(name = "importe") BigDecimal importe,
            @WebParam(name = "plazoMeses") int plazo) {
        return RespuestaSoap.ejecutar(new CreditoResponseDTO(),
                r -> copiar(CreditoController.simular(importe, plazo, LocalDate.now(Validaciones.ZONA)), r));
    }

    public CreditoResponseDTO consultarAmortizacion(@WebParam(name = "token") String token,
            @WebParam(name = "idCredito") long idCredito) {
        return RespuestaSoap.ejecutar(new CreditoResponseDTO(), r -> copiar(CreditoController.consultar(token, idCredito), r));
    }

    private void copiar(CreditoResponseDTO origen, CreditoResponseDTO destino) {
        destino.idCredito = origen.idCredito;
        destino.monto = origen.monto;
        destino.tasaAnual = origen.tasaAnual;
        destino.plazoMeses = origen.plazoMeses;
        destino.valorCuota = origen.valorCuota;
        destino.cuotas = origen.cuotas;
    }
}
