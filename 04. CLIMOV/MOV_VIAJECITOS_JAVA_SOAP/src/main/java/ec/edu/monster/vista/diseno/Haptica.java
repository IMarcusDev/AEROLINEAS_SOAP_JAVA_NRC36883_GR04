package ec.edu.monster.vista.diseno;

import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.View;

// revisado y aprobado por Marcos Escobar
/** Háptica sutil: CONFIRM al confirmar, REJECT al rechazar y CLOCK_TICK en cambios de valor, con equivalentes en API 24-29. */
public final class Haptica {

    private Haptica() { }

    public static void confirmar(View vista) {
        vista.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
    }

    public static void rechazar(View vista) {
        vista.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS);
    }

    public static void tic(View vista) {
        vista.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
}
