package ec.edu.monster.vista.compra;

import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Pantalla;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Pantallas de Pasajeros, Asientos y Pago (T3); vista.Pantallas las registra en la ventana. */
public final class PantallasCompra {

    private PantallasCompra() { }

    // revisado y aprobado por Marcos Escobar
    public static List<Pantalla> crear(Contexto c) {
        return List.of(new PasajerosPantalla(c), new AsientosPantalla(c), new PagoPantalla(c));
    }
}
