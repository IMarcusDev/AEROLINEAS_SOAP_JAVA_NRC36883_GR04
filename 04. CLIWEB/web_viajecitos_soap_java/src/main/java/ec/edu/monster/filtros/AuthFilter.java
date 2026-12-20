package ec.edu.monster.filtros;

import ec.edu.monster.controladores.CarritoWeb;
import ec.edu.monster.modelos.data.Busqueda;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebFilter({"/compra", "/carrito", "/factura", "/compras", "/admin-oficinas"})
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest peticion, ServletResponse respuesta, FilterChain siguiente)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) peticion;
        HttpServletResponse resp = (HttpServletResponse) respuesta;
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("token") == null) {
            guardarDestino(req);
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        String rol = (String) sesion.getAttribute("rol");
        if (!permitido(req.getServletPath(), rol)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "No tiene permiso para acceder a esta página");
            return;
        }
        siguiente.doFilter(req, resp);
    }

    public static boolean permitido(String ruta, String rol) {
        return "/admin-oficinas".equals(ruta) ? "EMPLEADO".equals(rol) : "CLIENTE".equals(rol);
    }

    // revisado y aprobado por Marcos Escobar: guarda también destino seguro de /carrito tras login
    private void guardarDestino(HttpServletRequest req) {
        if (!"GET".equals(req.getMethod())) {
            return;
        }
        String ruta = req.getServletPath();
        if ("/carrito".equals(ruta)) {
            String destino = CarritoWeb.destinoCarrito(req.getParameter("ida"), req.getParameter("regreso"));
            if (destino != null) {
                req.getSession().setAttribute("destinoLogin", destino);
            } else {
                req.getSession().setAttribute("destinoLogin", "/carrito");
            }
            return;
        }
        if (!"/compra".equals(ruta)) {
            return;
        }
        try {
            int vuelo = Integer.parseInt(req.getParameter("vuelo"));
            String origen = req.getParameter("origen");
            String destino = req.getParameter("destino");
            Busqueda.validarRuta(origen, destino);
            if (vuelo > 0) {
                req.getSession().setAttribute("destinoLogin",
                        "/compra?vuelo=" + vuelo + "&origen=" + origen + "&destino=" + destino);
            }
        } catch (NumberFormatException | ErrorWeb e) {
            req.getSession().removeAttribute("destinoLogin");
        }
    }
}
