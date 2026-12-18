package ec.edu.monster.ws;

import ec.edu.monster.controladores.CompraController;
import ec.edu.monster.modelos.dto.CompraResponseDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.servicios.ErrorNegocio;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.util.Locale;

@WebService(serviceName = "CompraWebService", targetNamespace = RespuestaSoap.NAMESPACE)
public class CompraWebService {
    public CompraResponseDTO comprarBoleto(@WebParam(name = "token") String token,
            @WebParam(name = "idVuelo") int idVuelo, @WebParam(name = "asiento") String asiento,
            @WebParam(name = "formaPago") String formaPago, @WebParam(name = "plazoMeses") int plazoMeses,
            @WebParam(name = "monedaReferencia") String monedaReferencia,
            @WebParam(name = "claveIdempotencia") String claveIdempotencia) {
        return RespuestaSoap.ejecutar(new CompraResponseDTO(), r -> r.factura = CompraController.comprar(token, idVuelo,
                asiento, leerFormaPago(formaPago), plazoMeses, monedaReferencia, claveIdempotencia));
    }

    public CompraResponseDTO consultarFactura(@WebParam(name = "token") String token,
            @WebParam(name = "numeroFactura") long numeroFactura) {
        return RespuestaSoap.ejecutar(new CompraResponseDTO(), r -> r.factura = CompraController.consultarFactura(token, numeroFactura));
    }

    public CompraResponseDTO listarMisCompras(@WebParam(name = "token") String token) {
        return RespuestaSoap.ejecutar(new CompraResponseDTO(), r -> r.facturas = CompraController.listarCompras(token));
    }

    public CompraResponseDTO consultarBoleto(@WebParam(name = "codigoQr") String codigoQr) {
        return RespuestaSoap.ejecutar(new CompraResponseDTO(), r -> r.boleto = CompraController.consultarBoleto(codigoQr));
    }

    private FormaPago leerFormaPago(String valor) {
        if (valor != null) {
            try {
                return FormaPago.valueOf(valor.strip().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new ErrorNegocio("Forma de pago no válida");
            }
        }
        throw new ErrorNegocio("Forma de pago no válida");
    }
}
