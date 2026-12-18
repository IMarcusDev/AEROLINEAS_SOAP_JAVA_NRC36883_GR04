package ec.edu.monster.vista;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.core.util.Consumer;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import ec.edu.monster.R;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.vista.diseno.Haptica;

// revisado y aprobado por Marcos Escobar
/**
 * Hoja inferior para contar adultos, niños e infantes con las reglas de la sección 5.1: al menos un adulto,
 * hasta 9 en total y un adulto distinto por infante. Los botones que romperían una regla se deshabilitan.
 */
final class HojaPasajeros {

    private HojaPasajeros() { }

    static void mostrar(Context contexto, ConteoPasajeros inicial, Consumer<ConteoPasajeros> alTerminar) {
        BottomSheetDialog hoja = new BottomSheetDialog(contexto);
        View vista = LayoutInflater.from(contexto).inflate(R.layout.hoja_pasajeros, null, false);
        hoja.setContentView(vista);
        hoja.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        hoja.getBehavior().setSkipCollapsed(true);

        ConteoPasajeros[] conteo = {inicial};
        View adultos = vista.findViewById(R.id.filaAdultos);
        View ninos = vista.findViewById(R.id.filaNinos);
        View infantes = vista.findViewById(R.id.filaInfantes);
        etiquetas(adultos, R.string.adultos, R.string.adultos_detalle);
        etiquetas(ninos, R.string.ninos, R.string.ninos_detalle);
        etiquetas(infantes, R.string.infantes, R.string.infantes_detalle);

        Runnable[] pintar = new Runnable[1];
        pintar[0] = () -> {
            ConteoPasajeros c = conteo[0];
            pintarFila(adultos, c.getAdultos(), c.puedeQuitarAdulto(), c.puedeAgregarAdulto());
            pintarFila(ninos, c.getNinos(), c.getNinos() > 0, c.puedeAgregarNino());
            pintarFila(infantes, c.getInfantes(), c.getInfantes() > 0, c.puedeAgregarInfante());
        };
        pintar[0].run();

        enlazar(adultos, -1, v -> conteo[0] = conteo[0].conAdultos(conteo[0].getAdultos() - 1), pintar[0]);
        enlazar(adultos, 1, v -> conteo[0] = conteo[0].conAdultos(conteo[0].getAdultos() + 1), pintar[0]);
        enlazar(ninos, -1, v -> conteo[0] = conteo[0].conNinos(conteo[0].getNinos() - 1), pintar[0]);
        enlazar(ninos, 1, v -> conteo[0] = conteo[0].conNinos(conteo[0].getNinos() + 1), pintar[0]);
        enlazar(infantes, -1, v -> conteo[0] = conteo[0].conInfantes(conteo[0].getInfantes() - 1), pintar[0]);
        enlazar(infantes, 1, v -> conteo[0] = conteo[0].conInfantes(conteo[0].getInfantes() + 1), pintar[0]);

        vista.findViewById(R.id.botonListo).setOnClickListener(v -> {
            hoja.dismiss();
            alTerminar.accept(conteo[0]);
        });
        hoja.show();
    }

    /** «1 adulto», «2 adultos, 1 niño, 1 infante». */
    static String resumen(ConteoPasajeros c) {
        StringBuilder texto = new StringBuilder();
        texto.append(c.getAdultos()).append(c.getAdultos() == 1 ? " adulto" : " adultos");
        if (c.getNinos() > 0) {
            texto.append(", ").append(c.getNinos()).append(c.getNinos() == 1 ? " niño" : " niños");
        }
        if (c.getInfantes() > 0) {
            texto.append(", ").append(c.getInfantes()).append(c.getInfantes() == 1 ? " infante" : " infantes");
        }
        return texto.toString();
    }

    private static void etiquetas(View fila, int tipo, int detalle) {
        ((TextView) fila.findViewById(R.id.textoTipo)).setText(tipo);
        ((TextView) fila.findViewById(R.id.textoTipoDetalle)).setText(detalle);
        String nombre = fila.getContext().getString(tipo);
        fila.findViewById(R.id.botonMenos).setContentDescription(fila.getContext().getString(R.string.quitar) + " " + nombre);
        fila.findViewById(R.id.botonMas).setContentDescription(fila.getContext().getString(R.string.agregar) + " " + nombre);
    }

    private static void pintarFila(View fila, int cantidad, boolean puedeQuitar, boolean puedeAgregar) {
        ((TextView) fila.findViewById(R.id.textoCantidad)).setText(String.valueOf(cantidad));
        fila.findViewById(R.id.botonMenos).setEnabled(puedeQuitar);
        fila.findViewById(R.id.botonMas).setEnabled(puedeAgregar);
    }

    /** El número cambia sin animación porque se toca varias veces seguidas; solo hay un tic háptico. */
    private static void enlazar(View fila, int sentido, Consumer<View> cambio, Runnable pintar) {
        View boton = fila.findViewById(sentido < 0 ? R.id.botonMenos : R.id.botonMas);
        boton.setOnClickListener(v -> {
            cambio.accept(v);
            Haptica.tic(v);
            pintar.run();
        });
    }
}
