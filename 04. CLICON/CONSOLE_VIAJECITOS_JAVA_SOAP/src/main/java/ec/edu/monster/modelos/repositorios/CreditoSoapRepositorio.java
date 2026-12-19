package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.CreditoRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.NodoXml;
import ec.edu.monster.modelos.soap.SoapTransporte;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/** CreditoWebService.simularAmortizacion: la misma tabla que registrará pagarCarrito con ese total y plazo. */
public class CreditoSoapRepositorio extends RepositorioSoap implements CreditoRepositorio {

    public CreditoSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_CREDITO, transporte, red);
    }

    @Override
    public Resultado<Amortizacion> simular(BigDecimal importe, int plazoMeses) {
        return invocar(peticion("simularAmortizacion")
                        .parametro("importe", importe.toPlainString())
                        .parametro("plazoMeses", String.valueOf(plazoMeses)),
                "No se pudo calcular la amortización", r -> {
                    NodoXml retorno = r.retorno();
                    return retorno == null ? null : LectorCompra.amortizacion(retorno);
                });
    }
}
