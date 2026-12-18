package ec.edu.monster.vista;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import ec.edu.monster.R;
import ec.edu.monster.vista.diseno.Movimiento;
import java.util.Random;

// revisado y aprobado por Marcos Escobar
/**
 * El único momento de celebración de la aplicación: una ráfaga corta de papel picado cuando la compra se
 * confirma. Dura 1,6 s, no se repite, no intercepta toques y no se muestra con movimiento reducido.
 */
public class CelebracionView extends View {

    private static final int PIEZAS = 70;
    private static final long DURACION_MS = 1600;

    private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[PIEZAS];
    private final float[] y = new float[PIEZAS];
    private final float[] vx = new float[PIEZAS];
    private final float[] vy = new float[PIEZAS];
    private final float[] giro = new float[PIEZAS];
    private final float[] velocidadGiro = new float[PIEZAS];
    private final int[] colores = new int[PIEZAS];
    private final float ancho;
    private final float alto;
    private final float gravedad;
    private float progreso;
    private boolean lanzada;

    public CelebracionView(Context contexto) {
        this(contexto, null);
    }

    public CelebracionView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        float densidad = getResources().getDisplayMetrics().density;
        ancho = 7f * densidad;
        alto = 12f * densidad;
        gravedad = 1400f * densidad;
        setClickable(false);
        setFocusable(false);
    }

    /** Lanza la ráfaga una sola vez desde el borde superior. */
    public void celebrar() {
        if (lanzada || Movimiento.reducido(getContext())) {
            return;
        }
        lanzada = true;
        setVisibility(VISIBLE);
        post(this::preparar);
    }

    private void preparar() {
        Random azar = new Random();
        float densidad = getResources().getDisplayMetrics().density;
        int[] paleta = {Vistas.color(getContext(), R.color.primario), Vistas.color(getContext(), R.color.acento),
                Vistas.color(getContext(), R.color.exito), Vistas.color(getContext(), R.color.advertencia)};
        for (int i = 0; i < PIEZAS; i++) {
            x[i] = getWidth() * (0.2f + 0.6f * azar.nextFloat());
            y[i] = -alto;
            vx[i] = (azar.nextFloat() - 0.5f) * 520f * densidad;
            vy[i] = (-120f - azar.nextFloat() * 380f) * densidad;
            giro[i] = azar.nextFloat() * 360f;
            velocidadGiro[i] = (azar.nextFloat() - 0.5f) * 900f;
            colores[i] = paleta[i % paleta.length];
        }
        ValueAnimator animador = ValueAnimator.ofFloat(0f, 1f);
        animador.setDuration(DURACION_MS);
        animador.setInterpolator(Movimiento.LINEAL);
        animador.addUpdateListener(a -> {
            progreso = (float) a.getAnimatedValue();
            invalidate();
        });
        animador.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                setVisibility(GONE);
            }
        });
        animador.start();
    }

    @Override
    protected void onDraw(@NonNull Canvas lienzo) {
        if (!lanzada) {
            return;
        }
        float t = progreso * DURACION_MS / 1000f;
        // Las piezas se desvanecen en el último 30 % para no cortar de golpe.
        int opacidad = (int) (255 * Math.min(1f, (1f - progreso) / 0.3f));
        for (int i = 0; i < PIEZAS; i++) {
            float px = x[i] + vx[i] * t;
            float py = y[i] + vy[i] * t + 0.5f * gravedad * t * t;
            pintura.setColor(colores[i]);
            pintura.setAlpha(opacidad);
            lienzo.save();
            lienzo.translate(px, py);
            lienzo.rotate(giro[i] + velocidadGiro[i] * t);
            // El ancho aparente oscila para simular que la pieza da vueltas.
            float aparente = ancho * Math.abs((float) Math.cos(t * 6f + i));
            lienzo.drawRect(-aparente / 2f, -alto / 2f, aparente / 2f, alto / 2f, pintura);
            lienzo.restore();
        }
    }
}
