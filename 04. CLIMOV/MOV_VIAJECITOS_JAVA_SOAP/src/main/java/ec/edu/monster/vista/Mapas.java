package ec.edu.monster.vista;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.TilesOverlay;

// revisado y aprobado por Marcos Escobar
/** Ayudas para osmdroid: mapa de Ecuador, marcadores con íconos de la app, rutas y encuadre. */
final class Mapas {

    static final GeoPoint ECUADOR = new GeoPoint(-1.6, -78.4);

    private Mapas() { }

    static void configurar(MapView mapa) {
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.setTilesScaledToDpi(true);
        mapa.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        mapa.setMinZoomLevel(3.0);
        mapa.getController().setZoom(6.2);
        mapa.getController().setCenter(ECUADOR);
        if (Vistas.modoOscuro(mapa.getContext())) {
            mapa.getOverlayManager().getTilesOverlay().setColorFilter(TilesOverlay.INVERT_COLORS);
        }
    }

    /** Marcador con un ícono vectorial dentro de un círculo del color indicado. */
    static Marker marcador(MapView mapa, double lat, double lon, String titulo, @DrawableRes int icono,
                           @ColorInt int color) {
        Marker marcador = new Marker(mapa);
        marcador.setPosition(new GeoPoint(lat, lon));
        marcador.setTitle(titulo);
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        marcador.setIcon(circulo(mapa.getContext(), icono, color));
        marcador.setInfoWindow(null);
        return marcador;
    }

    static Drawable circulo(Context contexto, @DrawableRes int icono, @ColorInt int color) {
        int lado = Vistas.dp(contexto, 34);
        int margen = Vistas.dp(contexto, 8);
        Bitmap imagen = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(imagen);
        Paint fondo = new Paint(Paint.ANTI_ALIAS_FLAG);
        fondo.setColor(0xFFFFFFFF);
        lienzo.drawCircle(lado / 2f, lado / 2f, lado / 2f, fondo);
        fondo.setColor(color);
        lienzo.drawCircle(lado / 2f, lado / 2f, lado / 2f - Vistas.dp(contexto, 2), fondo);
        Drawable dibujo = ContextCompat.getDrawable(contexto, icono).mutate();
        dibujo.setTint(0xFFFFFFFF);
        dibujo.setBounds(margen, margen, lado - margen, lado - margen);
        dibujo.draw(lienzo);
        return new BitmapDrawable(contexto.getResources(), imagen);
    }

    static Polyline linea(MapView mapa, List<GeoPoint> puntos, @ColorInt int color, float anchoDp, boolean punteada) {
        Polyline linea = new Polyline(mapa);
        linea.setPoints(puntos);
        Paint pintura = linea.getOutlinePaint();
        pintura.setColor(color);
        pintura.setStrokeWidth(Vistas.dp(mapa.getContext(), anchoDp));
        pintura.setStrokeCap(Paint.Cap.ROUND);
        pintura.setStrokeJoin(Paint.Join.ROUND);
        if (punteada) {
            float d = Vistas.dp(mapa.getContext(), 6);
            pintura.setPathEffect(new DashPathEffect(new float[] {d, d}, 0));
        }
        linea.setInfoWindow(null);
        return linea;
    }

    static List<GeoPoint> puntos(List<double[]> latLon) {
        List<GeoPoint> lista = new ArrayList<>();
        for (double[] p : latLon) {
            lista.add(new GeoPoint(p[0], p[1]));
        }
        return lista;
    }

    /** Encuadra los puntos cuando el mapa ya tiene tamaño. */
    static void encuadrar(MapView mapa, List<GeoPoint> puntos) {
        if (puntos.isEmpty()) {
            return;
        }
        if (puntos.size() == 1) {
            mapa.getController().animateTo(puntos.get(0), 13.0, 600L);
            return;
        }
        mapa.post(() -> mapa.zoomToBoundingBox(BoundingBox.fromGeoPointsSafe(puntos).increaseByScale(1.25f), true,
                Vistas.dp(mapa.getContext(), 24)));
    }
}
