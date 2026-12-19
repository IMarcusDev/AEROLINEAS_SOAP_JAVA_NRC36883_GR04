package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Carrito tal como lo devuelve el servidor: de 1 a 4 tramos, de 1 a 9 pasajeros, sus asientos retenidos,
 * la vista previa del total y el tiempo que queda de la retención.
 */
public final class Carrito {

    public static final String ABIERTO = "ABIERTO";

    private final String id;
    private final String estado;
    private final LocalDateTime vence;
    private final long segundosRestantes;
    private final boolean extendido;
    private final List<Tramo> tramos;
    private final List<Pasajero> pasajeros;
    private final String titular;
    private final int asientosNecesarios;
    private final List<LineaFactura> lineas;
    private final BigDecimal subtotal;
    private final BigDecimal iva;
    private final BigDecimal total;
    private final boolean listoParaPagar;
    private final String aviso;

    public Carrito(String id, String estado, LocalDateTime vence, long segundosRestantes, boolean extendido,
                   List<Tramo> tramos, List<Pasajero> pasajeros, String titular, int asientosNecesarios,
                   List<LineaFactura> lineas, BigDecimal subtotal, BigDecimal iva, BigDecimal total,
                   boolean listoParaPagar, String aviso) {
        this.id = id;
        this.estado = estado;
        this.vence = vence;
        this.segundosRestantes = segundosRestantes;
        this.extendido = extendido;
        this.tramos = Collections.unmodifiableList(new ArrayList<>(tramos));
        this.pasajeros = Collections.unmodifiableList(new ArrayList<>(pasajeros));
        this.titular = titular;
        this.asientosNecesarios = asientosNecesarios;
        this.lineas = Collections.unmodifiableList(new ArrayList<>(lineas));
        this.subtotal = subtotal;
        this.iva = iva;
        this.total = total;
        this.listoParaPagar = listoParaPagar;
        this.aviso = aviso;
    }

    public String getId() {
        return id;
    }

    public String getEstado() {
        return estado;
    }

    /** Hora de Ecuador en que vence la retención; null si aún no se retiene ningún asiento. */
    public LocalDateTime getVence() {
        return vence;
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }

    public boolean isExtendido() {
        return extendido;
    }

    public List<Tramo> getTramos() {
        return tramos;
    }

    public List<Pasajero> getPasajeros() {
        return pasajeros;
    }

    public String getTitular() {
        return titular;
    }

    public int getAsientosNecesarios() {
        return asientosNecesarios;
    }

    public List<LineaFactura> getLineas() {
        return lineas;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getIva() {
        return iva;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public boolean isListoParaPagar() {
        return listoParaPagar;
    }

    /** Aviso del servidor, por ejemplo «Registre los pasajeros otra vez porque cambió la fecha del primer vuelo». */
    public String getAviso() {
        return aviso;
    }

    public boolean abierto() {
        return ABIERTO.equals(estado);
    }

    /** La cuenta regresiva corre desde la primera asignación de asientos. */
    public boolean retieneAsientos() {
        return vence != null && segundosRestantes > 0;
    }

    public Tramo tramo(int idVuelo) {
        for (Tramo tramo : tramos) {
            if (tramo.getVuelo().getId() == idVuelo) {
                return tramo;
            }
        }
        return null;
    }

    public List<Pasajero> pasajerosConAsiento() {
        List<Pasajero> sentados = new ArrayList<>();
        for (Pasajero pasajero : pasajeros) {
            if (pasajero.llevaAsiento()) {
                sentados.add(pasajero);
            }
        }
        return sentados;
    }

    public Pasajero pasajero(int numero) {
        for (Pasajero pasajero : pasajeros) {
            if (pasajero.getNumero() == numero) {
                return pasajero;
            }
        }
        return null;
    }

    /** Números de los adultos que llevan un infante: no pueden ir en la salida de emergencia. */
    public List<Integer> adultosConInfante() {
        List<Integer> adultos = new ArrayList<>();
        for (Pasajero pasajero : pasajeros) {
            if (pasajero.getAcompanante() != null) {
                adultos.add(pasajero.getAcompanante());
            }
        }
        return adultos;
    }

    /** Ids de los vuelos en orden de tramo. */
    public List<Integer> idsVuelos() {
        List<Integer> ids = new ArrayList<>();
        for (Tramo tramo : tramos) {
            ids.add(tramo.getVuelo().getId());
        }
        return ids;
    }
}
