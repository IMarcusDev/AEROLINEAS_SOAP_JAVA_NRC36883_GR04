package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import ec.edu.monster.R;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.RutasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ComparacionRutas;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

// revisado y aprobado por Marcos Escobar
/**
 * Rutas entre ciudades: la ruta por carretera más corta resaltada, las alternativas en color tenue y la
 * línea punteada del vuelo. Si OSRM falla se conservan los marcadores y la línea del vuelo.
 */
public class RutasActivity extends PantallaActivity {

    public static final String EXTRA_ORIGEN = "origen";
    public static final String EXTRA_DESTINO = "destino";

    private BusquedaControlador busqueda;
    private RutasControlador controlador;
    private MapView mapa;
    private TextView textoError;
    private View cargando;
    private View grupoComparacion;
    private List<Ciudad> ciudades;
    private Ciudad desde;
    private Ciudad hasta;
    private ComparacionRutas comparacion;
    private int rutaResaltada = -1;

    @Override
    protected int layout() {
        return R.layout.activity_rutas;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        barra.setTitle(R.string.rutas_titulo);
        busqueda = app().crearBusquedaControlador();
        controlador = app().crearRutasControlador();

        mapa = findViewById(R.id.mapa);
        Mapas.configurar(mapa);
        textoError = findViewById(R.id.textoErrorRuta);
        cargando = findViewById(R.id.cargandoRuta);
        grupoComparacion = findViewById(R.id.grupoComparacion);

        findViewById(R.id.selectorDesde).setOnClickListener(v -> elegir(true));
        findViewById(R.id.selectorHasta).setOnClickListener(v -> elegir(false));
        findViewById(R.id.botonIntercambiarRuta).setOnClickListener(v -> {
            Ciudad antes = desde;
            desde = hasta;
            hasta = antes;
            Movimiento.girar(v);
            pintarCiudades();
        });
        findViewById(R.id.botonCalcular).setOnClickListener(v -> calcular());
        Pulsable.aplicar(findViewById(R.id.botonCalcular), findViewById(R.id.botonIntercambiarRuta));

        String origen = getIntent().getStringExtra(EXTRA_ORIGEN);
        String destino = getIntent().getStringExtra(EXTRA_DESTINO);
        tareas().ejecutar(busqueda::ciudades, r -> {
            if (!activa()) {
                return;
            }
            if (!r.isExito()) {
                Vistas.error(textoError, r.getMensaje());
                return;
            }
            ciudades = r.getDatos();
            desde = app().getCatalogo().ciudad(origen);
            hasta = app().getCatalogo().ciudad(destino);
            pintarCiudades();
            if (desde != null && hasta != null && estado == null) {
                calcular();
            }
        }, e -> Vistas.error(textoError, getString(R.string.sin_servidor)));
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

    private void elegir(boolean esDesde) {
        if (ciudades == null) {
            return;
        }
        HojaCiudades.mostrar(this, getString(esDesde ? R.string.desde : R.string.hasta), ciudades, ciudad -> {
            if (esDesde) {
                desde = ciudad;
            } else {
                hasta = ciudad;
            }
            Vistas.ocultar(textoError);
            pintarCiudades();
        });
    }

    private void pintarCiudades() {
        pintar(desde, R.id.textoCodigoDesde, R.id.textoNombreDesde, R.string.ciudad_origen);
        pintar(hasta, R.id.textoCodigoHasta, R.id.textoNombreHasta, R.string.ciudad_destino);
        dibujar();
    }

    private void pintar(Ciudad ciudad, int codigo, int nombre, int vacio) {
        ((TextView) findViewById(codigo)).setText(ciudad == null ? getString(R.string.sin_dato_iata) : ciudad.getCodigo());
        ((TextView) findViewById(nombre)).setText(ciudad == null ? getString(vacio) : ciudad.getNombre());
    }

    private void calcular() {
        String error = RutasControlador.validar(desde, hasta);
        if (error != null) {
            Vistas.error(textoError, error);
            return;
        }
        Vistas.ocultar(textoError);
        comparacion = null;
        dibujar();
        Movimiento.mostrar(cargando);
        Ciudad o = desde;
        Ciudad d = hasta;
        tareas().ejecutar(() -> controlador.comparar(o, d), this::mostrar, e -> {
            Movimiento.ocultar(cargando);
            Vistas.error(textoError, RutasLogica.SIN_RUTA);
        });
    }

    private void mostrar(Resultado<ComparacionRutas> resultado) {
        if (!activa()) {
            return;
        }
        Movimiento.ocultar(cargando);
        if (!resultado.isExito()) {
            Vistas.error(textoError, resultado.getMensaje());
            return;
        }
        comparacion = resultado.getDatos();
        ResumenRutas rutas = comparacion.getRutas();
        rutaResaltada = rutas == null ? -1 : rutas.getMasCorta();
        if (comparacion.getErrorRuta() != null) {
            Vistas.error(textoError, comparacion.getErrorRuta());
        }
        pintarComparacion();
        dibujar();
    }

    private void pintarComparacion() {
        TextView avion = findViewById(R.id.textoTiempoAvion);
        TextView detalleAvion = findViewById(R.id.textoDetalleAvion);
        TextView carretera = findViewById(R.id.textoTiempoCarretera);
        TextView detalleCarretera = findViewById(R.id.textoDetalleCarretera);
        TextView ahorro = findViewById(R.id.textoAhorro);

        avion.setText(comparacion.hayVuelo() ? Formato.duracion(comparacion.getMinutosVuelo())
                : getString(R.string.sin_vuelo_directo));
        detalleAvion.setText(getString(R.string.distancia_recta, Formato.distancia(comparacion.getDistanciaRectaKm())));

        Ruta ruta = rutaResaltada < 0 ? null : comparacion.getRutas().getRutas().get(rutaResaltada);
        carretera.setText(ruta == null ? Formato.SIN_DATO : Formato.duracion(RutasLogica.minutos(ruta.getDuracionS())));
        detalleCarretera.setText(ruta == null ? getString(R.string.error_ruta) : Formato.distancia(ruta.getDistanciaM() / 1000));

        if (ruta != null && comparacion.hayVuelo()) {
            long diferencia = RutasLogica.minutos(ruta.getDuracionS()) - comparacion.getMinutosVuelo();
            ahorro.setVisibility(diferencia > 0 ? View.VISIBLE : View.GONE);
            ahorro.setText(getString(R.string.ahorro_avion, Formato.duracion(diferencia)));
        } else {
            ahorro.setVisibility(View.GONE);
        }
        pintarAlternativas();

        boolean primeraVez = grupoComparacion.getVisibility() != View.VISIBLE;
        grupoComparacion.setVisibility(View.VISIBLE);
        if (primeraVez) {
            Movimiento.entrarHijos((LinearLayout) grupoComparacion);
        }
    }

    private void pintarAlternativas() {
        LinearLayout lista = findViewById(R.id.listaAlternativas);
        lista.removeAllViews();
        ResumenRutas rutas = comparacion.getRutas();
        findViewById(R.id.textoTituloAlternativas).setVisibility(rutas == null ? View.GONE : View.VISIBLE);
        if (rutas == null) {
            return;
        }
        LayoutInflater inflador = LayoutInflater.from(this);
        for (int i = 0; i < rutas.getRutas().size(); i++) {
            Ruta ruta = rutas.getRutas().get(i);
            View fila = inflador.inflate(R.layout.item_alternativa, lista, false);
            boolean resaltada = i == rutaResaltada;
            ((TextView) fila.findViewById(R.id.textoNombreRuta)).setText(getString(R.string.alternativa_n, i + 1));
            String datos = Formato.distancia(ruta.getDistanciaM() / 1000) + " · "
                    + Formato.duracion(RutasLogica.minutos(ruta.getDuracionS()));
            ((TextView) fila.findViewById(R.id.textoDatosRuta)).setText(datos);
            fila.findViewById(R.id.muestraColor).setBackgroundColor(
                    Vistas.color(this, resaltada ? R.color.ruta_elegida : R.color.ruta_alterna));
            LinearLayout etiquetas = fila.findViewById(R.id.grupoEtiquetas);
            StringBuilder descripcion = new StringBuilder(getString(R.string.alternativa_n, i + 1)).append(", ").append(datos);
            if (i == rutas.getMasCorta()) {
                etiquetas.addView(etiqueta(R.string.mas_corta, true));
                descripcion.append(", ").append(getString(R.string.mas_corta));
            }
            if (i == rutas.getRecomendada()) {
                etiquetas.addView(etiqueta(R.string.mas_rapida, false));
                descripcion.append(", ").append(getString(R.string.mas_rapida));
            }
            fila.setContentDescription(descripcion);
            int indice = i;
            fila.setOnClickListener(v -> {
                rutaResaltada = indice;
                pintarComparacion();
                dibujar();
            });
            lista.addView(fila);
        }
    }

    private TextView etiqueta(int texto, boolean principal) {
        TextView etiqueta = new TextView(this);
        etiqueta.setText(texto);
        etiqueta.setTextSize(12);
        etiqueta.setBackgroundResource(principal ? R.drawable.fondo_chip : R.drawable.fondo_chip_acento);
        etiqueta.setTextColor(Vistas.color(this, principal ? R.color.sobre_primario_suave : R.color.texto));
        int h = Vistas.dp(this, 10);
        int v = Vistas.dp(this, 3);
        etiqueta.setPadding(h, v, h, v);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        parametros.topMargin = Vistas.dp(this, 2);
        etiqueta.setLayoutParams(parametros);
        return etiqueta;
    }

    /** Alternativas debajo, ruta resaltada encima, luego la línea del vuelo y los marcadores. */
    private void dibujar() {
        mapa.getOverlays().clear();
        List<GeoPoint> encuadre = new ArrayList<>();
        if (comparacion != null && comparacion.getRutas() != null) {
            List<Ruta> rutas = comparacion.getRutas().getRutas();
            for (int i = 0; i < rutas.size(); i++) {
                if (i != rutaResaltada) {
                    mapa.getOverlays().add(Mapas.linea(mapa, Mapas.puntos(rutas.get(i).getPuntos()),
                            Vistas.color(this, R.color.ruta_alterna), 5, false));
                }
            }
            if (rutaResaltada >= 0) {
                List<GeoPoint> puntos = Mapas.puntos(rutas.get(rutaResaltada).getPuntos());
                mapa.getOverlays().add(Mapas.linea(mapa, puntos, Vistas.color(this, R.color.ruta_elegida), 7, false));
                encuadre.addAll(puntos);
            }
        }
        if (desde != null && hasta != null && desde.tieneUbicacion() && hasta.tieneUbicacion()) {
            GeoPoint a = new GeoPoint(desde.getLatitud(), desde.getLongitud());
            GeoPoint b = new GeoPoint(hasta.getLatitud(), hasta.getLongitud());
            mapa.getOverlays().add(Mapas.linea(mapa, Arrays.asList(a, b), Vistas.color(this, R.color.linea_vuelo), 3, true));
            encuadre.add(a);
            encuadre.add(b);
        }
        for (Ciudad c : new Ciudad[] {desde, hasta}) {
            if (c != null && c.tieneUbicacion()) {
                mapa.getOverlays().add(Mapas.marcador(mapa, c.getLatitud(), c.getLongitud(), c.getCodigo(),
                        R.drawable.ic_avion, Vistas.color(this, R.color.marcador_aeropuerto)));
                if (encuadre.isEmpty()) {
                    encuadre.add(new GeoPoint(c.getLatitud(), c.getLongitud()));
                }
            }
        }
        mapa.invalidate();
        if (!encuadre.isEmpty()) {
            Mapas.encuadrar(mapa, encuadre);
        }
    }
}
