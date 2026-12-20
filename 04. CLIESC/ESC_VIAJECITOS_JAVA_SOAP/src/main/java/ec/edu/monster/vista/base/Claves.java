package ec.edu.monster.vista.base;

import ec.edu.monster.modelos.data.Carrito;

// revisado y aprobado por Marcos Escobar
/**
 * Claves de las pantallas en el CardLayout de PanelPrincipal. Una pantalla nueva devuelve una de estas claves
 * en Pantalla.clave() y se registra con una línea en ec.edu.monster.vista.Pantallas.
 */
public final class Claves {

    public static final String INICIO = "inicio";
    public static final String LOGIN = "login";
    public static final String REGISTRO = "registro";
    public static final String BUSCAR = "buscar";
    /** Compra (T3): Pasajeros, Asientos y Pago; la factura se abre en un JDialog. */
    public static final String PASAJEROS = "pasajeros";
    public static final String ASIENTOS = "asientos";
    public static final String PAGO = "pago";
    /** Accesos (T4). Rutas recibe una SolicitudRuta como parámetro de Navegador.mostrar. */
    public static final String MIS_VIAJES = "misViajes";
    public static final String VERIFICAR = "verificar";
    public static final String RUTAS = "rutas";
    public static final String OFICINAS = "oficinas";
    public static final String CONVERSION = "conversion";

    private Claves() { }

    // revisado y aprobado por Marcos Escobar
    /**
     * Pantalla desde la que se retoma una reserva, como «Retomar» del móvil y la consola: Pago si todos tienen
     * asiento, Pasajeros si aún no se registraron y Asientos en los demás casos.
     */
    public static String paraRetomar(Carrito carrito) {
        if (carrito.isListoParaPagar()) {
            return PAGO;
        }
        return carrito.getPasajeros().isEmpty() ? PASAJEROS : ASIENTOS;
    }
}
