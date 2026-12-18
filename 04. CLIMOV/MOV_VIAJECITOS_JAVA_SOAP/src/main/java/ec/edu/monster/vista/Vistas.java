package ec.edu.monster.vista;

import android.content.Context;
import android.content.res.Configuration;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.ColorRes;
import androidx.core.content.ContextCompat;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;

// revisado y aprobado por Marcos Escobar
/** Utilidades pequeñas de vista compartidas por las pantallas. */
final class Vistas {

    private Vistas() { }

    static int dp(Context contexto, float valor) {
        return Math.round(valor * contexto.getResources().getDisplayMetrics().density);
    }

    static int color(Context contexto, @ColorRes int id) {
        return ContextCompat.getColor(contexto, id);
    }

    static boolean modoOscuro(Context contexto) {
        int modo = contexto.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return modo == Configuration.UI_MODE_NIGHT_YES;
    }

    static String texto(EditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString();
    }

    /** Muestra el mensaje de error con una sacudida breve y háptica de rechazo. */
    static void error(TextView mensaje, String texto) {
        mensaje.setText(texto);
        mensaje.setContentDescription(texto);
        Movimiento.mostrar(mensaje);
        Movimiento.sacudir(mensaje);
        Haptica.rechazar(mensaje);
        mensaje.announceForAccessibility(texto);
    }

    static void ocultar(TextView mensaje) {
        Movimiento.ocultar(mensaje);
    }

    /** Error de un campo de texto, en línea. */
    static void errorCampo(TextInputLayout campo, String texto) {
        campo.setError(texto);
        Movimiento.sacudir(campo);
        Haptica.rechazar(campo);
    }

    /** Borra el error del campo en cuanto el usuario vuelve a escribir. */
    static void limpiarAlEscribir(TextInputLayout campo) {
        EditText entrada = campo.getEditText();
        if (entrada == null) {
            return;
        }
        entrada.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (campo.getError() != null) {
                    campo.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    static void aviso(View vista, String texto) {
        Snackbar.make(vista, texto, Snackbar.LENGTH_LONG).show();
    }
}
