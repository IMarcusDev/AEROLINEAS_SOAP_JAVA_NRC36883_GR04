package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.TipoPasajero;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/** Una línea por pasajero y tramo: tarifa base, descuento de niño o infante, recargo preferente y subtotal. */
public final class LineaFactura {

    private final int linea;
    private final int numeroPasajero;
    private final String pasajero;
    private final TipoPasajero tipo;
    private final int idVuelo;
    private final String numeroVuelo;
    private final String origen;
    private final String destino;
    private final String asiento;
    private final String clase;
    private final BigDecimal tarifaBase;
    private final BigDecimal descuento;
    private final BigDecimal recargo;
    private final BigDecimal subtotal;

    public LineaFactura(int linea, int numeroPasajero, String pasajero, TipoPasajero tipo, int idVuelo,
                        String numeroVuelo, String origen, String destino, String asiento, String clase,
                        BigDecimal tarifaBase, BigDecimal descuento, BigDecimal recargo, BigDecimal subtotal) {
        this.linea = linea;
        this.numeroPasajero = numeroPasajero;
        this.pasajero = pasajero;
        this.tipo = tipo;
        this.idVuelo = idVuelo;
        this.numeroVuelo = numeroVuelo;
        this.origen = origen;
        this.destino = destino;
        this.asiento = asiento;
        this.clase = clase;
        this.tarifaBase = tarifaBase;
        this.descuento = descuento;
        this.recargo = recargo;
        this.subtotal = subtotal;
    }

    public int getLinea() {
        return linea;
    }

    public int getNumeroPasajero() {
        return numeroPasajero;
    }

    public String getPasajero() {
        return pasajero;
    }

    public TipoPasajero getTipo() {
        return tipo;
    }

    public int getIdVuelo() {
        return idVuelo;
    }

    public String getNumeroVuelo() {
        return numeroVuelo;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public String getAsiento() {
        return asiento;
    }

    public String getClase() {
        return clase;
    }

    public BigDecimal getTarifaBase() {
        return tarifaBase;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public BigDecimal getRecargo() {
        return recargo;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
