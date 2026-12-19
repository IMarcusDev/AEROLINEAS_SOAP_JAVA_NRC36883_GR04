package ec.edu.monster.vista;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import ec.edu.monster.R;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.modelos.data.Ciudad;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Hoja inferior con buscador para elegir una ciudad: código IATA grande y nombre. Se cierra con un gesto
 * rápido hacia abajo (BottomSheetBehavior usa la velocidad, no solo la distancia) y entra y sale por el
 * mismo borde. Filtrar no se anima porque se repite con cada letra.
 */
final class HojaCiudades {

    private HojaCiudades() { }

    static void mostrar(Context contexto, String titulo, List<Ciudad> ciudades, Consumer<Ciudad> alElegir) {
        BottomSheetDialog hoja = new BottomSheetDialog(contexto);
        View vista = LayoutInflater.from(contexto).inflate(R.layout.hoja_ciudades, null, false);
        hoja.setContentView(vista);
        hoja.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        hoja.getBehavior().setSkipCollapsed(true);

        ((TextView) vista.findViewById(R.id.textoTituloHoja)).setText(titulo);
        TextView sinCiudades = vista.findViewById(R.id.textoSinCiudades);
        RecyclerView lista = vista.findViewById(R.id.listaCiudades);
        lista.setLayoutManager(new LinearLayoutManager(contexto));
        Adaptador adaptador = new Adaptador(ciudad -> {
            hoja.dismiss();
            alElegir.accept(ciudad);
        });
        lista.setAdapter(adaptador);
        adaptador.mostrar(ciudades);

        EditText buscar = vista.findViewById(R.id.entradaBuscarCiudad);
        buscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                List<Ciudad> filtradas = BusquedaControlador.filtrar(ciudades, s.toString());
                adaptador.mostrar(filtradas);
                sinCiudades.setVisibility(filtradas.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
        hoja.show();
    }

    private static final class Adaptador extends RecyclerView.Adapter<Adaptador.Fila> {
        private final List<Ciudad> ciudades = new ArrayList<>();
        private final Consumer<Ciudad> alElegir;

        Adaptador(Consumer<Ciudad> alElegir) {
            this.alElegir = alElegir;
        }

        @SuppressWarnings("NotifyDataSetChanged")
        void mostrar(List<Ciudad> lista) {
            ciudades.clear();
            ciudades.addAll(lista);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
            return new Fila(LayoutInflater.from(padre.getContext()).inflate(R.layout.item_ciudad, padre, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Fila fila, int posicion) {
            Ciudad c = ciudades.get(posicion);
            fila.codigo.setText(c.getCodigo());
            fila.nombre.setText(c.getNombre());
            fila.detalle.setText(c.getProvincia().isEmpty() ? c.getPais() : c.getProvincia() + ", " + c.getPais());
            fila.itemView.setContentDescription(c.getCodigo() + ", " + c.getNombre());
            fila.itemView.setOnClickListener(v -> alElegir.accept(c));
        }

        @Override
        public int getItemCount() {
            return ciudades.size();
        }

        static final class Fila extends RecyclerView.ViewHolder {
            final TextView codigo;
            final TextView nombre;
            final TextView detalle;

            Fila(View vista) {
                super(vista);
                codigo = vista.findViewById(R.id.textoCodigo);
                nombre = vista.findViewById(R.id.textoNombre);
                detalle = vista.findViewById(R.id.textoDetalle);
            }
        }
    }
}
