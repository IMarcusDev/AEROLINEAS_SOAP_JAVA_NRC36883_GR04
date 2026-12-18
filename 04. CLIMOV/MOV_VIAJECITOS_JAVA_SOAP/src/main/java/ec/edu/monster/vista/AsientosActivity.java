package ec.edu.monster.vista;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.tabs.TabLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.SeleccionAsientos;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// revisado y aprobado por Marcos Escobar
/**
 * Mapa de asientos por tramo. Las fichas de arriba eligen al pasajero; tocar un asiento lo asigna al
 * instante y, cuando todos tienen asiento, la lista se envía al servidor. Si el servidor rechaza un
 * asiento, el mapa vuelve a la última asignación confirmada con una sacudida y el mensaje.
 */
public class AsientosActivity extends PantallaCompra {

    private TabLayout pestanas;
    private TextView textoInstruccion;
    private TextView textoCuenta;
    private MaterialButton botonExtender;
    private ChipGroup fichas;
    private MapaAsientosView mapaVista;
    private CircularProgressIndicator cargandoMapa;
    private TextView textoError;
    private TextView textoAviso;
    private MaterialButton botonSugerir;
    private MaterialCheckBox casillaPreferente;
    private MaterialButton botonPago;
    private CuentaReserva cuenta;

    private final Map<Integer, SeleccionAsientos> selecciones = new HashMap<>();
    private final Map<Integer, String> iniciales = new LinkedHashMap<>();
    private final Map<Integer, String> nombres = new LinkedHashMap<>();
    private List<Pasajero> sentados;
    private Set<Integer> conInfante;
    private int idVuelo;
    private boolean enviando;
    private boolean pintandoFichas;

    @Override
    protected int layout() {
        return R.layout.activity_asientos;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.titulo_asientos);
        super.onCreate(savedInstanceState);
        pestanas = findViewById(R.id.pestanasTramos);
        textoInstruccion = findViewById(R.id.textoInstruccion);
        textoCuenta = findViewById(R.id.textoCuenta);
        botonExtender = findViewById(R.id.botonExtender);
        fichas = findViewById(R.id.fichasPasajeros);
        mapaVista = findViewById(R.id.mapaAsientos);
        cargandoMapa = findViewById(R.id.cargandoMapa);
        textoError = findViewById(R.id.textoError);
        textoAviso = findViewById(R.id.textoAviso);
        botonSugerir = findViewById(R.id.botonSugerir);
        casillaPreferente = findViewById(R.id.casillaPreferente);
        botonPago = findViewById(R.id.botonPago);
        Pulsable.aplicar(botonSugerir, botonPago, botonExtender);
        construirLeyenda();

        cuenta = new CuentaReserva(textoCuenta, R.string.vence_corto, carrito::segundosRestantes,
                new CuentaReserva.Escucha() {
                    @Override
                    public void segundos(long restantes) {
                        Carrito actual = carrito.actual();
                        boolean mostrar = restantes > 0 && restantes <= 180 && actual != null && !actual.isExtendido();
                        botonExtender.setVisibility(mostrar ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void vencida() {
                        reservaVencida(CarritoControlador.RESERVA_VENCIDA);
                    }
                });

        if (!hayCarrito()) {
            return;
        }
        Carrito actual = carrito.actual();
        sentados = actual.pasajerosConAsiento();
        conInfante = new HashSet<>(actual.adultosConInfante());
        for (Pasajero p : sentados) {
            iniciales.put(p.getNumero(), p.iniciales());
            nombres.put(p.getNumero(), p.getNombres());
        }
        construirPestanas(actual.getTramos());

        mapaVista.setAlTocarAsiento(this::tocar);
        botonSugerir.setOnClickListener(v -> sugerir());
        botonExtender.setOnClickListener(v -> extender());
        botonPago.setOnClickListener(v -> irAlPago());
        fichas.setOnCheckedStateChangeListener((grupo, marcadas) -> {
            SeleccionAsientos seleccion = selecciones.get(idVuelo);
            if (pintandoFichas || seleccion == null || marcadas.isEmpty()) {
                return;
            }
            Chip chip = grupo.findViewById(marcadas.get(0));
            seleccion.activar((Integer) chip.getTag());
            Haptica.tic(chip);
            pintar();
            String codigo = seleccion.actuales().get(seleccion.getActivo());
            if (codigo != null) {
                mapaVista.mostrar(codigo);
            }
        });

        idVuelo = actual.getTramos().get(0).getVuelo().getId();
        cargarMapa(true);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (cuenta != null) {
            cuenta.iniciar();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (cuenta != null) {
            cuenta.detener();
        }
    }

    // ------------------------------------------------------------------ construcción

    private void construirPestanas(List<Tramo> tramos) {
        if (tramos.size() < 2) {
            pestanas.setVisibility(View.GONE);
            Vuelo vuelo = tramos.get(0).getVuelo();
            if (barra != null) {
                barra.setSubtitle(vuelo.getNumero() + " · " + vuelo.getOrigen() + " → " + vuelo.getDestino());
            }
            return;
        }
        pestanas.setVisibility(View.VISIBLE);
        for (Tramo tramo : tramos) {
            Vuelo vuelo = tramo.getVuelo();
            TabLayout.Tab pestana = pestanas.newTab()
                    .setText(vuelo.getOrigen() + " → " + vuelo.getDestino())
                    .setContentDescription(getString(R.string.tramo_n, tramo.getOrden()) + ", "
                            + vuelo.getNumero() + ", " + vuelo.getOrigen() + " a " + vuelo.getDestino())
                    .setTag(vuelo.getId());
            pestanas.addTab(pestana);
        }
        pestanas.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab pestana) {
                Haptica.tic(pestanas);
                idVuelo = (Integer) pestana.getTag();
                Vistas.ocultar(textoError);
                textoAviso.setVisibility(View.GONE);
                cargarMapa(true);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab pestana) { }

            @Override
            public void onTabReselected(TabLayout.Tab pestana) { }
        });
    }

    private void construirLeyenda() {
        LinearLayout leyenda = findViewById(R.id.leyenda);
        agregarLeyenda(leyenda, R.drawable.muestra_libre, R.string.leyenda_libre);
        agregarLeyenda(leyenda, R.drawable.muestra_mio, R.string.leyenda_mio);
        agregarLeyenda(leyenda, R.drawable.muestra_preferente, R.string.leyenda_preferente);
        agregarLeyenda(leyenda, R.drawable.muestra_retenido, R.string.leyenda_retenido);
        agregarLeyenda(leyenda, R.drawable.muestra_ocupado, R.string.leyenda_ocupado);
    }

    private void agregarLeyenda(LinearLayout leyenda, @DrawableRes int muestra, @StringRes int texto) {
        TextView elemento = (TextView) LayoutInflater.from(this).inflate(R.layout.item_leyenda, leyenda, false);
        elemento.setText(texto);
        elemento.setCompoundDrawablesRelativeWithIntrinsicBounds(muestra, 0, 0, 0);
        leyenda.addView(elemento);
    }

    // ------------------------------------------------------------------ mapa

    /** Pide el mapa del tramo; conserva la selección ya confirmada si el tramo se había cargado antes. */
    private void cargarMapa(boolean mostrarCarga) {
        final int vuelo = idVuelo;
        if (mostrarCarga && !selecciones.containsKey(vuelo)) {
            cargandoMapa.setVisibility(View.VISIBLE);
            mapaVista.setAlpha(0.4f);
        }
        tareas().ejecutar(() -> carrito.mapa(vuelo), resultado -> {
            if (!activa() || vuelo != idVuelo) {
                return;
            }
            cargandoMapa.setVisibility(View.GONE);
            mapaVista.animate().alpha(1f).setDuration(Movimiento.PEQUENO_MS).start();
            if (!resultado.isExito()) {
                fallo(resultado, textoError);
                return;
            }
            mostrarMapa(resultado.getDatos());
        }, e -> {
            cargandoMapa.setVisibility(View.GONE);
            mapaVista.setAlpha(1f);
            fallo(e, textoError);
        });
    }

    private void mostrarMapa(MapaAvion mapa) {
        SeleccionAsientos anterior = selecciones.get(mapa.getIdVuelo());
        Map<Integer, String> confirmadas = anterior != null ? anterior.confirmadas() : asignacionesDelCarrito();
        SeleccionAsientos seleccion = new SeleccionAsientos(mapa, sentados, conInfante, confirmadas);
        if (anterior != null) {
            seleccion.activar(anterior.getActivo());
        }
        selecciones.put(mapa.getIdVuelo(), seleccion);
        mapaVista.setMapa(mapa);
        pintar();
    }

    private Map<Integer, String> asignacionesDelCarrito() {
        Carrito actual = carrito.actual();
        Tramo tramo = actual == null ? null : actual.tramo(idVuelo);
        return tramo == null ? new HashMap<>() : tramo.getAsignaciones();
    }

    /** Redibuja fichas, mapa, instrucción y botón de pago con el estado de la selección. */
    private void pintar() {
        SeleccionAsientos seleccion = selecciones.get(idVuelo);
        if (seleccion == null) {
            return;
        }
        mapaVista.setSeleccion(seleccion.actuales(), iniciales, nombres, seleccion.getActivo());
        pintarFichas(seleccion);
        if (seleccion.completa()) {
            textoInstruccion.setText(R.string.asientos_listos);
        } else {
            String nombre = nombres.get(seleccion.getActivo());
            textoInstruccion.setText(getString(R.string.elija_asiento_para, nombre == null ? "" : nombre));
        }
        botonPago.setEnabled(!enviando);
    }

    private void pintarFichas(SeleccionAsientos seleccion) {
        pintandoFichas = true;
        boolean primeraVez = fichas.getChildCount() == 0;
        if (primeraVez) {
            for (Pasajero p : sentados) {
                Chip chip = new Chip(this);
                chip.setId(View.generateViewId());
                chip.setTag(p.getNumero());
                chip.setCheckable(true);
                chip.setCheckedIconVisible(false);
                chip.setMinHeight(Vistas.dp(this, 48));
                chip.setChipBackgroundColor(new ColorStateList(
                        new int[][]{{android.R.attr.state_checked}, {}},
                        new int[]{Vistas.color(this, R.color.primario), Vistas.color(this, R.color.superficie_variante)}));
                chip.setTextColor(new ColorStateList(
                        new int[][]{{android.R.attr.state_checked}, {}},
                        new int[]{Vistas.color(this, R.color.sobre_primario), Vistas.color(this, R.color.texto)}));
                chip.setChipStrokeWidth(0f);
                fichas.addView(chip);
            }
        }
        for (int i = 0; i < fichas.getChildCount(); i++) {
            Chip chip = (Chip) fichas.getChildAt(i);
            int numero = (Integer) chip.getTag();
            String asiento = seleccion.actuales().get(numero);
            String nombre = nombres.get(numero);
            String corto = nombre == null ? "" : nombre.split(" ")[0];
            chip.setText(corto + " · " + (asiento == null ? "—" : asiento));
            chip.setContentDescription(nombre + ", " + (asiento == null
                    ? getString(R.string.sin_completar) : getString(R.string.asiento_descripcion, asiento)));
            chip.setChecked(numero == seleccion.getActivo());
        }
        if (primeraVez) {
            Movimiento.entrarHijos(fichas);
        }
        pintandoFichas = false;
    }

    // ------------------------------------------------------------------ interacción

    private void tocar(String codigo) {
        SeleccionAsientos seleccion = selecciones.get(idVuelo);
        if (seleccion == null) {
            return;
        }
        SeleccionAsientos.Cambio cambio = seleccion.tocar(codigo);
        switch (cambio.getTipo()) {
            case RECHAZADO:
                mapaVista.sacudir(cambio.getAsientos());
                Vistas.error(textoError, cambio.getMensaje());
                break;
            case SIN_CAMBIO:
                break;
            case PARCIAL:
                Vistas.ocultar(textoError);
                pintar();
                mapaVista.resaltar(codigo);
                Haptica.tic(mapaVista);
                break;
            case ENVIAR:
                Vistas.ocultar(textoError);
                pintar();
                mapaVista.resaltar(codigo);
                enviar();
                break;
            default:
                break;
        }
    }

    /** Envía la asignación completa del tramo. Si llegan más toques mientras tanto, se envían al terminar. */
    private void enviar() {
        SeleccionAsientos seleccion = selecciones.get(idVuelo);
        if (enviando || seleccion == null) {
            return;
        }
        enviando = true;
        botonPago.setEnabled(false);
        final int vuelo = idVuelo;
        final Map<Integer, String> enviadas = new HashMap<>(seleccion.actuales());
        tareas().ejecutar(() -> carrito.asignar(vuelo, enviadas), resultado -> {
            enviando = false;
            if (!activa()) {
                return;
            }
            alAsignar(vuelo, seleccion, enviadas, resultado);
        }, e -> {
            enviando = false;
            rechazar(vuelo, seleccion, getString(R.string.sin_servidor));
        });
    }

    private void alAsignar(int vuelo, SeleccionAsientos seleccion, Map<Integer, String> enviadas,
                           Resultado<Carrito> resultado) {
        if (!resultado.isExito()) {
            if (resultado.isSesionExpirada()
                    || CarritoControlador.RESERVA_VENCIDA.equals(resultado.getMensaje())
                    || CarritoControlador.SIN_CARRITO.equals(resultado.getMensaje())) {
                fallo(resultado, textoError);
                return;
            }
            rechazar(vuelo, seleccion, resultado.getMensaje());
            return;
        }
        Tramo tramo = resultado.getDatos().tramo(vuelo);
        Map<Integer, String> delServidor = tramo == null ? enviadas : tramo.getAsignaciones();
        boolean masCambios = !seleccion.actuales().equals(enviadas);
        Map<Integer, String> pendientes = new HashMap<>(seleccion.actuales());
        seleccion.confirmar(delServidor);
        cuenta.reiniciar();
        if (masCambios) {
            // El usuario siguió tocando mientras se enviaba: se conserva lo último que eligió.
            seleccion.aplicar(pendientes);
        }
        if (vuelo == idVuelo) {
            pintar();
        }
        Haptica.confirmar(mapaVista);
        if (seleccion.completa() && seleccion.pendiente()) {
            enviar();
        }
    }

    /** El servidor no aceptó: se revierte, se sacuden los asientos y se recarga el mapa con su estado real. */
    private void rechazar(int vuelo, SeleccionAsientos seleccion, String mensaje) {
        Set<String> cambiados = seleccion.revertir();
        if (vuelo != idVuelo) {
            return;
        }
        pintar();
        mapaVista.sacudir(cambiados);
        Vistas.error(textoError, mensaje);
        cargarMapa(false);
    }

    private void sugerir() {
        SeleccionAsientos seleccion = selecciones.get(idVuelo);
        if (seleccion == null || enviando) {
            return;
        }
        final int vuelo = idVuelo;
        botonSugerir.setEnabled(false);
        Vistas.ocultar(textoError);
        tareas().ejecutar(() -> carrito.sugerir(vuelo, casillaPreferente.isChecked()), resultado -> {
            botonSugerir.setEnabled(true);
            if (!activa() || vuelo != idVuelo) {
                return;
            }
            if (!resultado.isExito()) {
                fallo(resultado, textoError);
                return;
            }
            aplicarSugerencia(seleccion, resultado.getDatos());
        }, e -> {
            botonSugerir.setEnabled(true);
            fallo(e, textoError);
        });
    }

    private void aplicarSugerencia(SeleccionAsientos seleccion, Sugerencia sugerencia) {
        Map<Integer, String> antes = new HashMap<>(seleccion.actuales());
        SeleccionAsientos.Cambio cambio = seleccion.aplicar(sugerencia.getAsignaciones());
        if (sugerencia.getAviso() != null && !sugerencia.getAviso().isEmpty()) {
            textoAviso.setText(sugerencia.getAviso());
            Movimiento.mostrar(textoAviso);
        } else {
            textoAviso.setVisibility(View.GONE);
        }
        pintar();
        mapaVista.animarFichas(antes);
        if (cambio.getTipo() == SeleccionAsientos.Tipo.ENVIAR) {
            enviar();
        }
    }

    private void extender() {
        botonExtender.setEnabled(false);
        tareas().ejecutar(() -> carrito.extender(), resultado -> {
            botonExtender.setEnabled(true);
            if (!activa()) {
                return;
            }
            if (!resultado.isExito()) {
                fallo(resultado, textoError);
                return;
            }
            botonExtender.setVisibility(View.GONE);
            cuenta.reiniciar();
            Haptica.confirmar(botonExtender);
            Vistas.aviso(mapaVista, getString(R.string.reserva_extendida));
        }, e -> {
            botonExtender.setEnabled(true);
            fallo(e, textoError);
        });
    }

    /** Solo se pasa al pago si el servidor ya retiene un asiento para cada pasajero en cada tramo. */
    private void irAlPago() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            reservaVencida(CarritoControlador.RESERVA_VENCIDA);
            return;
        }
        List<Tramo> tramos = actual.getTramos();
        for (int i = 0; i < tramos.size(); i++) {
            Tramo tramo = tramos.get(i);
            if (tramo.getAsignaciones().size() < sentados.size()) {
                if (tramo.getVuelo().getId() != idVuelo && pestanas.getVisibility() == View.VISIBLE) {
                    TabLayout.Tab pestana = pestanas.getTabAt(i);
                    if (pestana != null) {
                        pestana.select();
                    }
                }
                Vistas.error(textoError, getString(R.string.faltan_asientos));
                return;
            }
        }
        Haptica.confirmar(botonPago);
        startActivity(new Intent(this, PagoActivity.class));
    }
}
