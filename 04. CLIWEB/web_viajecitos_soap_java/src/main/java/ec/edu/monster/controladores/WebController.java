package ec.edu.monster.controladores;

import ec.edu.monster.modelos.servicios.ErrorWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;

public abstract class WebController extends HttpServlet {
    protected void vista(HttpServletRequest req, HttpServletResponse resp, String nombre)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/ec/edu/monster/vista/" + nombre + ".jsp").forward(req, resp);
    }

    protected void ir(HttpServletRequest req, HttpServletResponse resp, String ruta) throws IOException {
        resp.sendRedirect(req.getContextPath() + ruta);
    }

    protected String token(HttpServletRequest req) {
        return (String) req.getSession().getAttribute("token");
    }

    protected int entero(String valor, String nombre) {
        try {
            int numero = Integer.parseInt(valor);
            if (numero > 0) {
                return numero;
            }
        } catch (NumberFormatException e) {
            throw new ErrorWeb(nombre + " no válido");
        }
        throw new ErrorWeb(nombre + " no válido");
    }

    protected boolean mostrarError(HttpServletRequest req, HttpServletResponse resp, RuntimeException error)
            throws IOException {
        if (error instanceof WebServiceException) {
            getServletContext().log("Error al invocar el servidor Cóndor", error);
            req.setAttribute("error", "Servicio no disponible, intente más tarde");
        } else if ("Sesión inválida o vencida".equals(error.getMessage()) && token(req) != null) {
            req.getSession().invalidate();
            ir(req, resp, "/login?vencida=1");
            return false;
        } else {
            req.setAttribute("error", error.getMessage());
        }
        return true;
    }
}
