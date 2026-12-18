package ec.edu.monster.servicios;

import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.CuotaDTO;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class AmortizacionService {
    private static final MathContext MC = MathContext.DECIMAL128;

    private AmortizacionService() {
    }

    public static CreditoResponseDTO calcular(BigDecimal monto, int meses, BigDecimal tasaAnual, LocalDate fecha) {
        BigDecimal tasa = tasaAnual.divide(BigDecimal.valueOf(12), MC);
        BigDecimal pago;
        if (tasa.signum() == 0) {
            pago = monto.divide(BigDecimal.valueOf(meses), MC);
        } else {
            BigDecimal potencia = BigDecimal.ONE.add(tasa).pow(meses, MC);
            pago = monto.multiply(tasa, MC).multiply(potencia, MC).divide(potencia.subtract(BigDecimal.ONE), MC);
        }

        CreditoResponseDTO credito = new CreditoResponseDTO();
        credito.monto = redondear(monto);
        credito.tasaAnual = tasaAnual;
        credito.plazoMeses = meses;
        credito.valorCuota = redondear(pago);

        BigDecimal saldo = monto;
        BigDecimal saldoContable = credito.monto;
        for (int i = 1; i <= meses; i++) {
            BigDecimal interes = saldo.max(BigDecimal.ZERO).multiply(tasa, MC);
            CuotaDTO cuota = new CuotaDTO();
            cuota.numeroCuota = i;
            cuota.fechaPago = fecha.plusMonths(i).toString();
            cuota.interes = redondear(interes);
            if (i == meses) {
                cuota.capital = saldoContable;
            } else {
                cuota.capital = credito.valorCuota.subtract(cuota.interes).max(BigDecimal.ZERO).min(saldoContable);
            }
            cuota.cuota = cuota.capital.add(cuota.interes);
            cuota.saldo = saldoContable.subtract(cuota.capital);
            credito.cuotas.add(cuota);
            saldoContable = cuota.saldo;
            saldo = saldo.subtract(cuota.cuota.subtract(interes, MC), MC);
        }
        return credito;
    }

    private static BigDecimal redondear(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
