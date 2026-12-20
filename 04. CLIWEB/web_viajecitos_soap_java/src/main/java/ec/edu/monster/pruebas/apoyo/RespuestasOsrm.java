package ec.edu.monster.pruebas.apoyo;

// revisado y aprobado por Marcos Escobar
/**
 * Respuestas de OSRM con la forma que devuelve router.project-osrm.org (route/v1/driving con
 * alternatives, overview=full y geometries=geojson), recortadas a pocos puntos.
 */
public final class RespuestasOsrm {

    private RespuestasOsrm() { }

    /** Tres rutas Quito-Guayaquil: la 1 es la más rápida y la 2 la más corta. */
    public static final String TRES_RUTAS = "{\"code\":\"Ok\",\"routes\":["
            + ruta(431250.4, 27610.2, "[-78.4880,-0.1807],[-79.0,-1.2],[-79.8862,-2.1894]") + ","
            + ruta(418903.7, 29815.9, "[-78.4880,-0.1807],[-79.2,-1.0],[-79.8862,-2.1894]") + ","
            + ruta(452100.0, 31200.0, "[-78.4880,-0.1807],[-78.9,-1.6],[-79.8862,-2.1894]")
            + "],\"waypoints\":[{\"name\":\"Avenida Amazonas\",\"location\":[-78.488,-0.1807]},"
            + "{\"name\":\"Avenida de las Américas\",\"location\":[-79.8862,-2.1894]}]}";

    public static final String UNA_RUTA = "{\"code\":\"Ok\",\"routes\":["
            + ruta(270000.0, 16200.0, "[-78.4880,-0.1807],[-79.0047,-2.9001]") + "],\"waypoints\":[]}";

    public static final String SIN_RUTA = "{\"code\":\"NoRoute\",\"message\":\"Impossible route between points\"}";

    public static final String INVALIDA = "{\"code\":\"InvalidQuery\",\"message\":\"Query string malformed\"}";

    private static String ruta(double distancia, double duracion, String coordenadas) {
        return "{\"geometry\":{\"type\":\"LineString\",\"coordinates\":[" + coordenadas + "]},"
                + "\"legs\":[{\"steps\":[],\"distance\":" + distancia + ",\"duration\":" + duracion + "}],"
                + "\"distance\":" + distancia + ",\"duration\":" + duracion + ",\"weight\":" + duracion + "}";
    }
}
