package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
/** Fila de la tabla de amortización. */
public final class Cuota {

    private final int numero;
    private final LocalDate fechaPago;
    private final BigDecimal valor;
    private final BigDecimal interes;
    private final BigDecimal capital;
    private final BigDecimal saldo;

    public Cuota(int numero, LocalDate fechaPago, BigDecimal valor, BigDecimal interes, BigDecimal capital,
                 BigDecimal saldo) {
        this.numero = numero;
        this.fechaPago = fechaPago;
        this.valor = valor;
        this.interes = interes;
        this.capital = capital;
        this.saldo = saldo;
    }

    public int getNumero() {
        return numero;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public BigDecimal getInteres() {
        return interes;
    }

    public BigDecimal getCapital() {
        return capital;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }
}
