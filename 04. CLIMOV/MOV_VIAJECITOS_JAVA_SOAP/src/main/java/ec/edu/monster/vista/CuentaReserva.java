package ec.edu.monster.vista;

import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import ec.edu.monster.R;
import ec.edu.monster.controlador.CuentaRegresiva;

import java.util.function.LongSupplier;

// revisado y aprobado por Marcos Escobar
/**
 * Cuenta regresiva de la retención, siempre visible y discreta: se actualiza cada segundo, cambia a
 * color de advertencia en el último minuto y avisa una sola vez cuando llega a cero.
 */
final class CuentaReserva {

    interface Escucha {
        /** Cambia cada segundo; sirve para mostrar u ocultar el botón Extender. */
        void segundos(long restantes);

        void vencida();
    }

    private final TextView etiqueta;
    private final LongSupplier restantes;
    private final Escucha escucha;
    private final int formato;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private boolean activa;
    private boolean avisada;
    private Boolean enAvisoAnterior;

    private final Runnable tic = new Runnable() {
        @Override
        public void run() {
            if (!activa) {
                return;
            }
            pintar();
            hilo.postDelayed(this, 1000 - System.currentTimeMillis() % 1000);
        }
    };

    CuentaReserva(TextView etiqueta, int formato, LongSupplier restantes, Escucha escucha) {
        this.etiqueta = etiqueta;
        this.formato = formato;
        this.restantes = restantes;
        this.escucha = escucha;
    }

    void iniciar() {
        if (activa) {
            return;
        }
        activa = true;
        hilo.post(tic);
    }

    void detener() {
        activa = false;
        hilo.removeCallbacks(tic);
    }

    /** Se llama cuando el carrito cambió (por ejemplo, la primera retención o una extensión). */
    void reiniciar() {
        avisada = false;
        if (activa) {
            hilo.removeCallbacks(tic);
            hilo.post(tic);
        }
    }

    private void pintar() {
        long segundos = restantes.getAsLong();
        boolean visible = segundos > 0;
        etiqueta.setVisibility(visible ? TextView.VISIBLE : TextView.GONE);
        if (visible) {
            String texto = etiqueta.getContext().getString(formato, CuentaRegresiva.texto(segundos));
            etiqueta.setText(texto);
            boolean aviso = CuentaRegresiva.enAviso(segundos);
            if (enAvisoAnterior == null || enAvisoAnterior != aviso) {
                enAvisoAnterior = aviso;
                etiqueta.setTextColor(Vistas.color(etiqueta.getContext(), aviso ? R.color.advertencia : R.color.texto_secundario));
                etiqueta.setBackgroundTintList(ColorStateList.valueOf(Vistas.color(etiqueta.getContext(),
                        aviso ? R.color.advertencia_fondo : R.color.superficie_variante)));
                if (aviso) {
                    etiqueta.announceForAccessibility(texto);
                }
            }
        }
        escucha.segundos(segundos);
        if (!visible && !avisada && enAvisoAnterior != null) {
            avisada = true;
            escucha.vencida();
        }
    }
}
