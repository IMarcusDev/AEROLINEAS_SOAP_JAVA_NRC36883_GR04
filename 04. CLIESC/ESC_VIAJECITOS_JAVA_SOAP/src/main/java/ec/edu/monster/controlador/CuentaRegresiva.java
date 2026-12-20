package ec.edu.monster.controlador;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/**
 * Cuenta regresiva de la retención de asientos (10 minutos): texto mm:ss y aviso en el último minuto.
 * La usa la tarjeta «Tu reserva vence en mm:ss» y la pantalla de asientos de la Fase 4.
 */
public final class CuentaRegresiva {

    public static final long SEGUNDOS_AVISO = 60;

    private CuentaRegresiva() { }

    /** Segundos que faltan, nunca negativos; se redondea hacia arriba para no mostrar 00:00 antes de tiempo. */
    public static long restantes(Instant vence, Instant ahora) {
        if (vence == null || ahora == null) {
            return 0;
        }
        long milis = Duration.between(ahora, vence).toMillis();
        return milis <= 0 ? 0 : (milis + 999) / 1000;
    }

    public static String texto(long segundos) {
        long s = Math.max(0, segundos);
        return String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60);
    }

    public static boolean enAviso(long segundos) {
        return segundos > 0 && segundos <= SEGUNDOS_AVISO;
    }

    public static boolean vencida(long segundos) {
        return segundos <= 0;
    }
}
