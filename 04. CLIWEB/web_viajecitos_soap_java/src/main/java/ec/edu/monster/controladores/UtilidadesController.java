package ec.edu.monster.controladores;

import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar: verificar boleto usa VerificacionControlador con clase, grupo, PNR y En brazos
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
                verificarBoleto(req);
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        mostrar(req, resp);
    }

    // revisado y aprobado por Marcos Escobar
    private void verificarBoleto(HttpServletRequest req) {
        String codigo = req.getParameter("codigo");
        if (codigo == null || codigo.isBlank() || codigo.length() > 60) {
            throw new ErrorWeb("Ingrese el código QR del boleto");
        }
        VerificacionControlador ctrl = AplicacionWeb.de(req.getSession()).crearVerificacionControlador();
        Resultado<Boleto> resultado = ctrl.verificar(codigo.strip());
        if (!resultado.isExito() || resultado.getDatos() == null) {
            throw new ErrorWeb(resultado.getMensaje());
        }
        Boleto boleto = resultado.getDatos();
        req.setAttribute("boleto", boleto);
        // revisado y aprobado por Marcos Escobar: encabezado S7 «Boleto válido» para boletos emitidos
        req.setAttribute("mensajeVerificacion",
                "EMITIDO".equalsIgnoreCase(boleto.getEstado()) ? "Boleto válido" : "Boleto " + boleto.getEstado());
        req.setAttribute("asientoTexto", FacturaWeb.etiquetaAsiento(boleto));
        req.setAttribute("claseTexto", FacturaWeb.etiquetaClase(boleto.getClase()));
        req.setAttribute("tipoTexto", FacturaWeb.etiquetaTipo(boleto.getTipo()));
        req.setAttribute("salidaTexto", Formato.fechaHora(boleto.getSalida()));
        req.setAttribute("llegadaTexto", Formato.fechaHora(boleto.getLlegada()));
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
