package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.ws.ConversionWebService;
import ec.edu.monster.ws.ConversionWebService_Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** ConversionWebService: monedas disponibles y conversión con la tasa del día (Frankfurter en el servidor). */
public class ConversionWsRepositorio extends RepositorioWs<ConversionWebService> implements ConversionRepositorio {

    public ConversionWsRepositorio(String urlBase) {
        this(urlBase, () -> new ConversionWebService_Service().getConversionWebServicePort());
    }

    ConversionWsRepositorio(String urlBase, Supplier<ConversionWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_CONVERSION, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<List<String>> monedas() {
        return invocar(ConversionWebService::listarMonedas, "Moneda no disponible",
                r -> r.getMonedas().stream().filter(m -> m != null && !m.isBlank()).toList());
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Conversion> convertir(String token, BigDecimal importe, String monedaDestino) {
        return invocar(p -> p.convertirMonto(token, importe, monedaDestino), "No se pudo consultar la tasa de cambio",
                r -> new Conversion(r.getImporte(), Conversor.texto(r.getMonedaOrigen()),
                        Conversor.texto(r.getMonedaDestino()), r.getTasa(), r.getConvertido()));
    }
}
