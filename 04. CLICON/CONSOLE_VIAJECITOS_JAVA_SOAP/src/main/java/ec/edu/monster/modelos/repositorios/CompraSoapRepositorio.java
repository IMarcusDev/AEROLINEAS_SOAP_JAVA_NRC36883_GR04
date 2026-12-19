package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.CompraRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.NodoXml;
import ec.edu.monster.modelos.soap.SoapTransporte;

import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** CompraWebService: compras del cliente (encabezados) y una factura completa con detalle y boletos. */
public class CompraSoapRepositorio extends RepositorioSoap implements CompraRepositorio {

    public CompraSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_COMPRA, transporte, red);
    }

    @Override
    public Resultado<List<Factura>> misCompras(String token) {
        return invocar(peticion("listarMisCompras").parametro("token", token), "No se pudieron consultar sus compras",
                r -> {
                    List<Factura> facturas = new ArrayList<>();
                    NodoXml retorno = r.retorno();
                    if (retorno != null) {
                        for (NodoXml f : retorno.hijos("facturas")) {
                            facturas.add(LectorCompra.factura(f));
                        }
                    }
                    return facturas;
                });
    }

    @Override
    public Resultado<Factura> factura(String token, long numeroFactura) {
        return invocar(peticion("consultarFactura").parametro("token", token)
                        .parametro("numeroFactura", String.valueOf(numeroFactura)),
                "Factura no registrada", r -> LectorCompra.factura(CarritoSoapRepositorio.hijo(r, "factura")));
    }
}
