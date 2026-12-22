package ec.edu.monster.vista;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import ec.edu.monster.R;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResultadoBusqueda;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.servicios.ViajeServicio;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Resultados de un tramo: el vuelo de mayor valor destacado arriba y el resto ordenado por valor. Con ida
 * y regreso hay dos pasos con un indicador de progreso. «Continuar» abre el carrito en la Fase 4.
 */
public class ResultadosActivity extends PantallaActivity {

    private static final String ESTADO_PASO = "paso";

    private BusquedaControlador controlador;
    private ViajeServicio viaje;
    private SolicitudBusqueda solicitud;
    private int paso = 1;

    private View grupoPasos;
    private TextView textoPaso;
    private LinearProgressIndicator progreso;
    private View esqueleto;
    private LinearLayout resultados;
    private View vacio;
    private View grupoError;
    private View botonRuta;
    private View barraSeleccion;
    private TextView textoSeleccion;
    private TextView textoTotal;
    private ObjectAnimator pulso;

    private final List<View> tarjetas = new ArrayList<>();
    private final List<Vuelo> vuelosTarjetas = new ArrayList<>();
    private Vuelo destacado;
    private Vuelo elegido;
    private int carga;

    @Override
    protected int layout() {
        return R.layout.activity_resultados;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        controlador = app().crearBusquedaControlador();
        viaje = app().getViaje();
        solicitud = viaje.getSolicitud();
        if (solicitud == null) {
            finish();
            return;
        }
        if (estado != null) {
            paso = estado.getInt(ESTADO_PASO, 1);
        }

        grupoPasos = findViewById(R.id.grupoPasos);
        textoPaso = findViewById(R.id.textoPaso);
        progreso = findViewById(R.id.progresoPasos);
        esqueleto = findViewById(R.id.grupoEsqueleto);
        resultados = findViewById(R.id.grupoResultados);
        vacio = findViewById(R.id.grupoVacio);
        grupoError = findViewById(R.id.grupoError);
        botonRuta = findViewById(R.id.botonRutaCarretera);
        barraSeleccion = findViewById(R.id.barraSeleccion);
        textoSeleccion = findViewById(R.id.textoSeleccion);
        textoTotal = findViewById(R.id.textoTotal);
        AjusteBordes.contenidoInferior(findViewById(R.id.contenidoSeleccion));

        findViewById(R.id.botonReintentar).setOnClickListener(v -> cargar());
        findViewById(R.id.botonContinuar).setOnClickListener(v -> continuar());
        View catalogo = findViewById(R.id.botonCatalogoVuelos);
        catalogo.setOnClickListener(v -> startActivity(new Intent(this, CatalogoVuelosActivity.class)));
        botonRuta.setOnClickListener(v -> abrirRuta());
        Pulsable.aplicar(findViewById(R.id.botonContinuar), botonRuta, catalogo);

        // En el segundo paso, Atrás vuelve al primero en lugar de cerrar la pantalla.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (paso == 2) {
                    paso = 1;
                    cargar();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
        cargar();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putInt(ESTADO_PASO, paso);
    }

    @Override
    protected void onDestroy() {
        detenerPulso();
        super.onDestroy();
    }

    private String origen() {
        return paso == 1 ? solicitud.getOrigen() : solicitud.getDestino();
    }

    private String destino() {
        return paso == 1 ? solicitud.getDestino() : solicitud.getOrigen();
    }

    private LocalDate fecha() {
        return paso == 1 ? solicitud.getIda() : solicitud.getRegreso();
    }

    private void cargar() {
        int numero = ++carga;
        barra.setTitle(origen() + " → " + destino());
        int total = solicitud.getPasajeros().total();
        barra.setSubtitle(Formato.fechaCorta(fecha()) + " · " + total + (total == 1 ? " pasajero" : " pasajeros"));
        pintarPasos();

        elegido = paso == 1 ? viaje.getIda() : viaje.getRegreso();
        resultados.setVisibility(View.GONE);
        vacio.setVisibility(View.GONE);
        grupoError.setVisibility(View.GONE);
        botonRuta.setVisibility(View.GONE);
        esqueleto.setVisibility(View.VISIBLE);
        iniciarPulso();
        pintarSeleccion(false);

        String o = origen();
        String d = destino();
        LocalDate f = fecha();
        tareas().ejecutar(() -> controlador.buscarTramo(o, d, f), r -> {
            if (activa() && numero == carga) {
                mostrar(r);
            }
        }, e -> {
            if (activa() && numero == carga) {
                mostrar(Resultado.error(getString(R.string.sin_servidor)));
            }
        });
    }

    private void pintarPasos() {
        if (!solicitud.idaYRegreso()) {
            grupoPasos.setVisibility(View.GONE);
            return;
        }
        grupoPasos.setVisibility(View.VISIBLE);
        textoPaso.setText(getString(R.string.paso_de, paso, 2) + " · "
                + getString(paso == 1 ? R.string.resultados_ida : R.string.resultados_vuelta));
        progreso.setProgressCompat(paso, !Movimiento.reducido(this));
    }

    private void mostrar(Resultado<ResultadoBusqueda> resultado) {
        detenerPulso();
        esqueleto.setVisibility(View.GONE);
        if (!resultado.isExito()) {
            ((TextView) findViewById(R.id.textoErrorCarga)).setText(resultado.getMensaje());
            Movimiento.mostrar(grupoError);
            return;
        }
        ResultadoBusqueda datos = resultado.getDatos();
        botonRuta.setVisibility(View.VISIBLE);
        if (datos.sinVuelos()) {
            mostrarVacio(datos.getFechasConVuelos());
            return;
        }

        resultados.removeAllViews();
        tarjetas.clear();
        vuelosTarjetas.clear();
        destacado = datos.getMayorValor();
        LayoutInflater inflador = LayoutInflater.from(this);
        if (destacado != null) {
            agregarTarjeta(inflador, destacado, true);
        }
        if (!datos.getOtros().isEmpty()) {
            TextView titulo = (TextView) inflador.inflate(R.layout.item_titulo_seccion, resultados, false);
            titulo.setText(destacado != null ? R.string.otros_vuelos : R.string.vuelo_no_disponible);
            resultados.addView(titulo);
            for (Vuelo v : datos.getOtros()) {
                agregarTarjeta(inflador, v, false);
            }
        }
        resultados.setVisibility(View.VISIBLE);
        // Una sola entrada escalonada por carga de resultados.
        Movimiento.entrarHijos(resultados);
        marcarElegido();
    }

    private void agregarTarjeta(LayoutInflater inflador, Vuelo vuelo, boolean esDestacado) {
        View tarjeta = inflador.inflate(R.layout.item_vuelo, resultados, false);
        TarjetaVuelo.llenar(tarjeta, vuelo, esDestacado, solicitud.getPasajeros());
        tarjeta.setOnClickListener(v -> elegir(vuelo));
        Pulsable.aplicar(tarjeta);
        resultados.addView(tarjeta);
        tarjetas.add(tarjeta);
        vuelosTarjetas.add(vuelo);
    }

    private void mostrarVacio(List<LocalDate> fechas) {
        ((TextView) findViewById(R.id.textoVacioDetalle)).setText(
                getString(R.string.sin_vuelos_detalle, origen(), destino(), Formato.fechaCorta(fecha())));
        ChipGroup grupo = findViewById(R.id.grupoFechasAlternas);
        grupo.removeAllViews();
        findViewById(R.id.textoFechasAlternas).setVisibility(fechas.isEmpty() ? View.GONE : View.VISIBLE);
        for (LocalDate f : fechas) {
            Chip chip = new Chip(this);
            chip.setText(Formato.fechaCorta(f));
            chip.setOnClickListener(v -> cambiarFecha(f));
            grupo.addView(chip);
        }
        Movimiento.mostrar(vacio);
    }

    /** Busca otra vez el mismo tramo en la fecha sugerida, manteniendo el orden de las fechas. */
    private void cambiarFecha(LocalDate nueva) {
        LocalDate ida = paso == 1 ? nueva : solicitud.getIda();
        LocalDate regreso = paso == 2 ? nueva : solicitud.getRegreso();
        if (regreso != null && regreso.isBefore(ida)) {
            regreso = ida;
        }
        solicitud = new SolicitudBusqueda(solicitud.getOrigen(), solicitud.getDestino(), ida, regreso,
                solicitud.getPasajeros());
        Vuelo idaElegida = viaje.getIda();
        viaje.nuevaBusqueda(solicitud);
        if (paso == 2 && idaElegida != null) {
            viaje.elegirIda(idaElegida);
        }
        cargar();
    }

    private void elegir(Vuelo vuelo) {
        if (BusquedaControlador.motivoNoElegible(vuelo, solicitud.getPasajeros()) != null) {
            return;
        }
        elegido = vuelo;
        if (paso == 1) {
            viaje.elegirIda(vuelo);
        } else {
            viaje.elegirRegreso(vuelo);
        }
        Haptica.tic(resultados);
        marcarElegido();
    }

    private void marcarElegido() {
        for (int i = 0; i < tarjetas.size(); i++) {
            Vuelo v = vuelosTarjetas.get(i);
            TarjetaVuelo.marcar(tarjetas.get(i), elegido != null && v.getId() == elegido.getId(),
                    destacado != null && v.getId() == destacado.getId());
        }
        pintarSeleccion(elegido != null);
    }

    /** La barra de selección sube una vez desde abajo; los cambios siguientes solo cambian el texto. */
    private void pintarSeleccion(boolean visible) {
        if (!visible) {
            barraSeleccion.setVisibility(View.GONE);
            return;
        }
        Vuelo ida = viaje.getIda();
        Vuelo regreso = viaje.getRegreso();
        BigDecimal total = BigDecimal.ZERO;
        StringBuilder texto = new StringBuilder();
        for (Vuelo v : new Vuelo[] {ida, paso == 2 ? regreso : null}) {
            if (v != null) {
                total = total.add(v.getValor());
                if (texto.length() > 0) {
                    texto.append("\n");
                }
                texto.append(v.getNumero()).append(" · ").append(v.getOrigen()).append(' ')
                        .append(Formato.hora(v.getSalida())).append(" → ").append(v.getDestino()).append(' ')
                        .append(Formato.hora(v.getLlegada()));
            }
        }
        textoSeleccion.setText(texto);
        textoTotal.setText(Formato.precio(total) + " " + getString(R.string.por_persona));
        if (barraSeleccion.getVisibility() != View.VISIBLE) {
            barraSeleccion.setVisibility(View.VISIBLE);
            if (Movimiento.reducido(this)) {
                Movimiento.mostrar(barraSeleccion);
            } else {
                barraSeleccion.setTranslationY(Vistas.dp(this, 160));
                barraSeleccion.animate().translationY(0f).setDuration(Movimiento.ENTRADA_MS)
                        .setInterpolator(Movimiento.HOJA).start();
            }
        }
    }

    private void continuar() {
        if (elegido == null) {
            return;
        }
        if (solicitud.idaYRegreso() && paso == 1) {
            paso = 2;
            cargar();
            return;
        }
        if (!haySesion()) {
            pedirSesion();
            return;
        }
        alIniciarSesion();
    }

    // revisado y aprobado por Marcos Escobar
    /** Abre (o retoma) el carrito con los vuelos elegidos y pasa a registrar los pasajeros. */
    @Override
    protected void alIniciarSesion() {
        List<Vuelo> vuelos = new ArrayList<>();
        if (viaje.getIda() != null) {
            vuelos.add(viaje.getIda());
        }
        if (solicitud.idaYRegreso() && viaje.getRegreso() != null) {
            vuelos.add(viaje.getRegreso());
        }
        if (vuelos.isEmpty()) {
            return;
        }
        TextView botonContinuar = findViewById(R.id.botonContinuar);
        botonContinuar.setEnabled(false);
        botonContinuar.setText(R.string.preparando_reserva);
        CarritoControlador carrito = app().crearCarritoControlador();
        tareas().ejecutar(() -> carrito.iniciar(vuelos), resultado -> {
            if (!activa()) {
                return;
            }
            botonContinuar.setEnabled(true);
            botonContinuar.setText(R.string.continuar);
            if (resultado.isSesionExpirada()) {
                pedirSesion();
            } else if (!resultado.isExito()) {
                Haptica.rechazar(botonContinuar);
                Vistas.aviso(barraSeleccion, resultado.getMensaje());
            } else {
                Haptica.confirmar(botonContinuar);
                startActivity(new Intent(this, PasajerosActivity.class));
            }
        }, e -> {
            botonContinuar.setEnabled(true);
            botonContinuar.setText(R.string.continuar);
            Vistas.aviso(barraSeleccion, getString(R.string.sin_servidor));
        });
    }

    private void abrirRuta() {
        Intent intento = new Intent(this, RutasActivity.class);
        intento.putExtra(RutasActivity.EXTRA_ORIGEN, origen());
        intento.putExtra(RutasActivity.EXTRA_DESTINO, destino());
        startActivity(intento);
    }

    /** Esqueleto que respira mientras carga; lineal porque indica progreso. */
    private void iniciarPulso() {
        detenerPulso();
        if (Movimiento.reducido(this)) {
            return;
        }
        pulso = ObjectAnimator.ofFloat(esqueleto, View.ALPHA, 1f, 0.5f);
        pulso.setDuration(700);
        pulso.setRepeatMode(ValueAnimator.REVERSE);
        pulso.setRepeatCount(ValueAnimator.INFINITE);
        pulso.setInterpolator(Movimiento.LINEAL);
        pulso.start();
    }

    private void detenerPulso() {
        if (pulso != null) {
            pulso.cancel();
            pulso = null;
        }
        if (esqueleto != null) {
            esqueleto.setAlpha(1f);
        }
    }
}
