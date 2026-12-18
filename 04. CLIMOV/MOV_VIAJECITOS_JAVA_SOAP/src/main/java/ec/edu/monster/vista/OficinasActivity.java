package ec.edu.monster.vista;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.OficinasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.OficinaUbicada;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

// revisado y aprobado por Marcos Escobar
/**
 * Oficinas y aeropuertos: mapa y lista sincronizados. Con GPS o un punto marcado (mantener presionado el
 * mapa o escribir coordenadas) se ordenan por cercanía; sin punto, por nombre. La ubicación solo se usa en
 * el teléfono y en OSRM, nunca va al servidor de Cóndor.
 */
public class OficinasActivity extends PantallaActivity {

    private OficinasControlador controlador;
    private MapView mapa;
    private TextView textoOrden;
    private TextView textoError;
    private View cargando;
    private RecyclerView listaVista;
    private final Adaptador adaptador = new Adaptador();

    private List<Oficina> oficinas = new ArrayList<>();
    private List<OficinaUbicada> ordenadas = new ArrayList<>();
    private final List<Marker> marcadores = new ArrayList<>();
    private double latitud = Double.NaN;
    private double longitud = Double.NaN;
    private Marker marcadorPunto;
    private Polyline rutaDibujada;
    private int elegida = -1;
    private String textoRutaElegida;
    private ActivityResultLauncher<String[]> permisoUbicacion;

    @Override
    protected int layout() {
        return R.layout.activity_oficinas;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        barra.setTitle(R.string.oficinas_titulo);
        controlador = app().crearOficinasControlador();

        mapa = findViewById(R.id.mapa);
        Mapas.configurar(mapa);
        textoOrden = findViewById(R.id.textoOrden);
        textoError = findViewById(R.id.textoErrorOficinas);
        cargando = findViewById(R.id.cargandoOficinas);
        listaVista = findViewById(R.id.listaOficinas);
        listaVista.setLayoutManager(new LinearLayoutManager(this));
        listaVista.setAdapter(adaptador);

        permisoUbicacion = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                concedidos -> {
                    boolean alguno = false;
                    for (Map.Entry<String, Boolean> p : concedidos.entrySet()) {
                        alguno |= p.getValue();
                    }
                    if (alguno) {
                        ubicar();
                    } else {
                        Vistas.error(textoError, getString(R.string.permiso_ubicacion));
                    }
                });

        findViewById(R.id.botonUbicacion).setOnClickListener(v -> pedirUbicacion());
        findViewById(R.id.botonCoordenadas).setOnClickListener(v -> pedirCoordenadas());
        Pulsable.aplicar(findViewById(R.id.botonUbicacion), findViewById(R.id.botonCoordenadas));

        // Mantener presionado el mapa marca el punto de referencia.
        mapa.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                Haptica.tic(mapa);
                fijarPunto(p.getLatitude(), p.getLongitude());
                return true;
            }
        }));
        cargar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
    }

    @Override
    protected void onPause() {
        mapa.onPause();
        super.onPause();
    }

    private void cargar() {
        Movimiento.mostrar(cargando);
        tareas().ejecutar(controlador::oficinas, r -> {
            if (!activa()) {
                return;
            }
            Movimiento.ocultar(cargando);
            if (!r.isExito()) {
                Vistas.error(textoError, r.getMensaje());
                return;
            }
            oficinas = r.getDatos();
            ordenar(true);
        }, e -> {
            Movimiento.ocultar(cargando);
            Vistas.error(textoError, getString(R.string.sin_servidor));
        });
    }

    private void ordenar(boolean primeraVez) {
        Oficina antes = elegida >= 0 && elegida < ordenadas.size() ? ordenadas.get(elegida).getOficina() : null;
        ordenadas = controlador.ordenar(oficinas, latitud, longitud);
        if (ordenadas.isEmpty()) {
            Vistas.error(textoError, RutasLogica.SIN_OFICINAS);
        }
        elegida = -1;
        if (antes != null) {
            for (int i = 0; i < ordenadas.size(); i++) {
                if (ordenadas.get(i).getOficina().getId() == antes.getId()) {
                    elegida = i;
                }
            }
        }
        textoOrden.setText(Double.isNaN(latitud) ? R.string.ordenadas_nombre : R.string.ordenadas_distancia);
        adaptador.notifyDataSetChanged();
        dibujarMarcadores(primeraVez);
        if (primeraVez) {
            Movimiento.entrar(listaVista, 0);
        }
    }

    private void dibujarMarcadores(boolean encuadrar) {
        for (Marker m : marcadores) {
            mapa.getOverlays().remove(m);
        }
        marcadores.clear();
        List<GeoPoint> puntos = new ArrayList<>();
        for (int i = 0; i < ordenadas.size(); i++) {
            Oficina o = ordenadas.get(i).getOficina();
            boolean esElegida = i == elegida;
            int color = esElegida ? R.color.marcador_elegido
                    : o.esAeropuerto() ? R.color.marcador_aeropuerto : R.color.marcador_oficina;
            Marker m = Mapas.marcador(mapa, o.getLatitud(), o.getLongitud(), o.getNombre(),
                    o.esAeropuerto() ? R.drawable.ic_avion : R.drawable.ic_oficina, Vistas.color(this, color));
            int indice = i;
            m.setOnMarkerClickListener((marcador, vista) -> {
                elegir(indice, false);
                return true;
            });
            marcadores.add(m);
            mapa.getOverlays().add(m);
            puntos.add(m.getPosition());
        }
        mapa.invalidate();
        if (encuadrar) {
            Mapas.encuadrar(mapa, puntos);
        }
    }

    /** Elegir en el mapa desplaza la lista; elegir en la lista mueve el mapa. */
    private void elegir(int indice, boolean desdeLista) {
        int anterior = elegida;
        elegida = indice;
        textoRutaElegida = null;
        quitarRuta();
        if (anterior >= 0) {
            adaptador.notifyItemChanged(anterior);
        }
        adaptador.notifyItemChanged(indice);
        dibujarMarcadores(false);
        Oficina o = ordenadas.get(indice).getOficina();
        if (desdeLista) {
            mapa.getController().animateTo(new GeoPoint(o.getLatitud(), o.getLongitud()), 14.0, 500L);
        } else {
            listaVista.smoothScrollToPosition(indice);
        }
    }

    private void pedirUbicacion() {
        boolean fino = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean grueso = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (fino || grueso) {
            ubicar();
        } else {
            permisoUbicacion.launch(new String[] {Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @SuppressLint("MissingPermission")
    private void ubicar() {
        LocationManager gestor = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (gestor == null) {
            Vistas.error(textoError, getString(R.string.ubicacion_no_disponible));
            return;
        }
        String proveedor = gestor.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : gestor.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (proveedor == null) {
            Vistas.error(textoError, getString(R.string.ubicacion_no_disponible));
            return;
        }
        Location ultima = gestor.getLastKnownLocation(proveedor);
        if (ultima != null && System.currentTimeMillis() - ultima.getTime() < 5 * 60 * 1000) {
            fijarPunto(ultima.getLatitude(), ultima.getLongitude());
            return;
        }
        Movimiento.mostrar(cargando);
        LocationManagerCompat.getCurrentLocation(gestor, proveedor, (android.os.CancellationSignal) null, ContextCompat.getMainExecutor(this),
                ubicacion -> {
                    Movimiento.ocultar(cargando);
                    if (ubicacion == null) {
                        Vistas.error(textoError, getString(R.string.ubicacion_no_disponible));
                    } else {
                        fijarPunto(ubicacion.getLatitude(), ubicacion.getLongitude());
                    }
                });
    }

    private void pedirCoordenadas() {
        View vista = LayoutInflater.from(this).inflate(R.layout.dialogo_coordenadas, null, false);
        TextInputLayout campoLat = vista.findViewById(R.id.campoLatitud);
        TextInputLayout campoLon = vista.findViewById(R.id.campoLongitud);
        if (!Double.isNaN(latitud)) {
            campoLat.getEditText().setText(String.valueOf(latitud));
            campoLon.getEditText().setText(String.valueOf(longitud));
        }
        androidx.appcompat.app.AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ingresar_coordenadas)
                .setView(vista)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.aplicar, null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    double[] punto = OficinasControlador.leerCoordenadas(Vistas.texto(campoLat.getEditText()),
                            Vistas.texto(campoLon.getEditText()));
                    if (punto == null) {
                        Vistas.errorCampo(campoLat, RutasLogica.COORDENADAS_INVALIDAS);
                        return;
                    }
                    dialogo.dismiss();
                    fijarPunto(punto[0], punto[1]);
                }));
        dialogo.show();
    }

    private void fijarPunto(double lat, double lon) {
        Vistas.ocultar(textoError);
        latitud = lat;
        longitud = lon;
        if (marcadorPunto != null) {
            mapa.getOverlays().remove(marcadorPunto);
        }
        marcadorPunto = Mapas.marcador(mapa, lat, lon, getString(R.string.usar_mi_ubicacion), R.drawable.ic_mi_ubicacion,
                Vistas.color(this, R.color.exito));
        mapa.getOverlays().add(marcadorPunto);
        quitarRuta();
        ordenar(false);
        if (!ordenadas.isEmpty()) {
            List<GeoPoint> encuadre = new ArrayList<>();
            encuadre.add(new GeoPoint(lat, lon));
            Oficina cercana = ordenadas.get(0).getOficina();
            encuadre.add(new GeoPoint(cercana.getLatitud(), cercana.getLongitud()));
            Mapas.encuadrar(mapa, encuadre);
            listaVista.smoothScrollToPosition(0);
        }
    }

    private void comoLlegar(int indice) {
        if (Double.isNaN(latitud)) {
            Vistas.error(textoError, OficinasControlador.SIN_PUNTO);
            return;
        }
        Oficina o = ordenadas.get(indice).getOficina();
        double lat = latitud;
        double lon = longitud;
        Movimiento.mostrar(cargando);
        tareas().ejecutar(() -> controlador.comoLlegar(lat, lon, o), r -> mostrarRuta(indice, r), e -> {
            Movimiento.ocultar(cargando);
            Vistas.error(textoError, RutasLogica.SIN_RUTA);
        });
    }

    private void mostrarRuta(int indice, Resultado<ResumenRutas> resultado) {
        if (!activa()) {
            return;
        }
        Movimiento.ocultar(cargando);
        if (!resultado.isExito()) {
            Vistas.error(textoError, resultado.getMensaje());
            return;
        }
        Ruta ruta = resultado.getDatos().getRutas().get(resultado.getDatos().getMasCorta());
        quitarRuta();
        List<GeoPoint> puntos = Mapas.puntos(ruta.getPuntos());
        rutaDibujada = Mapas.linea(mapa, puntos, Vistas.color(this, R.color.ruta_elegida), 6, false);
        mapa.getOverlays().add(1, rutaDibujada);
        mapa.invalidate();
        Mapas.encuadrar(mapa, puntos);
        textoRutaElegida = getString(R.string.por_carretera) + ": " + Formato.distancia(ruta.getDistanciaM() / 1000)
                + " · " + Formato.duracion(RutasLogica.minutos(ruta.getDuracionS()));
        adaptador.notifyItemChanged(indice);
    }

    private void quitarRuta() {
        if (rutaDibujada != null) {
            mapa.getOverlays().remove(rutaDibujada);
            rutaDibujada = null;
            mapa.invalidate();
        }
    }

    private final class Adaptador extends RecyclerView.Adapter<Adaptador.Fila> {

        @NonNull
        @Override
        public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
            View vista = LayoutInflater.from(padre.getContext()).inflate(R.layout.item_oficina, padre, false);
            Pulsable.aplicar(vista);
            return new Fila(vista);
        }

        @Override
        public void onBindViewHolder(@NonNull Fila fila, int posicion) {
            OficinaUbicada ubicada = ordenadas.get(posicion);
            Oficina o = ubicada.getOficina();
            boolean esElegida = posicion == elegida;
            fila.nombre.setText(o.getNombre());
            String tipo = getString(o.esAeropuerto() ? R.string.tipo_aeropuerto : R.string.tipo_oficina);
            fila.tipo.setText(tipo + " · " + o.getCiudad());
            fila.icono.setImageResource(o.esAeropuerto() ? R.drawable.ic_avion : R.drawable.ic_oficina);
            fila.icono.setBackgroundResource(o.esAeropuerto() ? R.drawable.fondo_chip_acento : R.drawable.fondo_chip);
            fila.icono.setColorFilter(Vistas.color(OficinasActivity.this,
                    o.esAeropuerto() ? R.color.acento : R.color.sobre_primario_suave));
            fila.distancia.setText(ubicada.tieneDistancia() ? Formato.distancia(ubicada.getDistanciaKm()) : "");
            fila.direccion.setText(o.getDireccion());
            fila.horario.setText(o.getHorario());
            fila.horario.setVisibility(o.getHorario().isEmpty() ? View.GONE : View.VISIBLE);
            fila.acciones.setVisibility(esElegida ? View.VISIBLE : View.GONE);
            fila.llamar.setVisibility(o.getTelefono().isEmpty() ? View.GONE : View.VISIBLE);
            fila.ruta.setVisibility(esElegida && textoRutaElegida != null ? View.VISIBLE : View.GONE);
            fila.ruta.setText(textoRutaElegida);
            fila.tarjeta.setStrokeColor(Vistas.color(OficinasActivity.this, esElegida ? R.color.primario : R.color.borde));
            fila.tarjeta.setContentDescription(o.getNombre() + ", " + tipo + ", " + o.getDireccion()
                    + (ubicada.tieneDistancia() ? ", " + Formato.distancia(ubicada.getDistanciaKm()) : ""));
            fila.tarjeta.setOnClickListener(v -> elegir(fila.getBindingAdapterPosition(), true));
            fila.comoLlegar.setOnClickListener(v -> comoLlegar(fila.getBindingAdapterPosition()));
            fila.llamar.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + o.getTelefono()))));
        }

        @Override
        public int getItemCount() {
            return ordenadas.size();
        }

        final class Fila extends RecyclerView.ViewHolder {
            final com.google.android.material.card.MaterialCardView tarjeta;
            final ImageView icono;
            final TextView nombre;
            final TextView tipo;
            final TextView distancia;
            final TextView direccion;
            final TextView horario;
            final View acciones;
            final View comoLlegar;
            final View llamar;
            final TextView ruta;

            Fila(View vista) {
                super(vista);
                tarjeta = (com.google.android.material.card.MaterialCardView) vista;
                icono = vista.findViewById(R.id.iconoOficina);
                nombre = vista.findViewById(R.id.textoNombreOficina);
                tipo = vista.findViewById(R.id.textoTipoOficina);
                distancia = vista.findViewById(R.id.textoDistancia);
                direccion = vista.findViewById(R.id.textoDireccion);
                horario = vista.findViewById(R.id.textoHorario);
                acciones = vista.findViewById(R.id.grupoAccionesOficina);
                comoLlegar = vista.findViewById(R.id.botonComoLlegar);
                llamar = vista.findViewById(R.id.botonLlamar);
                ruta = vista.findViewById(R.id.textoRutaOficina);
            }
        }
    }
}
