package ec.edu.monster.vista.accesos;

import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Pantalla;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Pantallas de Mis viajes, Verificar boleto, Rutas, Oficinas y Convertir moneda (T4); vista.Pantallas las registra en la ventana. */
public final class PantallasAccesos {

    private PantallasAccesos() { }

    // revisado y aprobado por Marcos Escobar
    public static List<Pantalla> crear(Contexto c) {
        return List.of(new MisViajesPantalla(c), new VerificarPantalla(c), new RutasPantalla(c),
                new OficinasPantalla(c), new ConversionPantalla(c));
    }
}
