package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.OficinaUbicada;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import java.math.BigDecimal;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

// revisado y aprobado por Marcos Escobar
/**
 * Lógica pura de rutas y oficinas, adaptada de AgenciasLogica de REF: distancias, orden de oficinas,
 * URL de OSRM y resumen de las rutas por carretera. No usa Android ni red, para probarla con JUnit.
 */
public final class RutasLogica {

    public static final String OSRM = "https://router.project-osrm.org/route/v1/driving/";
    public static final int MAX_RUTAS = 3;
    /** OSRM se espera como máximo 10 segundos. */
    public static final int TIEMPO_ESPERA_OSRM_MS = 10_000;

    public static final String SIN_RUTA = "No se pudo calcular la ruta";
    public static final String CIUDADES_DISTINTAS = "Seleccione dos ciudades distintas";
    public static final String COORDENADAS_INVALIDAS = "Ingrese coordenadas válidas";
    public static final String SIN_OFICINAS = "No hay oficinas disponibles";

    private static final double RADIO_TIERRA_KM = 6371;
    private static final Pattern NUMERO = Pattern.compile("^-?\\d+(\\.\\d+)?$");
    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");

    private RutasLogica() { }

    /** Números dentro de rango y distintos de 0, 0. */
    public static boolean coordenadasValidas(Double lat, Double lon) {
        return lat != null && lon != null && !lat.isNaN() && !lon.isNaN() && !lat.isInfinite() && !lon.isInfinite()
                && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180 && !(lat == 0 && lon == 0);
    }

    /** "-0,1807" o "-0.1807" como número; null si no lo es. */
    public static Double leerCoordenada(String texto) {
        String limpio = texto == null ? "" : texto.trim().replace(',', '.');
        return NUMERO.matcher(limpio).matches() ? Double.valueOf(limpio) : null;
    }

    /** Distancia en línea recta (Haversine) en km. */
    public static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** Minúsculas y sin tildes, para comparar búsquedas. */
    public static String normalizar(String texto) {
        String base = texto == null ? "" : texto;
        return MARCAS.matcher(Normalizer.normalize(base, Normalizer.Form.NFD)).replaceAll("")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static int comparar(String a, String b) {
        return Collator.getInstance(Locale.forLanguageTag("es")).compare(normalizar(a), normalizar(b));
    }

    /** Con punto de referencia: de la más cercana a la más lejana. Sin punto (NaN): por nombre. */
    public static List<OficinaUbicada> ordenar(List<Oficina> oficinas, double lat, double lon) {
        boolean conPunto = coordenadasValidas(lat, lon);
        List<OficinaUbicada> lista = new ArrayList<>();
        for (Oficina o : oficinas) {
            if (!o.tieneUbicacion() || !coordenadasValidas(o.getLatitud(), o.getLongitud())) {
                continue;
            }
            double km = conPunto ? distanciaKm(lat, lon, o.getLatitud(), o.getLongitud()) : Double.NaN;
            lista.add(new OficinaUbicada(o, km));
        }
        Collections.sort(lista, (x, y) -> {
            int porDistancia = conPunto ? Double.compare(x.getDistanciaKm(), y.getDistanciaKm()) : 0;
            return porDistancia != 0 ? porDistancia : comparar(x.getOficina().getNombre(), y.getOficina().getNombre());
        });
        return lista;
    }

    /** Ruta en auto con alternativas; OSRM recibe longitud,latitud. */
    public static String urlRuta(double latOrigen, double lonOrigen, double latDestino, double lonDestino, String base) {
        return (base == null ? OSRM : base) + plano(lonOrigen) + "," + plano(latOrigen) + ";" + plano(lonDestino)
                + "," + plano(latDestino) + "?alternatives=" + MAX_RUTAS + "&overview=full&steps=true&geometries=geojson";
    }

    private static String plano(double valor) {
        return BigDecimal.valueOf(valor).toPlainString();
    }

    /**
     * Hasta tres rutas; marca la más rápida (recomendada) y la más corta. Con una sola ruta, es las dos.
     * @return null si OSRM respondió NoRoute o sin rutas usables.
     * @throws IllegalArgumentException si la respuesta no es de OSRM.
     */
    public static ResumenRutas resumirRutas(JSONObject respuesta) {
        if (respuesta != null && "NoRoute".equals(respuesta.optString("code"))) {
            return null;
        }
        if (respuesta == null || !"Ok".equals(respuesta.optString("code")) || respuesta.optJSONArray("routes") == null) {
            throw new IllegalArgumentException(SIN_RUTA);
        }
        JSONArray routes = respuesta.optJSONArray("routes");
        List<Ruta> rutas = new ArrayList<>();
        for (int i = 0; i < routes.length() && rutas.size() < MAX_RUTAS; i++) {
            JSONObject r = routes.optJSONObject(i);
            if (r == null || r.optJSONObject("geometry") == null || !r.has("distance") || !r.has("duration")) {
                continue;
            }
            rutas.add(new Ruta(r.optDouble("distance"), r.optDouble("duration"), puntos(r.optJSONObject("geometry")),
                    new ArrayList<>()));
        }
        if (rutas.isEmpty()) {
            return null;
        }
        return new ResumenRutas(rutas, indiceMinimo(rutas, true), indiceMinimo(rutas, false));
    }

    private static int indiceMinimo(List<Ruta> rutas, boolean porDuracion) {
        int mejor = 0;
        for (int i = 1; i < rutas.size(); i++) {
            double actual = porDuracion ? rutas.get(i).getDuracionS() : rutas.get(i).getDistanciaM();
            double minimo = porDuracion ? rutas.get(mejor).getDuracionS() : rutas.get(mejor).getDistanciaM();
            if (actual < minimo) {
                mejor = i;
            }
        }
        return mejor;
    }

    /** Segundos de OSRM en minutos enteros (al menos 1). */
    public static long minutos(double segundos) {
        return Math.max(1, Math.round(segundos / 60));
    }

    /** GeoJSON LineString ([longitud, latitud]) como {latitud, longitud}. */
    private static List<double[]> puntos(JSONObject geometria) {
        List<double[]> lista = new ArrayList<>();
        JSONArray coordenadas = geometria.optJSONArray("coordinates");
        for (int i = 0; coordenadas != null && i < coordenadas.length(); i++) {
            JSONArray punto = coordenadas.optJSONArray(i);
            if (punto != null && punto.length() >= 2) {
                lista.add(new double[] {punto.optDouble(1), punto.optDouble(0)});
            }
        }
        return lista;
    }
}
