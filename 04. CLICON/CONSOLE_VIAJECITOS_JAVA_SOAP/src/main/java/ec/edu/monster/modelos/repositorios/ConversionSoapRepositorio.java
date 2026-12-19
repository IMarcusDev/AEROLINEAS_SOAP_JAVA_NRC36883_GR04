package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.math.BigDecimal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** ConversionWebService: la tasa la consulta el servidor, nunca el teléfono. */
public class ConversionSoapRepositorio extends RepositorioSoap implements ConversionRepositorio {

    public ConversionSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_CONVERSION, transporte, red);
    }

    @Override
    public Resultado<List<String>> monedas() {
        return invocar(peticion("listarMonedas"), "Moneda no disponible", r -> r.textos("monedas"));
    }

    @Override
    public Resultado<Conversion> convertir(String token, BigDecimal importe, String monedaDestino) {
        return invocar(peticion("convertirMonto")
                        .parametro("token", token)
                        .parametro("importe", importe == null ? "" : importe.toPlainString())
                        .parametro("monedaDestino", monedaDestino),
                "No se pudo consultar la tasa de cambio",
                r -> new Conversion(decimal(r.texto("importe")), textoOVacio(r.texto("monedaOrigen")),
                        textoOVacio(r.texto("monedaDestino")), decimal(r.texto("tasa")),
                        decimal(r.texto("convertido"))));
    }
}
