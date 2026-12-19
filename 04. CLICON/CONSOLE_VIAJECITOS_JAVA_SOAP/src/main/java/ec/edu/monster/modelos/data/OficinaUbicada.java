package ec.edu.monster.modelos.data;

// revisado y aprobado por Marcos Escobar
/** Oficina con su distancia en kilómetros al punto de referencia; NaN si no hay punto. */
public class OficinaUbicada {
    private final Oficina oficina;
    private final double distanciaKm;

    public OficinaUbicada(Oficina oficina, double distanciaKm) {
        this.oficina = oficina;
        this.distanciaKm = distanciaKm;
    }

    public Oficina getOficina() {
        return oficina;
    }

    public double getDistanciaKm() {
        return distanciaKm;
    }

    public boolean tieneDistancia() {
        return !Double.isNaN(distanciaKm);
    }
}
