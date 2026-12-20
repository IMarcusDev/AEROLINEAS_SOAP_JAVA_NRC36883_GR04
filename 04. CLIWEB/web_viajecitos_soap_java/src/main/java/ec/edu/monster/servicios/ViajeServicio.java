package ec.edu.monster.servicios;

import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.Vuelo;

// revisado y aprobado por Marcos Escobar
/**
 * Búsqueda en curso y vuelos elegidos (ida y, si aplica, regreso). En la Fase 4 el carrito parte de aquí.
 */
public class ViajeServicio {

    private volatile SolicitudBusqueda solicitud;
    private volatile Vuelo ida;
    private volatile Vuelo regreso;

    public SolicitudBusqueda getSolicitud() {
        return solicitud;
    }

    public void nuevaBusqueda(SolicitudBusqueda nueva) {
        solicitud = nueva;
        ida = null;
        regreso = null;
    }

    public Vuelo getIda() {
        return ida;
    }

    public void elegirIda(Vuelo vuelo) {
        ida = vuelo;
        regreso = null;
    }

    public Vuelo getRegreso() {
        return regreso;
    }

    public void elegirRegreso(Vuelo vuelo) {
        regreso = vuelo;
    }

    /** Todos los tramos pedidos ya tienen vuelo. */
    public boolean seleccionCompleta() {
        SolicitudBusqueda actual = solicitud;
        return actual != null && ida != null && (!actual.idaYRegreso() || regreso != null);
    }
}
