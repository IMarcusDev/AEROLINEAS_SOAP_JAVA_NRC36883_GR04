package ec.edu.monster.vista.diseno;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;

// revisado y aprobado por Marcos Escobar
/**
 * Retroalimentación al presionar: escala a 0.97 en 120 ms con la curva de salida y vuelve al soltar.
 * Usa ViewPropertyAnimator para poder redirigir la animación si el dedo se levanta a mitad de camino.
 */
public final class Pulsable {

    private static final float ESCALA = 0.97f;

    private Pulsable() { }

    @SuppressLint("ClickableViewAccessibility")
    public static void aplicar(View... vistas) {
        for (View vista : vistas) {
            if (vista == null) {
                continue;
            }
            vista.setOnTouchListener((v, evento) -> {
                if (!v.isEnabled() || Movimiento.reducido(v.getContext())) {
                    return false;
                }
                switch (evento.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.animate().scaleX(ESCALA).scaleY(ESCALA).setStartDelay(0)
                                .setDuration(Movimiento.PRESION_MS).setInterpolator(Movimiento.SALIDA).start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate().scaleX(1f).scaleY(1f).setStartDelay(0)
                                .setDuration(Movimiento.PEQUENO_MS).setInterpolator(Movimiento.SALIDA).start();
                        break;
                    default:
                        break;
                }
                return false;
            });
        }
    }
}
