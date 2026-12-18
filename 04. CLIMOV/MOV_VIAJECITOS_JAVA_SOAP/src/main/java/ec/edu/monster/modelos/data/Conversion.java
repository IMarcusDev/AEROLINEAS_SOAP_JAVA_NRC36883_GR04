package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/** Conversión informativa que calcula Cóndor con la tasa del día. */
public final class Conversion {
    private final BigDecimal importe;
    private final String monedaOrigen;
    private final String monedaDestino;
    private final BigDecimal tasa;
    private final BigDecimal convertido;

    public Conversion(BigDecimal importe, String monedaOrigen, String monedaDestino, BigDecimal tasa,
                      BigDecimal convertido) {
        this.importe = importe;
        this.monedaOrigen = monedaOrigen;
        this.monedaDestino = monedaDestino;
        this.tasa = tasa;
        this.convertido = convertido;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public String getMonedaOrigen() {
        return monedaOrigen;
    }

    public String getMonedaDestino() {
        return monedaDestino;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public BigDecimal getConvertido() {
        return convertido;
    }
}
