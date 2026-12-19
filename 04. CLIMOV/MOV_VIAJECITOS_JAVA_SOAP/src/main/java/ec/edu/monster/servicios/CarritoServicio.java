package ec.edu.monster.servicios;

import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Carrito abierto mientras la aplicación está abierta (como la sesión, no se guarda en el teléfono).
 * El vencimiento se calcula con los segundos que informa el servidor y el reloj del teléfono, para que
 * la cuenta regresiva no dependa de que ambos relojes coincidan.
 */
public class CarritoServicio {

    private volatile Carrito carrito;
    private volatile Instant vence;
    private volatile String clavePago;
    private volatile Factura ultimaCompra;
    private volatile List<FormularioPasajero> borrador;

    public Carrito getCarrito() {
        return carrito;
    }

    public synchronized void actualizar(Carrito nuevo, Instant ahora) {
        if (nuevo == null || !nuevo.abierto()) {
            limpiar();
            return;
        }
        if (carrito != null && !carrito.getId().equals(nuevo.getId())) {
            clavePago = null;
            borrador = null;
        }
        carrito = nuevo;
        vence = nuevo.retieneAsientos() ? ahora.plusSeconds(nuevo.getSegundosRestantes()) : null;
    }

    /** Instante local en que vence la retención, o null si aún no hay asientos retenidos. */
    public Instant getVence() {
        return vence;
    }

    public synchronized void limpiar() {
        carrito = null;
        vence = null;
        clavePago = null;
        borrador = null;
    }

    /** Clave de idempotencia del intento de pago en curso; se reutiliza si el pago se repite por la red. */
    public String getClavePago() {
        return clavePago;
    }

    public void setClavePago(String clave) {
        clavePago = clave;
    }

    /** Factura recién pagada, para la pantalla de factura y pases. */
    public Factura getUltimaCompra() {
        return ultimaCompra;
    }

    public void setUltimaCompra(Factura factura) {
        ultimaCompra = factura;
    }

    // revisado y aprobado por Marcos Escobar
    /** Formularios de pasajeros a medio llenar, para no perderlos al girar la pantalla o volver atrás. */
    public List<FormularioPasajero> getBorrador() {
        return borrador;
    }

    public void setBorrador(List<FormularioPasajero> formularios) {
        borrador = formularios == null ? null : new ArrayList<>(formularios);
    }
}
