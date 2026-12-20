package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Vuelo;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar: pasa las duraciones de vuelo para comparar contra las rutas por carretera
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
                req.setAttribute("duracionesVuelo", duracionesPorRuta(req));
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

    // revisado y aprobado por Marcos Escobar
    private Map<String, String> duracionesPorRuta(HttpServletRequest req) {
        Map<String, String> map = new HashMap<>();
        AplicacionWeb app = AplicacionWeb.de(req.getSession());
        Resultado<List<Vuelo>> catalogo = app.getVueloRepositorio().catalogo(null, null, null);
        if (!catalogo.isExito() || catalogo.getDatos() == null) {
            return map;
        }
        for (Vuelo v : catalogo.getDatos()) {
            if (v.getDuracionMinutos() > 0) {
                String clave = v.getOrigen() + "-" + v.getDestino();
                map.putIfAbsent(clave, Formato.duracion(v.getDuracionMinutos()));
            }
        }
        return map;
    }
}
