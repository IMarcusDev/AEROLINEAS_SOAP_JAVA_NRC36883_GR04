package ec.edu.monster.controladores;

import ec.edu.monster.filtros.CsrfFilter;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import ec.edu.monster.servicios.ViajeServicio;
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

    // revisado y aprobado por Marcos Escobar: login y registro usan LoginControlador (auto-login tras registro)
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String ruta = req.getServletPath();
        if ("/logout".equals(ruta)) {
            cerrar(req, resp);
            return;
        }
        try {
            if ("/registro".equals(ruta)) {
                registrar(req, resp);
            } else {
                iniciar(req, resp);
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                vista(req, resp, "/registro".equals(ruta) ? "registro" : "login");
            }
        }
    }

    // revisado y aprobado por Marcos Escobar: usa LoginControlador para mensajes «Ingrese el usuario/clave»
    private void iniciar(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        AplicacionWeb actual = AplicacionWeb.de(req.getSession());
        Resultado<Sesion> resultado = actual.crearLoginControlador().login(
                req.getParameter("usuario"), req.getParameter("clave"));
        if (!resultado.isExito() || resultado.getDatos() == null) {
            req.setAttribute("error", resultado.getMensaje());
            vista(req, resp, "login");
            return;
        }
        establecerSesion(req, resp, actual, resultado.getDatos());
    }

    // revisado y aprobado por Marcos Escobar: registra e inicia sesión automáticamente cuando el servidor acepta
    private void registrar(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        AplicacionWeb actual = AplicacionWeb.de(req.getSession());
        Resultado<Sesion> resultado = actual.crearLoginControlador().registrar(
                req.getParameter("cedula"),
                req.getParameter("nombres"),
                req.getParameter("correo"),
                req.getParameter("usuario"),
                req.getParameter("clave"),
                req.getParameter("confirmacion"));
        if (!resultado.isExito()) {
            req.setAttribute("error", resultado.getMensaje());
            vista(req, resp, "registro");
            return;
        }
        if (resultado.getDatos() != null) {
            establecerSesion(req, resp, actual, resultado.getDatos());
            return;
        }
        ir(req, resp, "/login?registrado=1");
    }

    // revisado y aprobado por Marcos Escobar: renueva sesión y CSRF conservando destino y búsqueda en curso
    private void establecerSesion(HttpServletRequest req, HttpServletResponse resp, AplicacionWeb anteriorApp,
                                  Sesion nueva) throws IOException {
        HttpSession sesion = req.getSession();
        String destino = (String) sesion.getAttribute("destinoLogin");
        String anterior = token(req);
        ViajeServicio viajeAnterior = anteriorApp.getViaje();
        if (anterior != null) {
            cerrarSesionSoap(anterior);
        }
        sesion.invalidate();
        sesion = req.getSession();
        CsrfFilter.renovar(sesion);
        AplicacionWeb appNueva = AplicacionWeb.de(sesion);
        copiarViaje(viajeAnterior, appNueva.getViaje());
        appNueva.iniciarSesion(sesion, nueva);
        if (nueva.getPerfil() == Perfil.EMPLEADO) {
            destino = "/admin-oficinas";
        }
        ir(req, resp, destino == null ? "/vuelos" : destino);
    }

    private void copiarViaje(ViajeServicio origen, ViajeServicio destino) {
        if (origen.getSolicitud() != null) {
            destino.nuevaBusqueda(origen.getSolicitud());
            if (origen.getIda() != null) {
                destino.elegirIda(origen.getIda());
            }
            if (origen.getRegreso() != null) {
                destino.elegirRegreso(origen.getRegreso());
            }
        }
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
