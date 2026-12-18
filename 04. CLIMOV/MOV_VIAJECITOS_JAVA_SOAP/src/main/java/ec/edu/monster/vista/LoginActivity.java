package ec.edu.monster.vista;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.controlador.ValidadorDatos;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;

// revisado y aprobado por Marcos Escobar
/**
 * Inicio de sesión y registro. La cédula se valida en línea al completar los 10 dígitos. Al terminar,
 * la pantalla devuelve RESULT_OK a la que la abrió.
 */
public class LoginActivity extends PantallaActivity {

    private LoginControlador controlador;

    private View formularioLogin;
    private View formularioRegistro;
    private TextInputLayout campoUsuario;
    private TextInputLayout campoClave;
    private TextInputLayout campoCedula;
    private TextInputLayout campoNombres;
    private TextInputLayout campoCorreo;
    private TextInputLayout campoUsuarioNuevo;
    private TextInputLayout campoClaveNueva;
    private TextInputLayout campoConfirmacion;
    private TextView errorLogin;
    private TextView errorRegistro;
    private MaterialButton botonEntrar;
    private MaterialButton botonRegistrar;

    @Override
    protected int layout() {
        return R.layout.activity_login;
    }

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        barra.setTitle("");
        controlador = app().crearLoginControlador();

        formularioLogin = findViewById(R.id.formularioLogin);
        formularioRegistro = findViewById(R.id.formularioRegistro);
        campoUsuario = findViewById(R.id.campoUsuario);
        campoClave = findViewById(R.id.campoClave);
        campoCedula = findViewById(R.id.campoCedula);
        campoNombres = findViewById(R.id.campoNombres);
        campoCorreo = findViewById(R.id.campoCorreo);
        campoUsuarioNuevo = findViewById(R.id.campoUsuarioNuevo);
        campoClaveNueva = findViewById(R.id.campoClaveNueva);
        campoConfirmacion = findViewById(R.id.campoConfirmacion);
        errorLogin = findViewById(R.id.textoErrorLogin);
        errorRegistro = findViewById(R.id.textoErrorRegistro);
        botonEntrar = findViewById(R.id.botonEntrar);
        botonRegistrar = findViewById(R.id.botonRegistrar);

        TabLayout pestanas = findViewById(R.id.pestanas);
        pestanas.addTab(pestanas.newTab().setText(R.string.iniciar_sesion));
        pestanas.addTab(pestanas.newTab().setText(R.string.registrarse));
        pestanas.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // Cambiar de pestaña es frecuente: solo un fundido corto, sin desplazamiento.
                boolean registro = tab.getPosition() == 1;
                formularioLogin.setVisibility(registro ? View.GONE : View.VISIBLE);
                formularioRegistro.setVisibility(registro ? View.VISIBLE : View.GONE);
                Movimiento.mostrar(registro ? formularioRegistro : formularioLogin);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });

        for (TextInputLayout campo : new TextInputLayout[] {campoUsuario, campoClave, campoNombres, campoCorreo,
                campoUsuarioNuevo, campoClaveNueva, campoConfirmacion}) {
            Vistas.limpiarAlEscribir(campo);
        }
        validarCedulaEnLinea();

        botonEntrar.setOnClickListener(v -> entrar());
        botonRegistrar.setOnClickListener(v -> registrar());
        accionTeclado(campoClave.getEditText(), this::entrar);
        accionTeclado(campoConfirmacion.getEditText(), this::registrar);
        Pulsable.aplicar(botonEntrar, botonRegistrar);
    }

    private void validarCedulaEnLinea() {
        EditText cedula = campoCedula.getEditText();
        cedula.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (s.length() < 10) {
                    campoCedula.setError(null);
                    campoCedula.setHelperText(null);
                } else if (ValidadorDatos.cedulaValida(s.toString())) {
                    campoCedula.setError(null);
                    campoCedula.setHelperText("✓");
                } else {
                    campoCedula.setError(getString(R.string.error_cedula));
                    Haptica.rechazar(campoCedula);
                }
            }

            @Override
            public void afterTextChanged(android.text.Editable s) { }
        });
    }

    private void entrar() {
        Vistas.ocultar(errorLogin);
        String usuario = Vistas.texto(campoUsuario.getEditText());
        String clave = Vistas.texto(campoClave.getEditText());
        ValidacionResultado validacion = controlador.validarLogin(usuario, clave);
        if (!validacion.isValido()) {
            Vistas.errorCampo(validacion.getCampo() == Campo.USUARIO ? campoUsuario : campoClave, validacion.getMensaje());
            return;
        }
        ocupado(true);
        tareas().ejecutar(() -> controlador.login(usuario, clave), this::alTerminar, e -> {
            ocupado(false);
            Vistas.error(errorLogin, getString(R.string.sin_servidor));
        });
    }

    private void registrar() {
        Vistas.ocultar(errorRegistro);
        String cedula = Vistas.texto(campoCedula.getEditText());
        String nombres = Vistas.texto(campoNombres.getEditText());
        String correo = Vistas.texto(campoCorreo.getEditText());
        String usuario = Vistas.texto(campoUsuarioNuevo.getEditText());
        String clave = Vistas.texto(campoClaveNueva.getEditText());
        String confirmacion = Vistas.texto(campoConfirmacion.getEditText());
        ValidacionResultado validacion = controlador.validarRegistro(cedula, nombres, correo, usuario, clave, confirmacion);
        if (!validacion.isValido()) {
            Vistas.errorCampo(campo(validacion.getCampo()), validacion.getMensaje());
            return;
        }
        ocupado(true);
        tareas().ejecutar(() -> controlador.registrar(cedula, nombres, correo, usuario, clave, confirmacion),
                this::alTerminarRegistro, e -> {
                    ocupado(false);
                    Vistas.error(errorRegistro, getString(R.string.sin_servidor));
                });
    }

    private TextInputLayout campo(Campo campo) {
        switch (campo) {
            case CEDULA:
                return campoCedula;
            case NOMBRES:
                return campoNombres;
            case CORREO:
                return campoCorreo;
            case USUARIO:
                return campoUsuarioNuevo;
            case CONFIRMACION:
                return campoConfirmacion;
            default:
                return campoClaveNueva;
        }
    }

    private void alTerminar(Resultado<Sesion> resultado) {
        if (!activa()) {
            return;
        }
        ocupado(false);
        if (!resultado.isExito()) {
            Vistas.error(errorLogin, resultado.getMensaje());
            return;
        }
        Haptica.confirmar(botonEntrar);
        setResult(Activity.RESULT_OK);
        finish();
    }

    private void alTerminarRegistro(Resultado<Sesion> resultado) {
        if (!activa()) {
            return;
        }
        ocupado(false);
        if (!resultado.isExito()) {
            Vistas.error(errorRegistro, resultado.getMensaje());
            return;
        }
        Haptica.confirmar(botonRegistrar);
        if (resultado.getDatos() != null) {
            setResult(Activity.RESULT_OK);
            finish();
        } else {
            // Registrado, pero el inicio automático falló: se pasa a la pestaña de inicio de sesión.
            Vistas.aviso(botonRegistrar, resultado.getMensaje());
            ((TabLayout) findViewById(R.id.pestanas)).selectTab(((TabLayout) findViewById(R.id.pestanas)).getTabAt(0));
            campoUsuario.getEditText().setText(Vistas.texto(campoUsuarioNuevo.getEditText()));
        }
    }

    private void ocupado(boolean ocupado) {
        botonEntrar.setEnabled(!ocupado);
        botonRegistrar.setEnabled(!ocupado);
        botonEntrar.setText(ocupado ? R.string.cargando : R.string.entrar);
        botonRegistrar.setText(ocupado ? R.string.cargando : R.string.crear_cuenta);
    }

    private static void accionTeclado(EditText campo, Runnable accion) {
        campo.setOnEditorActionListener((v, id, evento) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                accion.run();
                return true;
            }
            return false;
        });
    }
}
