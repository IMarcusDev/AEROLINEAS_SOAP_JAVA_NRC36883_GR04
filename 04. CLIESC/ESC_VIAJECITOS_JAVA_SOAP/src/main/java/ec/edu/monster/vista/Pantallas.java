package ec.edu.monster.vista;

import ec.edu.monster.vista.accesos.PantallasAccesos;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.compra.PantallasCompra;
import ec.edu.monster.vista.pantallas.BuscarPantalla;
import ec.edu.monster.vista.pantallas.InicioPantalla;
import ec.edu.monster.vista.pantallas.LoginPantalla;
import ec.edu.monster.vista.pantallas.RegistroPantalla;

// revisado y aprobado por Marcos Escobar
/**
 * Registro de las pantallas de la ventana. Para agregar una pantalla basta con crear su clase (que hereda de
 * vista.base.Pantalla y devuelve una clave de vista.base.Claves) y sumarla a la lista de
 * vista.compra.PantallasCompra o vista.accesos.PantallasAccesos (o aquí, con {@code panel.registrar(new MiPantalla(c));}). Si la clave es de la barra lateral (Mis viajes, Verificar boleto,
 * Rutas, Oficinas o Convertir moneda), su botón deja de estar deshabilitado.
 */
public final class Pantallas {

    private Pantallas() { }

    // revisado y aprobado por Marcos Escobar
    static void registrar(PanelPrincipal panel, Contexto c) {
        panel.registrar(new InicioPantalla(c));
        panel.registrar(new LoginPantalla(c));
        panel.registrar(new RegistroPantalla(c));
        panel.registrar(new BuscarPantalla(c));
        PantallasCompra.crear(c).forEach(panel::registrar);
        PantallasAccesos.crear(c).forEach(panel::registrar);
    }
}
