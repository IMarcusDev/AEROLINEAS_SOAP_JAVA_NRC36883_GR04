package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import ec.edu.monster.R;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Resultado;

// revisado y aprobado por Marcos Escobar
/**
 * Base de Pasajeros, Asientos y Pago: exigen sesión y un carrito abierto, y tratan igual la sesión
 * vencida (vuelve a pedirla), la reserva vencida (avisa y regresa al inicio) y los demás errores.
 */
abstract class PantallaCompra extends PantallaActivity {

    protected CarritoControlador carrito;
    private boolean avisoVencida;

    @Override
    protected boolean requiereSesion() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        carrito = app().crearCarritoControlador();
    }

    /** true si la pantalla puede seguir; si el carrito ya no existe, avisa y vuelve al inicio. */
    protected boolean hayCarrito() {
        if (carrito.actual() != null) {
            return true;
        }
        reservaVencida(CarritoControlador.RESERVA_VENCIDA);
        return false;
    }

    /** Muestra el error de una operación del carrito en el lugar que corresponde. */
    protected void fallo(Resultado<?> resultado, TextView mensaje) {
        if (resultado.isSesionExpirada()) {
            pedirSesion();
        } else if (CarritoControlador.RESERVA_VENCIDA.equals(resultado.getMensaje())
                || CarritoControlador.SIN_CARRITO.equals(resultado.getMensaje())) {
            reservaVencida(resultado.getMensaje());
        } else {
            Vistas.error(mensaje, resultado.getMensaje());
        }
    }

    protected void fallo(Throwable error, TextView mensaje) {
        Vistas.error(mensaje, getString(R.string.sin_servidor));
    }

    /** La retención venció: los asientos se liberaron y la compra empieza de nuevo desde el inicio. */
    protected void reservaVencida(String mensaje) {
        if (avisoVencida || !activa()) {
            return;
        }
        avisoVencida = true;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reserva_vencida_titulo)
                .setMessage(mensaje)
                .setCancelable(false)
                .setPositiveButton(R.string.volver_inicio, (d, w) -> irAlInicio())
                .show();
    }

    protected void irAlInicio() {
        Intent intento = new Intent(this, InicioActivity.class);
        intento.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intento);
        finish();
    }
}
