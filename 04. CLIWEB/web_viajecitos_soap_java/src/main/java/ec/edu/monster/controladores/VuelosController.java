package ec.edu.monster.controladores;

import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
// revisado y aprobado por Marcos Escobar: proxies del paquete único ec.edu.monster.ws
import ec.edu.monster.ws.VueloDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

@WebServlet("/vuelos")
public class VuelosController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            var ciudades = CondorSoap.ciudades().listarCiudades();
            CondorSoap.verificar(ciudades.getEstado(), ciudades.getMensaje());
            req.setAttribute("ciudades", ciudades.getCiudades());
            Map<String, String> nombres = new HashMap<>();
            ciudades.getCiudades().forEach(ciudad -> nombres.put(ciudad.getCodigo(), ciudad.getNombre()));
            req.setAttribute("nombresCiudades", nombres);

            cargarCatalogo(req);
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, "vuelos");
    }

    private void cargarCatalogo(HttpServletRequest req) {
        var resultado = CondorSoap.vuelos().listarCatalogoVuelos(req.getParameter("origen"),
                req.getParameter("destino"), req.getParameter("fecha"));
        CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
        req.setAttribute("vuelos", resultado.getVuelos());
        if (req.getParameter("buscar") != null) {
            resultado.getVuelos().stream()
                    .filter(vuelo -> "DISPONIBLE".equals(vuelo.getSituacion()))
                    .max(Comparator.comparing(VueloDTO::getValor))
                    .ifPresent(vuelo -> req.setAttribute("mayor", vuelo));
        }
    }
}
