package ec.edu.monster.controladores;

import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
// revisado y aprobado por Marcos Escobar: proxies del paquete único ec.edu.monster.ws
import ec.edu.monster.ws.OficinaDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.math.BigDecimal;

@WebServlet("/admin-oficinas")
public class AdminOficinasController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        mostrar(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String accion = req.getParameter("accion");
            var servicio = CondorSoap.ciudades();
            if ("estado".equals(accion)) {
                var resultado = servicio.cambiarEstadoOficina(token(req), entero(req.getParameter("id"), "Oficina"),
                        req.getParameter("estado"));
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
            } else if ("guardar".equals(accion)) {
                OficinaDTO oficina = leer(req);
                var resultado = oficina.getIdOficina() == 0 ? servicio.registrarOficina(token(req), oficina)
                        : servicio.actualizarOficina(token(req), oficina);
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
            } else {
                throw new ErrorWeb("Operación no válida");
            }
            ir(req, resp, "/admin-oficinas?guardado=1");
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                req.setAttribute("conservarFormulario", "guardar".equals(req.getParameter("accion")));
                mostrar(req, resp);
            }
        }
    }

    private void mostrar(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            var puerto = CondorSoap.ciudades();
            var oficinas = puerto.listarOficinas(token(req));
            CondorSoap.verificar(oficinas.getEstado(), oficinas.getMensaje());
            req.setAttribute("oficinas", oficinas.getOficinas());
            var ciudades = puerto.listarCiudades();
            CondorSoap.verificar(ciudades.getEstado(), ciudades.getMensaje());
            req.setAttribute("ciudades", ciudades.getCiudades());

            if (req.getParameter("editar") != null) {
                int id = entero(req.getParameter("editar"), "Oficina");
                OficinaDTO oficina = oficinas.getOficinas().stream().filter(o -> o.getIdOficina() == id).findFirst()
                        .orElseThrow(() -> new ErrorWeb("Oficina no registrada"));
                req.setAttribute("edicion", oficina);
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, "admin-oficinas");
    }

    private OficinaDTO leer(HttpServletRequest req) {
        OficinaDTO oficina = new OficinaDTO();
        String id = req.getParameter("id");
        oficina.setIdOficina(id == null || id.isBlank() ? 0 : entero(id, "Oficina"));
        oficina.setNombre(req.getParameter("nombre"));
        oficina.setDireccion(req.getParameter("direccion"));
        oficina.setCiudad(req.getParameter("ciudad"));
        oficina.setTipo(req.getParameter("tipo"));
        oficina.setHorario(req.getParameter("horario"));
        oficina.setTelefono(req.getParameter("telefono"));
        try {
            oficina.setLatitud(coordenada(req.getParameter("latitud"), 90));
            oficina.setLongitud(coordenada(req.getParameter("longitud"), 180));
        } catch (NumberFormatException e) {
            throw new ErrorWeb("Ingrese coordenadas válidas");
        }
        return oficina;
    }

    private BigDecimal coordenada(String valor, int limite) {
        if (valor == null || !valor.matches("-?[0-9]{1,3}(\\.[0-9]{1,6})?")) {
            throw new NumberFormatException();
        }
        BigDecimal numero = new BigDecimal(valor);
        if (numero.abs().compareTo(BigDecimal.valueOf(limite)) > 0) {
            throw new NumberFormatException();
        }
        return numero;
    }
}
