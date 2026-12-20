package ec.edu.monster.vista.compra;

import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Pantalla;

// revisado y aprobado por Marcos Escobar
/**
 * Base de Pasajeros, Asientos y Pago: el controlador del carrito y la salida a Inicio cuando la reserva venció o
 * ya no existe, como el regreso al menú de la consola.
 */
abstract class PantallaCompra extends Pantalla {

    protected final CarritoControlador carrito;

    // revisado y aprobado por Marcos Escobar
    protected PantallaCompra(Contexto ctx, String titulo) {
        super(ctx, titulo);
        this.carrito = app.crearCarritoControlador();
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Muestra el error del resultado. Si la reserva venció o ya no existe, vuelve a Inicio con el mensaje en rojo;
     * si venció la sesión, Pantalla ya abrió Iniciar sesión. Devuelve true si la pantalla dejó de ser válida.
     */
    protected boolean falloCompra(Resultado<?> r) {
        boolean salir = fallo(r);
        if (salir && !r.isSesionExpirada()) {
            ApoyoCompra.alInicio(navegador(), r.getMensaje());
        }
        return salir;
    }

    // revisado y aprobado por Marcos Escobar
    /** Sin carrito en el equipo (se canceló o venció) la pantalla no tiene datos: se vuelve a Inicio. */
    protected boolean sinCarrito() {
        if (carrito.actual() != null) {
            return false;
        }
        ApoyoCompra.alInicio(navegador(), CarritoControlador.SIN_CARRITO);
        return true;
    }
}
