package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Reserva;
import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.util.Base64;

@WebServlet({"/factura", "/compras"})
public class FacturaController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        boolean historial = "/compras".equals(req.getServletPath());
        try {
            if (historial) {
                var resultado = CondorSoap.compra().listarMisCompras(token(req));
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                req.setAttribute("facturas", resultado.getFacturas());
            } else {
                var resultado = CondorSoap.compra().consultarFactura(token(req), numero(req.getParameter("numero")));
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                var factura = resultado.getFactura();
                req.setAttribute("factura", factura);
                if (factura.getQrPng() != null) {
                    req.setAttribute("png", Base64.getEncoder().encodeToString(factura.getQrPng()));
                }
                req.setAttribute("cuotas", factura.getCuotas());
                if (factura.getValorCuota() != null && !"USD".equals(factura.getMonedaReferencia())) {
                    req.setAttribute("cuotaEquivalente",
                            Reserva.equivalente(factura.getValorCuota(), factura.getTasa(), factura.getMonedaReferencia()));
                }
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, historial ? "compras" : "factura");
    }

    private long numero(String texto) {
        try {
            long numero = Long.parseLong(texto);
            if (numero > 0) {
                return numero;
            }
        } catch (NumberFormatException e) {
            throw new ErrorWeb("Número de factura no válido");
        }
        throw new ErrorWeb("Número de factura no válido");
    }
}
