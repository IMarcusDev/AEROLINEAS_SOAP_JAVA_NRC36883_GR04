package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Convertir moneda: importe en USD, una de las 10 monedas y el resultado informativo con la tasa. */
public class ConversionActivity extends PantallaActivity {

    private ConversionControlador controlador;
    private TextInputLayout campoImporte;
    private ChipGroup grupoMonedas;
    private TextView textoError;
    private View tarjetaResultado;
    private View botonConvertir;
    private List<String> monedas = new ArrayList<>();
    private boolean cargadas;

    @Override
    protected int layout() {
        return R.layout.activity_conversion;
    }

    @Override
    protected boolean requiereSesion() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        barra.setTitle(R.string.convertir_titulo);
        controlador = app().crearConversionControlador();
        campoImporte = findViewById(R.id.campoImporte);
        grupoMonedas = findViewById(R.id.grupoMonedas);
        textoError = findViewById(R.id.textoErrorConversion);
        tarjetaResultado = findViewById(R.id.tarjetaResultadoConversion);
        botonConvertir = findViewById(R.id.botonConvertir);
        Vistas.limpiarAlEscribir(campoImporte);

        botonConvertir.setOnClickListener(v -> convertir());
        campoImporte.getEditText().setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                convertir();
                return true;
            }
            return false;
        });
        Pulsable.aplicar(botonConvertir);
        if (haySesion()) {
            cargarMonedas();
        }
    }

    @Override
    protected void alIniciarSesion() {
        cargarMonedas();
    }

    private void cargarMonedas() {
        if (cargadas) {
            return;
        }
        View cargando = findViewById(R.id.cargandoMonedas);
        cargando.setVisibility(View.VISIBLE);
        tareas().ejecutar(controlador::monedas, r -> {
            if (!activa()) {
                return;
            }
            cargando.setVisibility(View.GONE);
            if (!r.isExito()) {
                Vistas.error(textoError, r.getMensaje());
                return;
            }
            cargadas = true;
            monedas = r.getDatos();
            grupoMonedas.removeAllViews();
            for (String moneda : monedas) {
                Chip chip = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
                chip.setText(moneda);
                chip.setCheckable(true);
                chip.setId(View.generateViewId());
                chip.setTag(moneda);
                chip.setOnCheckedChangeListener((boton, marcado) -> {
                    if (marcado) {
                        Haptica.tic(boton);
                        Vistas.ocultar(textoError);
                    }
                });
                grupoMonedas.addView(chip);
                if ("EUR".equals(moneda)) {
                    grupoMonedas.check(chip.getId());
                }
            }
            Movimiento.entrarHijos(grupoMonedas);
        }, e -> {
            cargando.setVisibility(View.GONE);
            Vistas.error(textoError, getString(R.string.sin_servidor));
        });
    }

    private String monedaElegida() {
        View chip = grupoMonedas.findViewById(grupoMonedas.getCheckedChipId());
        return chip == null ? null : (String) chip.getTag();
    }

    private void convertir() {
        String importe = Vistas.texto(campoImporte.getEditText());
        String moneda = monedaElegida();
        ValidacionResultado validacion = ConversionControlador.validar(importe, moneda, monedas);
        if (!validacion.isValido()) {
            if (validacion.getCampo() == Campo.IMPORTE) {
                Vistas.errorCampo(campoImporte, validacion.getMensaje());
            } else {
                Vistas.error(textoError, validacion.getMensaje());
            }
            return;
        }
        Vistas.ocultar(textoError);
        botonConvertir.setEnabled(false);
        tareas().ejecutar(() -> controlador.convertir(importe, moneda, monedas), this::mostrar, e -> {
            botonConvertir.setEnabled(true);
            Vistas.error(textoError, getString(R.string.sin_servidor));
        });
    }

    private void mostrar(Resultado<Conversion> resultado) {
        if (!activa()) {
            return;
        }
        botonConvertir.setEnabled(true);
        if (resultado.isSesionExpirada()) {
            Vistas.aviso(botonConvertir, resultado.getMensaje());
            pedirSesion();
            return;
        }
        if (!resultado.isExito()) {
            Vistas.error(textoError, resultado.getMensaje());
            return;
        }
        Conversion c = resultado.getDatos();
        ((TextView) findViewById(R.id.textoOrigenConversion)).setText(
                Formato.importe(c.getImporte(), c.getMonedaOrigen()) + " =");
        ((TextView) findViewById(R.id.textoConvertido)).setText(Formato.importe(c.getConvertido(), c.getMonedaDestino()));
        ((TextView) findViewById(R.id.textoTasa)).setText(getString(R.string.tasa, Formato.tasa(c.getTasa()),
                c.getMonedaDestino()));
        boolean primeraVez = tarjetaResultado.getVisibility() != View.VISIBLE;
        tarjetaResultado.setVisibility(View.VISIBLE);
        if (primeraVez) {
            Movimiento.entrar(tarjetaResultado, 0);
        }
        tarjetaResultado.setContentDescription(Formato.importe(c.getImporte(), c.getMonedaOrigen()) + " = "
                + Formato.importe(c.getConvertido(), c.getMonedaDestino()));
        Haptica.confirmar(tarjetaResultado);
    }
}
