package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import ec.edu.monster.R;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import java.util.Collections;
import java.util.List;

public class CatalogoVuelosActivity extends PantallaActivity {

    static final String EXTRA_ORIGEN = "ec.edu.monster.catalogo.origen";
    static final String EXTRA_DESTINO = "ec.edu.monster.catalogo.destino";
    static final String EXTRA_FECHA = "ec.edu.monster.catalogo.fecha";

    private BusquedaControlador busqueda;
    private EditText filtro;
    private TextView estadoCatalogo;
    private View progreso;
    private View reintentar;
    private RecyclerView lista;
    private VuelosAdapter adaptador;
    private List<Vuelo> disponibles;

    @Override
    protected int layout() {
        return R.layout.activity_catalogo_vuelos;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        barra.setTitle(R.string.catalogo_vuelos);
        busqueda = app().crearBusquedaControlador();
        filtro = findViewById(R.id.entradaFiltroVuelos);
        estadoCatalogo = findViewById(R.id.estadoCatalogoVuelos);
        progreso = findViewById(R.id.progresoCatalogoVuelos);
        reintentar = findViewById(R.id.reintentarCatalogoVuelos);
        lista = findViewById(R.id.listaCatalogoVuelos);
        lista.setLayoutManager(new LinearLayoutManager(this));
        adaptador = new VuelosAdapter();
        adaptador.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        lista.setAdapter(adaptador);

        filtro.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence texto, int inicio, int cantidad, int despues) { }

            @Override
            public void onTextChanged(CharSequence texto, int inicio, int antes, int cantidad) {
                mostrarCoincidencias();
                lista.scrollToPosition(0);
            }

            @Override
            public void afterTextChanged(Editable texto) { }
        });
        reintentar.setOnClickListener(v -> cargar());
        cargar();
    }

    private void cargar() {
        estadoCatalogo.setVisibility(View.GONE);
        reintentar.setVisibility(View.GONE);
        progreso.setVisibility(View.VISIBLE);
        tareas().ejecutar(() -> {
            Resultado<List<Vuelo>> resultado = busqueda.vuelosDisponibles();
            if (resultado.isExito() && !resultado.getDatos().isEmpty()) {
                busqueda.ciudades();
            }
            return resultado;
        }, this::mostrar, e -> mostrar(Resultado.error(getString(R.string.sin_servidor))));
    }

    private void mostrar(Resultado<List<Vuelo>> resultado) {
        if (!activa()) {
            return;
        }
        progreso.setVisibility(View.GONE);
        estadoCatalogo.setVisibility(View.VISIBLE);
        if (!resultado.isExito()) {
            estadoCatalogo.setText(resultado.getMensaje());
            reintentar.setVisibility(View.VISIBLE);
            return;
        }
        disponibles = resultado.getDatos();
        mostrarCoincidencias();
    }

    private void mostrarCoincidencias() {
        if (disponibles == null) {
            return;
        }
        List<Vuelo> coincidencias = busqueda.filtrarVuelos(disponibles, filtro.getText().toString());
        adaptador.actualizar(coincidencias);
        if (disponibles.isEmpty()) {
            estadoCatalogo.setText(R.string.catalogo_vuelos_vacio);
        } else if (coincidencias.isEmpty()) {
            estadoCatalogo.setText(R.string.catalogo_vuelos_sin_coincidencias);
        } else {
            int cantidad = coincidencias.size();
            estadoCatalogo.setText(getResources().getQuantityString(R.plurals.catalogo_vuelos_cantidad, cantidad, cantidad));
        }
    }

    private void usar(Vuelo vuelo) {
        Intent inicio = new Intent(this, InicioActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_ORIGEN, vuelo.getOrigen())
                .putExtra(EXTRA_DESTINO, vuelo.getDestino())
                .putExtra(EXTRA_FECHA, vuelo.getSalida().toLocalDate().toString());
        startActivity(inicio);
    }

    private class VuelosAdapter extends RecyclerView.Adapter<Tarjeta> {
        private List<Vuelo> vuelos = Collections.emptyList();

        void actualizar(List<Vuelo> nuevos) {
            vuelos = nuevos;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Tarjeta onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
            View vista = LayoutInflater.from(padre.getContext()).inflate(R.layout.item_vuelo, padre, false);
            return new Tarjeta(vista);
        }

        @Override
        public void onBindViewHolder(@NonNull Tarjeta tarjeta, int posicion) {
            Vuelo vuelo = vuelos.get(posicion);
            View vista = tarjeta.itemView;
            TarjetaVuelo.llenar(vista, vuelo, false, null);
            String fecha = Formato.fechaLarga(vuelo.getSalida().toLocalDate());
            String ruta = busqueda.nombreCiudad(vuelo.getOrigen()) + " → " + busqueda.nombreCiudad(vuelo.getDestino());
            TextView detalle = vista.findViewById(R.id.textoNumeroModelo);
            detalle.setText(fecha + " · " + vuelo.getNumero() + "\n" + ruta);
            vista.setContentDescription(vista.getContentDescription() + ", " + fecha + ", " + ruta + ", "
                    + getString(R.string.catalogo_vuelos_usar));
            vista.setOnClickListener(v -> usar(vuelo));
        }

        @Override
        public int getItemCount() {
            return vuelos.size();
        }
    }

    private static class Tarjeta extends RecyclerView.ViewHolder {
        Tarjeta(View vista) {
            super(vista);
        }
    }
}
