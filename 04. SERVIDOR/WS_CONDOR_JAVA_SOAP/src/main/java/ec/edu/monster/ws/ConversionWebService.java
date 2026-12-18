package ec.edu.monster.ws;

import ec.edu.monster.controladores.ConversionController;
import ec.edu.monster.modelos.dto.ConversionResponseDTO;
import ec.edu.monster.servicios.ConversionService;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.math.BigDecimal;

@WebService(serviceName = "ConversionWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class ConversionWebService {
    public ConversionResponseDTO listarMonedas() {
        return RespuestaSoap.ejecutar(new ConversionResponseDTO(), r -> r.monedas.addAll(ConversionService.MONEDAS));
    }

    public ConversionResponseDTO convertirMonto(@WebParam(name = "token") String token,
            @WebParam(name = "importe") BigDecimal importe, @WebParam(name = "monedaDestino") String destino) {
        return RespuestaSoap.ejecutar(new ConversionResponseDTO(),
                r -> ConversionController.convertir(token, importe, destino, r));
    }
}
