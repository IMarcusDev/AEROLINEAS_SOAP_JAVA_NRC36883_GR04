package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Tabla de amortización del crédito, calculada por el servidor sobre el total de la compra. */
public final class Amortizacion {

    private final int plazoMeses;
    private final BigDecimal monto;
    private final BigDecimal tasaAnual;
    private final BigDecimal valorCuota;
    private final List<Cuota> cuotas;

    public Amortizacion(int plazoMeses, BigDecimal monto, BigDecimal tasaAnual, BigDecimal valorCuota,
                        List<Cuota> cuotas) {
        this.plazoMeses = plazoMeses;
        this.monto = monto;
        this.tasaAnual = tasaAnual;
        this.valorCuota = valorCuota;
        this.cuotas = Collections.unmodifiableList(new ArrayList<>(cuotas));
    }

    public int getPlazoMeses() {
        return plazoMeses;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public BigDecimal getTasaAnual() {
        return tasaAnual;
    }

    public BigDecimal getValorCuota() {
        return valorCuota;
    }

    public List<Cuota> getCuotas() {
        return cuotas;
    }

    public BigDecimal totalInteres() {
        BigDecimal total = BigDecimal.ZERO;
        for (Cuota cuota : cuotas) {
            total = total.add(cuota.getInteres() == null ? BigDecimal.ZERO : cuota.getInteres());
        }
        return total;
    }

    public BigDecimal totalCapital() {
        BigDecimal total = BigDecimal.ZERO;
        for (Cuota cuota : cuotas) {
            total = total.add(cuota.getCapital() == null ? BigDecimal.ZERO : cuota.getCapital());
        }
        return total;
    }

    public BigDecimal totalPagado() {
        return totalInteres().add(totalCapital());
    }
}
