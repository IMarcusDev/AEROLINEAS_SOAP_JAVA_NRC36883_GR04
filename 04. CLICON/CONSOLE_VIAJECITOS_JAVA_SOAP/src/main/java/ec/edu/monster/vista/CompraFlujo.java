package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.vista.utils.Terminal;

// revisado y aprobado por Marcos Escobar
/**
 * Pasos de la compra con el carrito: Pasajeros, Asientos y Pago. Cada pantalla devuelve si se avanza, se
 * retrocede o se vuelve al menú; volver desde Pasajeros deja el carrito abierto para «Retomar reserva».
 */
public class CompraFlujo {

    public static final int PASAJEROS = 0;
    public static final int ASIENTOS = 1;
    public static final int PAGO = 2;

    /** Resultado de cada paso. */
    enum Paso { SIGUIENTE, ATRAS, MENU }

    private final AplicacionTerminal app;
    private final Terminal t;

    public CompraFlujo(AplicacionTerminal app, Terminal t) {
        this.app = app;
        this.t = t;
    }

    // revisado y aprobado por Marcos Escobar
    public void ejecutar(int pasoInicial) {
        int paso = pasoInicial;
        while (true) {
            Paso r;
            switch (paso) {
                case PASAJEROS:
                    r = new PasajerosView(app, t).mostrar();
                    break;
                case ASIENTOS:
                    r = new AsientosView(app, t).mostrar();
                    break;
                default:
                    r = new PagoView(app, t).mostrar();
                    break;
            }
            if (r == Paso.MENU || r == Paso.ATRAS && paso == PASAJEROS || r == Paso.SIGUIENTE && paso == PAGO) {
                return;
            }
            paso += r == Paso.SIGUIENTE ? 1 : -1;
        }
    }

    /**
     * Paso desde el que se retoma una reserva, como «Retomar» del móvil: Pago si todos tienen asiento, Pasajeros
     * si aún no se registraron y Asientos en los demás casos.
     */
    public static int pasoParaRetomar(Carrito carrito) {
        if (carrito.isListoParaPagar()) {
            return PAGO;
        }
        return carrito.getPasajeros().isEmpty() ? PASAJEROS : ASIENTOS;
    }
}
