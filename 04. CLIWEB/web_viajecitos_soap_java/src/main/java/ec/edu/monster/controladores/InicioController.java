package ec.edu.monster.controladores;

import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.CuentaRegresiva;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// revisado y aprobado por Marcos Escobar: muestra la reserva abierta con cuenta regresiva en Inicio
@WebServlet("/inicio")
public class InicioController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("CLIENTE".equals(req.getSession().getAttribute("rol"))) {
            AplicacionWeb app = AplicacionWeb.de(req.getSession());
            CarritoControlador ctrl = app.crearCarritoControlador();
            if (ctrl.actual() != null) {
                ctrl.consultar();
                Carrito carrito = ctrl.actual();
                if (carrito != null && carrito.abierto()) {
                    long segundos = ctrl.segundosRestantes();
                    req.setAttribute("carritoAbierto", carrito);
                    req.setAttribute("segundosRestantes", segundos);
                    req.setAttribute("tiempoTexto", CuentaRegresiva.texto(segundos));
                    req.setAttribute("enAviso", CuentaRegresiva.enAviso(segundos));
                    req.setAttribute("destinoRetomar", CarritoWeb.destinoRetomar(carrito));
                }
            }
        }
        vista(req, resp, "inicio");
    }
}
