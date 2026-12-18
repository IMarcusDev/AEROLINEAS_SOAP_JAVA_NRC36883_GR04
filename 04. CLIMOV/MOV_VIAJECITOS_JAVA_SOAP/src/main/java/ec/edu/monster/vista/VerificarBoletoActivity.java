package ec.edu.monster.vista;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.GridLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import com.google.android.material.textfield.TextInputLayout;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeView;
import com.journeyapps.barcodescanner.CameraPreview;
import com.journeyapps.barcodescanner.DefaultDecoderFactory;
import ec.edu.monster.R;
import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.util.Collections;

// revisado y aprobado por Marcos Escobar
/**
 * Verificar boleto: la cámara lee el QR dentro de un marco animado y, si no hay cámara o no hay permiso,
 * queda el campo para escribir el código. El resultado se muestra como un pase verde o rojo.
 */
public class VerificarBoletoActivity extends PantallaActivity {

    private VerificacionControlador controlador;
    private BarcodeView lector;
    private View tarjetaCamara;
    private View marco;
    private TextInputLayout campoCodigo;
    private View tarjetaResultado;
    private View botonOtro;
    private ObjectAnimator respiracion;
    private boolean camaraActiva;
    private boolean verificando;
    private ActivityResultLauncher<String> permisoCamara;

    @Override
    protected int layout() {
        return R.layout.activity_verificar;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        barra.setTitle(R.string.verificar_titulo);
        controlador = app().crearVerificacionControlador();

        lector = findViewById(R.id.lectorQr);
        tarjetaCamara = findViewById(R.id.tarjetaCamara);
        marco = findViewById(R.id.marcoQr);
        campoCodigo = findViewById(R.id.campoCodigo);
        tarjetaResultado = findViewById(R.id.tarjetaResultado);
        botonOtro = findViewById(R.id.botonOtro);
        Vistas.limpiarAlEscribir(campoCodigo);

        lector.setDecoderFactory(new DefaultDecoderFactory(Collections.singletonList(BarcodeFormat.QR_CODE)));
        lector.addStateListener(new CameraPreview.StateListener() {
            @Override
            public void previewSized() { }

            @Override
            public void previewStarted() { }

            @Override
            public void previewStopped() { }

            @Override
            public void cameraError(Exception error) {
                sinCamara();
            }

            @Override
            public void cameraClosed() { }
        });

        View verificar = findViewById(R.id.botonVerificar);
        verificar.setOnClickListener(v -> verificar(Vistas.texto(campoCodigo.getEditText())));
        campoCodigo.getEditText().setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                verificar(Vistas.texto(campoCodigo.getEditText()));
                return true;
            }
            return false;
        });
        botonOtro.setOnClickListener(v -> reiniciar());
        Pulsable.aplicar(verificar, botonOtro);

        permisoCamara = registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
            if (concedido) {
                activarCamara();
            } else {
                sinCamara();
            }
        });
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            sinCamara();
        } else if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            activarCamara();
        } else {
            permisoCamara.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (camaraActiva && tarjetaResultado.getVisibility() != View.VISIBLE) {
            lector.resume();
            leer();
        }
    }

    @Override
    protected void onPause() {
        lector.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (respiracion != null) {
            respiracion.cancel();
        }
        super.onDestroy();
    }

    private void activarCamara() {
        camaraActiva = true;
        tarjetaCamara.setVisibility(View.VISIBLE);
        lector.resume();
        leer();
        respirar();
    }

    private void leer() {
        lector.decodeSingle(resultado -> {
            Haptica.tic(lector);
            verificar(resultado.getText());
        });
    }

    private void sinCamara() {
        camaraActiva = false;
        lector.pause();
        tarjetaCamara.setVisibility(View.GONE);
        Movimiento.mostrar(findViewById(R.id.textoSinCamara));
    }

    /** El marco «respira» mientras espera un código; se omite con movimiento reducido. */
    private void respirar() {
        if (Movimiento.reducido(this) || respiracion != null) {
            return;
        }
        respiracion = ObjectAnimator.ofPropertyValuesHolder(marco,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.04f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.04f));
        respiracion.setDuration(1100);
        respiracion.setRepeatMode(ValueAnimator.REVERSE);
        respiracion.setRepeatCount(ValueAnimator.INFINITE);
        respiracion.setInterpolator(new AccelerateDecelerateInterpolator());
        respiracion.start();
    }

    private void verificar(String codigo) {
        if (verificando) {
            return;
        }
        if (VerificacionControlador.limpiar(codigo).isEmpty()) {
            Vistas.errorCampo(campoCodigo, VerificacionControlador.CODIGO_VACIO);
            return;
        }
        verificando = true;
        lector.pause();
        tareas().ejecutar(() -> controlador.verificar(codigo), this::mostrar, e -> {
            verificando = false;
            mostrar(Resultado.error(getString(R.string.sin_servidor)));
        });
    }

    private void mostrar(Resultado<Boleto> resultado) {
        if (!activa()) {
            return;
        }
        verificando = false;
        TextView estado = findViewById(R.id.textoEstadoPase);
        View datos = findViewById(R.id.grupoDatosPase);
        if (resultado.isExito()) {
            Boleto b = resultado.getDatos();
            estado.setText(R.string.boleto_valido);
            estado.setBackgroundColor(Vistas.color(this, R.color.exito));
            estado.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_exito, 0, 0, 0);
            ((TextView) findViewById(R.id.textoPasajeroPase)).setText(b.getPasajero());
            ((TextView) findViewById(R.id.textoOrigenPase)).setText(b.getOrigen());
            ((TextView) findViewById(R.id.textoDestinoPase)).setText(b.getDestino());
            llenarRejilla(b);
            datos.setVisibility(View.VISIBLE);
            tarjetaResultado.setContentDescription(getString(R.string.boleto_valido) + ", " + b.getPasajero() + ", "
                    + b.getNumeroVuelo() + ", " + b.getOrigen() + " a " + b.getDestino());
            Haptica.confirmar(tarjetaResultado);
        } else {
            estado.setText(resultado.getMensaje());
            estado.setBackgroundColor(Vistas.color(this, R.color.error));
            estado.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_error, 0, 0, 0);
            datos.setVisibility(View.GONE);
            tarjetaResultado.setContentDescription(resultado.getMensaje());
            Haptica.rechazar(tarjetaResultado);
        }
        TextViewCompat.setCompoundDrawableTintList(estado,
                android.content.res.ColorStateList.valueOf(Vistas.color(this, R.color.superficie)));
        estado.setTextColor(Vistas.color(this, R.color.superficie));
        Movimiento.entrar(tarjetaResultado, 0);
        tarjetaResultado.setVisibility(View.VISIBLE);
        botonOtro.setVisibility(View.VISIBLE);
        tarjetaResultado.announceForAccessibility(tarjetaResultado.getContentDescription());
    }

    private void llenarRejilla(Boleto b) {
        GridLayout rejilla = findViewById(R.id.rejillaPase);
        rejilla.removeAllViews();
        dato(rejilla, R.string.vuelo, b.getNumeroVuelo());
        dato(rejilla, R.string.salida, Formato.fechaHora(b.getSalida()));
        dato(rejilla, R.string.asiento, b.getAsiento() == null || b.getAsiento().isEmpty()
                ? getString(R.string.sin_asiento) : b.getAsiento());
        dato(rejilla, R.string.clase, b.getClase().isEmpty() ? Formato.SIN_DATO : b.getClase());
        dato(rejilla, R.string.grupo, b.getGrupoAbordaje() > 0 ? String.valueOf(b.getGrupoAbordaje()) : Formato.SIN_DATO);
        dato(rejilla, R.string.reserva, b.getCodigoReserva().isEmpty() ? Formato.SIN_DATO : b.getCodigoReserva());
        dato(rejilla, R.string.pasajero, b.getTipo().getEtiqueta());
        dato(rejilla, R.string.estado, b.getEstado());
    }

    private void dato(GridLayout rejilla, int etiqueta, String valor) {
        View celda = LayoutInflater.from(this).inflate(R.layout.item_dato_pase, rejilla, false);
        ((TextView) celda.findViewById(R.id.textoEtiquetaDato)).setText(etiqueta);
        ((TextView) celda.findViewById(R.id.textoValorDato)).setText(valor);
        rejilla.addView(celda);
    }

    private void reiniciar() {
        Movimiento.ocultar(tarjetaResultado);
        botonOtro.setVisibility(View.GONE);
        campoCodigo.getEditText().setText("");
        if (camaraActiva) {
            lector.resume();
            leer();
        }
    }
}
