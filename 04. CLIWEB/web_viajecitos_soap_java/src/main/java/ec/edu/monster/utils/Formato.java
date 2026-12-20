package ec.edu.monster.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/**
 * Formatos de Viajecitos: importes con coma decimal (JPY sin decimales, como en REF), horas de 24 h,
 * fechas cortas en español y duraciones como «55 min» o «7 h 40 min».
 */
public final class Formato {

    public static final String SIN_DATO = "—";
    public static final String MONEDA_BASE = "USD";
    public static final String MONEDA_SIN_DECIMALES = "JPY";

    private static final String[] MESES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct",
            "nov", "dic"};
    private static final String[] DIAS = {"lun", "mar", "mié", "jue", "vie", "sáb", "dom"};

    private Formato() { }

    /** «$178,00»: precios de Cóndor, siempre en USD. */
    public static String precio(BigDecimal valor) {
        return valor == null ? SIN_DATO : "$" + monto(valor, MONEDA_BASE);
    }

    /** «1.250,50 EUR» o «30.000 JPY». */
    public static String importe(BigDecimal valor, String moneda) {
        String texto = monto(valor, moneda);
        String codigo = codigo(moneda);
        return valor == null || codigo.isEmpty() ? texto : texto + " " + codigo;
    }

    /** Solo el número con los decimales de la moneda. */
    public static String monto(BigDecimal valor, String moneda) {
        if (valor == null) {
            return SIN_DATO;
        }
        DecimalFormat formato = new DecimalFormat(decimales(moneda) == 0 ? "#,##0" : "#,##0.00", simbolos());
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return formato.format(valor);
    }

    public static int decimales(String moneda) {
        return MONEDA_SIN_DECIMALES.equals(codigo(moneda)) ? 0 : 2;
    }

    public static String codigo(String moneda) {
        return moneda == null ? "" : moneda.trim().toUpperCase(Locale.ROOT);
    }

    /** Tasa sin ceros sobrantes y con coma: 0,92404 o 161,35. */
    public static String tasa(BigDecimal valor) {
        if (valor == null) {
            return SIN_DATO;
        }
        BigDecimal limpio = valor.stripTrailingZeros();
        if (limpio.scale() < 0) {
            limpio = limpio.setScale(0);
        }
        return limpio.toPlainString().replace('.', ',');
    }

    /** «17:00». */
    public static String hora(LocalDateTime fecha) {
        return fecha == null ? SIN_DATO : String.format(Locale.ROOT, "%02d:%02d", fecha.getHour(), fecha.getMinute());
    }

    /** «dom 20 dic». */
    public static String fechaCorta(LocalDate fecha) {
        if (fecha == null) {
            return SIN_DATO;
        }
        return DIAS[fecha.getDayOfWeek().getValue() - 1] + " " + fecha.getDayOfMonth() + " "
                + MESES[fecha.getMonthValue() - 1];
    }

    /** «20 dic 2026». */
    public static String fechaLarga(LocalDate fecha) {
        if (fecha == null) {
            return SIN_DATO;
        }
        return fecha.getDayOfMonth() + " " + MESES[fecha.getMonthValue() - 1] + " " + fecha.getYear();
    }

    /** «20/12/2026 17:00», el formato del ERS. */
    public static String fechaHora(LocalDateTime fecha) {
        return fecha == null ? SIN_DATO : String.format(Locale.ROOT, "%02d/%02d/%04d %02d:%02d", fecha.getDayOfMonth(),
                fecha.getMonthValue(), fecha.getYear(), fecha.getHour(), fecha.getMinute());
    }

    /** Minutos como «55 min», «1 h» o «7 h 40 min». */
    public static String duracion(long minutos) {
        long total = Math.max(0, minutos);
        if (total < 60) {
            return total + " min";
        }
        long horas = total / 60;
        long resto = total % 60;
        return resto == 0 ? horas + " h" : horas + " h " + resto + " min";
    }

    /** «850 m» o «3,4 km». */
    public static String distancia(double km) {
        if (Double.isNaN(km) || Double.isInfinite(km)) {
            return "";
        }
        if (km < 1) {
            return Math.round(km * 1000) + " m";
        }
        if (km >= 100) {
            return Math.round(km) + " km";
        }
        return String.format(Locale.ROOT, "%.1f", km).replace('.', ',') + " km";
    }

    /** Cuántos días faltan, en palabras cortas: «hoy», «mañana» o «en 3 días». */
    public static String diasHasta(LocalDate desde, LocalDate hasta) {
        long dias = hasta.toEpochDay() - desde.toEpochDay();
        if (dias == 0) {
            return "hoy";
        }
        return dias == 1 ? "mañana" : "en " + dias + " días";
    }

    public static boolean finDeSemana(LocalDate fecha) {
        return fecha.getDayOfWeek() == DayOfWeek.SATURDAY || fecha.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private static DecimalFormatSymbols simbolos() {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.ROOT);
        simbolos.setDecimalSeparator(',');
        simbolos.setGroupingSeparator('.');
        simbolos.setMinusSign('-');
        return simbolos;
    }
}
