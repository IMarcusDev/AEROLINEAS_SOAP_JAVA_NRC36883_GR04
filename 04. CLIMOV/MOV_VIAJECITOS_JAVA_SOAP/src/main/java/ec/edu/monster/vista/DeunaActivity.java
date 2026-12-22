package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.Nullable;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import ec.edu.monster.R;
import ec.edu.monster.modelos.data.PagoQr;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.PagoQrSoapRepositorio;
import ec.edu.monster.utils.Formato;

public class DeunaActivity extends PantallaActivity {

    private TextView estado;
    private View escanear;
    private View confirmar;
    private PagoQrSoapRepositorio pagos;
    private PagoQr pendiente;

    @Override
    protected int layout() {
        return R.layout.activity_deuna;
    }

    @Override
    protected boolean requiereSesion() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle guardado) {
        super.onCreate(guardado);
        barra.setTitle(R.string.deuna);
        estado = findViewById(R.id.estadoDeuna);
        escanear = findViewById(R.id.escanearDeuna);
        confirmar = findViewById(R.id.confirmarDeuna);
        pagos = app().getPagoQrRepositorio();

        ActivityResultLauncher<ScanOptions> lector = registerForActivityResult(new ScanContract(), resultado -> {
            if (resultado.getContents() != null) {
                leer(resultado.getContents());
            }
        });
        escanear.setOnClickListener(v -> lector.launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(getString(R.string.deuna_escanear))
                .setBeepEnabled(false)
                .setOrientationLocked(false)));
        confirmar.setOnClickListener(v -> confirmar());
    }

    private void leer(String codigo) {
        pendiente = null;
        confirmar.setVisibility(View.GONE);
        ocupado();
        tareas().ejecutar(() -> pagos.leer(codigo), this::mostrar, e -> sinServidor());
    }

    private void confirmar() {
        if (pendiente == null) {
            return;
        }
        String codigo = pendiente.codigo();
        ocupado();
        tareas().ejecutar(() -> pagos.confirmar(codigo), this::mostrar, e -> sinServidor());
    }

    private void ocupado() {
        escanear.setEnabled(false);
        confirmar.setEnabled(false);
        estado.setText(R.string.procesando);
    }

    private void mostrar(Resultado<PagoQr> resultado) {
        if (!activa()) {
            return;
        }
        escanear.setEnabled(true);
        confirmar.setEnabled(true);
        if (resultado.isSesionExpirada()) {
            app().getSesion().limpiar();
            pedirSesion();
            return;
        }
        if (!resultado.isExito()) {
            estado.setText(resultado.getMensaje());
            return;
        }
        PagoQr pago = resultado.getDatos();
        String total = Formato.precio(pago.total());
        pendiente = pago.pagado() ? null : pago;
        confirmar.setVisibility(pago.pagado() ? View.GONE : View.VISIBLE);
        estado.setText(getString(pago.pagado() ? R.string.deuna_pagado : R.string.deuna_total, total));
    }

    private void sinServidor() {
        mostrar(Resultado.error(getString(R.string.sin_servidor)));
    }
}
