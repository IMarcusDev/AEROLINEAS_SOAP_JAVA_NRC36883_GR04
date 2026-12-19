package ec.edu.monster.vista.diseno;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

// revisado y aprobado por Marcos Escobar
/**
 * Curvas, duraciones y utilidades de movimiento (sección 7.3 de la guía). Nunca se usa ease-in en la
 * interfaz, nada aparece desde escala 0 y, con «Quitar animaciones», solo cambian opacidad y color.
 */
public final class Movimiento {

    /** Salida fuerte para entradas y salidas. */
    public static final Interpolator SALIDA = new PathInterpolator(0.23f, 1f, 0.32f, 1f);
    /** Movimiento de algo que ya está en pantalla. */
    public static final Interpolator EN_PANTALLA = new PathInterpolator(0.77f, 0f, 0.175f, 1f);
    /** Hojas inferiores, estilo iOS. */
    public static final Interpolator HOJA = new PathInterpolator(0.32f, 0.72f, 0f, 1f);
    /** Progreso y cuenta regresiva. */
    public static final Interpolator LINEAL = new LinearInterpolator();

    public static final long PRESION_MS = 120;
    public static final long PEQUENO_MS = 180;
    public static final long MENU_MS = 220;
    public static final long ENTRADA_MS = 260;
    public static final long SALIDA_MS = 180;
    public static final long HOJA_MS = 320;

    /** Escalonado corto y no uniforme para listas que aparecen por primera vez. */
    private static final long[] ESCALONADO_MS = {0, 40, 70, 95, 115, 130};
    private static final float ESCALA_ENTRADA = 0.95f;
    private static final float DESPLAZAMIENTO_DP = 8f;

    private Movimiento() { }

    /** true si el usuario pidió quitar o reducir las animaciones. */
    public static boolean reducido(Context contexto) {
        try {
            return Settings.Global.getFloat(contexto.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Retraso del elemento i en una entrada escalonada (después del sexto ya no crece). */
    public static long retraso(int indice) {
        return ESCALONADO_MS[Math.min(Math.max(indice, 0), ESCALONADO_MS.length - 1)];
    }

    /** Entra desde 0.95 y opacidad 0, con la curva de salida. Con movimiento reducido, solo opacidad. */
    public static void entrar(View vista, long retraso) {
        boolean reducido = reducido(vista.getContext());
        vista.animate().cancel();
        vista.setAlpha(0f);
        if (!reducido) {
            vista.setScaleX(ESCALA_ENTRADA);
            vista.setScaleY(ESCALA_ENTRADA);
        }
        vista.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(retraso)
                .setDuration(reducido ? PEQUENO_MS : ENTRADA_MS).setInterpolator(SALIDA).start();
    }

    /** Un elemento de lista: sube 8 dp y aparece, con el retraso de su posición. */
    public static void entrarEnLista(View vista, int indice) {
        boolean reducido = reducido(vista.getContext());
        float desplazamiento = DESPLAZAMIENTO_DP * vista.getResources().getDisplayMetrics().density;
        vista.animate().cancel();
        vista.setAlpha(0f);
        vista.setTranslationY(reducido ? 0f : desplazamiento);
        vista.animate().alpha(1f).translationY(0f).setStartDelay(retraso(indice))
                .setDuration(ENTRADA_MS).setInterpolator(SALIDA).start();
    }

    /** Entrada escalonada de los hijos de un contenedor; se llama una sola vez por contenedor. */
    public static void entrarHijos(ViewGroup contenedor) {
        int visible = 0;
        for (int i = 0; i < contenedor.getChildCount(); i++) {
            View hijo = contenedor.getChildAt(i);
            if (hijo.getVisibility() == View.VISIBLE) {
                entrarEnLista(hijo, visible++);
            }
        }
    }

    /** Muestra una vista que estaba oculta con un fundido corto. */
    public static void mostrar(View vista) {
        if (vista.getVisibility() == View.VISIBLE && vista.getAlpha() == 1f) {
            return;
        }
        vista.animate().cancel();
        vista.setAlpha(0f);
        vista.setVisibility(View.VISIBLE);
        vista.animate().alpha(1f).setStartDelay(0).setDuration(PEQUENO_MS).setInterpolator(SALIDA).start();
    }

    /** Oculta con un fundido más rápido que la entrada. */
    public static void ocultar(View vista) {
        if (vista.getVisibility() != View.VISIBLE) {
            return;
        }
        vista.animate().cancel();
        vista.animate().alpha(0f).setStartDelay(0).setDuration(SALIDA_MS / 2).setInterpolator(SALIDA)
                .withEndAction(() -> {
                    vista.setVisibility(View.GONE);
                    vista.setAlpha(1f);
                }).start();
    }

    /** Sacudida breve para un rechazo (campo con error o asiento que el servidor no aceptó). */
    public static void sacudir(View vista) {
        if (reducido(vista.getContext())) {
            return;
        }
        float d = 6f * vista.getResources().getDisplayMetrics().density;
        ObjectAnimator sacudida = ObjectAnimator.ofFloat(vista, View.TRANSLATION_X, 0f, -d, d, -d * 0.6f,
                d * 0.6f, -d * 0.25f, 0f);
        sacudida.setDuration(320);
        sacudida.setInterpolator(LINEAL);
        sacudida.start();
    }

    /** Gira una vista media vuelta, por ejemplo el botón de intercambiar ciudades. */
    public static void girar(View vista) {
        if (reducido(vista.getContext())) {
            return;
        }
        vista.animate().rotationBy(180f).setDuration(MENU_MS).setInterpolator(EN_PANTALLA).start();
    }
}
