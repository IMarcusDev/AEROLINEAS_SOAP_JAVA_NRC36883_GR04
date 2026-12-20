package ec.edu.monster.controladores;

import ec.edu.monster.filtros.CsrfFilter;
import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;

@WebServlet({"/login", "/registro", "/logout"})
public class SesionController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (req.getServletPath()) {
            case "/registro" -> vista(req, resp, "registro");
            case "/login" -> vista(req, resp, "login");
            default -> resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String ruta = req.getServletPath();
        if ("/logout".equals(ruta)) {
            cerrar(req, resp);
            return;
        }
        try {
            if ("/registro".equals(ruta)) {
                var resultado = CondorSoap.login().registrarCliente(req.getParameter("cedula"),
                        req.getParameter("nombres"), req.getParameter("correo"), req.getParameter("usuario"),
                        req.getParameter("clave"));
                CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
                ir(req, resp, "/login?registrado=1");
            } else {
                iniciar(req, resp);
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                vista(req, resp, "/registro".equals(ruta) ? "registro" : "login");
            }
        }
    }

    // revisado y aprobado por Marcos Escobar: el contenedor de la sesión nueva toma el token de los atributos
    private void iniciar(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var resultado = CondorSoap.login().login(req.getParameter("usuario"), req.getParameter("clave"));
        CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
        HttpSession sesion = req.getSession();
        String destino = (String) sesion.getAttribute("destinoLogin");
        String anterior = token(req);
        if (anterior != null) {
            cerrarSesionSoap(anterior);
        }
        sesion.invalidate();
        sesion = req.getSession();
        CsrfFilter.renovar(sesion);
        sesion.setAttribute("token", resultado.getToken());
        sesion.setAttribute("usuario", resultado.getUsuario());
        sesion.setAttribute("rol", resultado.getTipo());
        AplicacionWeb.de(sesion);
        if ("EMPLEADO".equals(resultado.getTipo())) {
            destino = "/admin-oficinas";
        }
        ir(req, resp, destino == null ? "/vuelos" : destino);
    }

    // revisado y aprobado por Marcos Escobar: borra también la sesión y el carrito del contenedor
    private void cerrar(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String tokenActual = token(req);
        HttpSession sesion = req.getSession();
        AplicacionWeb.cerrarSesion(sesion);
        sesion.invalidate();
        if (tokenActual != null) {
            cerrarSesionSoap(tokenActual);
        }
        ir(req, resp, "/inicio");
    }

    private void cerrarSesionSoap(String token) {
        try {
            CondorSoap.login().logout(token);
        } catch (WebServiceException e) {
            getServletContext().log("No se pudo cerrar la sesión en Cóndor", e);
        }
    }
}
