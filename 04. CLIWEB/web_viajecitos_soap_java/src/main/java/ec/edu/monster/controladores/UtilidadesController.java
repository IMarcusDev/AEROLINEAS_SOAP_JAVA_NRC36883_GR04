package ec.edu.monster.controladores;

import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.math.BigDecimal;

@WebServlet({"/verificar-boleto", "/conversion"})
public class UtilidadesController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        mostrar(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            if ("/conversion".equals(req.getServletPath())) {
                if (token(req) == null) {
                    ir(req, resp, "/login");
                    return;
                }
                var resultado = CondorSoap.conversion().convertirMonto(token(req), importe(req.getParameter("importe")),
                        req.getParameter("moneda"));
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                req.setAttribute("conversion", resultado);
            } else {
                String codigo = req.getParameter("codigo");
                if (codigo == null || codigo.isBlank() || codigo.length() > 60) {
                    throw new ErrorWeb("Ingrese el código QR del boleto");
                }
                var resultado = CondorSoap.compra().consultarBoleto(codigo.strip());
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                req.setAttribute("boleto", resultado.getBoleto());
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        mostrar(req, resp);
    }

    private void mostrar(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("/conversion".equals(req.getServletPath())) {
            try {
                var resultado = CondorSoap.conversion().listarMonedas();
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                req.setAttribute("monedas", resultado.getMonedas());
            } catch (ErrorWeb | WebServiceException e) {
                if (!mostrarError(req, resp, e)) {
                    return;
                }
            }
            vista(req, resp, "conversion");
        } else {
            vista(req, resp, "verificar-boleto");
        }
    }

    private BigDecimal importe(String valor) {
        if (valor == null || !valor.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            throw new ErrorWeb("Ingrese un importe válido en USD");
        }
        return new BigDecimal(valor);
    }
}
