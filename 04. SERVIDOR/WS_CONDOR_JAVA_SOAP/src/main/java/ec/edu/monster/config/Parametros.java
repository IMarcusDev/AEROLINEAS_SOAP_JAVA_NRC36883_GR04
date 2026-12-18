package ec.edu.monster.config;

import java.math.BigDecimal;

public final class Parametros {
    public static final BigDecimal IVA = decimal("CONDOR_IVA", "0.15");
    public static final BigDecimal TASA_ANUAL = decimal("CONDOR_TASA_ANUAL", "0.165");
    public static final int PLAZO_MINIMO = decimal("CONDOR_PLAZO_MINIMO", "3").intValueExact();
    public static final int PLAZO_MAXIMO = decimal("CONDOR_PLAZO_MAXIMO", "18").intValueExact();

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
