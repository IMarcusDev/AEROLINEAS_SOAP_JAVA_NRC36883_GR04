package ec.edu.monster.controladores;

import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;

@WebServlet({"/rutas", "/oficinas"})
public class MapasController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        boolean rutas = "/rutas".equals(req.getServletPath());
        try {
            if (rutas) {
                var resultado = CondorSoap.ciudades().listarCiudades();
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                req.setAttribute("ciudades", resultado.getCiudades());
            } else {
                var resultado = CondorSoap.ciudades().listarOficinasActivas();
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                req.setAttribute("oficinas", resultado.getOficinas());
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, rutas ? "rutas" : "oficinas");
    }
}
