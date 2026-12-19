package ec.edu.monster.vista;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import ec.edu.monster.R;
import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Compras del cliente agrupadas por PNR: próximas primero y pasadas después. Abrir una muestra su factura y pases. */
public class MisViajesActivity extends PantallaActivity {

    private MisViajesControlador controlador;
    private View esqueleto;
    private LinearLayout grupoViajes;
    private View grupoVacio;
    private View grupoError;
    private TextView textoErrorCarga;
    private ObjectAnimator pulso;
    private boolean cargado;

    @Override
    protected int layout() {
        return R.layout.activity_mis_viajes;
    }

    @Override
    protected boolean requiereSesion() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.titulo_mis_viajes);
        super.onCreate(savedInstanceState);
        controlador = app().crearMisViajesControlador();
        esqueleto = findViewById(R.id.grupoEsqueleto);
        grupoViajes = findViewById(R.id.grupoViajes);
        grupoVacio = findViewById(R.id.grupoVacio);
        grupoError = findViewById(R.id.grupoError);
        textoErrorCarga = findViewById(R.id.textoErrorCarga);
        View buscar = findViewById(R.id.botonBuscarVuelos);
        View reintentar = findViewById(R.id.botonReintentar);
        Pulsable.aplicar(buscar, reintentar);
        buscar.setOnClickListener(v -> {
            Intent intento = new Intent(this, InicioActivity.class);
            intento.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intento);
            finish();
        });
        reintentar.setOnClickListener(v -> cargar());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!cargado && haySesion()) {
            cargar();
        }
    }

    @Override
    protected void alIniciarSesion() {
        cargar();
    }

    @Override
    protected void onStop() {
        super.onStop();
        detenerPulso();
    }

    private void cargar() {
        cargado = true;
        grupoError.setVisibility(View.GONE);
        grupoVacio.setVisibility(View.GONE);
        grupoViajes.setVisibility(View.GONE);
        esqueleto.setVisibility(View.VISIBLE);
        iniciarPulso();
        tareas().ejecutar(() -> controlador.listar(), this::mostrar, e -> {
            detenerPulso();
            esqueleto.setVisibility(View.GONE);
            textoErrorCarga.setText(R.string.sin_servidor);
            Movimiento.mostrar(grupoError);
        });
    }

    private void mostrar(Resultado<MisViajesControlador.Viajes> resultado) {
        if (!activa()) {
            return;
        }
        detenerPulso();
        esqueleto.setVisibility(View.GONE);
        if (resultado.isSesionExpirada()) {
            cargado = false;
            pedirSesion();
            return;
        }
        if (!resultado.isExito()) {
            textoErrorCarga.setText(resultado.getMensaje());
            Movimiento.mostrar(grupoError);
            return;
        }
        MisViajesControlador.Viajes viajes = resultado.getDatos();
        if (viajes.vacio()) {
            Movimiento.mostrar(grupoVacio);
            return;
        }
        grupoViajes.removeAllViews();
        seccion(R.string.proximos, viajes.getProximos());
        seccion(R.string.pasados, viajes.getPasados());
        grupoViajes.setVisibility(View.VISIBLE);
        Movimiento.entrarHijos(grupoViajes);
    }

    private void seccion(int titulo, List<Factura> facturas) {
        if (facturas.isEmpty()) {
            return;
        }
        LayoutInflater inflador = LayoutInflater.from(this);
        TextView encabezado = (TextView) inflador.inflate(R.layout.item_titulo_seccion, grupoViajes, false);
        encabezado.setText(titulo);
        grupoViajes.addView(encabezado);
        boolean pasado = titulo == R.string.pasados;
        for (Factura f : facturas) {
            View tarjeta = inflador.inflate(R.layout.item_viaje, grupoViajes, false);
            String ruta = f.getOrigen() + " → " + f.getDestino();
            String fecha = (f.getSalida() == null ? Formato.SIN_DATO
                    : Formato.fechaCorta(f.getSalida().toLocalDate()) + " · " + Formato.hora(f.getSalida()))
                    + (f.getNumeroVuelo() == null ? "" : " · " + f.getNumeroVuelo());
            String pago = Formato.precio(f.getTotal()) + " · " + (f.aCredito()
                    ? getString(R.string.a_credito_en, f.getPlazoMeses()) : getString(R.string.al_contado));
            ((TextView) tarjeta.findViewById(R.id.textoRutaViaje)).setText(ruta);
            ((TextView) tarjeta.findViewById(R.id.textoFechaViaje)).setText(fecha);
            ((TextView) tarjeta.findViewById(R.id.textoPagoViaje)).setText(pago);
            ((TextView) tarjeta.findViewById(R.id.textoPnrViaje)).setText(f.getCodigoReserva());
            tarjeta.setContentDescription(ruta + ", " + fecha + ", " + pago + ", " + getString(R.string.reserva)
                    + " " + f.getCodigoReserva());
            if (pasado) {
                ((TextView) tarjeta.findViewById(R.id.textoPnrViaje))
                        .setTextColor(Vistas.color(this, R.color.texto_secundario));
            }
            Pulsable.aplicar(tarjeta);
            tarjeta.setOnClickListener(v -> {
                Intent intento = new Intent(this, FacturaActivity.class);
                intento.putExtra(FacturaActivity.EXTRA_NUMERO, f.getNumero());
                startActivity(intento);
            });
            grupoViajes.addView(tarjeta);
        }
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
        esqueleto.setAlpha(1f);
    }
}
