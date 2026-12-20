package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.BoletoRepositorio;
import ec.edu.monster.modelos.interfaces.CompraRepositorio;
import ec.edu.monster.ws.CompraWebService;
import ec.edu.monster.ws.CompraWebService_Service;
import java.util.List;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** CompraWebService: Mis viajes, la factura de una compra y la verificación pública del boleto. */
public class CompraWsRepositorio extends RepositorioWs<CompraWebService>
        implements CompraRepositorio, BoletoRepositorio {

    public CompraWsRepositorio(String urlBase) {
        this(urlBase, () -> new CompraWebService_Service().getCompraWebServicePort());
    }

    CompraWsRepositorio(String urlBase, Supplier<CompraWebService> puertos) {
        super(urlBase, SoapConfig.SERVICIO_COMPRA, puertos);
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<List<Factura>> misCompras(String token) {
        return invocar(p -> p.listarMisCompras(token), "No se pudieron consultar sus compras",
                r -> Conversor.lista(r.getFacturas(), Conversor::factura));
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Factura> factura(String token, long numeroFactura) {
        Resultado<Factura> resultado = invocar(p -> p.consultarFactura(token, numeroFactura), "Factura no registrada",
                r -> Conversor.factura(r.getFactura()));
        return resultado.isExito() && resultado.getDatos() == null ? Resultado.error("Factura no registrada")
                : resultado;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Boleto> consultar(String codigoQr) {
        Resultado<Boleto> resultado = invocar(p -> p.consultarBoleto(codigoQr), "Boleto no registrado",
                r -> Conversor.boleto(r.getBoleto()));
        return resultado.isExito() && resultado.getDatos() == null ? Resultado.error("Boleto no registrado")
                : resultado;
    }
}
