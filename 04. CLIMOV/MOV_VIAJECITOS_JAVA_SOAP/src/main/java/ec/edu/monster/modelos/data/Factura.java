package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// revisado y aprobado por Marcos Escobar
/**
 * Factura de una compra: una por PNR, con una línea por boleto y un pase por pasajero y tramo.
 * En Mis viajes llega solo el encabezado (sin detalle ni boletos) y se completa al abrirla.
 */
public final class Factura {

    private final long numero;
    private final String codigoReserva;
    private final LocalDateTime fecha;
    private final String formaPago;
    private final int plazoMeses;
    private final String pasajero;
    private final String numeroVuelo;
    private final String origen;
    private final String destino;
    private final LocalDateTime salida;
    private final BigDecimal subtotal;
    private final BigDecimal iva;
    private final BigDecimal total;
    private final String monedaReferencia;
    private final BigDecimal tasa;
    private final BigDecimal totalReferencia;
    private final BigDecimal valorCuota;
    private final List<Cuota> cuotas;
    private final List<LineaFactura> detalle;
    private final List<Boleto> boletos;

    public Factura(long numero, String codigoReserva, LocalDateTime fecha, String formaPago, int plazoMeses,
                   String pasajero, String numeroVuelo, String origen, String destino, LocalDateTime salida,
                   BigDecimal subtotal, BigDecimal iva, BigDecimal total, String monedaReferencia, BigDecimal tasa,
                   BigDecimal totalReferencia, BigDecimal valorCuota, List<Cuota> cuotas,
                   List<LineaFactura> detalle, List<Boleto> boletos) {
        this.numero = numero;
        this.codigoReserva = codigoReserva;
        this.fecha = fecha;
        this.formaPago = formaPago;
        this.plazoMeses = plazoMeses;
        this.pasajero = pasajero;
        this.numeroVuelo = numeroVuelo;
        this.origen = origen;
        this.destino = destino;
        this.salida = salida;
        this.subtotal = subtotal;
        this.iva = iva;
        this.total = total;
        this.monedaReferencia = monedaReferencia;
        this.tasa = tasa;
        this.totalReferencia = totalReferencia;
        this.valorCuota = valorCuota;
        this.cuotas = Collections.unmodifiableList(new ArrayList<>(cuotas));
        this.detalle = Collections.unmodifiableList(new ArrayList<>(detalle));
        this.boletos = Collections.unmodifiableList(new ArrayList<>(boletos));
    }

    public long getNumero() {
        return numero;
    }

    public String getCodigoReserva() {
        return codigoReserva;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getFormaPago() {
        return formaPago;
    }

    public int getPlazoMeses() {
        return plazoMeses;
    }

    public String getPasajero() {
        return pasajero;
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

    /** Salida del boleto principal, que es el del primer tramo. */
    public LocalDateTime getSalida() {
        return salida;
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

    public String getMonedaReferencia() {
        return monedaReferencia;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public BigDecimal getTotalReferencia() {
        return totalReferencia;
    }

    public BigDecimal getValorCuota() {
        return valorCuota;
    }

    public List<Cuota> getCuotas() {
        return cuotas;
    }

    public List<LineaFactura> getDetalle() {
        return detalle;
    }

    public List<Boleto> getBoletos() {
        return boletos;
    }

    public boolean aCredito() {
        return "CREDITO".equals(formaPago);
    }

    /** Pasajeros distintos de la compra, contados por las líneas del detalle. */
    public int pasajeros() {
        Set<Integer> numeros = new HashSet<>();
        for (LineaFactura linea : detalle) {
            numeros.add(linea.getNumeroPasajero());
        }
        return numeros.size();
    }
}
