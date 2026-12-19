package ec.edu.monster.modelos.data;

// revisado y aprobado por Marcos Escobar
/**
 * Comparación entre dos ciudades: línea recta, duración del vuelo directo (-1 si no hay) y las rutas por
 * carretera. Si OSRM falla, rutas es null y errorRuta trae el mensaje; el mapa conserva los marcadores.
 */
public final class ComparacionRutas {
    private final Ciudad origen;
    private final Ciudad destino;
    private final double distanciaRectaKm;
    private final long minutosVuelo;
    private final ResumenRutas rutas;
    private final String errorRuta;

    public ComparacionRutas(Ciudad origen, Ciudad destino, double distanciaRectaKm, long minutosVuelo,
                            ResumenRutas rutas, String errorRuta) {
        this.origen = origen;
        this.destino = destino;
        this.distanciaRectaKm = distanciaRectaKm;
        this.minutosVuelo = minutosVuelo;
        this.rutas = rutas;
        this.errorRuta = errorRuta;
    }

    public Ciudad getOrigen() {
        return origen;
    }

    public Ciudad getDestino() {
        return destino;
    }

    public double getDistanciaRectaKm() {
        return distanciaRectaKm;
    }

    public long getMinutosVuelo() {
        return minutosVuelo;
    }

    public boolean hayVuelo() {
        return minutosVuelo > 0;
    }

    public ResumenRutas getRutas() {
        return rutas;
    }

    public String getErrorRuta() {
        return errorRuta;
    }

    /** Ruta por carretera que se resalta: la más corta. */
    public Ruta rutaResaltada() {
        return rutas == null ? null : rutas.getRutas().get(rutas.getMasCorta());
    }
}
