package ec.edu.monster.filtros;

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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

@WebFilter("/*")
public class CsrfFilter implements Filter {
    public static final String CLAVE = "csrf";

    @Override
    public void doFilter(ServletRequest peticion, ServletResponse respuesta, FilterChain siguiente)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) peticion;
        HttpServletResponse resp = (HttpServletResponse) respuesta;
        req.setCharacterEncoding("UTF-8");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
        String ruta = req.getServletPath();
        if (ruta.startsWith("/css/") || ruta.startsWith("/js/") || ruta.startsWith("/img/")) {
            siguiente.doFilter(req, resp);
            return;
        }
        resp.setHeader("Cache-Control", "no-store");
        if ("POST".equals(req.getMethod())) {
            HttpSession sesion = req.getSession(false);
            String esperado = sesion == null ? null : (String) sesion.getAttribute(CLAVE);
            if (!coincide(esperado, req.getParameter(CLAVE))) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Formulario vencido. Regrese a la página e intente otra vez.");
                return;
            }
        } else if ("GET".equals(req.getMethod())) {
            HttpSession sesion = req.getSession();
            synchronized (sesion) {
                if (sesion.getAttribute(CLAVE) == null) {
                    renovar(sesion);
                }
            }
        }
        siguiente.doFilter(req, resp);
    }

    public static void renovar(HttpSession sesion) {
        sesion.setAttribute(CLAVE, UUID.randomUUID().toString());
    }

    public static boolean coincide(String esperado, String recibido) {
        return esperado != null && recibido != null && MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }
}
