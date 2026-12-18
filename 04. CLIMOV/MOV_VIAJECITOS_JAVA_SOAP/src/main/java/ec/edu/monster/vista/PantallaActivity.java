package ec.edu.monster.vista;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import ec.edu.monster.AplicacionViajecitos;
import ec.edu.monster.R;
import ec.edu.monster.servicios.EjecutorTareas;

// revisado y aprobado por Marcos Escobar
/**
 * Pantalla secundaria: barra con Atrás, diseño de borde a borde con insets y, si la pantalla exige
 * sesión, abre el inicio de sesión y vuelve aquí al terminar (o se cierra si el usuario cancela).
 */
public abstract class PantallaActivity extends AppCompatActivity {

    protected MaterialToolbar barra;
    private ActivityResultLauncher<Intent> inicioSesion;
    private boolean esperandoSesion;

    @LayoutRes
    protected abstract int layout();

    /** Solo Convertir moneda exige sesión en esta fase; las demás pantallas son públicas. */
    protected boolean requiereSesion() {
        return false;
    }

    /** Se llama cuando el usuario inicia sesión desde esta pantalla. */
    protected void alIniciarSesion() { }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(layout());

        barra = findViewById(R.id.barraSuperior);
        if (barra != null) {
            barra.setTitle(getTitle());
            barra.setNavigationIcon(R.drawable.ic_atras);
            barra.setNavigationContentDescription(R.string.atras);
            barra.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
            AjusteBordes.barraSuperior(barra);
        }
        View contenido = findViewById(R.id.contenido);
        if (contenido != null) {
            AjusteBordes.contenidoInferior(contenido);
        }

        inicioSesion = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
            esperandoSesion = false;
            if (resultado.getResultCode() == Activity.RESULT_OK && haySesion()) {
                alIniciarSesion();
            } else if (requiereSesion()) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (requiereSesion() && !haySesion() && !esperandoSesion) {
            pedirSesion();
        }
    }

    protected boolean haySesion() {
        return app().getSesion().estaAutenticado();
    }

    /** Abre el inicio de sesión; al volver con éxito se llama alIniciarSesion(). */
    protected void pedirSesion() {
        esperandoSesion = true;
        inicioSesion.launch(new Intent(this, LoginActivity.class));
    }

    protected AplicacionViajecitos app() {
        return AplicacionViajecitos.de(this);
    }

    protected EjecutorTareas tareas() {
        return app().getTareas();
    }

    protected boolean activa() {
        return !isFinishing() && !isDestroyed();
    }
}
