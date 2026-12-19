package ec.edu.monster.config;

import java.math.BigDecimal;

public final class Parametros {
    public static final BigDecimal IVA = decimal("CONDOR_IVA", "0.15");
    public static final BigDecimal TASA_ANUAL = decimal("CONDOR_TASA_ANUAL", "0.165");
    public static final int PLAZO_MINIMO = decimal("CONDOR_PLAZO_MINIMO", "3").intValueExact();
    public static final int PLAZO_MAXIMO = decimal("CONDOR_PLAZO_MAXIMO", "18").intValueExact();
    // revisado y aprobado por Marcos Escobar
    // Carrito: el niño paga 75 % (descuento 0.25), el infante 10 %, el asiento preferente tiene
    // un recargo de 30 % sobre la tarifa del pasajero y la retención dura 10 minutos.
    public static final BigDecimal DESCUENTO_NINO = decimal("CONDOR_DESCUENTO_NINO", "0.25");
    public static final BigDecimal TARIFA_INFANTE = decimal("CONDOR_TARIFA_INFANTE", "0.10");
    public static final BigDecimal RECARGO_PREFERENTE = decimal("CONDOR_RECARGO_PREFERENTE", "0.30");
    public static final int MINUTOS_RETENCION = decimal("CONDOR_MINUTOS_RETENCION", "10").intValueExact();

    private Parametros() {
    }

    private static BigDecimal decimal(String nombre, String defecto) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(nombre, defecto);
        }
        return new BigDecimal(valor);
    }
}
