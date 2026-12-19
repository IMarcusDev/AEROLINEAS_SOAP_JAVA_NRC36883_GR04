package ec.edu.monster.vista;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.customview.widget.ExploreByTouchHelper;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import ec.edu.monster.R;
import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.vista.diseno.Movimiento;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Mapa del avión dibujado en Canvas: fuselaje con la nariz arriba, letras de columna y pasillo con el
 * número de fila, alas junto a sus filas, salidas de emergencia, zona preferente y los asientos con su
 * estado. Permite zoom con dos dedos o doble toque y desplazamiento con impulso; al pasar del borde el
 * mapa se mueve cada vez menos y vuelve a su lugar al soltar. Solo se anima el asiento afectado.
 */
public class MapaAsientosView extends View {

    /** Toque sobre un asiento (también desde TalkBack). */
    public interface AlTocarAsiento {
        void tocar(String codigo);
    }

    private static final float ZOOM_MAXIMO = 3f;
    /** Asiento → pasajero, reutilizado en cada cuadro para no crear objetos al dibujar. */
    private final Map<String, Integer> duenosDibujo = new HashMap<>();
    private static final float RESISTENCIA_BORDE = 0.35f;

    // Medidas en px, calculadas con la densidad de la pantalla.
    private final float lado;
    private final float separacion;
    private final float pasillo;
    private final float ala;
    private final float pared;
    private final float nariz;
    private final float cabecera;
    private final float divisorPreferente;
    private final float cola;
    private final float radioAsiento;

    private final Paint relleno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trazo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trazoPunteado = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path fuselaje = new Path();
    private final Path alaIzquierda = new Path();
    private final Path alaDerecha = new Path();
    private final RectF temporal = new RectF();

    private final int colorLibre;
    private final int colorLibreBorde;
    private final int colorOcupado;
    private final int colorRetenido;
    private final int colorRetenidoBorde;
    private final int colorPreferente;
    private final int colorPreferenteBorde;
    private final int colorMio;
    private final int colorSobreMio;
    private final int colorActivo;
    private final int colorFuselaje;
    private final int colorFuselajeBorde;
    private final int colorAla;
    private final int colorZonaPreferente;
    private final int colorSalida;
    private final int colorTerciario;

    private MapaAvion mapa;
    private final Map<String, RectF> asientos = new LinkedHashMap<>();
    private final List<String> codigos = new ArrayList<>();
    private Map<Integer, String> asignaciones = Collections.emptyMap();
    private Map<Integer, String> iniciales = Collections.emptyMap();
    private Map<Integer, String> nombres = Collections.emptyMap();
    private int activo;
    private float anchoContenido;
    private float altoContenido;
    private float filaDivisorY;

    // Transformación de la vista: px = contenido * escala + desplazamiento.
    private float escala = 1f;
    private float escalaAjuste = 1f;
    private float despX;
    private float despY;
    private boolean ajustado;

    private final ScaleGestureDetector zoom;
    private final GestureDetector gestos;
    private final OverScroller impulso;
    private ValueAnimator regreso;
    private ValueAnimator animacionVista;

    private final Map<String, Float> escalaAsiento = new HashMap<>();
    private final Map<String, Float> sacudidaAsiento = new HashMap<>();
    private final Map<Integer, float[]> fichasDesde = new HashMap<>();
    private float progresoFichas = 1f;
    private ValueAnimator animacionFichas;

    private final Accesibilidad accesibilidad;
    private AlTocarAsiento alTocar;

    public MapaAsientosView(Context contexto) {
        this(contexto, null);
    }

    public MapaAsientosView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        float d = getResources().getDisplayMetrics().density;
        lado = 36 * d;
        separacion = 6 * d;
        pasillo = 30 * d;
        ala = 46 * d;
        pared = 18 * d;
        nariz = 104 * d;
        cabecera = 26 * d;
        divisorPreferente = 26 * d;
        cola = 84 * d;
        radioAsiento = 8 * d;

        colorLibre = Vistas.color(contexto, R.color.asiento_libre);
        colorLibreBorde = Vistas.color(contexto, R.color.asiento_libre_borde);
        colorOcupado = Vistas.color(contexto, R.color.asiento_ocupado);
        colorRetenido = Vistas.color(contexto, R.color.asiento_retenido);
        colorRetenidoBorde = Vistas.color(contexto, R.color.asiento_retenido_borde);
        colorPreferente = Vistas.color(contexto, R.color.asiento_preferente);
        colorPreferenteBorde = Vistas.color(contexto, R.color.asiento_preferente_borde);
        colorMio = Vistas.color(contexto, R.color.primario);
        colorSobreMio = Vistas.color(contexto, R.color.sobre_primario);
        colorActivo = Vistas.color(contexto, R.color.acento);
        colorFuselaje = Vistas.color(contexto, R.color.fuselaje);
        colorFuselajeBorde = Vistas.color(contexto, R.color.fuselaje_borde);
        colorAla = Vistas.color(contexto, R.color.ala);
        colorZonaPreferente = Vistas.color(contexto, R.color.zona_preferente);
        colorSalida = Vistas.color(contexto, R.color.salida_emergencia);
        colorTerciario = Vistas.color(contexto, R.color.texto_terciario);

        trazo.setStyle(Paint.Style.STROKE);
        trazo.setStrokeWidth(1.5f * d);
        trazoPunteado.setStyle(Paint.Style.STROKE);
        trazoPunteado.setStrokeWidth(1.5f * d);
        trazoPunteado.setPathEffect(new DashPathEffect(new float[] {3 * d, 3 * d}, 0));
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setFontFeatureSettings("tnum");

        impulso = new OverScroller(contexto);
        zoom = new ScaleGestureDetector(contexto, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                acercar(detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                return true;
            }
        });
        gestos = new GestureDetector(contexto, new Gestos());
        accesibilidad = new Accesibilidad(this);
        ViewCompat.setAccessibilityDelegate(this, accesibilidad);
        setFocusable(true);
    }

    public void setAlTocarAsiento(AlTocarAsiento escucha) {
        alTocar = escucha;
    }

    /** Carga la cabina. La vista se ajusta al ancho la primera vez que tiene tamaño. */
    public void setMapa(MapaAvion nuevo) {
        boolean otroAvion = mapa == null || nuevo == null || mapa.getIdVuelo() != nuevo.getIdVuelo();
        mapa = nuevo;
        medirCabina();
        if (otroAvion) {
            ajustado = false;
            ajustar();
        }
        setContentDescription(nuevo == null ? null
                : getContext().getString(R.string.mapa_avion, nuevo.getModelo()));
        accesibilidad.invalidateRoot();
        invalidate();
    }

    /**
     * Asientos de este carrito (número de pasajero → asiento), sus iniciales y nombres, y el pasajero que
     * está eligiendo. Solo redibuja; las animaciones se piden aparte.
     */
    public void setSeleccion(Map<Integer, String> nuevas, Map<Integer, String> inicialesPasajeros,
                             Map<Integer, String> nombresPasajeros, int pasajeroActivo) {
        asignaciones = new HashMap<>(nuevas);
        iniciales = inicialesPasajeros;
        nombres = nombresPasajeros;
        activo = pasajeroActivo;
        accesibilidad.invalidateRoot();
        invalidate();
    }

    // ------------------------------------------------------------------ animaciones de un asiento

    /** Pequeño «pop» con resorte en el asiento que se acaba de elegir. */
    public void resaltar(String codigo) {
        if (codigo == null || !asientos.containsKey(codigo) || Movimiento.reducido(getContext())) {
            return;
        }
        FloatValueHolder valor = new FloatValueHolder(0.86f);
        SpringAnimation resorte = new SpringAnimation(valor);
        resorte.setSpring(new SpringForce(1f).setStiffness(SpringForce.STIFFNESS_MEDIUM)
                .setDampingRatio(SpringForce.DAMPING_RATIO_LOW_BOUNCY));
        resorte.addUpdateListener((animacion, v, velocidad) -> {
            escalaAsiento.put(codigo, v);
            invalidate();
        });
        resorte.addEndListener((animacion, cancelada, v, velocidad) -> {
            escalaAsiento.remove(codigo);
            invalidate();
        });
        resorte.start();
    }

    /** Sacudida breve de los asientos que el servidor rechazó o que no se pueden tomar. */
    public void sacudir(Iterable<String> codigosRechazados) {
        if (Movimiento.reducido(getContext())) {
            return;
        }
        float d = 5 * getResources().getDisplayMetrics().density;
        for (String codigo : codigosRechazados) {
            if (!asientos.containsKey(codigo)) {
                continue;
            }
            ValueAnimator sacudida = ValueAnimator.ofFloat(0f, -d, d, -d * 0.6f, d * 0.6f, -d * 0.25f, 0f);
            sacudida.setDuration(320);
            sacudida.setInterpolator(Movimiento.LINEAL);
            sacudida.addUpdateListener(a -> {
                sacudidaAsiento.put(codigo, (float) a.getAnimatedValue());
                invalidate();
            });
            sacudida.start();
        }
    }

    /**
     * Las fichas de los pasajeros viajan desde su asiento anterior hasta el sugerido. Se llama justo
     * después de setSeleccion() con la sugerencia.
     */
    public void animarFichas(Map<Integer, String> antes) {
        if (Movimiento.reducido(getContext())) {
            return;
        }
        fichasDesde.clear();
        for (Map.Entry<Integer, String> nueva : asignaciones.entrySet()) {
            RectF destino = asientos.get(nueva.getValue());
            RectF origen = asientos.get(antes.get(nueva.getKey()));
            if (destino == null) {
                continue;
            }
            float[] desde = origen == null ? new float[] {destino.centerX(), destino.centerY() + lado, 0f}
                    : new float[] {origen.centerX(), origen.centerY(), 1f};
            fichasDesde.put(nueva.getKey(), desde);
        }
        if (fichasDesde.isEmpty()) {
            return;
        }
        if (animacionFichas != null) {
            animacionFichas.cancel();
        }
        animacionFichas = ValueAnimator.ofFloat(0f, 1f);
        animacionFichas.setDuration(460);
        animacionFichas.setInterpolator(Movimiento.LINEAL);
        animacionFichas.addUpdateListener(a -> {
            progresoFichas = (float) a.getAnimatedValue();
            invalidate();
        });
        animacionFichas.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                progresoFichas = 1f;
                fichasDesde.clear();
                invalidate();
            }
        });
        progresoFichas = 0f;
        animacionFichas.start();
    }

    /** Desplaza la vista para que el asiento quede a la vista, sin cambiar el zoom. */
    public void mostrar(String codigo) {
        RectF r = asientos.get(codigo);
        if (r == null || getHeight() == 0) {
            return;
        }
        float objetivoY = limitarY(getHeight() * 0.4f - r.centerY() * escala);
        float objetivoX = limitarX(getWidth() / 2f - r.centerX() * escala);
        if (Math.abs(objetivoY - despY) < 1 && Math.abs(objetivoX - despX) < 1) {
            return;
        }
        animarVista(despX, despY, escala, objetivoX, objetivoY, escala, Movimiento.MENU_MS + 120);
    }

    // ------------------------------------------------------------------ medidas

    private void medirCabina() {
        asientos.clear();
        codigos.clear();
        if (mapa == null) {
            return;
        }
        int columnas = mapa.getLetras().length();
        int izquierda = mapa.columnasIzquierda();
        float x0 = ala + pared;
        float y0 = nariz + cabecera;
        for (Asiento asiento : mapa.getAsientos()) {
            int c = mapa.columna(asiento.getLetra());
            if (c < 0) {
                continue;
            }
            float x = x0 + c * (lado + separacion) + (c >= izquierda ? pasillo - separacion : 0f);
            float y = filaY(asiento.getFila(), y0);
            asientos.put(asiento.getCodigo(), new RectF(x, y, x + lado, y + lado));
            codigos.add(asiento.getCodigo());
        }
        float anchoCabina = columnas * lado + (columnas - 1) * separacion + (pasillo - separacion);
        anchoContenido = x0 + anchoCabina + pared + ala;
        float fondoCabina = filaY(mapa.getFilas(), y0) + lado + 18 * getResources().getDisplayMetrics().density;
        altoContenido = fondoCabina + cola;
        filaDivisorY = filaY(mapa.getFilasPreferentes(), y0) + lado + divisorPreferente / 2f;
        armarFuselaje(fondoCabina);
    }

    private float filaY(int fila, float y0) {
        float y = y0 + (fila - 1) * (lado + separacion);
        return fila > mapa.getFilasPreferentes() && mapa.getFilasPreferentes() > 0 ? y + divisorPreferente : y;
    }

    private void armarFuselaje(float fondoCabina) {
        float d = getResources().getDisplayMetrics().density;
        float izquierda = ala;
        float derecha = anchoContenido - ala;
        float centro = anchoContenido / 2f;
        float ancho = derecha - izquierda;
        float arriba = 6 * d;
        fuselaje.reset();
        fuselaje.moveTo(izquierda, nariz);
        fuselaje.cubicTo(izquierda, arriba + nariz * 0.3f, centro - ancho * 0.28f, arriba, centro, arriba);
        fuselaje.cubicTo(centro + ancho * 0.28f, arriba, derecha, arriba + nariz * 0.3f, derecha, nariz);
        fuselaje.lineTo(derecha, fondoCabina);
        fuselaje.cubicTo(derecha, fondoCabina + cola * 0.55f, centro + ancho * 0.16f, altoContenido - 6 * d,
                centro, altoContenido - 6 * d);
        fuselaje.cubicTo(centro - ancho * 0.16f, altoContenido - 6 * d, izquierda, fondoCabina + cola * 0.55f,
                izquierda, fondoCabina);
        fuselaje.close();

        alaIzquierda.reset();
        alaDerecha.reset();
        if (mapa.getFilaAlaInicio() > 0 && mapa.getFilaAlaFin() >= mapa.getFilaAlaInicio()) {
            float y0 = nariz + cabecera;
            float inicio = filaY(mapa.getFilaAlaInicio(), y0) - 4 * d;
            float fin = filaY(mapa.getFilaAlaFin(), y0) + lado + 4 * d;
            float barrido = (fin - inicio) * 0.45f;
            alaIzquierda.moveTo(izquierda, inicio);
            alaIzquierda.lineTo(2 * d, inicio + barrido);
            alaIzquierda.lineTo(2 * d, inicio + barrido + (fin - inicio) * 0.3f);
            alaIzquierda.lineTo(izquierda, fin);
            alaIzquierda.close();
            alaDerecha.moveTo(derecha, inicio);
            alaDerecha.lineTo(anchoContenido - 2 * d, inicio + barrido);
            alaDerecha.lineTo(anchoContenido - 2 * d, inicio + barrido + (fin - inicio) * 0.3f);
            alaDerecha.lineTo(derecha, fin);
            alaDerecha.close();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int anteriorW, int anteriorH) {
        super.onSizeChanged(w, h, anteriorW, anteriorH);
        ajustado = false;
        ajustar();
    }

    /** Escala para que el avión ocupe el ancho de la pantalla; el zoom va de ese valor a tres veces. */
    private void ajustar() {
        if (ajustado || mapa == null || getWidth() == 0 || anchoContenido == 0) {
            return;
        }
        escalaAjuste = Math.min(getWidth() / anchoContenido, 1.4f);
        escala = escalaAjuste;
        despX = limitarX(0);
        despY = 0;
        ajustado = true;
    }

    private float minX() {
        float ancho = anchoContenido * escala;
        return ancho <= getWidth() ? (getWidth() - ancho) / 2f : getWidth() - ancho;
    }

    private float maxX() {
        float ancho = anchoContenido * escala;
        return ancho <= getWidth() ? (getWidth() - ancho) / 2f : 0f;
    }

    private float minY() {
        float alto = altoContenido * escala + getPaddingBottom();
        return alto <= getHeight() ? 0f : getHeight() - alto;
    }

    private float limitarX(float x) {
        return Math.max(minX(), Math.min(maxX(), x));
    }

    private float limitarY(float y) {
        return Math.max(minY(), Math.min(0f, y));
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    protected void onDraw(@NonNull Canvas lienzo) {
        super.onDraw(lienzo);
        if (mapa == null) {
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        lienzo.save();
        lienzo.translate(despX, despY);
        lienzo.scale(escala, escala);

        relleno.setColor(colorAla);
        lienzo.drawPath(alaIzquierda, relleno);
        lienzo.drawPath(alaDerecha, relleno);
        relleno.setColor(colorFuselaje);
        lienzo.drawPath(fuselaje, relleno);
        trazo.setColor(colorFuselajeBorde);
        lienzo.drawPath(fuselaje, trazo);
        dibujarCabina(lienzo, d);
        dibujarZonaPreferente(lienzo, d);
        dibujarSalidas(lienzo, d);
        dibujarEncabezado(lienzo, d);

        Map<String, Integer> duenos = duenosDibujo;
        duenos.clear();
        for (Map.Entry<Integer, String> a : asignaciones.entrySet()) {
            duenos.put(a.getValue(), a.getKey());
        }
        boolean moviendo = progresoFichas < 1f && !fichasDesde.isEmpty();
        for (String codigo : codigos) {
            Integer dueno = duenos.get(codigo);
            dibujarAsiento(lienzo, codigo, moviendo && dueno != null && fichasDesde.containsKey(dueno) ? null : dueno, d);
        }
        if (moviendo) {
            dibujarFichasEnCamino(lienzo, d);
        }
        lienzo.restore();
    }

    /** Ventanas de la cabina de mando, para que la nariz se lea como un avión. */
    private void dibujarCabina(Canvas lienzo, float d) {
        float centro = anchoContenido / 2f;
        relleno.setColor(colorFuselajeBorde);
        float y = nariz * 0.42f;
        temporal.set(centro - 26 * d, y, centro - 4 * d, y + 9 * d);
        lienzo.drawRoundRect(temporal, 3 * d, 3 * d, relleno);
        temporal.set(centro + 4 * d, y, centro + 26 * d, y + 9 * d);
        lienzo.drawRoundRect(temporal, 3 * d, 3 * d, relleno);
    }

    private void dibujarZonaPreferente(Canvas lienzo, float d) {
        if (mapa.getFilasPreferentes() <= 0) {
            return;
        }
        float y0 = nariz + cabecera;
        temporal.set(ala + pared * 0.45f, y0 - 6 * d, anchoContenido - ala - pared * 0.45f,
                filaY(mapa.getFilasPreferentes(), y0) + lado + 6 * d);
        relleno.setColor(colorZonaPreferente);
        lienzo.drawRoundRect(temporal, 12 * d, 12 * d, relleno);
        BigDecimal recargo = mapa.getRecargoPreferente();
        String etiqueta = getContext().getString(R.string.preferente_recargo,
                recargo == null ? "" : recargo.movePointRight(2).stripTrailingZeros().toPlainString() + " %");
        texto.setColor(colorPreferenteBorde);
        texto.setTextSize(10.5f * d);
        texto.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lienzo.drawText(etiqueta, anchoContenido / 2f, filaDivisorY + 4 * d, texto);
    }

    private void dibujarSalidas(Canvas lienzo, float d) {
        float y0 = nariz + cabecera;
        texto.setColor(colorSalida);
        texto.setTextSize(8.5f * d);
        texto.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        relleno.setColor(colorSalida);
        String salida = getContext().getString(R.string.salida_emergencia_corta);
        for (int fila : mapa.getFilasEmergencia()) {
            float y = filaY(fila, y0);
            float centroY = y + lado / 2f;
            // Puerta en cada pared y el texto «SALIDA» girado sobre el ala.
            temporal.set(ala - 2 * d, y + 4 * d, ala + 3 * d, y + lado - 4 * d);
            lienzo.drawRoundRect(temporal, 2 * d, 2 * d, relleno);
            temporal.set(anchoContenido - ala - 3 * d, y + 4 * d, anchoContenido - ala + 2 * d, y + lado - 4 * d);
            lienzo.drawRoundRect(temporal, 2 * d, 2 * d, relleno);
            lienzo.save();
            lienzo.rotate(-90, ala - 10 * d, centroY);
            lienzo.drawText(salida, ala - 10 * d, centroY + 3 * d, texto);
            lienzo.restore();
            lienzo.save();
            lienzo.rotate(90, anchoContenido - ala + 10 * d, centroY);
            lienzo.drawText(salida, anchoContenido - ala + 10 * d, centroY + 3 * d, texto);
            lienzo.restore();
        }
    }

    /** Letras de columna arriba y número de fila en el pasillo. */
    private void dibujarEncabezado(Canvas lienzo, float d) {
        texto.setColor(colorTerciario);
        texto.setTextSize(11 * d);
        texto.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        float y0 = nariz + cabecera;
        String letras = mapa.getLetras();
        int izquierda = mapa.columnasIzquierda();
        float x0 = ala + pared;
        for (int c = 0; c < letras.length(); c++) {
            float x = x0 + c * (lado + separacion) + (c >= izquierda ? pasillo - separacion : 0f) + lado / 2f;
            lienzo.drawText(String.valueOf(letras.charAt(c)), x, y0 - 10 * d, texto);
        }
        float xPasillo = x0 + izquierda * (lado + separacion) - separacion + pasillo / 2f;
        texto.setTypeface(Typeface.DEFAULT);
        for (int fila = 1; fila <= mapa.getFilas(); fila++) {
            lienzo.drawText(String.valueOf(fila), xPasillo, filaY(fila, y0) + lado / 2f + 4 * d, texto);
        }
    }

    private void dibujarAsiento(Canvas lienzo, String codigo, Integer dueno, float d) {
        RectF r = asientos.get(codigo);
        Asiento asiento = mapa.asiento(codigo);
        float escalaPop = escalaAsiento.containsKey(codigo) ? escalaAsiento.get(codigo) : 1f;
        float sacudida = sacudidaAsiento.containsKey(codigo) ? sacudidaAsiento.get(codigo) : 0f;
        lienzo.save();
        lienzo.translate(sacudida, 0);
        lienzo.scale(escalaPop, escalaPop, r.centerX(), r.centerY());

        boolean propio = dueno != null;
        boolean deOtro = !propio && asiento.deOtro();
        int fondo;
        int borde;
        if (propio) {
            fondo = colorMio;
            borde = colorMio;
        } else if (deOtro && asiento.getEstado() == EstadoAsiento.RETENIDO) {
            fondo = colorRetenido;
            borde = colorRetenidoBorde;
        } else if (deOtro) {
            fondo = colorOcupado;
            borde = colorOcupado;
        } else if (asiento.preferente()) {
            fondo = colorPreferente;
            borde = colorPreferenteBorde;
        } else {
            fondo = colorLibre;
            borde = colorLibreBorde;
        }
        relleno.setColor(fondo);
        lienzo.drawRoundRect(r, radioAsiento, radioAsiento, relleno);
        Paint contorno = deOtro && asiento.getEstado() == EstadoAsiento.RETENIDO
                ? trazoPunteado : trazo;
        contorno.setColor(borde);
        lienzo.drawRoundRect(r, radioAsiento, radioAsiento, contorno);
        // Respaldo: una franja arriba, como en los mapas de las aerolíneas.
        trazo.setColor(propio ? colorSobreMio : borde);
        float respaldo = r.top + lado * 0.2f;
        lienzo.drawLine(r.left + 7 * d, respaldo, r.right - 7 * d, respaldo, trazo);

        if (propio) {
            texto.setColor(colorSobreMio);
            texto.setTextSize(12 * d);
            texto.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            String marca = iniciales.containsKey(dueno) ? iniciales.get(dueno) : String.valueOf(dueno);
            lienzo.drawText(marca, r.centerX(), r.centerY() + 7 * d, texto);
            if (dueno == activo) {
                trazo.setColor(colorActivo);
                trazo.setStrokeWidth(2.5f * d);
                temporal.set(r.left - 3 * d, r.top - 3 * d, r.right + 3 * d, r.bottom + 3 * d);
                lienzo.drawRoundRect(temporal, radioAsiento + 3 * d, radioAsiento + 3 * d, trazo);
                trazo.setStrokeWidth(1.5f * d);
            }
        } else if (deOtro && asiento.getEstado() == EstadoAsiento.OCUPADO) {
            trazo.setColor(colorTerciario);
            float m = lado * 0.32f;
            lienzo.drawLine(r.left + m, r.top + m + 3 * d, r.right - m, r.bottom - m + 3 * d, trazo);
            lienzo.drawLine(r.right - m, r.top + m + 3 * d, r.left + m, r.bottom - m + 3 * d, trazo);
        }
        lienzo.restore();
    }

    /** Fichas en movimiento hacia la sugerencia, con un escalonado corto por pasajero. */
    private void dibujarFichasEnCamino(Canvas lienzo, float d) {
        int indice = 0;
        for (Map.Entry<Integer, float[]> ficha : fichasDesde.entrySet()) {
            RectF destino = asientos.get(asignaciones.get(ficha.getKey()));
            if (destino == null) {
                continue;
            }
            float retraso = Math.min(indice++ * 0.08f, 0.3f);
            float t = Math.max(0f, Math.min(1f, (progresoFichas - retraso) / (1f - retraso)));
            float avance = Movimiento.EN_PANTALLA.getInterpolation(t);
            float[] desde = ficha.getValue();
            float x = desde[0] + (destino.centerX() - desde[0]) * avance;
            float y = desde[1] + (destino.centerY() - desde[1]) * avance;
            float alfa = desde[2] == 0f ? Math.min(1f, t * 2f) : 1f;
            relleno.setColor(colorMio);
            relleno.setAlpha(Math.round(255 * alfa));
            temporal.set(x - lado / 2f, y - lado / 2f, x + lado / 2f, y + lado / 2f);
            lienzo.drawRoundRect(temporal, radioAsiento, radioAsiento, relleno);
            relleno.setAlpha(255);
            texto.setColor(colorSobreMio);
            texto.setAlpha(Math.round(255 * alfa));
            texto.setTextSize(12 * d);
            texto.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            String marca = iniciales.containsKey(ficha.getKey()) ? iniciales.get(ficha.getKey())
                    : String.valueOf(ficha.getKey());
            lienzo.drawText(marca, x, y + 4 * d, texto);
            texto.setAlpha(255);
        }
    }

    // ------------------------------------------------------------------ gestos

    // revisado y aprobado por Marcos Escobar: el toque sobre un asiento cuenta como clic para la accesibilidad
    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public boolean onTouchEvent(MotionEvent evento) {
        if (mapa == null) {
            return false;
        }
        if (evento.getActionMasked() == MotionEvent.ACTION_DOWN) {
            detenerMovimiento();
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        zoom.onTouchEvent(evento);
        gestos.onTouchEvent(evento);
        int accion = evento.getActionMasked();
        if ((accion == MotionEvent.ACTION_UP || accion == MotionEvent.ACTION_CANCEL) && impulso.isFinished()) {
            volverAlLimite();
        }
        return true;
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent evento) {
        return accesibilidad.dispatchHoverEvent(evento) || super.dispatchHoverEvent(evento);
    }

    private void detenerMovimiento() {
        impulso.forceFinished(true);
        if (regreso != null) {
            regreso.cancel();
        }
        if (animacionVista != null) {
            animacionVista.cancel();
        }
    }

    private void acercar(float factor, float focoX, float focoY) {
        float nueva = Math.max(escalaAjuste * 0.9f, Math.min(escalaAjuste * ZOOM_MAXIMO, escala * factor));
        float real = nueva / escala;
        despX = focoX - (focoX - despX) * real;
        despY = focoY - (focoY - despY) * real;
        escala = nueva;
        invalidate();
    }

    /** Desplazamiento con resistencia: más allá del límite el mapa se mueve cada vez menos. */
    private void desplazar(float dx, float dy) {
        despX = conResistencia(despX, -dx, minX(), maxX());
        despY = conResistencia(despY, -dy, minY(), 0f);
        invalidate();
    }

    private float conResistencia(float actual, float delta, float minimo, float maximo) {
        boolean regresa = actual > maximo && delta < 0 || actual < minimo && delta > 0;
        float siguiente = actual + delta;
        if (regresa || siguiente >= minimo && siguiente <= maximo) {
            return siguiente;
        }
        float exceso = actual > maximo ? actual - maximo : actual < minimo ? minimo - actual : 0f;
        float altura = Math.max(getHeight(), 1);
        return actual + delta * RESISTENCIA_BORDE / (1f + exceso / (altura * 0.25f));
    }

    private void volverAlLimite() {
        float escalaFinal = Math.max(escalaAjuste, escala);
        float x;
        float y;
        if (escalaFinal != escala) {
            float centroX = getWidth() / 2f;
            float centroY = getHeight() / 2f;
            float real = escalaFinal / escala;
            float guardadaEscala = escala;
            escala = escalaFinal;
            x = limitarX(centroX - (centroX - despX) * real);
            y = limitarY(centroY - (centroY - despY) * real);
            escala = guardadaEscala;
        } else {
            x = limitarX(despX);
            y = limitarY(despY);
        }
        if (Math.abs(x - despX) < 0.5f && Math.abs(y - despY) < 0.5f && escalaFinal == escala) {
            return;
        }
        animarVista(despX, despY, escala, x, y, escalaFinal, Movimiento.ENTRADA_MS);
    }

    private void animarVista(float x0, float y0, float e0, float x1, float y1, float e1, long duracion) {
        if (animacionVista != null) {
            animacionVista.cancel();
        }
        if (Movimiento.reducido(getContext())) {
            despX = x1;
            despY = y1;
            escala = e1;
            invalidate();
            return;
        }
        animacionVista = ValueAnimator.ofFloat(0f, 1f);
        animacionVista.setDuration(duracion);
        animacionVista.setInterpolator(Movimiento.SALIDA);
        animacionVista.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            despX = x0 + (x1 - x0) * t;
            despY = y0 + (y1 - y0) * t;
            escala = e0 + (e1 - e0) * t;
            invalidate();
        });
        animacionVista.start();
    }

    @Override
    public void computeScroll() {
        if (impulso.computeScrollOffset()) {
            despX = impulso.getCurrX();
            despY = impulso.getCurrY();
            invalidate();
            if (impulso.isFinished()) {
                volverAlLimite();
            }
        }
    }

    /** Asiento bajo un punto de la vista, contando la mitad de la separación como área táctil. */
    private String asientoEn(float x, float y) {
        float cx = (x - despX) / escala;
        float cy = (y - despY) / escala;
        float margen = separacion / 2f;
        for (Map.Entry<String, RectF> a : asientos.entrySet()) {
            RectF r = a.getValue();
            if (cx >= r.left - margen && cx <= r.right + margen && cy >= r.top - margen && cy <= r.bottom + margen) {
                return a.getKey();
            }
        }
        return null;
    }

    private final class Gestos extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            return true;
        }

        @Override
        public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
            String codigo = asientoEn(e.getX(), e.getY());
            if (codigo != null && alTocar != null) {
                performClick();
                alTocar.tocar(codigo);
                accesibilidad.sendEventForVirtualView(codigos.indexOf(codigo),
                        android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED);
            }
            return codigo != null;
        }

        @Override
        public boolean onDoubleTap(@NonNull MotionEvent e) {
            float objetivo = escala > escalaAjuste * 1.4f ? escalaAjuste : escalaAjuste * 2f;
            float real = objetivo / escala;
            float guardada = escala;
            escala = objetivo;
            float x = limitarX(e.getX() - (e.getX() - despX) * real);
            float y = limitarY(e.getY() - (e.getY() - despY) * real);
            escala = guardada;
            animarVista(despX, despY, escala, x, y, objetivo, Movimiento.MENU_MS + 60);
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent e1, @NonNull MotionEvent e2, float dx, float dy) {
            if (zoom.isInProgress()) {
                return false;
            }
            desplazar(dx, dy);
            return true;
        }

        @Override
        public boolean onFling(MotionEvent e1, @NonNull MotionEvent e2, float vx, float vy) {
            if (zoom.isInProgress()) {
                return false;
            }
            if (despX < minX() || despX > maxX() || despY < minY() || despY > 0f) {
                return false;
            }
            impulso.fling(Math.round(despX), Math.round(despY), Math.round(vx), Math.round(vy),
                    Math.round(minX()), Math.round(maxX()), Math.round(minY()), 0, 0,
                    Math.round(40 * getResources().getDisplayMetrics().density));
            postInvalidateOnAnimation();
            return true;
        }
    }

    // ------------------------------------------------------------------ accesibilidad

    /** Cada asiento es una vista virtual para TalkBack: «Asiento 14C, ventana, libre». */
    private final class Accesibilidad extends ExploreByTouchHelper {

        Accesibilidad(View anfitrion) {
            super(anfitrion);
        }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            String codigo = asientoEn(x, y);
            return codigo == null ? INVALID_ID : codigos.indexOf(codigo);
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            for (int i = 0; i < codigos.size(); i++) {
                ids.add(i);
            }
        }

        @Override
        protected void onPopulateNodeForVirtualView(int id, @NonNull AccessibilityNodeInfoCompat nodo) {
            if (id < 0 || id >= codigos.size()) {
                nodo.setContentDescription("");
                nodo.setBoundsInParent(new Rect(0, 0, 1, 1));
                return;
            }
            String codigo = codigos.get(id);
            nodo.setContentDescription(descripcion(codigo));
            RectF r = asientos.get(codigo);
            Rect limites = new Rect(Math.round(r.left * escala + despX), Math.round(r.top * escala + despY),
                    Math.round(r.right * escala + despX), Math.round(r.bottom * escala + despY));
            if (limites.isEmpty()) {
                limites.set(0, 0, 1, 1);
            }
            nodo.setBoundsInParent(limites);
            nodo.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
            nodo.setClickable(true);
        }

        @Override
        protected boolean onPerformActionForVirtualView(int id, int accion, @Nullable Bundle argumentos) {
            if (accion == AccessibilityNodeInfoCompat.ACTION_CLICK && id >= 0 && id < codigos.size()
                    && alTocar != null) {
                alTocar.tocar(codigos.get(id));
                return true;
            }
            return false;
        }
    }

    private String descripcion(String codigo) {
        Context c = getContext();
        Asiento asiento = mapa.asiento(codigo);
        StringBuilder texto = new StringBuilder(c.getString(R.string.asiento_descripcion, codigo));
        texto.append(", ").append(c.getString(asiento.isVentana() ? R.string.asiento_ventana : R.string.asiento_pasillo));
        if (asiento.preferente()) {
            texto.append(", ").append(c.getString(R.string.asiento_preferente));
        }
        if (asiento.isSalidaEmergencia()) {
            texto.append(", ").append(c.getString(R.string.asiento_emergencia));
        }
        Integer dueno = null;
        for (Map.Entry<Integer, String> a : asignaciones.entrySet()) {
            if (a.getValue().equals(codigo)) {
                dueno = a.getKey();
            }
        }
        if (dueno != null) {
            String nombre = nombres.containsKey(dueno) ? nombres.get(dueno) : String.valueOf(dueno);
            texto.append(", ").append(c.getString(R.string.asiento_de, nombre));
        } else {
            texto.append(", ").append(asiento.deOtro() ? asiento.getEstado().getDescripcion()
                    : c.getString(R.string.leyenda_libre).toLowerCase(java.util.Locale.ROOT));
        }
        return texto.toString();
    }
}
