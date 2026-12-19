package ec.edu.monster.vista;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import ec.edu.monster.R;

// revisado y aprobado por Marcos Escobar
/**
 * Borde perforado entre el cuerpo del pase y el talón: dos muescas semicirculares en los costados (del
 * color del fondo, así parecen recortadas en la tarjeta) y una línea de puntos entre ellas.
 */
public class Perforacion extends View {

    private final Paint muesca = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint puntos = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float radio;

    public Perforacion(Context contexto) {
        this(contexto, null);
    }

    public Perforacion(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        float densidad = getResources().getDisplayMetrics().density;
        radio = 11f * densidad;
        muesca.setColor(Vistas.color(contexto, R.color.fondo));
        puntos.setColor(Vistas.color(contexto, R.color.borde));
        puntos.setStyle(Paint.Style.STROKE);
        puntos.setStrokeWidth(2f * densidad);
        puntos.setStrokeCap(Paint.Cap.ROUND);
        puntos.setPathEffect(new DashPathEffect(new float[]{0.1f, 8f * densidad}, 0));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(@NonNull Canvas lienzo) {
        float centro = getHeight() / 2f;
        lienzo.drawLine(radio * 1.8f, centro, getWidth() - radio * 1.8f, centro, puntos);
        lienzo.drawCircle(0f, centro, radio, muesca);
        lienzo.drawCircle(getWidth(), centro, radio, muesca);
    }
}
